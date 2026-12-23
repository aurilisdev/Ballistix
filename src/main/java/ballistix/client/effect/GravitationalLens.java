package ballistix.client.effect;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Consumer;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.logging.LogUtils;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import ballistix.Ballistix;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.resources.VanillaClientListeners;

/**
 * Keeps the opaque depth snapshot separate from the finished scene colour, then
 * re-samples that scene through one lens or a sorted group of lens planes.
 */
@EventBusSubscriber(modid = Ballistix.ID, value = Dist.CLIENT)
public final class GravitationalLens {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int FADE_IN_TICKS = 40;
    private static final int FADE_OUT_TICKS = 20;
    // One turn of the shimmer in lens_field.glsl, in game ticks.
    private static final double SHIMMER_PERIOD = Math.TAU / 0.07;
    private static final float MIN_DISTANCE = 0.75f;
    /** Slightly larger than REACH in shaders/include/lens_field.glsl. */
    private static final float INFLUENCE = 3.6f;
    /** Must match SHADOW in shaders/include/lens_field.glsl. */
    private static final float SHADOW = 0.36f;
    private static final int FLOATS_PER_LENS = 5;

    /*
     * MC 26.4: the optional-pipeline registration is gone; both lens programs
     * precompile against the colour-only layout their fullscreen pass writes to
     * (see registerPipelines and drawQuad). A program that still fails to compile
     * resolves to null per frame, so the legacy black hole fallback stays in place.
     */
    /*
     * 1.21.8: UniformType lost VEC4, FLOAT and INT; it is now only UNIFORM_BUFFER
     * and TEXEL_BUFFER, and every non-sampler uniform is bound as a std140 uniform
     * block via glBindBufferRange. The names must match the GLSL block names in
     * core/gravitational_lens*.fsh, which were migrated to explicit blocks at the
     * same time. Each block carries one vec4 so the offsets are unambiguous.
     */
    private static final BindGroupLayout LENS_BINDINGS = BindGroupLayout.builder()
	    .withUniform("Scene", UniformType.COMBINED_IMAGE_SAMPLER)
	    .withUniform("SceneDepth", UniformType.COMBINED_IMAGE_SAMPLER)
	    .withUniform("Lens", UniformType.UNIFORM_BUFFER).withUniform("Params", UniformType.UNIFORM_BUFFER)
	    .withUniform("GameTime", UniformType.UNIFORM_BUFFER).build();
    private static final BindGroupLayout GROUP_BINDINGS = BindGroupLayout.builder()
	    .withUniform("Scene", UniformType.COMBINED_IMAGE_SAMPLER)
	    .withUniform("SceneDepth", UniformType.COMBINED_IMAGE_SAMPLER)
	    .withUniform("LensData", UniformType.COMBINED_IMAGE_SAMPLER)
	    .withUniform("LensCount", UniformType.UNIFORM_BUFFER).withUniform("Aspect", UniformType.UNIFORM_BUFFER)
	    .withUniform("GameTime", UniformType.UNIFORM_BUFFER).build();

    private static final RenderPipeline LENS_PIPELINE = lensPipeline("gravitational_lens", LENS_BINDINGS).build();
    private static final RenderPipeline GROUP_PIPELINE = lensPipeline("gravitational_lens_group", GROUP_BINDINGS)
	    .build();
    /**
     * The lens passes write colour only; registration precompiles subpass 0 of that
     * layout.
     */
    private static final RenderPassLayout.Subpass LENS_SUBPASS = RenderPassLayouts.COLOR_ONLY.subpass(0);

    /**
     * One std140 vec4 per uniform block; the stride may be widened by the device
     * alignment.
     */
    private static final int UNIFORM_VEC4_SIZE = 16;
    private static final int SLOT_LENS = 0;
    private static final int SLOT_PARAMS = 1;
    private static final int SLOT_GAME_TIME = 2;
    private static final int SLOT_LENS_COUNT = 3;
    private static final int SLOT_ASPECT = 4;
    private static final int UNIFORM_SLOT_COUNT = 5;

    private static final Map<Integer, Lens> LENSES = new HashMap<>();
    private static final Comparator<ProjectedLens> NEAREST_FIRST = Comparator.comparingDouble(ProjectedLens::distanceSq)
	    .thenComparingInt(ProjectedLens::id);
    private static boolean available;
    @Nullable
    private static ClientLevel level;
    @Nullable
    private static RenderTarget frameCopy;
    @Nullable
    private static GpuTexture dataTexture;
    /**
     * View of {@link #dataTexture}; the render pass binds views with explicit
     * samplers in 1.21.11, not textures.
     */
    @Nullable
    private static GpuTextureView dataTextureView;
    @Nullable
    private static NativeImage dataPixels;
    /** Shared std140 storage for every uniform block, sliced per block name. */
    @Nullable
    private static GpuBuffer uniforms;
    private static int uniformStride = UNIFORM_VEC4_SIZE;

    private GravitationalLens() {
    }

    private static RenderPipeline.Builder lensPipeline(String name, BindGroupLayout bindings) {
	// This pass writes only color. SceneDepth samples the copied world depth;
	// a DepthStencilState would require a separate depth attachment on the pass.
	// MC 26.2: withVertexFormat(Mode) is gone - the vertex format is now a
	// per-binding call
	// and the primitive type its own; ColorTargetState.DEFAULT keeps the previous
	// no-blend,
	// write-everything behaviour.
	return RenderPipeline.builder().withLocation(Ballistix.rl("pipeline/" + name))
		.withVertexShader(Ballistix.rl("core/gravitational_lens"))
		.withFragmentShader(Ballistix.rl("core/" + name)).withBindGroupLayout(bindings)
		.withColorTargetState(ColorTargetState.DEFAULT).withVertexBinding(0, DefaultVertexFormat.POSITION)
		.withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(false);
    }

    @SubscribeEvent
    public static void registerReloadListener(AddClientReloadListenersEvent event) {
	Identifier id = Ballistix.rl("gravitational_lens");
	event.addListener(id, (ResourceManagerReloadListener) resources -> {
	    RenderSystem.assertOnRenderThread();
	    available = false;
	    LENSES.clear();
	    releaseResources();
	    try {
		available = RenderSystem.getCompiledPipelineNullable(LENS_PIPELINE, LENS_SUBPASS) != null
			&& RenderSystem.getCompiledPipelineNullable(GROUP_PIPELINE, LENS_SUBPASS) != null;
		if (!available)
		    LOGGER.warn(
			    "Ballistix lens shaders failed to compile; using the legacy black hole until resource reload");
	    } catch (RuntimeException exception) {
		LOGGER.warn("Ballistix lens shaders unavailable; using the legacy black hole until resource reload",
			exception);
	    }
	});
	event.addDependency(VanillaClientListeners.SHADERS, id);
    }

    // MC 26.4: pipelines resolve through the (pipeline, subpass) cache, so
    // registration names the
    // layout their pass writes to; setPipeline consumes the compiled result per
    // frame in drawQuad.
    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
	event.registerStaticPipeline(LENS_PIPELINE, RenderPassLayouts.COLOR_ONLY);
	event.registerStaticPipeline(GROUP_PIPELINE, RenderPassLayouts.COLOR_ONLY);
    }

    public static boolean isAvailable() {
	return available;
    }

    public static float shadowRadius(float einsteinRadius) {
	return einsteinRadius * SHADOW;
    }

    public static void submit(int id, Vec3 centre, float radius, float ageTicks, float partialTick) {
	syncLevel();
	if (level == null)
	    return;
	double now = level.getGameTime() + (double) partialTick;
	float fadeIn = Math.clamp((ageTicks + partialTick) / FADE_IN_TICKS, 0, 1);
	Lens lens = LENSES.get(id);
	if (lens == null)
	    LENSES.put(id, new Lens(centre, radius, fadeIn, now));
	else
	    lens.update(centre, radius, fadeIn, now);
    }

    /**
     * Creates the shared uniform storage on first use. The device may require a
     * stride larger than std140's 16 bytes, so the offset alignment is rounded up
     * exactly as Lighting does.
     */
    private static GpuBuffer ensureUniforms() {
	GpuBuffer buffer = uniforms;
	if (buffer == null || buffer.isClosed()) {
	    // MC 26.2: the alignment query moved from GpuDevice to its DeviceLimits record.
	    uniformStride = Mth.roundToward(UNIFORM_VEC4_SIZE,
		    RenderSystem.getDevice().getDeviceInfo().limits().minUniformOffsetAlignment());
	    buffer = RenderSystem.getDevice().createBuffer(() -> "Ballistix lens uniforms",
		    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, uniformStride * UNIFORM_SLOT_COUNT);
	    uniforms = buffer;
	}
	return buffer;
    }

    private static GpuBufferSlice uniformSlice(int slot) {
	return ensureUniforms().slice(slot * uniformStride, UNIFORM_VEC4_SIZE);
    }

    /**
     * Uploads one vec4 into the shared storage. CommandEncoder.writeToBuffer
     * refuses to run inside a render pass, so every call must happen before the
     * pass for this frame's draw is opened.
     */
    private static void uploadVec4(int slot, float x, float y, float z, float w) {
	GpuBufferSlice slice = uniformSlice(slot);
	try (MemoryStack stack = MemoryStack.stackPush()) {
	    ByteBuffer data = Std140Builder.onStack(stack, UNIFORM_VEC4_SIZE).putVec4(x, y, z, w).get();
	    RenderSystem.getDevice().createCommandEncoder().writeToBuffer(slice, data);
	}
    }

    private static void syncLevel() {
	ClientLevel current = Minecraft.getInstance().level;
	if (level != current) {
	    LENSES.clear();
	    releaseResources();
	    level = current;
	}
    }

    // Composite after the sorted blast batch. Texture copies cannot run inside a
    // world
    // render pass, and the classic translucent callbacks are skipped with OIT
    // enabled.
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderAfterLevel(RenderLevelStageEvent.AfterLevel event) {
	syncLevel();
	ClientLevel currentLevel = level;
	if (!available || currentLevel == null || LENSES.isEmpty())
	    return;
	Minecraft minecraft = Minecraft.getInstance();
	RenderTarget main = minecraft.gameRenderer.mainRenderTarget();
	try {
	    if (main.getDepthTexture() != null)
		drawLenses(minecraft, currentLevel, ensureFrameCopy(main),
			event.getLevelRenderState().cameraRenderState);
	} catch (RuntimeException exception) {
	    available = false;
	    LENSES.clear();
	    releaseResources();
	    LOGGER.warn("Ballistix lens rendering failed; using the legacy black hole until resource reload",
		    exception);
	}
    }

    private static RenderTarget ensureFrameCopy(RenderTarget main) {
	RenderTarget lframeCopy = frameCopy;
	if (lframeCopy == null) {
	    // MC 26.3: TextureTarget takes explicit colour and depth formats; the frame
	    // copy mirrors
	    // the main target's RGBA8 colour and its current depth format so copyDepthFrom
	    // stays
	    // bit-compatible.
	    GpuTexture mainDepth = main.getDepthTexture();
	    lframeCopy = frameCopy = new TextureTarget("Ballistix lens scene", main.width, main.height,
		    GpuFormat.RGBA8_UNORM, mainDepth != null ? mainDepth.getFormat() : GpuFormat.D32_FLOAT);
	} else if (lframeCopy.width != main.width || lframeCopy.height != main.height) {
	    lframeCopy.resize(main.width, main.height);
	}
	// Only colour is interpolated; RenderTarget keeps depth sampling nearest.
	// 1.21.11: filtering moved to bind-time samplers (see drawQuad); nothing to
	// set.
	return lframeCopy;
    }

    private static void drawLenses(Minecraft minecraft, ClientLevel currentLevel, RenderTarget scene,
	    CameraRenderState camera) {
	float distortion = minecraft.options.screenEffectScale().get().floatValue();
	double now = currentLevel.getGameTime()
		+ (double) minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
	Vec3 cameraPos = camera.pos;
	Matrix4f view = camera.viewRotationMatrix;
	Matrix4f projection = camera.projectionMatrix;
	RenderTarget main = minecraft.gameRenderer.mainRenderTarget();
	float aspect = (float) main.width / main.height;
	ArrayList<ProjectedLens> visible = new ArrayList<>();
	boolean zeroToOne = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
	for (Iterator<Map.Entry<Integer, Lens>> it = LENSES.entrySet().iterator(); it.hasNext();) {
	    Map.Entry<Integer, Lens> entry = it.next();
	    Lens lens = entry.getValue();
	    float unseen = (float) (now - lens.lastSeen);
	    if (unseen > FADE_OUT_TICKS) {
		it.remove();
		continue;
	    }
	    float strength = lens.fadeIn * (1 - Math.clamp(unseen / FADE_OUT_TICKS, 0, 1)) * distortion;
	    if (strength <= 0.001f)
		continue;
	    Vector4f local = view.transform(new Vector4f((float) (lens.centre.x - cameraPos.x),
		    (float) (lens.centre.y - cameraPos.y), (float) (lens.centre.z - cameraPos.z), 1));
	    float viewDepth = -local.z;
	    if (viewDepth < MIN_DISTANCE)
		continue;
	    Vector4f clip = projection.transform(new Vector4f(local));
	    float centreU = clip.x / clip.w * 0.5f + 0.5f, centreV = clip.y / clip.w * 0.5f + 0.5f;
	    float radiusUv = Math.min(0.5f * lens.radius * projection.m11() / viewDepth, 1.2f);
	    float reachV = INFLUENCE * radiusUv * strength, reachU = reachV / aspect;
	    if (centreU + reachU < 0 || centreU - reachU > 1 || centreV + reachV < 0 || centreV - reachV > 1)
		continue;
	    Vector4f front = projection
		    .transform(new Vector4f(local.x, local.y, Math.min(local.z + lens.radius * SHADOW, -0.05f), 1));
	    // Match the depth texture's [0,1] range on both clip-control and legacy GL
	    // devices.
	    float ndcDepth = front.z / front.w;
	    float depth = zeroToOne ? ndcDepth : ndcDepth * 0.5f + 0.5f;
	    double distanceSq = cameraPos.distanceToSqr(lens.centre);
	    visible.add(new ProjectedLens(entry.getKey(), distanceSq, centreU, centreV, radiusUv, depth, strength,
		    reachU, reachV));
	}
	if (visible.isEmpty())
	    return;
	GpuTexture source = main.getColorTexture();
	GpuTexture destination = scene.getColorTexture();
	if (source == null || destination == null) {
	    // Without both colour attachments there is nothing to refract; leave the frame
	    // as it is.
	    return;
	}
	scene.copyDepthFrom(main);
	scene.copyColorFrom(main);
	// Reduce before converting to float so old worlds retain sub-tick precision.
	float shimmerTicks = (float) (now % SHIMMER_PERIOD);
	if (visible.size() == 1) {
	    ProjectedLens lens = visible.getFirst();
	    // Uniforms must be uploaded before the render pass opens; see uploadVec4.
	    uploadVec4(SLOT_LENS, lens.u, lens.v, lens.radius, lens.depth);
	    uploadVec4(SLOT_PARAMS, lens.strength, aspect, 0f, 0f);
	    uploadVec4(SLOT_GAME_TIME, shimmerTicks, 0f, 0f, 0f);
	    drawQuad(LENS_PIPELINE, lens.u - lens.reachU, lens.v - lens.reachV, lens.u + lens.reachU,
		    lens.v + lens.reachV, scene, null, pass -> {
			pass.setUniform("Lens", uniformSlice(SLOT_LENS));
			pass.setUniform("Params", uniformSlice(SLOT_PARAMS));
			pass.setUniform("GameTime", uniformSlice(SLOT_GAME_TIME));
		    });
	} else {
	    visible.sort(NEAREST_FIRST);
	    drawGroup(visible, aspect, scene, shimmerTicks);
	}
    }

    private static void drawGroup(ArrayList<ProjectedLens> lenses, float aspect, RenderTarget scene, float gameTime) {
	NativeImage pixels = ensureDataTexture(Math.multiplyExact(FLOATS_PER_LENS, lenses.size()));
	GpuTexture texture = dataTexture;
	if (texture == null) {
	    // The plane buffer is unavailable; draw the untouched scene instead of garbage.
	    return;
	}
	float left = 1, bottom = 1, right = 0, top = 0;
	int index = 0;
	for (ProjectedLens lens : lenses) {
	    putFloat(pixels, index++, lens.u);
	    putFloat(pixels, index++, lens.v);
	    putFloat(pixels, index++, lens.radius * lens.strength);
	    putFloat(pixels, index++, lens.depth);
	    putFloat(pixels, index++, (float) Math.sqrt(lens.distanceSq));
	    left = Math.min(left, lens.u - lens.reachU);
	    right = Math.max(right, lens.u + lens.reachU);
	    bottom = Math.min(bottom, lens.v - lens.reachV);
	    top = Math.max(top, lens.v + lens.reachV);
	}
	// MC 26.4: the two-argument writeToTexture needs explicit region coordinates;
	// the plane
	// image always covers the whole texture.
	pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture);
	// Uploaded before the pass opens; see uploadVec4.
	uploadVec4(SLOT_LENS_COUNT, lenses.size(), 0f, 0f, 0f);
	uploadVec4(SLOT_ASPECT, aspect, 0f, 0f, 0f);
	uploadVec4(SLOT_GAME_TIME, gameTime, 0f, 0f, 0f);
	GpuTextureView dataView = dataTextureView;
	drawQuad(GROUP_PIPELINE, left, bottom, right, top, scene, dataView, pass -> {
	    pass.setUniform("LensCount", uniformSlice(SLOT_LENS_COUNT));
	    pass.setUniform("Aspect", uniformSlice(SLOT_ASPECT));
	    pass.setUniform("GameTime", uniformSlice(SLOT_GAME_TIME));
	});
    }

    private static NativeImage ensureDataTexture(int texels) {
	NativeImage ldataPixels = dataPixels;
	if (ldataPixels != null && (long) ldataPixels.getWidth() * ldataPixels.getHeight() >= texels)
	    return ldataPixels;
	// MC 26.2: the limit query moved from GpuDevice to its DeviceLimits record.
	int max = RenderSystem.getDevice().getDeviceInfo().limits().maxTextureSize();
	if (texels > (long) max * max)
	    throw new IllegalArgumentException("Too many lens data texels: " + texels);
	long capacity = Math.min((long) Integer.highestOneBit(texels - 1) << 1, (long) max * max);
	int width = (int) Math.min(capacity, max);
	int height = (int) Math.ceilDiv(capacity, width);
	releaseDataTexture();
	NativeImage pixels = new NativeImage(width, height, true);
	// 1.21.8 createTexture takes the label first, then usage flags, then format and
	// extents.
	// COPY_DST lets writeToTexture fill it; TEXTURE_BINDING lets the fragment
	// shader sample it. MC 26.2: the pixel formats were unified into GpuFormat.
	GpuTexture texture = RenderSystem.getDevice().createTexture("Ballistix lens planes",
		GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, width, height, 1,
		1);
	// 1.21.11: GpuTexture carries no filter/address state; the group pass binds a
	// nearest clamp-to-edge sampler instead (see drawQuad).
	ldataPixels = dataPixels = pixels;
	dataTexture = texture;
	dataTextureView = RenderSystem.getDevice().createTextureView(texture);
	return pixels;
    }

    private static void putFloat(NativeImage pixels, int index, float value) {
	// NativeImage ABGR packs the low byte in R: IEEE754 bytes R,G,B,A low to high.
	// Each scalar has its own address so five-texel records may straddle rows.
	pixels.setPixelABGR(index % pixels.getWidth(), index / pixels.getWidth(), Float.floatToRawIntBits(value));
    }

    /**
     * @param dataSampler the packed lens planes for the group pipeline, or
     *                    {@code null} for the single lens pipeline
     * @param uniforms    binds samplers and uniform slices; must not upload to a
     *                    buffer, because CommandEncoder refuses buffer writes
     *                    inside an open render pass
     */
    private static void drawQuad(RenderPipeline pipeline, float left, float bottom, float right, float top,
	    RenderTarget scene, @Nullable GpuTextureView dataSampler, Consumer<RenderPass> uniforms) {
	// 1.21.8: render pass attachments and samplers are GpuTextureViews now, not
	// GpuTextures. MC 26.2: the main target comes off the game renderer.
	GpuTextureView screen = Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTextureView();
	GpuTextureView colour = scene.getColorTextureView();
	GpuTextureView depth = scene.getDepthTextureView();
	if (screen == null || colour == null || depth == null) {
	    // A missing attachment cannot be sampled; skip the lens rather than draw
	    // garbage.
	    return;
	}
	// MC 26.3: render passes consume compiled pipelines; skip the lens when its
	// program
	// failed to compile. MC 26.4: resolution is keyed by (pipeline, subpass).
	CompiledRenderPipeline compiled = RenderSystem.getCompiledPipelineNullable(pipeline, LENS_SUBPASS);
	if (compiled == null)
	    return;
	float x0 = Math.max(-1, left * 2 - 1), x1 = Math.min(1, right * 2 - 1);
	float y0 = Math.max(-1, bottom * 2 - 1), y1 = Math.min(1, top * 2 - 1);
	// MC 26.2: Tesselator is gone; a BufferBuilder now owns the vertex staging
	// buffer, and
	// the removed immediate upload moved to GpuDevice#createBuffer (the vanilla
	// SkyRenderer pattern).
	try (ByteBufferBuilder byteBufferBuilder = ByteBufferBuilder
		.exactlySized(4 * DefaultVertexFormat.POSITION.getVertexSize())) {
	    BufferBuilder quad = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.QUADS,
		    DefaultVertexFormat.POSITION);
	    quad.addVertex(x0, y0, 0);
	    quad.addVertex(x1, y0, 0);
	    quad.addVertex(x1, y1, 0);
	    quad.addVertex(x0, y1, 0);
	    try (MeshData mesh = quad.buildOrThrow();
		    GpuBuffer vertices = RenderSystem.getDevice().createBuffer(() -> "Ballistix lens quad",
			    GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer())) {
		RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
		GpuBuffer indexBuffer = indices.getBuffer(mesh.drawState().indexCount());
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
			// MC 26.4: passes are opened against a render pass layout plus the colour
			// attachment; the old bare-view overload is gone.
			.createRenderPass(() -> "Ballistix gravitational lens", RenderPassLayouts.COLOR_ONLY, screen)) {
		    pass.setPipeline(compiled);
		    // 1.21.11: render passes bind explicit samplers - the copied scene colour is
		    // interpolated (linear) while depth stays nearest, both clamped to edge.
		    pass.setUniform("Scene", colour, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
		    pass.setUniform("SceneDepth", depth,
			    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
		    if (dataSampler != null) {
			pass.setUniform("LensData", dataSampler,
				RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
		    }
		    uniforms.accept(pass);
		    // MC 26.2: setVertexBuffer takes a GpuBufferSlice; the sequential index buffer
		    // is
		    // device-managed and drawIndexed reordered to (count, instances, firstIndex,
		    // vertexOffset, firstInstance).
		    pass.setVertexBuffer(0, vertices.slice());
		    pass.setIndexBuffer(indexBuffer, indices.type());
		    pass.drawIndexed(mesh.drawState().indexCount(), 1, 0, 0, 0);
		}
	    }
	}
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
	LENSES.clear();
	level = null;
	releaseResources();
    }

    private static void releaseResources() {
	if (frameCopy != null) {
	    frameCopy.destroyBuffers();
	    frameCopy = null;
	}
	releaseDataTexture();
	if (uniforms != null) {
	    uniforms.close();
	    uniforms = null;
	}
    }

    private static void releaseDataTexture() {
	if (dataTextureView != null) {
	    dataTextureView.close();
	    dataTextureView = null;
	}
	if (dataTexture != null) {
	    dataTexture.close();
	    dataTexture = null;
	}
	if (dataPixels != null) {
	    dataPixels.close();
	    dataPixels = null;
	}
    }

    private record ProjectedLens(int id, double distanceSq, float u, float v, float radius, float depth, float strength,
	    float reachU, float reachV) {
    }

    private static final class Lens {
	public Vec3 centre;
	public float radius;
	public float fadeIn;
	public double lastSeen;

	Lens(Vec3 centre, float radius, float fadeIn, double lastSeen) {
	    this.centre = centre;
	    this.radius = radius;
	    this.fadeIn = fadeIn;
	    this.lastSeen = lastSeen;
	}

	public void update(Vec3 centre, float radius, float fadeIn, double lastSeen) {
	    this.centre = centre;
	    this.radius = radius;
	    this.fadeIn = fadeIn;
	    this.lastSeen = lastSeen;
	}
    }
}