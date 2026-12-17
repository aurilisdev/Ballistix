package ballistix.common.blast.tier3;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import org.jspecify.annotations.Nullable;

import ballistix.Ballistix;
import ballistix.api.blast.IBlast;
import ballistix.api.blast.IHasCustomRender;
import ballistix.common.blast.util.Blast;
import ballistix.common.blast.util.BlastLasting;
import ballistix.common.blast.util.thread.ThreadSimpleBlast;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.packet.type.client.particle.BlastParticleSpawnType;
import ballistix.common.packet.type.client.particle.PacketSpawnBlastParticle;
import ballistix.common.settings.BallistixConfig;
import ballistix.registers.BallistixSounds;
import modularforcefields.common.world.FortronFieldData;
import modularforcefields.common.world.FortronProtectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public class BlastLargeAntimatter extends BlastLasting implements IHasCustomRender {

    public BlastLargeAntimatter(Level world, BlockPos position, @Nullable Entity owner, @Nullable Entity blastEntity) {
	super(world, position, owner, blastEntity);
    }

    @Override
    public void doPreExplode() {
	if (!world.isClientSide()) {
	    ThreadSimpleBlast thread = this.thread = new ThreadSimpleBlast(world, position,
		    (int) BallistixConfig.INSTANCE.EXPLOSIVE_LARGEANTIMATTER_RADIUS.getAsDouble(), Integer.MAX_VALUE,
		    null, getBlastType().id());
	    thread.start();
	    world.playSound(null, position, BallistixSounds.SOUND_LARGE_ANTIMATTEREXPLOSION.get(), SoundSource.BLOCKS,
		    25, 1);
	}
    }

    private List<FortronProtectionRegion> protectionRegions = Collections.emptyList();
    private @Nullable ThreadSimpleBlast thread;
    private int pertick = -1;

    @Override
    public boolean shouldRender() {
	return pertick > 0;
    }

    private Iterator<BlockPos> iterator = Collections.emptyIterator();

    @Override
    public boolean doExplode(int callCount) {
	super.doExplode(callCount);
	ThreadSimpleBlast thread = this.thread;
	if (thread == null) {
	    return !world.isClientSide();
	}
	if (world.isClientSide() || !thread.isComplete) {
	    return false;
	}
	ServerExplosion ex = new ServerExplosion((ServerLevel) world, blastEntity,
		world.damageSources().explosion(blastEntity, owner), null,
		new Vec3(position.getX(), position.getY(), position.getZ()),
		(float) BallistixConfig.INSTANCE.EXPLOSIVE_LARGEANTIMATTER_RADIUS.getAsDouble(), false,
		BlockInteraction.DESTROY);
	if (pertick == -1) {
	    hasStarted = true;

	    int radius = (int) BallistixConfig.INSTANCE.EXPLOSIVE_LARGEANTIMATTER_RADIUS.getAsDouble();
	    startCraterEffects();

	    if (Ballistix.MFFS_LOADED && world instanceof ServerLevel serverLevel) {
		protectionRegions = FortronFieldData.get(serverLevel).getProtectionRegions(position, radius);
	    }

	    pertick = (int) (thread.results.size() * 1.5
		    / BallistixConfig.INSTANCE.EXPLOSIVE_LARGEANTIMATTER_DURATION.get() + 1);

	    iterator = thread.results.iterator();
	}
	int finished = pertick;
	while (iterator.hasNext()) {
	    if (finished-- < 0) {
		break;
	    }
	    BlockPos p = iterator.next().offset(position);

	    if (Ballistix.MFFS_LOADED && world instanceof ServerLevel serverLevel) {

		Iterator<FortronProtectionRegion> regionIterator = protectionRegions.iterator();

		while (regionIterator.hasNext()) {

		    FortronProtectionRegion region = regionIterator.next();

		    if (!region.separates(position, p)) {
			continue;
		    }

		    Blast.damageFortronProjector(serverLevel, region.getProjectorId(), 1.01);

		    /*
		     * Ignore this field for the remainder of this explosion so the antimatter
		     * immediately continues through it.
		     */
		    regionIterator.remove();
		}
	    }

	    BlockState state = world.getBlockState(p);
	    Block block = state.getBlock();

	    if (!state.isAir() && state.getDestroySpeed(world, p) >= 0) {

		if (canBreakBlockState(world, state, p, owner)) {
		    block.wasExploded((ServerLevel) world, p, ex);
		    if (world.setBlock(p, Blocks.AIR.defaultBlockState(),
			    Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS))
			recordCraterRemoval(p, state);
		}
		if (world.getRandom().nextFloat() < 1 / 120.0 && world instanceof ServerLevel serverlevel) {
		    serverlevel.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(p), false)
			    .forEach(pl -> PacketDistributor.sendToPlayer(pl,
				    new PacketSpawnBlastParticle(p, BlastParticleSpawnType.EXPLOSIVE_BLOCK_BREAK)));
		}

	    }
	}
	boolean carvingDone = !iterator.hasNext();
	reportCraterFloors(callCount, carvingDone);
	if (carvingDone) {
	    position = position.above().above();
	    attackEntities((float) BallistixConfig.INSTANCE.EXPLOSIVE_LARGEANTIMATTER_RADIUS.getAsDouble() * 2, ex);
	    return true;
	}
	return false;
    }

    @Override
    public boolean isInstantaneous() {
	return false;
    }

    @Override
    protected double effectRadius() {
	return BallistixConfig.INSTANCE.EXPLOSIVE_LARGEANTIMATTER_RADIUS.getAsDouble();
    }

    @Override
    public void produceParticles() {
	startClientEffects();
    }

    @Override
    public IBlast getBlastType() {
	return SubtypeBlast.largeantimatter;
    }

    @Override
    public boolean isDoneCalculating() {
	if (world.isClientSide()) {
	    return shouldRenderCustomClient;
	}
	ThreadSimpleBlast thread = this.thread;
	return thread == null || thread.isComplete;
    }

}
