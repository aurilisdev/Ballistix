package ballistix.client.effect.particle;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Optional;
import java.util.OptionalDouble;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.CompactVectorArray;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import ballistix.Ballistix;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.data.AtlasIds;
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
    // MC 26.4: RenderPipelines lost PARTICLE_SNIPPET; vanilla's own particle
    // factory now builds on
    // MATRICES_FOG_SNIPPET plus explicit SAMPLER0/SAMPLER2 layouts, so this mirrors
    // that shape and
    // keeps Ballistix's blend/depth overrides. SourceFactor/DestFactor were unified
    // into the single
    // BlendFactor enum back in 26.2; blending lives in ColorTargetState and the
    // depth test/write
    // pair in DepthStencilState on the pipeline builder.
    private static final RenderPipeline PARTICLES_MAIN = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
	    .withLocation(Ballistix.rl("pipeline/blast_particles_main"))
	    // MC 26.4: the snippet no longer carries shader locations; Ballistix has no
	    // particle
	    // shader override of its own, so this samples vanilla's core/particle pair
	    // exactly like
	    // RenderPipelines#particle does.
	    .withVertexShader("core/particle").withFragmentShader("core/particle")
	    .withBindGroupLayout(BindGroupLayouts.SAMPLER0).withBindGroupLayout(BindGroupLayouts.SAMPLER2)
	    // MC 26.2: SourceFactor/DestFactor were unified into the single BlendFactor
	    // enum.
	    .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA,
		    BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ONE, BlendFactor.ZERO)))
	    // Match 26.2's reversed world depth, but keep translucent particles from
	    // writing depth.
	    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
	    .withVertexBinding(0, DefaultVertexFormat.PARTICLE).withPrimitiveTopology(PrimitiveTopology.QUADS)
	    .withCull(false).build();

    /**
     * The particle pass writes colour and depth; registration precompiles subpass 0
     * of that layout.
     */
    private static final RenderPassLayout.Subpass PARTICLE_SUBPASS = RenderPassLayouts.COLOR_DEPTH.subpass(0);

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
	// subscriber. MC 26.4: registration names the layout the pass writes to; a
	// failed compile
	// resolves to null per frame and simply skips the batch (see draw()).
	event.registerStaticPipeline(PARTICLES_MAIN, RenderPassLayouts.COLOR_DEPTH);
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

    // Both transparency paths have closed their passes here. Upload and draw the
    // sorted
    // batch once, before lens compositing and before the HUD replaces world
    // projection.
    @SubscribeEvent
    public static void onRenderAfterLevel(RenderLevelStageEvent.AfterLevel event) {
	if (PARTICLES.isEmpty())
	    return;

	Minecraft minecraft = Minecraft.getInstance();
	// 1.21.11: RenderLevelStageEvent lost getLevel(); rendering always targets
	// minecraft.level, which
	// the check below already pins, so the per-event level comparison is no longer
	// needed.
	if (level == null || minecraft.level != level)
	    return;
	TextureAtlas atlas = minecraft.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);

	// MC 26.3: LevelRenderer no longer owns a particles render target; the batch
	// always draws
	// into the main target held by the game renderer.
	RenderTarget target = minecraft.gameRenderer.mainRenderTarget();

	// 1.21.11: the event no longer exposes getCamera()/getPartialTick(); source
	// them from the game
	// renderer and delta tracker instead. MC 26.2: GameRenderer#getMainCamera is
	// now mainCamera.
	Camera camera = minecraft.gameRenderer.mainCamera();
	float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);

	// MC 26.2: Tesselator is gone; a BufferBuilder stages the quads into a fresh
	// ByteBufferBuilder, and the resulting MeshData owns that storage from build()
	// onward - so
	// the mesh, its sort and the draw all live inside the builder's scope (the
	// vanilla sky
	// renderer uses the same nesting).
	try (ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(64 * 1024)) {
	    BufferBuilder buffer = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.QUADS,
		    DefaultVertexFormat.PARTICLE);
	    for (BlastParticle particle : PARTICLES) {
		// 1.21.11: the event no longer exposes a frustum, and rebuilding a matching
		// camera-relative
		// culling frustum from the remaining accessors risks hiding visible particles.
		// Drawing every live
		// blast particle is visually identical (the GPU clips off-screen geometry) and
		// bounded by
		// MAX_PARTICLES, so the per-particle cull test is intentionally omitted here.
		particle.render(buffer, camera, partialTick, atlas);
	    }
	    try (MeshData mesh = buffer.build()) {
		if (mesh == null)
		    return;
		// Capture the scratch buffer in a local: clear() may null the field between
		// frames, and the index builder must remain live through the draw.
		ByteBufferBuilder scratch = sortBuffer;
		if (scratch == null) {
		    scratch = new ByteBufferBuilder(64 * 1024);
		    sortBuffer = scratch;
		}
		// Sort emitted quad centres (including all 48 ring segments), not particles
		// or radial distances. Positions are camera-relative, as in the archive.
		// forwardVector() returns a Vector3fc, so wrap it to keep the Vector3f::dot
		// depth sort.
		Vector3f look = new Vector3f(camera.forwardVector());
		// 26.4 MeshData.sortQuads decodes packed terrain faces, not particle vertices.
		int vertexCount = mesh.drawState().vertexCount();
		CompactVectorArray centres = new CompactVectorArray(vertexCount / 4);
		MeshData.decodeQuadCentroids(mesh.vertexBuffer(), vertexCount, DefaultVertexFormat.PARTICLE, centres,
			0);
		MeshData.SortState sort = new MeshData.SortState(centres, mesh.drawState().indexType());
		try (ByteBufferBuilder.Result sorted = sort.buildSortedIndexBuffer(scratch,
			VertexSorting.byDistance(look::dot))) {
		    if (sorted != null)
			draw(mesh, sorted.byteBuffer(), minecraft, atlas, target,
				event.getLevelRenderState().cameraRenderState.viewRotationMatrix);
		}
	    }
	}
    }

    private static void draw(MeshData mesh, ByteBuffer sorted, Minecraft minecraft, TextureAtlas atlas,
	    RenderTarget target, Matrix4f modelView) {
	GpuTextureView color = target.getColorTextureView();
	if (color == null)
	    return;
	// MC 26.3: render passes consume compiled pipelines; skip the batch when the
	// registered
	// particle program failed to compile. MC 26.4: resolution is keyed by
	// (pipeline, subpass).
	CompiledRenderPipeline compiled = RenderSystem.getCompiledPipelineNullable(PARTICLES_MAIN, PARTICLE_SUBPASS);
	if (compiled == null)
	    return;
	// MC 26.2: the per-vertex-format uploadImmediate* helpers are gone, so these
	// uploads now
	// belong to this pass and are released after it has recorded them (the vanilla
	// sky and
	// quad-particle renderers copy vertex data into device buffers the same way).
	try (GpuBuffer vertices = RenderSystem.getDevice().createBuffer(() -> "Ballistix blast particle vertices",
		GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
		GpuBuffer indices = RenderSystem.getDevice().createBuffer(() -> "Ballistix blast particle indices",
			GpuBuffer.USAGE_INDEX, sorted)) {
	    // 1.21.8: pipelines built with the MATRICES_FOG snippet declare a
	    // DynamicTransforms
	    // UNIFORM_BUFFER that blaze3d validates at draw time, so this raw pass must
	    // bind it explicitly
	    // like every vanilla world-space renderer (CloudRenderer/SkyRenderer). Vertices
	    // are camera-facing
	    // billboards in world space, so the model view is the current camera matrix;
	    // tint, offset and
	    // texture matrix stay neutral because each particle already carries its own
	    // vertex colour. LevelRenderer has already popped its camera transform at
	    // AfterLevel.
	    GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(modelView);
	    // 1.21.8: attachments and samplers are GpuTextureViews, createRenderPass wants
	    // a debug label
	    // first. MC 26.4: the pass additionally names its render pass layout; the
	    // encoder clips
	    // the pass to its render area itself, so there is no global scissor state left
	    // to mirror.
	    try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
		    () -> "Ballistix blast particles", RenderPassLayouts.COLOR_DEPTH, color, Optional.empty(),
		    target.getDepthTextureView(), OptionalDouble.empty())) {
		// MC 26.3: single compiled pipeline for every graphics mode (see draw() top).
		pass.setPipeline(compiled);
		RenderSystem.bindDefaultUniforms(pass);
		pass.setUniform("DynamicTransforms", dynamicTransforms);
		// 1.21.11: bindSampler(name, view) became bindTexture(name, view, sampler); the
		// lightmap has no
		// attached sampler, so bind one from the cache. MC 26.1:
		// gameRenderer.lightTexture() became
		// gameRenderer.lightmap() (a GpuTextureView), and vanilla's own particle pass
		// samples it with a
		// clamp-to-edge LINEAR filter (ParticleFeatureRenderer#prepareRenderPass) -
		// matched here exactly.
		// MC 26.4: the atlas exposes its view and sampler through its TextureResources
		// record now.
		pass.setUniform("Sampler0", atlas.getTexture().textureView(), atlas.getTexture().sampler());
		pass.setUniform("Sampler2", minecraft.gameRenderer.lightmap(),
			RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
		// MC 26.2: setVertexBuffer takes a GpuBufferSlice; a whole-buffer slice
		// replaces the raw
		// buffer binding of 1.21.x.
		pass.setVertexBuffer(0, vertices.slice());
		// A ring emits 192 vertices; the particle cap does not imply 16-bit indices.
		pass.setIndexBuffer(indices, mesh.drawState().indexType());
		// MC 26.4: the old global scissor mirror is gone; GlCommandEncoder clips every
		// render pass
		// to its own render area (the full attachment here), so no explicit
		// enableScissor is needed.
		// MC 26.2: drawIndexed(indexCount, instanceCount, firstIndex, vertexOffset,
		// firstInstance).
		pass.drawIndexed(mesh.drawState().indexCount(), 1, 0, 0, 0);
	    }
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
