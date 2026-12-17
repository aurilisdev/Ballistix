package ballistix.common.blast.tier2;

import org.jspecify.annotations.Nullable;

import ballistix.common.blast.util.Blast;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.entity.EntityShrapnel;
import ballistix.common.settings.BallistixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public class BlastFragmentation extends Blast {

    public BlastFragmentation(Level world, BlockPos position, @Nullable Entity owner, @Nullable Entity blastEntity) {
	super(world, position, owner, blastEntity);
    }

    @Override
    public void doPreExplode() {
	if (!world.isClientSide()) {
	    world.playSound(null, position, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 25, 1);
	}
    }

    @Override
    public boolean doExplode(int callCount) {

	hasStarted = true;

	for (int i = 0; i < BallistixConfig.INSTANCE.EXPLOSIVE_FRAGMENTATION_SHRAPNEL_COUNT.getAsDouble(); i++) {

	    EntityShrapnel shrapnel = new EntityShrapnel(world, owner);

	    float yaw = world.getRandom().nextFloat() * 360;
	    float pitch = world.getRandom().nextFloat() * 90 - 75;

	    shrapnel.snapTo(position.getX(), position.getY() + 1.0, position.getZ(), yaw, pitch);
	    shrapnel.shootFromRotation(null, pitch, yaw, 0.0F, 0.5f, 0.0F);
	    shrapnel.isExplosive = true;
	    shrapnel.push(0, 0.7f, 0);

	    world.addFreshEntity(shrapnel);
	}
	return true;
    }

    @Override
    public SubtypeBlast getBlastType() {
	return SubtypeBlast.fragmentation;
    }

}
