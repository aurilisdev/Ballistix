package ballistix.client.effect.particle;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.OptionalDouble;
import java.util.OptionalInt;

import javax.annotation.Nullable;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;

import ballistix.Ballistix;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * Owns, ticks and draws every live {@link BlastParticle} as a single
 * depth-sorted batch.
 */
@EventBusSubscriber(modid = Ballistix.ID, value = Dist.CLIENT)
public class BlastParticleRenderer {

    private static final int MAX_PARTICLES = 16_384;
    // Unlike WEATHER_NO_DEPTH_WRITE, the original main-target blend replaces alpha.
    private static final RenderPipeline PARTICLES_MAIN = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
	    .withLocation(Ballistix.rl("pipeline/blast_particles_main"))
	    .withBlend(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE,
		    DestFactor.ZERO))
	    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withCull(false).build();

    private static final Deque<BlastParticle> PARTICLES = new ArrayDeque<>();

    @Nullable
    private static ByteBufferBuilder sortBuffer;
    @Nullable
    private static ClientLevel level;

    private BlastParticleRenderer() {
    }

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
	// NeoForge routes IModBusEvent listeners to the mod bus, even in this
	// subscriber.
	event.registerPipeline(PARTICLES_MAIN);
    }

    public static void add(BlastParticle particle) {
	if (PARTICLES.size() >= MAX_PARTICLES)
	    PARTICLES.removeFirst();
	PARTICLES.addLast(particle);
    }

    public static void tick(@Nullable ClientLevel currentLevel, boolean paused) {
	if (level != currentLevel) {
	    PARTICLES.clear();
	    level = currentLevel;
	}
	if (paused)
	    return;
	Iterator<BlastParticle> iterator = PARTICLES.iterator();
	while (iterator.hasNext()) {
	    BlastParticle particle = iterator.next();
	    particle.tick();
	    if (!particle.isAlive())
		iterator.remove();
	}
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
	if (PARTICLES.isEmpty())
	    return;

	boolean fabulous = Minecraft.useShaderTransparency();
	if (event.getStage() != (fabulous ? Stage.AFTER_PARTICLES : Stage.AFTER_WEATHER))
	    return;

	Minecraft minecraft = Minecraft.getInstance();
	if (level == null || minecraft.level != level || event.getLevel() != level || !(minecraft.getTextureManager()
		.getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas))
	    return;

	// Frame-graph attachments are only valid inside their own pass. Never cache
	// them.
	RenderTarget target = fabulous ? event.getLevelRenderer().getParticlesTarget()
		: minecraft.getMainRenderTarget();
	if (target == null)
	    return;

	try (MeshData mesh = buildMesh(event, atlas)) {
	    if (mesh == null)
		return;
	    // Capture the scratch buffer in a local: clear() may null the field between
	    // frames, and sortQuads requires a non-null builder.
	    ByteBufferBuilder scratch = sortBuffer;
	    if (scratch == null) {
		scratch = new ByteBufferBuilder(64 * 1024);
		sortBuffer = scratch;
	    }
	    // Sort emitted quad centres (including all 48 ring segments), not particles
	    // or radial distances. Positions are camera-relative, as in the archive.
	    mesh.sortQuads(scratch, VertexSorting.byDistance(event.getCamera().getLookVector()::dot));
	    draw(mesh, minecraft, atlas, target, fabulous);
	}
    }

    @Nullable
    private static MeshData buildMesh(RenderLevelStageEvent event, TextureAtlas atlas) {
	Camera camera = event.getCamera();
	float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
	BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
	for (BlastParticle particle : PARTICLES) {
	    if (event.getFrustum().isVisible(particle.getRenderBoundingBox(partialTick)))
		particle.render(buffer, camera, partialTick, atlas);
	}
	return buffer.build();
    }

    private static void draw(MeshData mesh, Minecraft minecraft, TextureAtlas atlas, RenderTarget target,
	    boolean fabulous) {
	// These immediate buffers belong to the vertex format, not to this renderer.
	// Upload both before opening the pass, following CompositeRenderType.draw.
	GpuTexture color = target.getColorTexture();
	if (color == null)
	    return;
	GpuBuffer vertices = DefaultVertexFormat.PARTICLE.uploadImmediateVertexBuffer(mesh.vertexBuffer());
	// MeshData.indexBuffer() is null when sorting produced no indices, so fall back
	// to
	// the sequential buffer exactly as RenderType.draw does instead of uploading
	// nothing.
	GpuBuffer indices;
	VertexFormat.IndexType indexType;
	ByteBuffer sorted = mesh.indexBuffer();
	if (sorted != null) {
	    indices = DefaultVertexFormat.PARTICLE.uploadImmediateIndexBuffer(sorted);
	    indexType = mesh.drawState().indexType();
	} else {
	    RenderSystem.AutoStorageIndexBuffer sequential = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
	    indices = sequential.getBuffer(mesh.drawState().indexCount());
	    indexType = sequential.type();
	}
	try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(color,
		OptionalInt.empty(), target.getDepthTexture(), OptionalDouble.empty())) {
	    // Fabulous requires accumulated alpha and depth writes in the PARTICLES target.
	    pass.setPipeline(fabulous ? RenderPipelines.WEATHER_DEPTH_WRITE : PARTICLES_MAIN);
	    pass.bindSampler("Sampler0", atlas.getTexture());
	    pass.bindSampler("Sampler2", minecraft.gameRenderer.lightTexture().getTarget());
	    pass.setVertexBuffer(0, vertices);
	    // A ring emits 192 vertices; the particle cap does not imply 16-bit indices.
	    pass.setIndexBuffer(indices, indexType);
	    if (RenderSystem.SCISSOR_STATE.isEnabled())
		pass.enableScissor(RenderSystem.SCISSOR_STATE);
	    pass.drawIndexed(0, mesh.drawState().indexCount());
	}
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
	// NeoForge fires this on the client thread for both dimension changes and
	// logout.
	// Ignore integrated-server unloads, which also reach this physical-client
	// subscriber.
	if (event.getLevel() instanceof ClientLevel && event.getLevel() == level)
	    clear();
    }

    @SubscribeEvent
    public static void onShutdown(GameShuttingDownEvent event) {
	clear();
    }

    private static void clear() {
	RenderSystem.assertOnRenderThread();
	PARTICLES.clear();
	level = null;
	if (sortBuffer != null) {
	    sortBuffer.close();
	    sortBuffer = null;
	}
    }
}
