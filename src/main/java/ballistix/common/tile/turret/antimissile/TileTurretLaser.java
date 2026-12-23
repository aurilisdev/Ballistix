package ballistix.common.tile.turret.antimissile;

import org.jspecify.annotations.Nullable;

import ballistix.api.missile.virtual.VirtualMissile;
import ballistix.api.turret.ITarget;
import ballistix.common.inventory.container.ContainerLaserTurret;
import ballistix.common.settings.BallistixConfig;
import ballistix.common.tile.radar.TileFireControlRadar;
import ballistix.common.tile.turret.antimissile.util.TileTurretAntimissile;
import ballistix.registers.BallistixDamageTypes;
import ballistix.registers.BallistixSounds;
import ballistix.registers.BallistixTiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import voltaic.prefab.properties.types.PropertyTypes;
import voltaic.prefab.properties.variant.SingleProperty;
import voltaic.prefab.sound.ITickableSound;
import voltaic.prefab.sound.SoundBarrierMethods;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.type.ComponentContainerProvider;
import voltaic.prefab.tile.components.type.ComponentInventory;
import voltaic.prefab.tile.components.type.ComponentTickable;

public class TileTurretLaser extends TileTurretAntimissile implements ITickableSound {

    public final SingleProperty<Vec3> targetPos = property(new SingleProperty<>(getPropertyManager(),
	    PropertyTypes.VEC3, "targetposition", TileFireControlRadar.OUT_OF_REACH));
    public final SingleProperty<Boolean> targetingEntity = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.BOOLEAN, "targetingentity", false));
    public final SingleProperty<Double> heat = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.DOUBLE, "heat", 0.0));
    public final SingleProperty<Boolean> overheated = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.BOOLEAN, "overheated", false));
    public final SingleProperty<Boolean> firing = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.BOOLEAN, "isfiring", false));

    private @Nullable LivingEntity livingTarget;
    private boolean isPlaying = false;

    public TileTurretLaser(BlockPos worldPos, BlockState blockState) {
	super(BallistixTiles.TILE_LASERTURRET.get(), worldPos, blockState,
		BallistixConfig.INSTANCE.LASER_TURRET_BASE_RANGE.get(), 0,
		BallistixConfig.INSTANCE.LASER_TURRET_USAGEPERTICK.get(),
		BallistixConfig.INSTANCE.LASER_TURRET_ROTATIONSPEEDRADIANS.get(), 0);
    }

    @Override
    public ComponentInventory getInventory() {
	return new ComponentInventory(this);
    }

    @Override
    public ComponentContainerProvider getContainer() {
	return new ComponentContainerProvider("laserturret", this)
		.createMenu((id, player) -> new ContainerLaserTurret(id, player,
			requireComponent(IComponentType.Inventory), getCoordsArray()));
    }

    @Override
    public void tickServer(Level level, ComponentTickable tickable) {
	if (heat.getValue() > 0) {
	    heat.setValue(heat.getValue() - 1.0);
	}
	if (!canFire.getValue()) {
	    firing.setValue(false);
	}
	if (heat.getValue() < BallistixConfig.INSTANCE.LASER_TURRET_COOLTHRESHHOLD.get()) {
	    overheated.setValue(false);
	    firing.setValue(false);
	}
	super.tickServer(level, tickable);
    }

    @Override
    public void tickServerActive(ComponentTickable tickable) {

    }

    @Override
    public void fireTickServer(Level level, ITarget target, long ticks) {
	if (overheated.getValue()) {
	    firing.setValue(false);
	    return;
	}

	firing.setValue(true);

	double distanceToTarget = TileFireControlRadar.getDistanceToMissile(getProjectileLaunchPosition(),
		target.getTargetLocation());

	double multiplier = 1.0 - distanceToTarget / currentRange.getValue();

	float damage = (float) (multiplier * BallistixConfig.INSTANCE.LASER_TURRET_BASE_DAMAGE.get());

	LivingEntity currentTarget = livingTarget;
	if (currentTarget == null) {

	    VirtualMissile missile = (VirtualMissile) target.getTarget();

	    missile.health -= damage;

	} else {

	    currentTarget.hurt(currentTarget.damageSources().source(BallistixDamageTypes.LASER_TURRET), damage);
	    currentTarget.igniteForTicks(10);

	}

	heat.setValue(heat.getValue() + 2.0);

	if (heat.getValue() > BallistixConfig.INSTANCE.LASER_TURRET_MAXHEAT.get()) {
	    overheated.setValue(true);
	}

    }

    @Override
    public void tickClient(Level level, ComponentTickable tickable) {
	if (shouldPlaySound() && !isPlaying) {
	    isPlaying = true;
	    SoundBarrierMethods.playTileSound(BallistixSounds.SOUND_LASER_TURRETFIRING.get(), SoundSource.BLOCKS, this,
		    1.0F, 1.0F, true);
	}
	if (overheated.getValue() && level.getRandom().nextDouble() < 0.5) {
	    level.addParticle(ParticleTypes.LARGE_SMOKE, getBlockPos().getX() + level.getRandom().nextDouble(),
		    getBlockPos().getY() + level.getRandom().nextDouble(),
		    getBlockPos().getZ() + level.getRandom().nextDouble(), 0, 0, 0);
	}
    }

    @Override
    public Vec3 getProjectileLaunchPosition() {
	BlockPos above = getBlockPos();
	return new Vec3(above.getX() + 0.5, above.getY() + 1.03125, above.getZ() + 0.5);
    }

    @Nullable
    @Override
    public Vec3 getTargetPosition(ITarget target) {
	return target.getTargetLocation();
    }

    @Override
    public double getMinElevation() {
	return -0.5;
    }

    @Override
    public double getMaxElevation() {
	return 1;
    }

    @Override
    public @Nullable ITarget getTarget(Level level, long ticks) {
	targetingEntity.setValue(false);

	ITarget target = super.getTarget(level, ticks);

	TargetingMode mode = TargetingMode.values()[entityTargetingMode.getValue()];

	if (target != null && canRaycastTo(level, getProjectileLaunchPosition(), target.getTargetLocation())) {

	    livingTarget = null;
	    targetPos.setValue(target.getTargetLocation());
	    return target;

	}

	if (mode == TargetingMode.NONE) {
	    livingTarget = null;
	    targetPos.setValue(TileFireControlRadar.OUT_OF_REACH);
	    return null;
	}

	if (!isLivingTargetValid(livingTarget, mode)) {
	    livingTarget = null;
	}

	if (ticks % 20 == 0) {
	    livingTarget = findLivingTarget(level, mode);
	}

	LivingEntity currentTarget = livingTarget;
	if (currentTarget != null) {
	    target = new ITarget.TargetLivingEntity(currentTarget);
	    targetingEntity.setValue(true);
	    targetPos.setValue(target.getTargetLocation());
	    return target;
	}

	targetPos.setValue(TileFireControlRadar.OUT_OF_REACH);

	return null;
    }

    @Override
    public boolean isValidPlacement(Level level) {
	return targetingEntity.getValue() || super.isValidPlacement(level);
    }

    @Override
    public void setNotPlaying() {
	isPlaying = false;
    }

    @Override
    public boolean shouldPlaySound() {
	return firing.getValue() && !hasNoPower.getValue();
    }
}
