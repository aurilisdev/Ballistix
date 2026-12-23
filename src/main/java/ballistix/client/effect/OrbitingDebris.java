package ballistix.client.effect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import ballistix.Ballistix;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import voltaic.client.render.GeometryBufferSource;

/**
 * Blocks that a black hole has picked up, circling it and spiralling inward.
 * This is a visual effect only: the client copies blocks at the edge of the
 * growing ball, which the server is about to destroy, and lets the copies fall
 * into the hole. Nothing is synced and no entities exist.
 */
@EventBusSubscriber(modid = Ballistix.ID, value = Dist.CLIENT)
public final class OrbitingDebris {

    private static final int MAX_ORBITERS = 120;
    private static final int ATTEMPTS_PER_TICK = 4;
    /** Game ticks without a submit after which a hole is forgotten. */
    private static final int STALE_TICKS = 40;
    /** Blocks per tick at the start of the orbit. */
    private static final float START_SPEED = 0.6f;
    private static final float MAX_ANGULAR_SPEED = 0.45f;
    private static final float MIN_START_RADIUS = 2.5f;
    /**
     * Only blocks within this fraction of the ball radius are picked up, as the
     * server destroys those first.
     */
    private static final float PICKUP_DEPTH = 0.08f;
    private static final int MAX_REMEMBERED_BLOCKS = 600;

    private static final Map<Integer, Hole> HOLES = new HashMap<>();

    private static final class Hole {
	Vec3 centre = Vec3.ZERO;
	float ballRadius;
	float shadowRadius;
	long lastSeen;
	final List<Orbiter> orbiters = new ArrayList<>();
	/**
	 * Blocks already picked up, so a block that is still there next tick isn't
	 * copied twice.
	 */
	final LongOpenHashSet remembered = new LongOpenHashSet();
	final RandomSource random = RandomSource.create();
    }

    /**
     * One block on its way in: a circle in a tilted plane whose radius and height
     * shrink over its lifetime.
     */
    private static final class Orbiter {
	public final BlockState state;
	public final Vector3f normal, first, second;
	public final float startRadius, endRadius, startHeight, startAngularSpeed;
	public final int life;
	public final Vector3f spinAxis;
	public final float spinSpeed;
	public int age;
	public float radius, prevRadius, height, prevHeight, angle, prevAngle;

	public Orbiter(BlockState state, Vector3f normal, Vector3f first, float startRadius, float endRadius,
		float startHeight, RandomSource random) {
	    this.state = state;
	    this.normal = normal;
	    this.first = first;
	    second = new Vector3f(normal).cross(first);
	    this.startRadius = startRadius;
	    this.endRadius = endRadius;
	    this.startHeight = startHeight;
	    startAngularSpeed = START_SPEED / startRadius;
	    life = Math.clamp((int) (60 + startRadius * 2.5f), 60, 200);
	    spinAxis = new Vector3f(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f, random.nextFloat() - 0.5f)
		    .normalize();
	    spinSpeed = 0.05f + random.nextFloat() * 0.15f;
	    radius = prevRadius = startRadius;
	    height = prevHeight = startHeight;
	}

	/** Advances one tick. Returns whether the block has been swallowed. */
	public boolean tick() {
	    prevRadius = radius;
	    prevHeight = height;
	    prevAngle = angle;
	    age++;
	    float remaining = Math.max(0, 1 - (float) age / life);
	    radius = endRadius + (startRadius - endRadius) * remaining * Mth.sqrt(remaining);
	    height = startHeight * remaining * remaining;
	    // Keplerian: the closer to the hole, the faster.
	    angle += Math.min(startAngularSpeed * (float) Math.pow(startRadius / radius, 1.5), MAX_ANGULAR_SPEED);
	    return age >= life;
	}

	/** Position relative to the centre of the hole. */
	public Vector3f position(float partialTick) {
	    float r = Mth.lerp(partialTick, prevRadius, radius);
	    float h = Mth.lerp(partialTick, prevHeight, height);
	    float a = Mth.lerp(partialTick, prevAngle, angle);
	    return new Vector3f(normal).mul(h).fma(r * Mth.cos(a), first).fma(r * Mth.sin(a), second);
	}

	/** Blocks shrink as they are swallowed. */
	public float scale(float partialTick) {
	    float life = (age - 1 + partialTick) / this.life;
	    return life < 0.75f ? 1 : Mth.lerp(Math.clamp((life - 0.75f) / 0.25f, 0, 1), 1, 0.1f);
	}

	public float spin(float partialTick) {
	    return (age + partialTick) * spinSpeed;
	}
    }

    /**
     * Keeps the black hole {@code id} alive for this frame. Radii are in blocks.
     */
    public static void submit(int id, Vec3 centre, float ballRadius, float shadowRadius) {
	ClientLevel level = Minecraft.getInstance().level;
	if (level == null)
	    return;
	Hole hole = HOLES.computeIfAbsent(id, unused -> new Hole());
	hole.centre = centre;
	hole.ballRadius = ballRadius;
	hole.shadowRadius = shadowRadius;
	hole.lastSeen = level.getGameTime();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
	Minecraft minecraft = Minecraft.getInstance();
	ClientLevel level = minecraft.level;
	if (level == null) {
	    HOLES.clear();
	    return;
	}
	if (minecraft.isPaused())
	    return;

	long now = level.getGameTime();
	for (Iterator<Hole> it = HOLES.values().iterator(); it.hasNext();) {
	    Hole hole = it.next();
	    if (now - hole.lastSeen > STALE_TICKS) {
		it.remove();
		continue;
	    }
	    hole.orbiters.removeIf(Orbiter::tick);
	    if (now - hole.lastSeen <= 2)
		pickUp(level, hole);
	}
    }

    private static void pickUp(ClientLevel level, Hole hole) {
	float endRadius = Math.max(hole.shadowRadius * 1.05f, 0.6f);
	if (hole.ballRadius < MIN_START_RADIUS || hole.ballRadius < endRadius * 2)
	    return;

	if (hole.remembered.size() > MAX_REMEMBERED_BLOCKS)
	    hole.remembered.clear();

	for (int i = 0; i < ATTEMPTS_PER_TICK && hole.orbiters.size() < MAX_ORBITERS; i++) {
	    RandomSource random = hole.random;
	    Vector3f direction = new Vector3f((float) random.nextGaussian(), (float) random.nextGaussian(),
		    (float) random.nextGaussian());
	    if (direction.lengthSquared() < 1e-6f)
		continue;
	    float distance = hole.ballRadius * (1 - PICKUP_DEPTH * random.nextFloat());
	    direction.normalize().mul(distance);

	    BlockPos pos = BlockPos.containing(hole.centre.x + direction.x, hole.centre.y + direction.y,
		    hole.centre.z + direction.z);
	    if (!level.hasChunkAt(pos) || !hole.remembered.add(pos.asLong()))
		continue;
	    BlockState state = level.getBlockState(pos);
	    if (state.isAir() || state.getRenderShape() != RenderShape.MODEL || state.hasBlockEntity()
		    || !state.getFluidState().isEmpty())
		continue;

	    // The block's own offset from the hole decides the orbit: its plane is tilted
	    // around the vertical,
	    // and its height above that plane fades away as it spirals in, so it never
	    // jumps when picked up.
	    Vector3f offset = new Vector3f((float) (pos.getX() + 0.5 - hole.centre.x),
		    (float) (pos.getY() + 0.5 - hole.centre.y), (float) (pos.getZ() + 0.5 - hole.centre.z));
	    float tilt = random.nextFloat() * 0.6f, azimuth = random.nextFloat() * Mth.TWO_PI;
	    Vector3f normal = new Vector3f(Mth.sin(tilt) * Mth.cos(azimuth), Mth.cos(tilt),
		    Mth.sin(tilt) * Mth.sin(azimuth));
	    float height = offset.dot(normal);
	    Vector3f inPlane = new Vector3f(offset).fma(-height, normal);
	    float startRadius = inPlane.length();
	    if (startRadius < MIN_START_RADIUS)
		continue;
	    hole.orbiters.add(new Orbiter(state, normal, inPlane.div(startRadius), startRadius,
		    Math.min(endRadius, startRadius * 0.5f), height, random));
	}
    }

    /**
     * Draws the blocks circling the hole {@code id}, relative to the entity that
     * draws it.
     */
    public static void render(int id, PoseStack pose, GeometryBufferSource buffer, float partialTick) {
	Hole hole = HOLES.get(id);
	ClientLevel level = Minecraft.getInstance().level;
	if (hole == null || level == null || hole.orbiters.isEmpty())
	    return;
	// MC 26.1: Minecraft#getBlockRenderer() and
	// BlockRenderDispatcher#renderSingleBlock are
	// gone; the state's baked BlockStateModel is tessellated with vanilla's
	// ModelBlockRenderer,
	// the same way Electrodynamics' RenderConnectBlock does. The tesselator bakes
	// lighting
	// into the quads itself, so the old packed-light argument (and its
	// minimum-brightness
	// floor for orbiting inside the carved-out ball) no longer has a consumer.
	// Geometry is
	// placed at the origin and positioned through the pose, exactly like
	// renderSingleBlock did.
	ModelBlockRenderer tesselator = new ModelBlockRenderer(true, false, Minecraft.getInstance().getBlockColors());

	pose.pushPose();
	// The entity stands on the block it was placed on; the hole is half a block
	// above that.
	pose.translate(0, 0.5, 0);
	for (Orbiter orbiter : hole.orbiters) {
	    Vector3f at = orbiter.position(partialTick);
	    BlockPos lookupPos = BlockPos.containing(hole.centre.x + at.x, hole.centre.y + at.y, hole.centre.z + at.z);

	    float scale = orbiter.scale(partialTick);
	    pose.pushPose();
	    pose.translate(at.x, at.y, at.z);
	    pose.mulPose(
		    new Matrix4f().set(new Quaternionf().rotationAxis(orbiter.spin(partialTick), orbiter.spinAxis)));
	    pose.scale(scale, scale, scale);
	    pose.translate(-0.5f, -0.5f, -0.5f);
	    BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet()
		    .get(orbiter.state);
	    tesselator.tesselateBlock((x, y, z, quad, instance) -> {
		VertexConsumer blockBuffer = buffer.getBuffer(switch (quad.materialInfo().layer()) {
		case SOLID -> RenderTypes.solidMovingBlock();
		case CUTOUT -> RenderTypes.cutoutMovingBlock();
		case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
		});
		blockBuffer.putBakedQuad(pose.last(), quad, instance);
	    }, 0.0F, 0.0F, 0.0F, level, lookupPos, orbiter.state, model, orbiter.state.getSeed(lookupPos));
	    pose.popPose();
	}
	pose.popPose();
    }
}
