package ballistix.common.tile.turret;

import java.util.ArrayList;

import javax.annotation.Nullable;

import ballistix.Ballistix;
import ballistix.api.turret.ITarget;
import ballistix.common.settings.BallistixConfig;
import ballistix.common.tags.BallistixTags;
import ballistix.common.tile.radar.TileFireControlRadar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import voltaic.common.item.ItemUpgrade;
import voltaic.common.item.subtype.SubtypeItemUpgrade;
import voltaic.prefab.properties.types.PropertyTypes;
import voltaic.prefab.properties.variant.ListProperty;
import voltaic.prefab.properties.variant.SingleProperty;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.type.ComponentContainerProvider;
import voltaic.prefab.tile.components.type.ComponentElectrodynamic;
import voltaic.prefab.tile.components.type.ComponentForgeEnergy;
import voltaic.prefab.tile.components.type.ComponentInventory;
import voltaic.prefab.tile.components.type.ComponentTickable;
import voltaic.prefab.utilities.BlockEntityUtils;
import voltaic.registers.VoltaicCapabilities;

public abstract class GenericTileTurret extends GenericTile {

    public final SingleProperty<Vec3> turretRotation = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.VEC3, "turrot", getDefaultOrientation()));
    public final SingleProperty<Vec3> desiredRotation = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.VEC3, "currot", getDefaultOrientation()));
    public final SingleProperty<Vec3> targetMovement = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.VEC3, "movevec", Vec3.ZERO));
    public final SingleProperty<Boolean> hasTarget = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.BOOLEAN, "hastarget", false))
	    .onChange((prop, val) -> {
		Level pLevel = level;
		if (pLevel == null || pLevel.isClientSide) {
		    return;
		}

		if (prop.getValue() && val != prop.getValue()) {
		    movementCooldown = 0;
		} else if (prop.getValue() != val) {
		    movementCooldown = 20;
		}

	    });
    public final SingleProperty<Boolean> hasNoPower = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.BOOLEAN, "haspower", false));
    public final SingleProperty<Boolean> inRange = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.BOOLEAN, "isrange", false));
    public final SingleProperty<Double> currentRange;
    public final SingleProperty<Double> inaccuracyMultiplier = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.DOUBLE, "inaccuracymultiplier", 1.0));
    public final SingleProperty<Boolean> canFire = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.BOOLEAN, "canfire", false));
    public final ListProperty<String> whitelistedPlayers = property(new ListProperty<>(getPropertyManager(),
	    PropertyTypes.STRING_LIST, "whitelistedplayers", new ArrayList<>())).setUpdateServer();
    public final SingleProperty<Integer> entityTargetingMode = property(
	    new SingleProperty<>(getPropertyManager(), PropertyTypes.INTEGER, "entitytargetingmode", 0))
	    .setUpdateServer();

    public final double baseRange;
    public final double rotationSpeedRadians;
    public final double usage;
    public final double minimumRange;
    public final double inaccuracy;
    @Nullable
    public ITarget target;

    private int movementCooldown = 0;

    public GenericTileTurret(BlockEntityType<?> tileEntityTypeIn, BlockPos worldPos, BlockState blockState,
	    double baseRange, double minimumRange, double usage, double rotationSpeedRadians, double inaccuracy) {
	super(tileEntityTypeIn, worldPos, blockState);
	addComponent(new ComponentTickable(this).tickServer(this::tickServer).tickClient(this::tickClient));
	addComponent(new ComponentElectrodynamic(this, false, true)
		.setInputDirections(BlockEntityUtils.MachineDirection.BOTTOM)
		.voltage(VoltaicCapabilities.DEFAULT_VOLTAGE).maxJoules(usage * 20));
	addComponent(getInventory().validUpgrades(SubtypeItemUpgrade.range));
	addComponent(getContainer());
	addComponent(new ComponentForgeEnergy(this));
	this.usage = usage;
	this.baseRange = baseRange;
	this.minimumRange = minimumRange;
	this.rotationSpeedRadians = rotationSpeedRadians;
	this.inaccuracy = inaccuracy;
	currentRange = property(
		new SingleProperty<>(getPropertyManager(), PropertyTypes.DOUBLE, "currentrange", baseRange));
    }

    public void tickServer(Level level, ComponentTickable tickable) {
	java.util.Optional<ComponentElectrodynamic> electroOpt = getComponent(IComponentType.Electrodynamic);
	if (electroOpt.isEmpty()) {
	    return;
	}
	ComponentElectrodynamic electro = electroOpt.get();

	hasNoPower.setValue(electro.getJoulesStored() < usage);

	if (hasNoPower.getValue()) {
	    return;
	}

	electro.setJoulesStored(electro.getJoulesStored() - usage);

	tickServerActive(tickable);

	target = getTarget(level, tickable.getTicks());
	ITarget pTarget = target;

	if (!isValidPlacement(level)) {
	    return;
	}

	hasTarget.setValue(pTarget != null);

	double distanceToTarget = 0;

	if (pTarget != null) {
	    distanceToTarget = updateTargetAim(pTarget, distanceToTarget);
	} else if (movementCooldown <= 0) {
	    desiredRotation.setValue(getDefaultOrientation());
	} else {
	    movementCooldown--;
	}

	inRange.setValue(distanceToTarget >= minimumRange && distanceToTarget <= currentRange.getValue());

	updateTurretRotation();

	if (canFire.getValue() && pTarget != null) {
	    fireTickServer(level, pTarget, tickable.getTicks());
	}
    }

    private void updateTurretRotation() {
	if (turretRotation.getValue().equals(desiredRotation.getValue())) {

	    canFire.setValue(hasTarget.getValue() && inRange.getValue());

	} else if (movementCooldown <= 0) {

	    Vec3 desiredRot = new Vec3(desiredRotation.getValue().x, 0, desiredRotation.getValue().z);
	    desiredRot = desiredRot.normalize();

	    Vec3 currRot = new Vec3(turretRotation.getValue().x, 0, turretRotation.getValue().z);
	    currRot = currRot.normalize();

	    double cosAngle = desiredRot.dot(currRot);

	    Vec3 newXZ;

	    if (Math.acos(cosAngle) <= rotationSpeedRadians) {
		newXZ = desiredRot;
	    } else {
		Vec3 perpVector = currRot.cross(desiredRot).cross(currRot).normalize();
		newXZ = currRot.scale(Math.cos(rotationSpeedRadians))
			.add(perpVector.scale(Math.sin(rotationSpeedRadians)));
	    }

	    double deltaY = desiredRotation.getValue().y - turretRotation.getValue().y;

	    if (deltaY < 0) {
		turretRotation.setValue(turretRotation.getValue().add(0, -Math.cos(rotationSpeedRadians) * 0.125, 0));
		if (turretRotation.getValue().y < getMinElevation()) {
		    turretRotation.setValue(new Vec3(turretRotation.getValue().x,
			    Math.max(getMinElevation(), desiredRotation.getValue().y), turretRotation.getValue().z));
		} else if (turretRotation.getValue().y < desiredRotation.getValue().y) {
		    turretRotation.setValue(new Vec3(turretRotation.getValue().x, desiredRotation.getValue().y,
			    turretRotation.getValue().z));
		}
	    } else if (deltaY > 0) {
		turretRotation.setValue(turretRotation.getValue().add(0, Math.cos(rotationSpeedRadians) * 0.125, 0));

		if (turretRotation.getValue().y > getMaxElevation()) {
		    turretRotation.setValue(new Vec3(turretRotation.getValue().x,
			    Math.min(getMaxElevation(), desiredRotation.getValue().y), turretRotation.getValue().z));
		} else if (turretRotation.getValue().y > desiredRotation.getValue().y) {
		    turretRotation.setValue(new Vec3(turretRotation.getValue().x, desiredRotation.getValue().y,
			    turretRotation.getValue().z));
		}
	    }

	    turretRotation.setValue(new Vec3(newXZ.x, turretRotation.getValue().y, newXZ.z));

	    canFire.setValue(hasTarget.getValue() && turretRotation.getValue().equals(desiredRotation.getValue())
		    && inRange.getValue());

	} else {
	    canFire.setValue(false);
	}
    }

    private double updateTargetAim(ITarget pTarget, double distanceToTarget) {
	Vec3 interceptionPos = getTargetPosition(pTarget);

	if (interceptionPos != null) {

	    Vec3 launchPos = getProjectileLaunchPosition();

	    distanceToTarget = TileFireControlRadar.getDistanceToMissile(launchPos, interceptionPos);

	    double deltaX = interceptionPos.x - launchPos.x;
	    double deltaY = interceptionPos.y - launchPos.y;
	    double deltaZ = interceptionPos.z - launchPos.z;

	    double sumXZ = deltaX * deltaX + deltaZ * deltaZ;

	    double magXZ = Math.sqrt(sumXZ);

	    if (magXZ <= 0) {
		magXZ = 1;
	    }

	    double thetaY = Math.atan(deltaY / magXZ);

	    targetMovement.setValue(new Vec3(deltaX, deltaY, deltaZ).normalize());
	    Vec3 rot = new Vec3(deltaX / magXZ, 0, deltaZ / magXZ).normalize();

	    desiredRotation.setValue(new Vec3(rot.x, Math.sin(thetaY), rot.z));

	}
	return distanceToTarget;
    }

    @Nullable
    protected LivingEntity findLivingTarget(Level level, TargetingMode mode) {

	if (mode == TargetingMode.NONE) {
	    return null;
	}

	LivingEntity selected = null;
	double selectedDistSqr = Double.MAX_VALUE;

	double range = currentRange.getValue();
	double rangeSqr = range * range;
	double minRangeSqr = minimumRange * minimumRange;

	Class<? extends LivingEntity> type = mode == TargetingMode.ONLY_PLAYERS ? Player.class : LivingEntity.class;

	Vec3 turretCenter = Vec3.atCenterOf(getBlockPos());

	for (LivingEntity entity : level.getEntitiesOfClass(type, new AABB(getBlockPos()).inflate(range / 4))) {

	    if (entity.isDeadOrDying() || entity.isRemoved()) {
		continue;
	    }

	    if (mode == TargetingMode.HOSTILE_MOBS && !(entity instanceof Enemy)) {
		continue;
	    }

	    if (entity instanceof Player player
		    && (player.isCreative() || whitelistedPlayers.getValue().contains(player.getName().getString()))) {
		continue;
	    }

	    double distSqr = entity.distanceToSqr(turretCenter);

	    if (distSqr > rangeSqr || distSqr < minRangeSqr || !canRaycastTo(level, getProjectileLaunchPosition(),
		    entity.position().add(0, entity.getEyeHeight(), 0), getBlockPos())) {
		continue;
	    }

	    if (distSqr < selectedDistSqr) {
		selected = entity;
		selectedDistSqr = distSqr;
	    }
	}

	return selected;
    }

    protected boolean isLivingTargetValid(@Nullable LivingEntity entity, TargetingMode mode) {

	if (entity == null || mode == TargetingMode.NONE || entity.isRemoved() || entity.isDeadOrDying()) {
	    return false;
	}

	if (mode == TargetingMode.ONLY_PLAYERS && !(entity instanceof Player)) {
	    return false;
	}

	if (mode == TargetingMode.HOSTILE_MOBS && !(entity instanceof Enemy)) {
	    return false;
	}

	if (entity instanceof Player player
		&& (player.isCreative() || whitelistedPlayers.getValue().contains(player.getName().getString()))) {
	    return false;
	}

	Vec3 launchPos = getProjectileLaunchPosition();
	Vec3 targetPos = entity.position().add(0, entity.getEyeHeight(), 0);

	double deltaX = targetPos.x - launchPos.x;
	double deltaY = targetPos.y - launchPos.y;
	double deltaZ = targetPos.z - launchPos.z;

	double distSqr = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;

	double range = currentRange.getValue() / 4;
	double rangeSqr = range * range;
	double minRangeSqr = minimumRange * minimumRange;

	return distSqr <= rangeSqr && distSqr >= minRangeSqr;
    }

    public void tickClient(Level level, ComponentTickable tickable) {
    }

    public abstract ComponentInventory getInventory();

    public abstract ComponentContainerProvider getContainer();

    public abstract void tickServerActive(ComponentTickable tickable);

    public abstract void fireTickServer(Level level, ITarget target, long ticks);

    public abstract Vec3 getDefaultOrientation();

    public abstract Vec3 getProjectileLaunchPosition();

    @Nullable
    public abstract Vec3 getTargetPosition(ITarget target);

    public abstract double getMinElevation();

    public abstract double getMaxElevation();

    @Nullable
    public abstract ITarget getTarget(Level level, long ticks);

    public abstract boolean isValidPlacement(Level level);

    @Override
    public void onInventoryChange(ComponentInventory inv, int slot) {

	super.onInventoryChange(inv, slot);

	if (slot >= inv.getUpgradeSlotStartIndex() || slot == -1) {

	    int rangeUpgrades = 0;

	    for (ItemStack stack : inv.getUpgradeContents()) {

		if (stack.getItem() instanceof ItemUpgrade upgrade && upgrade.subtype == SubtypeItemUpgrade.range) {
		    rangeUpgrades += stack.getCount();
		}

	    }

	    double inaccuracyMulitplier = 1;
	    double range = baseRange;

	    for (int i = 0; i < rangeUpgrades; i++) {
		inaccuracyMulitplier *= BallistixConfig.INSTANCE.RANGE_INCREASE_INACCURACY_MULTIPLIER.get();
		range += 5.55;
	    }

	    range = Math.min(range, BallistixConfig.INSTANCE.FIRE_CONTROL_RADAR_RANGE.get());

	    currentRange.setValue(range);
	    inaccuracyMultiplier.setValue(inaccuracyMulitplier);

	}

    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
	super.saveAdditional(compound, registries);
	compound.putInt("turncooldown", movementCooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
	super.loadAdditional(compound, registries);
	movementCooldown = compound.getIntOr("turncooldown", 0);
    }

    public static double getXZAngleRadians(Vec3 vector) {
	return Math.atan2(vector.z, vector.x);
    }

    public static boolean canRaycastTo(Level world, Vec3 start, Vec3 end, BlockPos... ignoredPositions) {

	BlockPos originCheck = BlockPos.containing(start);
	BlockPos endCheck = BlockPos.containing(end);

	BlockHitResult hit = BlockGetter.traverseBlocks(start, end, ignoredPositions, (ignored, pos) -> {

	    if (pos.equals(originCheck) || pos.equals(endCheck) || isIgnoredRaycastPos(pos, ignored)) {
		return null;
	    }

	    BlockState state = world.getBlockState(pos);

	    if (!willStopTurrret(state)) {
		return null;
	    }

	    VoxelShape shape = state.getCollisionShape(world, pos);

	    if (shape.isEmpty()) {
		return null;
	    }

	    return shape.clip(start, end, pos);

	}, ignored -> null);

	return hit == null;
    }

    private static boolean isIgnoredRaycastPos(BlockPos pos, BlockPos... ignoredPositions) {

	for (BlockPos ignored : ignoredPositions) {
	    if (pos.equals(ignored)) {
		return true;
	    }
	}

	return false;
    }

    @Override
    public void setPlacedBy(LivingEntity player, ItemStack stack) {
	super.setPlacedBy(player, stack);
	if (player instanceof Player pl) {
	    whitelistedPlayers.addValue(pl.getName().getString());
	}
    }

    @Override
    public void onBlockDestroyed(Level level) {
	super.onBlockDestroyed(level);

	if (!level.isClientSide) {
	    ChunkPos pos = level.getChunk(getBlockPos()).getPos();
	    ChunkloaderManager.TICKET_CONTROLLER.forceChunk((ServerLevel) level, getBlockPos(), pos.x, pos.z, false,
		    true);
	}

    }

    @Override
    public void onPlace(Level level, BlockState oldState, boolean isMoving) {
	super.onPlace(level, oldState, isMoving);
	if (!level.isClientSide) {
	    ChunkPos pos = level.getChunk(getBlockPos()).getPos();
	    ChunkloaderManager.TICKET_CONTROLLER.forceChunk((ServerLevel) level, getBlockPos(), pos.x, pos.z, true,
		    true);
	}
    }

    public static boolean willStopTurrret(BlockState state) {
	if (state.isAir() || state.is(Blocks.LIGHT)
		|| state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) < 4) {
	    return false;
	}
	if (state.is(BallistixTags.Blocks.WHITELISTED_TURRET_BLOCKS)) {
	    return false;
	}
	return true;
    }

    @EventBusSubscriber(modid = Ballistix.ID)
    private static final class ChunkloaderManager {

	private static final TicketController TICKET_CONTROLLER = new TicketController(
		Ballistix.rl("turretcontroller"));

	@SubscribeEvent
	public static void register(RegisterTicketControllersEvent event) {
	    event.register(TICKET_CONTROLLER);
	}

    }

    public static enum TargetingMode {
	ALL,
	ONLY_PLAYERS,
	HOSTILE_MOBS,
	NONE;
    }

}
