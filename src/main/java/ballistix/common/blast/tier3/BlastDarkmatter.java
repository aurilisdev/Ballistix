package ballistix.common.blast.tier3;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import ballistix.Ballistix;
import ballistix.api.blast.IBlast;
import ballistix.api.blast.IMovingBlast;
import ballistix.common.blast.util.Blast;
import ballistix.common.blast.util.thread.ThreadSimpleBlast;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.packet.type.client.PacketDarkMatterImpulse;
import ballistix.common.settings.BallistixConfig;
import ballistix.registers.BallistixSounds;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import modularforcefields.common.world.FortronFieldData;
import modularforcefields.common.world.FortronProtectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import voltaic.prefab.utilities.WorldUtils;

public class BlastDarkmatter extends Blast implements IMovingBlast {

    /**
     * Strength of the sideways pull, in the same units as the inward pull's base of
     * 0.2, and how long it lasts.
     */
    private static final double SWIRL_PUSH = 0.15;
    private static final int SWIRL_TICKS = 400;

    public BlastDarkmatter(Level world, BlockPos position, @Nullable Entity owner, @Nullable Entity blastEntity) {
	super(world, position, owner, blastEntity);
    }

    @Override
    public void doPreExplode() {
	if (!world.isClientSide()) {
	    ThreadSimpleBlast thread = this.thread = new ThreadSimpleBlast(world, position,
		    (int) BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_RADIUS.getAsDouble(), Integer.MAX_VALUE, null,
		    getBlastType().id());
	    thread.start();
	    if (!isRepeating) {
		world.playSound(null, position, BallistixSounds.SOUND_DARKMATTER.get(), SoundSource.BLOCKS, 1, 1);
	    }
	}
    }

    private List<FortronProtectionRegion> protectionRegions = Collections.emptyList();

    private final Map<Long, LongArrayFIFOQueue> blockedFortronBlocks = new HashMap<>();
    private final ArrayDeque<LongArrayFIFOQueue> retryFortronBlocks = new ArrayDeque<>();
    public @Nullable ThreadSimpleBlast thread;
    private int callAtStart = -1;
    private int pertick = -1;
    public boolean canceled = false;

    private Iterator<BlockPos> cachedIterator = Collections.emptyIterator();
    /**
     * The next block of the shape, outward from the centre, that is not inside the
     * ball yet.
     */
    private @Nullable BlockPos pendingOffset;
    /**
     * Offsets inside the current ball that are still to be destroyed. Blocks are
     * picked from it at random.
     */
    private final LongArrayList ball = new LongArrayList();
    private float radiusFraction;

    /**
     * How far the ball has grown, 0 to 1, as a fraction of the full radius. The
     * ball grows so that its volume (and so the number of blocks it holds)
     * increases steadily until the blast duration has passed.
     */
    public float radiusFraction() {
	return radiusFraction;
    }

    /**
     * Moves every block of the shape that lies inside the current ball into the
     * pool.
     */
    private void pullIntoBall(int fullRadius) {
	double radius = radiusFraction * fullRadius;
	double limit = radius * radius;
	boolean everything = radiusFraction >= 1;
	while (pendingOffset != null || cachedIterator.hasNext()) {
	    BlockPos offset = pendingOffset;
	    if (offset == null) {
		pendingOffset = offset = cachedIterator.next();
	    }
	    long x = offset.getX(), y = offset.getY(), z = offset.getZ();
	    if (!everything && x * x + y * y + z * z > limit) {
		return;
	    }
	    ball.add(offset.asLong());
	    pendingOffset = null;
	}
    }

    private long takeRandomFromBall() {
	int index = world.getRandom().nextInt(ball.size());
	long last = ball.removeLong(ball.size() - 1);
	return index == ball.size() ? last : ball.set(index, last);
    }

    @Override
    public boolean doExplode(int callCount) {
	if (world.isClientSide()) {
	    return false;
	}

	hasStarted = true;
	ThreadSimpleBlast thread = this.thread;
	if (thread == null || canceled) {
	    return true;
	}

	ServerExplosion ex = new ServerExplosion((ServerLevel) world, blastEntity,
		world.damageSources().explosion(blastEntity, owner), null,
		new Vec3(position.getX(), position.getY(), position.getZ()),
		(float) BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_RADIUS.getAsDouble(), false,
		Explosion.BlockInteraction.DESTROY);

	if (thread.isComplete) {
	    if (callAtStart == -1) {
		callAtStart = callCount;
	    }

	    double duration = isRepeating ? BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_REPEATDURATION.get()
		    : BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_DURATION.get();
	    if (pertick == -1) {
		pertick = (int) (thread.results.size() / duration);

		cachedIterator = thread.results.iterator();
	    }
	    int fullRadius = (int) BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_RADIUS.getAsDouble();
	    radiusFraction = duration <= 0 ? 1
		    : (float) Math.cbrt(Math.min(1.0, (callCount - callAtStart + 1) / duration));

	    /*
	     * Dark matter needs current field data every tick. Once a field dies,
	     * previously protected blocks must become available for destruction.
	     */
	    if (Ballistix.MFFS_LOADED && world instanceof ServerLevel serverLevel) {
		int radius = (int) BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_RADIUS.getAsDouble();
		protectionRegions = FortronFieldData.get(serverLevel).getProtectionRegions(position, radius);
	    } else {
		protectionRegions = Collections.emptyList();
	    }

	    Set<Long> damagedThisTick = new HashSet<>();
	    Set<Long> activeProjectors = new HashSet<>();

	    for (FortronProtectionRegion region : protectionRegions) {
		activeProjectors.add(region.getProjectorId());
	    }

	    /*
	     * Any field that disappeared releases all blocks that it previously protected.
	     * Those blocks are retried below.
	     *
	     * Fields that still exist take 1% damage once this tick.
	     */
	    Iterator<Map.Entry<Long, LongArrayFIFOQueue>> blockedIterator = blockedFortronBlocks.entrySet().iterator();

	    while (blockedIterator.hasNext()) {
		Map.Entry<Long, LongArrayFIFOQueue> entry = blockedIterator.next();
		long projectorId = entry.getKey();

		if (activeProjectors.contains(projectorId)) {
		    if (!entry.getValue().isEmpty() && damagedThisTick.add(projectorId)
			    && world instanceof ServerLevel serverLevel) {
			Blast.damageFortronProjector(serverLevel, projectorId, 0.01);
		    }
		} else {
		    retryFortronBlocks.addLast(entry.getValue());
		    blockedIterator.remove();
		}
	    }

	    int finished = pertick;

	    /*
	     * First destroy blocks that were protected by a field which has since been
	     * destroyed.
	     */
	    while (!retryFortronBlocks.isEmpty()) {
		if (finished-- < 0) {
		    break;
		}

		LongArrayFIFOQueue batch = retryFortronBlocks.getFirst();
		BlockPos offset = BlockPos.of(batch.dequeueLong());
		if (batch.isEmpty()) {
		    retryFortronBlocks.removeFirst();
		}
		BlockPos p = offset.offset(position);

		FortronProtectionRegion blockingRegion = null;

		for (FortronProtectionRegion region : protectionRegions) {
		    if (region.separates(position, p)) {
			blockingRegion = region;
			break;
		    }
		}

		/*
		 * The block may still be protected by another overlapping/nested field. Move it
		 * to that projector's blocked queue instead.
		 */
		if (blockingRegion != null) {
		    long projectorId = blockingRegion.getProjectorId();

		    blockedFortronBlocks.computeIfAbsent(projectorId, id -> new LongArrayFIFOQueue())
			    .enqueue(offset.asLong());

		    if (damagedThisTick.add(projectorId) && world instanceof ServerLevel serverLevel) {
			Blast.damageFortronProjector(serverLevel, projectorId, 0.01);
		    }

		    continue;
		}

		BlockState state = world.getBlockState(p);
		Block block = state.getBlock();

		if (state.getDestroySpeed(world, p) >= 0) {
		    if (canBreakBlockState(world, state, p, owner)) {
			block.wasExploded((ServerLevel) world, p, ex);
			world.setBlock(p, Blocks.AIR.defaultBlockState(),
				Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
		    }
		}
	    }

	    /*
	     * Process new dark matter blocks, picked at random from inside the ball.
	     * Protected blocks are stored instead of discarded so they can be destroyed
	     * after the field dies.
	     */
	    pullIntoBall(fullRadius);
	    while (!ball.isEmpty()) {
		if (finished-- < 0) {
		    break;
		}

		BlockPos offset = BlockPos.of(takeRandomFromBall());
		BlockPos p = offset.offset(position);

		FortronProtectionRegion blockingRegion = null;

		for (FortronProtectionRegion region : protectionRegions) {
		    if (region.separates(position, p)) {
			blockingRegion = region;
			break;
		    }
		}

		if (blockingRegion != null) {
		    long projectorId = blockingRegion.getProjectorId();

		    blockedFortronBlocks.computeIfAbsent(projectorId, id -> new LongArrayFIFOQueue())
			    .enqueue(offset.asLong());

		    /*
		     * Only one 1% hit per projector per tick, regardless of how many blocks
		     * encounter that field this tick.
		     */
		    if (damagedThisTick.add(projectorId) && world instanceof ServerLevel serverLevel) {
			Blast.damageFortronProjector(serverLevel, projectorId, 0.01);
		    }

		    continue;
		}

		BlockState state = world.getBlockState(p);
		Block block = state.getBlock();

		if (state.getDestroySpeed(world, p) >= 0) {
		    if (canBreakBlockState(world, state, p, owner)) {
			block.wasExploded((ServerLevel) world, p, ex);
			world.setBlock(p, Blocks.AIR.defaultBlockState(),
				Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
		    }
		}
	    }

	    /*
	     * Do not finish merely because the original iterator is exhausted. Dark matter
	     * may still be chewing through a forcefield or catching up on blocks that the
	     * forcefield protected earlier.
	     */
	    if (!cachedIterator.hasNext() && pendingOffset == null && ball.isEmpty() && retryFortronBlocks.isEmpty()
		    && blockedFortronBlocks.isEmpty()) {
		WorldUtils.clearChunkCache();
		return true;
	    }
	}

	float x = position.getX();
	float y = position.getY();
	float z = position.getZ();

	float size = (float) BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_RADIUS.getAsDouble();

	float doubleSize = size * 2.0F;

	int x0 = Mth.floor(x - (double) doubleSize - 1.0D);
	int x1 = Mth.floor(x + (double) doubleSize + 1.0D);
	int y0 = Mth.floor(y - (double) doubleSize - 1.0D);
	int y1 = Mth.floor(y + (double) doubleSize + 1.0D);
	int z0 = Mth.floor(z - (double) doubleSize - 1.0D);
	int z1 = Mth.floor(z + (double) doubleSize + 1.0D);

	List<Entity> entities = world.getEntities(null, new AABB(x0, y0, z0, x1, y1, z1));

	for (Entity entity : entities) {
	    if (!canHarmEntity(entity)) {
		continue;
	    }

	    double deltaX = entity.getX() - x;
	    double deltaY = (entity instanceof PrimedTnt ? entity.getY() : entity.getEyeY()) - y;
	    double deltaZ = entity.getZ() - z;
	    double deltaDistance = Mth.sqrt((float) (deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ));

	    if (deltaDistance == 0.0D) {
		continue;
	    }

	    deltaX = deltaX / deltaDistance;
	    deltaY = deltaY / deltaDistance;
	    deltaZ = deltaZ / deltaDistance;

	    long elapsed = callCount - callAtStart;
	    double d11 = (-0.2 - elapsed / 150.0) / deltaDistance;
	    double pushX = deltaX * d11, pushY = deltaY * d11, pushZ = deltaZ * d11;

	    // A sideways pull around the vertical axis, strongest early on, so entities are
	    // swept around the hole
	    // for a while before the inward pull takes over.
	    double horizontal = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
	    if (horizontal > 1.0E-4) {
		double swirl = SWIRL_PUSH * Math.max(0.0, 1.0 - elapsed / (double) SWIRL_TICKS) / deltaDistance;
		pushX += -deltaZ / horizontal * swirl;
		pushZ += deltaX / horizontal * swirl;
	    }

	    entity.push(pushX, pushY, pushZ);

	    if (entity instanceof ServerPlayer serverplayerentity) {
		if (!serverplayerentity.isCreative()) {
		    PacketDarkMatterImpulse.send(serverplayerentity, new Vec3(pushX, pushY, pushZ));
		}
	    } else if (entity instanceof FallingBlockEntity) {
		entity.remove(RemovalReason.DISCARDED);
	    }
	}

	attackEntities((float) ((callCount - callAtStart) / 75.0), ex);

	if (world.getRandom().nextFloat() < 0.5) {
	    // Keep the vanilla damage, player impulse and sound, but not the explosion
	    // particles.
	    ServerExplosion pulse = new ServerExplosion((ServerLevel) world, null,
		    world.damageSources().explosion(null, null), null,
		    new Vec3(position.getX(), position.getY(), position.getZ()), 2.0F, false,
		    Explosion.BlockInteraction.KEEP);
	    if (EventHooks.onExplosionStart(world, pulse)) {
		return false;
	    }
	    pulse.explode();
	    // MC 26.4: Explosion#getHitPlayers is gone - vanilla now applies player
	    // impulses internally
	    // (hurtEntities -> pushFromExplosion + ClientboundAddEntityMotionPacket).
	    // Replicate its exact
	    // math here (default calculator, so multiplier 1.0) so the dark-matter impulse
	    // packet matches
	    // the knockback the pulse itself applied.
	    Vec3 pulseCenter = new Vec3(position.getX(), position.getY(), position.getZ());
	    float doubleRadius = 4.0F;
	    int ex0 = Mth.floor(pulseCenter.x - doubleRadius - 1.0D);
	    int ex1 = Mth.floor(pulseCenter.x + doubleRadius + 1.0D);
	    int ey0 = Mth.floor(pulseCenter.y - doubleRadius - 1.0D);
	    int ey1 = Mth.floor(pulseCenter.y + doubleRadius + 1.0D);
	    int ez0 = Mth.floor(pulseCenter.z - doubleRadius - 1.0D);
	    int ez1 = Mth.floor(pulseCenter.z + doubleRadius + 1.0D);
	    for (Entity hit : world.getEntities(null, new AABB(ex0, ey0, ez0, ex1, ey1, ez1))) {
		if (!(hit instanceof ServerPlayer serverPlayer) || serverPlayer.isCreative()) {
		    continue;
		}
		double dist = Math.sqrt(hit.distanceToSqr(pulseCenter)) / doubleRadius;
		if (dist > 1.0D) {
		    continue;
		}
		Vec3 direction = hit.getEyePosition().subtract(pulseCenter).normalize();
		float exposure = ServerExplosion.getSeenPercent(pulseCenter, hit);
		double resistance = serverPlayer.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE);
		double impulse = (1.0D - dist) * exposure * 1.0F * (1.0D - resistance);
		PacketDarkMatterImpulse.send(serverPlayer, direction.scale(impulse));
	    }
	    float pitch = (1.0F + (world.getRandom().nextFloat() - world.getRandom().nextFloat()) * 0.2F) * 0.7F;
	    world.playSound(null, position.getX(), position.getY(), position.getZ(), SoundEvents.GENERIC_EXPLODE,
		    SoundSource.BLOCKS, 4.0F, pitch);
	}

	return false;
    }

    @Override
    protected void sendPlayerKnockback(ServerPlayer player, Vec3 center, Vec3 impulse, float size) {
	PacketDarkMatterImpulse.send(player, impulse);
    }

    @Override
    public boolean isInstantaneous() {
	return false;
    }

    @Override
    public IBlast getBlastType() {
	return SubtypeBlast.darkmatter;
    }

    @Override
    public int movementTicks() {
	return BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_MOVEMENTTICKS.get();
    }

    @Override
    public int persistenceTicks() {
	return BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_PERSISTANCE.get();
    }

}
