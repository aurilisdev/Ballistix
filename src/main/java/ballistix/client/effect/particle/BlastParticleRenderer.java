package ballistix.client.effect.particle;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.OptionalDouble;
import java.util.OptionalInt;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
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
    // MC 26.1: blending moved into ColorTargetState and the depth test/write pair
    // into DepthStencilState on the pipeline builder.
    private static final RenderPipeline PARTICLES_MAIN = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
	    .withLocation(Ballistix.rl("pipeline/blast_particles_main"))
	    .withColorTargetState(new ColorTargetState(
		    new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE,
			    DestFactor.ZERO)))
	    .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)).withCull(false).build();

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

    /*
     * 1.21.8: RenderLevelStageEvent became abstract and lost getStage() plus the
     * Stage enum, so each render stage is its own event subclass. The fabulous
     * check that used to pick between AFTER_PARTICLES and AFTER_WEATHER is now
     * encoded in which subclass fires; re-checking it here keeps a batch from being
     * drawn twice if the setting changes mid-frame. MC 26.1 dropped AFTER_PARTICLES;
     * AfterTranslucentParticles is the stage right after the vanilla particle pass
     * (same substitution as Electrodynamics and Nuclear-Science).
     */
    @SubscribeEvent
    public static void onRenderAfterParticles(RenderLevelStageEvent.AfterTranslucentParticles event) {
	if (Minecraft.useShaderTransparency()) {
	    onRenderLevel(event, true);
	}
    }

    @SubscribeEvent
    public static void onRenderAfterWeather(RenderLevelStageEvent.AfterWeather event) {
	if (!Minecraft.useShaderTransparency()) {
	    onRenderLevel(event, false);
	}
    }

    private static void onRenderLevel(RenderLevelStageEvent event, boolean fabulous) {
	if (PARTICLES.isEmpty())
	    return;

	Minecraft minecraft = Minecraft.getInstance();
	// 1.21.11: RenderLevelStageEvent lost getLevel(); rendering always targets minecraft.level, which
	// the check below already pins, so the per-event level comparison is no longer needed.
	if (level == null || minecraft.level != level || !(minecraft.getTextureManager()
		.getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas))
	    return;

	// Frame-graph attachments are only valid inside their own pass. Never cache
	// them.
	RenderTarget target = fabulous ? event.getLevelRenderer().getParticlesTarget()
		: minecraft.getMainRenderTarget();
	if (target == null)
	    return;

	// 1.21.11: the event no longer exposes getCamera()/getPartialTick(); source them from the game
	// renderer and delta tracker instead.
	Camera camera = minecraft.gameRenderer.getMainCamera();
	float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);

	try (MeshData mesh = buildMesh(camera, partialTick, atlas)) {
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
	    // forwardVector() returns a Vector3fc, so wrap it to keep the Vector3f::dot depth sort.
	    Vector3f look = new Vector3f(camera.forwardVector());
	    mesh.sortQuads(scratch, VertexSorting.byDistance(look::dot));
	    draw(mesh, minecraft, atlas, target, fabulous);
	}
    }

    @Nullable
    private static MeshData buildMesh(Camera camera, float partialTick, TextureAtlas atlas) {
	BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
	for (BlastParticle particle : PARTICLES) {
	    // 1.21.11: the event no longer exposes a frustum, and rebuilding a matching camera-relative
	    // culling frustum from the remaining accessors risks hiding visible particles. Drawing every live
	    // blast particle is visually identical (the GPU clips off-screen geometry) and bounded by
	    // MAX_PARTICLES, so the per-particle cull test is intentionally omitted here.
	    particle.render(buffer, camera, partialTick, atlas);
	}
	return buffer.build();
    }

    private static void draw(MeshData mesh, Minecraft minecraft, TextureAtlas atlas, RenderTarget target,
	    boolean fabulous) {
	// These immediate buffers belong to the vertex format, not to this renderer.
	// Upload both before opening the pass, following CompositeRenderType.draw.
	GpuTextureView color = target.getColorTextureView();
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
	// 1.21.8: pipelines built from RenderPipelines.PARTICLE_SNIPPET declare a
	// DynamicTransforms
	// UNIFORM_BUFFER that blaze3d validates at draw time, so this raw pass must
	// bind it explicitly
	// like every vanilla world-space renderer (CloudRenderer/SkyRenderer). Vertices
	// are camera-facing
	// billboards in world space, so the model view is the current camera matrix;
	// tint, offset and
	// texture matrix stay neutral because each particle already carries its own
	// vertex colour.
	GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(
		RenderSystem.getModelViewMatrix(), new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(), new Matrix4f());
	// 1.21.8: attachments and samplers are GpuTextureViews, createRenderPass wants
	// a debug label
	// first, and the global scissor state moved to a per-draw-call helper with
	// plain int accessors.
	try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
		() -> "Ballistix blast particles", color, OptionalInt.empty(), target.getDepthTextureView(),
		OptionalDouble.empty())) {
	    // Fabulous requires accumulated alpha and depth writes in the PARTICLES target.
	    pass.setPipeline(fabulous ? RenderPipelines.WEATHER_DEPTH_WRITE : PARTICLES_MAIN);
	    RenderSystem.bindDefaultUniforms(pass);
	    pass.setUniform("DynamicTransforms", dynamicTransforms);
	    // 1.21.11: bindSampler(name, view) became bindTexture(name, view, sampler); the lightmap has no
	    // attached sampler, so bind one from the cache. MC 26.1: gameRenderer.lightTexture() became
	    // gameRenderer.lightmap() (a GpuTextureView), and vanilla's own particle pass samples it with a
	    // clamp-to-edge LINEAR filter (ParticleFeatureRenderer#prepareRenderPass) - matched here exactly.
	    pass.bindTexture("Sampler0", atlas.getTextureView(), atlas.getSampler());
	    pass.bindTexture("Sampler2", minecraft.gameRenderer.lightmap(),
	    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
	    pass.setVertexBuffer(0, vertices);
	    // A ring emits 192 vertices; the particle cap does not imply 16-bit indices.
	    pass.setIndexBuffer(indices, indexType);
	    ScissorState scissor = RenderSystem.getScissorStateForRenderTypeDraws();
	    if (scissor.enabled()) {
		pass.enableScissor(scissor.x(), scissor.y(), scissor.width(), scissor.height());
	    }
	    // drawIndexed(baseVertex, firstIndex, indexCount, instanceCount) in 1.21.8.
	    pass.drawIndexed(0, 0, mesh.drawState().indexCount(), 1);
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
