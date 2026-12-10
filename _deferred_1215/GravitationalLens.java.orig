package ballistix.client.effect;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import ballistix.Ballistix;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Gravitational lensing for dark matter. Whoever draws a singularity calls
 * {@link #submit} every frame; once the level has been drawn, a copy of the
 * frame is re-sampled through the lens shader, which bends the scene around
 * each lens. Lenses that stop being submitted fade out, and the effect is
 * skipped entirely if the shader failed to load.
 */
@EventBusSubscriber(modid = Ballistix.ID, value = Dist.CLIENT)
public final class GravitationalLens {

    private static final int FADE_IN_TICKS = 40;
    private static final int FADE_OUT_TICKS = 20;
    /**
     * Closer than this (in blocks) the lens would fill the screen, so it is
     * skipped.
     */
    private static final float MIN_DISTANCE = 0.75f;
    /**
     * How far the lens' influence reaches, in Einstein radii. Slightly more than
     * REACH in gravitational_lens.fsh.
     */
    private static final float INFLUENCE = 3.6f;
    /**
     * Radius of the black core in Einstein radii. Must match SHADOW in
     * gravitational_lens.fsh.
     */
    private static final float SHADOW = 0.36f;

    private static final Map<Integer, Lens> LENSES = new HashMap<>();
    /*
     * 1.21.4: ShaderInstance is gone; a shader is the ShaderProgram record and is
     * registered by value, then resolved to a CompiledShaderProgram on demand. The
     * config id has to match what ShaderManager derives from the file layout, so
     * assets/ballistix/shaders/core/gravitational_lens.json is
     * ballistix:core/gravitational_lens, exactly as CoreShaders names its own core
     * programs.
     */
    private static final ShaderProgram LENS_SHADER = new ShaderProgram(Ballistix.rl("core/gravitational_lens"),
	    DefaultVertexFormat.POSITION, ShaderDefines.EMPTY);
    private static final ShaderProgram GROUP_SHADER = new ShaderProgram(Ballistix.rl("core/gravitational_lens_group"),
	    DefaultVertexFormat.POSITION, ShaderDefines.EMPTY);
    private static int dataTexture;
    private static int dataWidth, dataHeight;
    private static FloatBuffer dataPixels;
    private static @Nullable RenderTarget frameCopy;
    /** Whether this frame's terrain depth has been copied. */
    private static boolean depthCaptured;

    private record ProjectedLens(int id, double distanceSq, float u, float v, float radius, float depth, float strength,
	    float reachU, float reachV) {
    }

    private static final Comparator<ProjectedLens> NEAREST_FIRST = Comparator.comparingDouble(ProjectedLens::distanceSq)
	    .thenComparingInt(ProjectedLens::id);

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

    @SubscribeEvent
    public static void registerShader(RegisterShadersEvent event) {
	event.registerShader(LENS_SHADER);
	event.registerShader(GROUP_SHADER);
    }

    /**
     * Whether both lens shaders compiled. Without them the old black hole is drawn
     * instead. The manager caches programs, so this stays cheap once resolved.
     */
    public static boolean isAvailable() {
	ShaderManager shaders = Minecraft.getInstance().getShaderManager();
	return shaders.getProgram(LENS_SHADER) != null && shaders.getProgram(GROUP_SHADER) != null;
    }

    /**
     * The radius, in blocks, of the black core of a lens with the given Einstein
     * radius.
     */
    public static float shadowRadius(float einsteinRadius) {
	return einsteinRadius * SHADOW;
    }

    /**
     * Keeps the lens of the object {@code id} alive for this frame.
     *
     * @param centre      world position of the singularity
     * @param radius      Einstein radius in blocks
     * @param ageTicks    ticks since the singularity appeared, for fading it in
     * @param partialTick partial tick of the current frame
     */
    public static void submit(int id, Vec3 centre, float radius, float ageTicks, float partialTick) {
	ClientLevel level = Minecraft.getInstance().level;
	// Whether the shaders compiled is decided when the frame is drawn, so lenses
	// are only recorded here.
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

    /**
     * Terrain and entities are copied for depth while only they are in the main
     * target. In Fabulous graphics the transparency pass clears the main depth
     * afterwards, and in Fancy graphics water and particles would hide the lens, so
     * depth is taken here for both. The colour is copied at the end, once
     * everything is drawn.
     */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
	if (LENSES.isEmpty())
	    return;
	Minecraft minecraft = Minecraft.getInstance();
	ClientLevel level = minecraft.level;
	if (!isAvailable() || level == null) {
	    LENSES.clear();
	    return;
	}
	if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
	    copyFrame(minecraft.getMainRenderTarget(), GL11.GL_DEPTH_BUFFER_BIT);
	    depthCaptured = true;
	} else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
	    if (depthCaptured)
		drawLenses(event, minecraft, level);
	    depthCaptured = false;
	}
    }

    private static void drawLenses(RenderLevelStageEvent event, Minecraft minecraft, ClientLevel level) {
	float distortion = minecraft.options.screenEffectScale().get().floatValue();
	float now = level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);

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

	    // The lens relative to the camera, in view space (the camera looks down -z).
	    Vector4f local = view.transform(new Vector4f((float) (lens.centre.x - cameraPos.x),
		    (float) (lens.centre.y - cameraPos.y), (float) (lens.centre.z - cameraPos.z), 1));
	    float viewDepth = -local.z;
	    if (viewDepth < MIN_DISTANCE)
		continue;
	    Vector4f clip = projection.transform(new Vector4f(local));
	    float centreU = clip.x / clip.w * 0.5f + 0.5f, centreV = clip.y / clip.w * 0.5f + 0.5f;
	    // Einstein radius in screen heights (uv), and the part of the screen the lens
	    // can touch.
	    float radiusUv = Math.min(0.5f * lens.radius * projection.m11() / viewDepth, 1.2f);
	    float reachV = INFLUENCE * radiusUv * strength, reachU = reachV / aspect;
	    if (centreU + reachU < 0 || centreU - reachU > 1 || centreV + reachV < 0 || centreV - reachV > 1)
		continue;

	    Vector4f front = projection
		    .transform(new Vector4f(local.x, local.y, Math.min(local.z + lens.radius * SHADOW, -0.05f), 1));
	    float depth = front.z / front.w * 0.5f + 0.5f;

	    // Sort by world-space range, not view depth: turning in place must not swap
	    // overlapping lenses.
	    double distanceSq = cameraPos.distanceToSqr(lens.centre);
	    visible.add(new ProjectedLens(entry.getKey(), distanceSq, centreU, centreV, radiusUv, depth, strength,
		    reachU, reachV));
	}
	if (visible.isEmpty())
	    return;
	copyFrame(main, GL11.GL_COLOR_BUFFER_BIT);
	if (visible.size() == 1) {
	    ProjectedLens lens = visible.getFirst();
	    draw(lens.u, lens.v, lens.radius, lens.depth, lens.strength, aspect, lens.reachU, lens.reachV);
	} else {
	    visible.sort(NEAREST_FIRST);
	    drawGroup(visible, aspect);
	}
	main.bindWrite(true);
	RenderSystem.depthMask(true);
	RenderSystem.enableDepthTest();
	RenderSystem.enableCull();
    }

    /**
     * Copies the colour and/or depth of the main target (the blit {@code mask}) so
     * the lens can sample it while drawing over it.
     */
    private static void copyFrame(RenderTarget main, int mask) {
	RenderTarget copy = frameCopy;
	// 1.21.4 fixes the stencil buffer at construction and mirrors the main target,
	// so a graphics change that alters it needs a fresh copy instead of a toggle.
	if (copy != null && copy.useStencil != main.useStencil) {
	    copy.destroyBuffers();
	    frameCopy = null;
	    copy = null;
	}
	if (copy == null) {
	    copy = new TextureTarget(main.width, main.height, true, main.useStencil);
	    copy.setFilterMode(GL11.GL_LINEAR);
	    frameCopy = copy;
	} else if (copy.width != main.width || copy.height != main.height) {
	    copy.resize(main.width, main.height);
	}

	GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
	GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
	GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, copy.width, copy.height, mask,
		GL11.GL_NEAREST);
	main.bindWrite(true);
    }

    private static void draw(float centreU, float centreV, float radiusUv, float depth, float strength, float aspect,
	    float reachU, float reachV) {
	RenderTarget copy = frameCopy;
	// setShader resolves and binds the program and returns null when it failed to
	// compile, which skips the effect exactly as an unloaded shader used to.
	CompiledShaderProgram lensShader = RenderSystem.setShader(LENS_SHADER);
	if (lensShader == null || copy == null)
	    return;
	lensShader.safeGetUniform("Lens").set(centreU, centreV, radiusUv, depth);
	lensShader.safeGetUniform("Params").set(strength, aspect, 0f, 0f);
	drawQuad(lensShader, copy, centreU - reachU, centreV - reachV, centreU + reachU, centreV + reachV);
    }

    private static void drawGroup(ArrayList<ProjectedLens> lenses, float aspect) {
	RenderTarget copy = frameCopy;
	CompiledShaderProgram program = RenderSystem.setShader(GROUP_SHADER);
	if (program == null || copy == null)
	    return;
	int texels = 2 * lenses.size();
	int previous = GlStateManager._getInteger(GL11.GL_TEXTURE_BINDING_2D);
	if (dataTexture == 0)
	    dataTexture = GlStateManager._genTexture();
	GlStateManager._bindTexture(dataTexture);
	if (dataPixels == null || dataWidth * dataHeight < texels) {
	    int capacity = Integer.highestOneBit(texels - 1) << 1;
	    dataWidth = Math.min(capacity, RenderSystem.maxSupportedTextureSize());
	    dataHeight = Math.ceilDiv(capacity, dataWidth);
	    dataPixels = BufferUtils.createFloatBuffer(4 * dataWidth * dataHeight);
	    GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, dataWidth, dataHeight, 0, GL11.GL_RGBA,
		    GL11.GL_FLOAT, 0L);
	    GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
	    GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
	}
	float left = 1, bottom = 1, right = 0, top = 0;
	dataPixels.clear();
	for (ProjectedLens lens : lenses) {
	    // Two adjacent RGBA texels per plane, in ascending world-space range.
	    dataPixels.put(lens.u).put(lens.v).put(lens.radius * lens.strength).put(lens.depth);
	    dataPixels.put((float) Math.sqrt(lens.distanceSq)).put(0f).put(0f).put(0f);
	    left = Math.min(left, lens.u - lens.reachU);
	    right = Math.max(right, lens.u + lens.reachU);
	    bottom = Math.min(bottom, lens.v - lens.reachV);
	    top = Math.max(top, lens.v + lens.reachV);
	}
	int w = Math.min(texels, dataWidth), h = Math.ceilDiv(texels, w);
	dataPixels.position(0).limit(4 * w * h);
	// Animated atlas uploads can leave pixel-store offsets pointing into a sprite
	// sheet.
	int rowLength = GlStateManager._getInteger(GL11.GL_UNPACK_ROW_LENGTH);
	int skipRows = GlStateManager._getInteger(GL11.GL_UNPACK_SKIP_ROWS);
	int skipPixels = GlStateManager._getInteger(GL11.GL_UNPACK_SKIP_PIXELS);
	try {
	    GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
	    GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
	    GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
	    GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, w, h, GL11.GL_RGBA, GL11.GL_FLOAT, dataPixels);
	} finally {
	    GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, rowLength);
	    GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, skipRows);
	    GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, skipPixels);
	    GlStateManager._bindTexture(previous);
	}
	program.bindSampler("LensData", dataTexture);
	program.safeGetUniform("LensCount").set(lenses.size());
	program.safeGetUniform("Aspect").set(aspect);
	drawQuad(program, copy, left, bottom, right, top);
    }

    /** The program is resolved and bound by the caller. */
    private static void drawQuad(CompiledShaderProgram lensShader, RenderTarget copy, float left, float bottom,
	    float right, float top) {
	lensShader.bindSampler("Scene", copy.getColorTextureId());
	lensShader.bindSampler("SceneDepth", copy.getDepthTextureId());
	RenderSystem.disableBlend();
	RenderSystem.disableDepthTest();
	RenderSystem.depthMask(false);
	RenderSystem.disableCull();

	// Clip-space quad around the lens, clamped to the screen.
	float x0 = Math.max(-1, left * 2 - 1), x1 = Math.min(1, right * 2 - 1);
	float y0 = Math.max(-1, bottom * 2 - 1), y1 = Math.min(1, top * 2 - 1);
	BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
	quad.addVertex(x0, y0, 0);
	quad.addVertex(x1, y0, 0);
	quad.addVertex(x1, y1, 0);
	quad.addVertex(x0, y1, 0);
	BufferUploader.drawWithShader(quad.buildOrThrow());
    }

    @SubscribeEvent
    public static void onLoggingOut(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
	LENSES.clear();
	depthCaptured = false;
	if (dataTexture != 0) {
	    GlStateManager._deleteTexture(dataTexture);
	    dataTexture = 0;
	    dataPixels = null;
	}
    }
}
