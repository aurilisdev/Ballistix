package ballistix.client.effect.particle;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Optional;
import java.util.OptionalDouble;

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
import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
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
	    // MC 26.2: SourceFactor/DestFactor were unified into the single BlendFactor enum.
	    .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA,
		    BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ONE, BlendFactor.ZERO)))
	    // Match 26.2's reversed world depth, but keep translucent particles from writing depth.
	    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)).withCull(false).build();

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
	// MC 26.2: the static Minecraft#useShaderTransparency is gone; the flag lives on the
	// game renderer's render state (vanilla's own feature renderers read it there).
	if (Minecraft.getInstance().gameRenderer.gameRenderState().useShaderTransparency()) {
	    onRenderLevel(event, true);
	}
    }

    @SubscribeEvent
    public static void onRenderAfterWeather(RenderLevelStageEvent.AfterWeather event) {
	if (!Minecraft.getInstance().gameRenderer.gameRenderState().useShaderTransparency()) {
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
	// them. MC 26.2: LevelRenderer#getParticlesTarget became particlesTarget (it may be null
	// when the frame graph provides none) and the main target moved to the game renderer;
	// vanilla's QuadParticleFeatureRenderer makes the same nullable-target choice for its
	// translucent pass.
	RenderTarget particleTarget = event.getLevelRenderer().particlesTarget();
	RenderTarget target = fabulous && particleTarget != null ? particleTarget
		: minecraft.gameRenderer.mainRenderTarget();
	if (target == null)
	    return;

	// 1.21.11: the event no longer exposes getCamera()/getPartialTick(); source them from the game
	// renderer and delta tracker instead. MC 26.2: GameRenderer#getMainCamera is now mainCamera.
	Camera camera = minecraft.gameRenderer.mainCamera();
	float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);

	// MC 26.2: Tesselator is gone; a BufferBuilder stages the quads into a fresh
	// ByteBufferBuilder, and the resulting MeshData owns that storage from build() onward - so
	// the mesh, its sort and the draw all live inside the builder's scope (the vanilla sky
	// renderer uses the same nesting).
	try (ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(64 * 1024)) {
	    BufferBuilder buffer = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.QUADS,
		    DefaultVertexFormat.PARTICLE);
	    for (BlastParticle particle : PARTICLES) {
		// 1.21.11: the event no longer exposes a frustum, and rebuilding a matching camera-relative
		// culling frustum from the remaining accessors risks hiding visible particles. Drawing every live
		// blast particle is visually identical (the GPU clips off-screen geometry) and bounded by
		// MAX_PARTICLES, so the per-particle cull test is intentionally omitted here.
		particle.render(buffer, camera, partialTick, atlas);
	    }
	    try (MeshData mesh = buffer.build()) {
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
    }

    private static void draw(MeshData mesh, Minecraft minecraft, TextureAtlas atlas, RenderTarget target,
	    boolean fabulous) {
	GpuTextureView color = target.getColorTextureView();
	if (color == null)
	    return;
	// MC 26.2: the per-vertex-format uploadImmediate* helpers are gone, so these uploads now
	// belong to this pass and are released after it has recorded them (the vanilla sky and
	// quad-particle renderers copy vertex data into device buffers the same way).
	GpuBuffer vertices = RenderSystem.getDevice()
		.createBuffer(() -> "Ballistix blast particle vertices", GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
	// MeshData.indexBuffer() is null when sorting produced no indices, so fall back
	// to
	// the sequential buffer exactly as RenderType.draw does instead of uploading
	// nothing. The sequential buffer stays device-managed - only an uploaded one
	// must be closed again below.
	@Nullable GpuBuffer indices = null;
	IndexType indexType;
	ByteBuffer sorted = mesh.indexBuffer();
	try {
	    if (sorted != null) {
		indices = RenderSystem.getDevice().createBuffer(() -> "Ballistix blast particle indices",
			GpuBuffer.USAGE_INDEX, sorted);
		indexType = mesh.drawState().indexType();
	    } else {
		RenderSystem.AutoStorageIndexBuffer sequential = RenderSystem
			.getSequentialBuffer(PrimitiveTopology.QUADS);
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
	    // vertex colour. MC 26.2: getModelViewMatrix() became getModelViewMatrixCopy().
	    GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(
		    RenderSystem.getModelViewMatrixCopy(), new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(),
		    new Matrix4f());
	    // 1.21.8: attachments and samplers are GpuTextureViews, createRenderPass wants
	    // a debug label
	    // first, and the global scissor state moved to a per-draw-call helper with
	    // plain int accessors. MC 26.2: the clear-color parameter became Optional.
	    try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
		    () -> "Ballistix blast particles", color, Optional.empty(), target.getDepthTextureView(),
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
		// MC 26.2: setVertexBuffer takes a GpuBufferSlice; a whole-buffer slice replaces the raw
		// buffer binding of 1.21.x.
		pass.setVertexBuffer(0, vertices.slice());
		// A ring emits 192 vertices; the particle cap does not imply 16-bit indices.
		pass.setIndexBuffer(indices, indexType);
		ScissorState scissor = RenderSystem.getScissorStateForRenderTypeDraws();
		if (scissor.enabled()) {
		    pass.enableScissor(scissor.x(), scissor.y(), scissor.width(), scissor.height());
		}
		// MC 26.2: drawIndexed(indexCount, instanceCount, firstIndex, vertexOffset, firstInstance).
		pass.drawIndexed(mesh.drawState().indexCount(), 1, 0, 0, 0);
	    }
	} finally {
	    // Only the locally uploaded index buffer needs releasing; the sequential one is
	    // cached and device-managed. Both close after the pass has recorded its commands.
	    if (sorted != null && indices != null)
		indices.close();
	    vertices.close();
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
