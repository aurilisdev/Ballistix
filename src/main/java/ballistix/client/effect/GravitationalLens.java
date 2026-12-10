package ballistix.client.effect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;
import org.slf4j.Logger;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;

import ballistix.Ballistix;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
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
    private static final float MIN_DISTANCE = 0.75f;
    /** Slightly larger than REACH in shaders/include/lens_field.glsl. */
    private static final float INFLUENCE = 3.6f;
    /** Must match SHADOW in shaders/include/lens_field.glsl. */
    private static final float SHADOW = 0.36f;
    private static final int FLOATS_PER_LENS = 5;

    /*
     * Deliberately NOT registered as required static pipelines. ShaderManager
     * aborts a resource reload when a required pipeline fails. These optional
     * programs are compiled after its reload instead, keeping the legacy fallback.
     */
    private static final RenderPipeline LENS_PIPELINE = lensPipeline("gravitational_lens")
	    .withUniform("Lens", UniformType.VEC4).withUniform("Params", UniformType.VEC4).build();
    private static final RenderPipeline GROUP_PIPELINE = lensPipeline("gravitational_lens_group")
	    .withSampler("LensData").withUniform("LensCount", UniformType.INT).withUniform("Aspect", UniformType.FLOAT)
	    .build();

    private static final Map<Integer, Lens> LENSES = new HashMap<>();
    private static final Comparator<ProjectedLens> NEAREST_FIRST = Comparator.comparingDouble(ProjectedLens::distanceSq)
	    .thenComparingInt(ProjectedLens::id);
    private static boolean available;
    @Nullable
    private static ClientLevel level;
    @Nullable
    private static RenderTarget frameCopy;
    /** Only valid between this frame's AFTER_BLOCK_ENTITIES and AFTER_LEVEL. */
    @Nullable
    private static GpuTexture capturedDepth;
    @Nullable
    private static GpuTexture dataTexture;
    @Nullable
    private static NativeImage dataPixels;

    private GravitationalLens() {
    }

    private static RenderPipeline.Builder lensPipeline(String name) {
	return RenderPipeline.builder().withLocation(Ballistix.rl("pipeline/" + name))
		.withVertexShader(Ballistix.rl("core/gravitational_lens"))
		.withFragmentShader(Ballistix.rl("core/" + name))
		.withVertexFormat(DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS).withSampler("Scene")
		.withSampler("SceneDepth").withUniform("GameTime", UniformType.FLOAT)
		.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false)
		.withoutBlend();
    }

    @SubscribeEvent
    public static void registerReloadListener(AddClientReloadListenersEvent event) {
	ResourceLocation id = Ballistix.rl("gravitational_lens");
	event.addListener(id, (ResourceManagerReloadListener) resources -> {
	    RenderSystem.assertOnRenderThread();
	    available = false;
	    LENSES.clear();
	    releaseResources();
	    try {
		ShaderManager shaders = Minecraft.getInstance().getShaderManager();
		boolean single = RenderSystem.getDevice().precompilePipeline(LENS_PIPELINE, shaders::getShader)
			.isValid();
		boolean group = RenderSystem.getDevice().precompilePipeline(GROUP_PIPELINE, shaders::getShader)
			.isValid();
		available = single && group;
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
	float now = level.getGameTime() + partialTick;
	float fadeIn = Mth.clamp((ageTicks + partialTick) / FADE_IN_TICKS, 0, 1);
	Lens lens = LENSES.get(id);
	if (lens == null)
	    LENSES.put(id, new Lens(centre, radius, fadeIn, now));
	else
	    lens.update(centre, radius, fadeIn, now);
    }

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
	capturedDepth = null;
	syncLevel();
    }

    private static void syncLevel() {
	ClientLevel current = Minecraft.getInstance().level;
	if (level != current) {
	    LENSES.clear();
	    releaseResources();
	    level = current;
	}
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
	if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES
		&& event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL)
	    return;
	syncLevel();
	// Capture the level once: syncLevel() may replace it, and drawLenses needs a
	// proof.
	ClientLevel currentLevel = level;
	if (!available || currentLevel == null || LENSES.isEmpty()) {
	    capturedDepth = null;
	    return;
	}
	Minecraft minecraft = Minecraft.getInstance();
	RenderTarget main = minecraft.getMainRenderTarget();
	try {
	    if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
		capturedDepth = null;
		RenderTarget copy = ensureFrameCopy(main);
		copy.copyDepthFrom(main);
		capturedDepth = main.getDepthTexture();
	    } else {
		try {
		    // Capture the frame copy once; a level change or logout can null it.
		    RenderTarget copy = frameCopy;
		    if (capturedDepth != null && capturedDepth == main.getDepthTexture() && copy != null
			    && copy.width == main.width && copy.height == main.height
			    && copy.useStencil == main.useStencil)
			drawLenses(event, minecraft, currentLevel, copy);
		} finally {
		    capturedDepth = null;
		}
	    }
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
	if (lframeCopy != null && lframeCopy.useStencil != main.useStencil) {
	    lframeCopy.destroyBuffers();
	    lframeCopy = frameCopy = null;
	}
	if (lframeCopy == null) {
	    lframeCopy = frameCopy = new TextureTarget("Ballistix lens scene", main.width, main.height, true,
		    main.useStencil);
	} else if (lframeCopy.width != main.width || lframeCopy.height != main.height) {
	    lframeCopy.resize(main.width, main.height);
	}
	// Only colour is interpolated; RenderTarget keeps depth sampling nearest.
	lframeCopy.setFilterMode(FilterMode.LINEAR);
	return lframeCopy;
    }

    private static void drawLenses(RenderLevelStageEvent event, Minecraft minecraft, ClientLevel currentLevel,
	    RenderTarget scene) {
	float distortion = minecraft.options.screenEffectScale().get().floatValue();
	float now = currentLevel.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
	Camera camera = event.getCamera();
	Vec3 cameraPos = camera.getPosition();
	Matrix4f view = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
	Matrix4f projection = event.getProjectionMatrix();
	RenderTarget main = minecraft.getMainRenderTarget();
	float aspect = (float) main.width / main.height;
	ArrayList<ProjectedLens> visible = new ArrayList<>();
	for (Iterator<Map.Entry<Integer, Lens>> it = LENSES.entrySet().iterator(); it.hasNext();) {
	    Map.Entry<Integer, Lens> entry = it.next();
	    Lens lens = entry.getValue();
	    float unseen = now - lens.lastSeen;
	    if (unseen > FADE_OUT_TICKS) {
		it.remove();
		continue;
	    }
	    float strength = lens.fadeIn * (1 - Mth.clamp(unseen / FADE_OUT_TICKS, 0, 1)) * distortion;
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
	    float depth = front.z / front.w * 0.5f + 0.5f;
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
	RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(source, destination, 0, 0, 0, 0, 0,
		main.width, main.height);
	if (visible.size() == 1) {
	    ProjectedLens lens = visible.getFirst();
	    drawQuad(LENS_PIPELINE, lens.u - lens.reachU, lens.v - lens.reachV, lens.u + lens.reachU,
		    lens.v + lens.reachV, scene, pass -> {
			pass.setUniform("Lens", lens.u, lens.v, lens.radius, lens.depth);
			pass.setUniform("Params", lens.strength, aspect, 0f, 0f);
		    });
	} else {
	    visible.sort(NEAREST_FIRST);
	    drawGroup(visible, aspect, scene);
	}
    }

    private static void drawGroup(ArrayList<ProjectedLens> lenses, float aspect, RenderTarget scene) {
	NativeImage pixels = ensureDataTexture(Math.multiplyExact(FLOATS_PER_LENS, lenses.size()));
	GpuTexture texture = dataTexture;
	if (pixels == null || texture == null) {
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
	RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, pixels);
	drawQuad(GROUP_PIPELINE, left, bottom, right, top, scene, pass -> {
	    pass.bindSampler("LensData", texture);
	    pass.setUniform("LensCount", lenses.size());
	    pass.setUniform("Aspect", aspect);
	});
    }

    private static NativeImage ensureDataTexture(int texels) {
	NativeImage ldataPixels = dataPixels;
	if (ldataPixels != null && (long) ldataPixels.getWidth() * ldataPixels.getHeight() >= texels)
	    return ldataPixels;
	int max = RenderSystem.getDevice().getMaxTextureSize();
	if (texels > (long) max * max)
	    throw new IllegalArgumentException("Too many lens data texels: " + texels);
	long capacity = Math.min((long) Integer.highestOneBit(texels - 1) << 1, (long) max * max);
	int width = (int) Math.min(capacity, max);
	int height = (int) Math.ceilDiv(capacity, width);
	releaseDataTexture();
	NativeImage pixels = new NativeImage(width, height, true);
	GpuTexture texture = RenderSystem.getDevice().createTexture("Ballistix lens planes", TextureFormat.RGBA8, width,
		height, 1);
	texture.setTextureFilter(FilterMode.NEAREST, false);
	texture.setAddressMode(AddressMode.CLAMP_TO_EDGE);
	ldataPixels = dataPixels = pixels;
	dataTexture = texture;
	return pixels;
    }

    private static void putFloat(NativeImage pixels, int index, float value) {
	// NativeImage ABGR packs the low byte in R: IEEE754 bytes R,G,B,A low to high.
	// Each scalar has its own address so five-texel records may straddle rows.
	pixels.setPixelABGR(index % pixels.getWidth(), index / pixels.getWidth(), Float.floatToRawIntBits(value));
    }

    private static void drawQuad(RenderPipeline pipeline, float left, float bottom, float right, float top,
	    RenderTarget scene, Consumer<RenderPass> uniforms) {
	GpuTexture screen = Minecraft.getInstance().getMainRenderTarget().getColorTexture();
	GpuTexture colour = scene.getColorTexture();
	GpuTexture depth = scene.getDepthTexture();
	if (screen == null || colour == null || depth == null) {
	    // A missing attachment cannot be sampled; skip the lens rather than draw
	    // garbage.
	    return;
	}
	float x0 = Math.max(-1, left * 2 - 1), x1 = Math.min(1, right * 2 - 1);
	float y0 = Math.max(-1, bottom * 2 - 1), y1 = Math.min(1, top * 2 - 1);
	BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
	quad.addVertex(x0, y0, 0);
	quad.addVertex(x1, y0, 0);
	quad.addVertex(x1, y1, 0);
	quad.addVertex(x0, y1, 0);
	try (MeshData mesh = quad.buildOrThrow()) {
	    GpuBuffer vertices = DefaultVertexFormat.POSITION.uploadImmediateVertexBuffer(mesh.vertexBuffer());
	    RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
	    GpuBuffer indexBuffer = indices.getBuffer(mesh.drawState().indexCount());
	    try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(screen,
		    OptionalInt.empty())) {
		pass.setPipeline(pipeline);
		pass.bindSampler("Scene", colour);
		pass.bindSampler("SceneDepth", depth);
		uniforms.accept(pass);
		pass.setVertexBuffer(0, vertices);
		pass.setIndexBuffer(indexBuffer, indices.type());
		pass.drawIndexed(0, mesh.drawState().indexCount());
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
	capturedDepth = null;
	if (frameCopy != null) {
	    frameCopy.destroyBuffers();
	    frameCopy = null;
	}
	releaseDataTexture();
    }

    private static void releaseDataTexture() {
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
	public float lastSeen;

	Lens(Vec3 centre, float radius, float fadeIn, float lastSeen) {
	    update(centre, radius, fadeIn, lastSeen);
	}

	public void update(Vec3 centre, float radius, float fadeIn, float lastSeen) {
	    this.centre = centre;
	    this.radius = radius;
	    this.fadeIn = fadeIn;
	    this.lastSeen = lastSeen;
	}
    }
}
