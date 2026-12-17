package ballistix.common.entity;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import ballistix.Ballistix;
import ballistix.api.blast.IBlast;
import ballistix.api.blast.IHasCustomRender;
import ballistix.common.blast.tier3.BlastDarkmatter;
import ballistix.common.blast.util.Blast;
import ballistix.common.blast.util.BlastLasting;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.packet.type.client.particle.PacketStartBlastEffects;
import ballistix.registers.BallistixEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;

public class EntityBlast extends Entity implements TraceableEntity {
    private static final EntityDataAccessor<Integer> CALLCOUNT = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> TYPE = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> SHOULDSTARTCUSTOMRENDER = SynchedEntityData
	    .defineId(EntityBlast.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> TICKCOUNT = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHOULD_PERSIST = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PERSISTANCE_TICKS = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TICKS_PERSISTED = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HAS_MATURED = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> TICKS_AT_MATURITY = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOVEMENT_TICKS = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TICKS_MOVING = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> MOVING = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> RADIUS_FRACTION = SynchedEntityData.defineId(EntityBlast.class,
	    EntityDataSerializers.FLOAT);

    private @Nullable Blast blast;
    public @Nullable Identifier blastId;
    public int callcount = 0;
    public boolean shouldRenderCustom = false;
    public int ticksWhenCustomRender;
    private boolean detonated = false;
    private boolean visualsSent;
    private boolean shouldPersist = false;
    private int persistanceTicks = 0;
    private int ticksPersisted = 0;
    private int movementTicks = 0;
    private int ticksMoving = 0;
    public boolean hasMatured = false; // has the blast completed its initial explosion
    public int ticksAtMaturity = 0; // keeps track of ticks at maturity for rendering purposes if needed
    /**
     * How far the blast's growing ball has reached, 0 to 1. Only blasts that grow
     * as a ball report it.
     */
    public float radiusFraction = 0;
    private boolean moving = false;
    @Nullable
    private UUID ownerUUID;
    @Nullable
    private Entity cachedOwner;

    public void setOwner(@Nullable Entity cachedOwner) {
	if (cachedOwner != null) {
	    ownerUUID = cachedOwner.getUUID();
	    this.cachedOwner = cachedOwner;
	}
    }

    @Nullable
    @Override
    public Entity getOwner() {
	if (cachedOwner != null && !cachedOwner.isRemoved()) {
	    return cachedOwner;
	}
	UUID ownerUUID = this.ownerUUID;
	if (ownerUUID != null && level() instanceof ServerLevel serverlevel) {
	    cachedOwner = serverlevel.getEntity(ownerUUID);
	    return cachedOwner;
	}
	return null;
    }

    protected boolean ownedBy(Entity entity) {
	return entity.getUUID().equals(ownerUUID);
    }

    @Override
    public void restoreFrom(Entity entity) {
	super.restoreFrom(entity);
	if (entity instanceof EntityBlast blastEntity) {
	    cachedOwner = blastEntity.cachedOwner;
	}
    }

    public EntityBlast(EntityType<? extends EntityBlast> type, Level worldIn) {
	super(type, worldIn);
	blocksBuilding = true;
    }

    public EntityBlast(Level worldIn, @Nullable Entity owner) {
	this(BallistixEntities.ENTITY_BLAST.get(), worldIn);
	setOwner(owner);
    }

    @Override
    public boolean shouldRender(double x, double y, double z) {
	return true;
    }

    public void setPersistant(int tickCount, int movementTicks) { // set to -1 for infinite
	// shouldPersist = true;
	persistanceTicks = tickCount;
	this.movementTicks = movementTicks;
    }

    public void setBlastType(IBlast explosive) {
	blastId = explosive.id();
	blast = explosive.createBlast(level(), blockPosition(), getOwner(), this);
    }

    public @Nullable IBlast getIBlastType() {
	return blastId == null ? null : Blast.BLAST_MAP.get(blastId);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
	builder.define(CALLCOUNT, 0);
	builder.define(TYPE, "");
	builder.define(SHOULDSTARTCUSTOMRENDER, false);
	builder.define(TICKCOUNT, 0);
	builder.define(SHOULD_PERSIST, false);
	builder.define(PERSISTANCE_TICKS, 0);
	builder.define(HAS_MATURED, false);
	builder.define(TICKS_AT_MATURITY, 0);
	builder.define(TICKS_PERSISTED, 0);
	builder.define(MOVEMENT_TICKS, 0);
	builder.define(MOVING, false);
	builder.define(TICKS_MOVING, 0);
	builder.define(RADIUS_FRACTION, 0f);
    }

    @Override
    public void tick() {
	tickCount++;
	Blast activeBlast = blast;
	if (detonated /* || tickCount > 1000 */) {
	    if (!level().isClientSide() && tickCount > 20) {
		remove(RemovalReason.DISCARDED);
	    }
	    return;
	}

	if (!level().isClientSide()) {
	    if (blastId != null) {
		entityData.set(TYPE, blastId.toString());
	    }
	    entityData.set(CALLCOUNT, callcount);
	    entityData.set(SHOULDSTARTCUSTOMRENDER, activeBlast instanceof IHasCustomRender has && has.shouldRender());
	    entityData.set(TICKCOUNT, tickCount);
	    entityData.set(SHOULD_PERSIST, shouldPersist);
	    entityData.set(PERSISTANCE_TICKS, persistanceTicks);
	    entityData.set(TICKS_PERSISTED, ticksPersisted);
	    entityData.set(HAS_MATURED, hasMatured);
	    entityData.set(TICKS_AT_MATURITY, ticksAtMaturity);
	    entityData.set(MOVEMENT_TICKS, movementTicks);
	    entityData.set(MOVING, moving);
	    entityData.set(TICKS_MOVING, ticksMoving);
	    entityData.set(RADIUS_FRACTION,
		    hasMatured ? 1f : activeBlast instanceof BlastDarkmatter dark ? dark.radiusFraction() : 0f);
	} else {
	    String str = entityData.get(TYPE);
	    if (!str.isEmpty()) {
		blastId = Identifier.parse(str);
	    }
	    callcount = entityData.get(CALLCOUNT);
	    if (!shouldRenderCustom && entityData.get(SHOULDSTARTCUSTOMRENDER)) {
		ticksWhenCustomRender = tickCount;
	    }
	    shouldRenderCustom = entityData.get(SHOULDSTARTCUSTOMRENDER);
	    if (activeBlast != null) {
		activeBlast.shouldRenderCustomClient = shouldRenderCustom;
	    }
	    tickCount = entityData.get(TICKCOUNT);
	    shouldPersist = entityData.get(SHOULD_PERSIST);
	    persistanceTicks = entityData.get(PERSISTANCE_TICKS);
	    ticksPersisted = entityData.get(TICKS_PERSISTED);
	    hasMatured = entityData.get(HAS_MATURED);
	    ticksAtMaturity = entityData.get(TICKS_AT_MATURITY);
	    movementTicks = entityData.get(MOVEMENT_TICKS);
	    moving = entityData.get(MOVING);
	    ticksMoving = entityData.get(TICKS_MOVING);
	    radiusFraction = entityData.get(RADIUS_FRACTION);
	    if (activeBlast instanceof BlastLasting lasting) {
		lasting.ticksSinceBlastStart = tickCount - ticksWhenCustomRender;
	    }
	}

	IBlast type = getIBlastType();
	if (type == null) {
	    return;
	}

	if (activeBlast == null) {
	    activeBlast = type.createBlast(level(), blockPosition(), getOwner(), this);
	    blast = activeBlast;
	    if (shouldPersist && hasMatured) {
		activeBlast.isRepeating = true;
	    }
	}

	if (shouldPersist) {

	    if (persistanceTicks == -1 || ticksPersisted > persistanceTicks) {
		detonated = true;
		return;
	    }

	    if (hasMatured) {

		if (moving) {

		    setPos(getX() + getDeltaMovement().x, getY() + getDeltaMovement().y,
			    getZ() + getDeltaMovement().z);

		    ticksMoving++;

		    if (ticksMoving >= movementTicks) {
			moving = false;
			ticksMoving = 0;
			callcount = 0;
			activeBlast = type.createBlast(level(), blockPosition(), getOwner(), this);
			blast = activeBlast;
			activeBlast.isRepeating = true;
		    }

		} else {

		    if (callcount == 0) {
			activeBlast.preExplode();
		    } else if (activeBlast.explode(callcount)) {
			activeBlast.postExplode();
			if (!level().isClientSide()) {
			    double dX = level().getRandom().nextDouble() * (level().getRandom().nextBoolean() ? 1 : -1);
			    double dY = level().getRandom().nextDouble() * (level().getRandom().nextBoolean() ? 1 : -1);
			    double dZ = level().getRandom().nextDouble() * (level().getRandom().nextBoolean() ? 1 : -1);

			    // Weights to keep it between min and max build heights

			    int deltaHeight = level().getMaxY() - level().getMinY();

			    float fifths = deltaHeight / 5.0F;

			    // min weight

			    if (dY < 0 && getY() <= level().getMinY() + fifths) {

				float relativeHeight = (float) (getY() - level().getMinY());
				float perc = 1.0F - relativeHeight / fifths;

				if (level().getRandom().nextFloat() <= perc) {
				    dY = Math.abs(dY);
				}

			    }

			    // max weight

			    if (dY > 0 && getY() >= level().getMinY() + fifths * 3) {

				float relativeHeight = (float) (getY() - level().getMinY());
				float perc = relativeHeight / (fifths * 5);

				if (level().getRandom().nextFloat() <= perc) {
				    dY = -dY;
				}

			    }

			    setDeltaMovement(dX, dY, dZ);

			}
			moving = true;
			persistanceTicks++;
		    }
		    callcount++;

		}

	    } else {

		if (callcount == 0) {
		    activeBlast.preExplode();
		} else if (activeBlast.explode(callcount)) {
		    activeBlast.postExplode();
		    hasMatured = true;
		    ticksAtMaturity = tickCount;
		    ticksPersisted = 0;
		    ticksMoving = 0;
		    callcount = 0;
		    // unload the chunk at this point
		    ChunkPos pos = level().getChunk(blockPosition()).getPos();
		    ChunkloaderManager.TICKET_CONTROLLER.forceChunk((ServerLevel) level(), blockPosition(), pos.x(),
			    pos.z(), false, true);
		}

		callcount++;
	    }

	} else {
	    if (callcount == 0) {
		activeBlast.preExplode();
	    } else if (activeBlast.explode(callcount)) {
		detonated = true;
		activeBlast.postExplode();
	    }

	    callcount++;

	}
    }

    @Override
    public void onAddedToLevel() {
	super.onAddedToLevel();
	if (!level().isClientSide() && !hasMatured) {
	    ChunkPos pos = level().getChunk(blockPosition()).getPos();
	    ChunkloaderManager.TICKET_CONTROLLER.forceChunk((ServerLevel) level(), blockPosition(), pos.x(), pos.z(), true,
		    true);
	}
    }

    @Override
    public void remove(RemovalReason reason) {
	if (!level().isClientSide() && reason == RemovalReason.DISCARDED && !hasMatured) {
	    ChunkPos pos = level().getChunk(blockPosition()).getPos();
	    ChunkloaderManager.TICKET_CONTROLLER.forceChunk((ServerLevel) level(), blockPosition(), pos.x(), pos.z(), false,
		    true);
	}
	super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
	output.storeNullable("type", Identifier.CODEC, blastId);
	output.putInt("callcount", callcount);
	output.putInt("persistanceticks", persistanceTicks);
	output.putInt("tickspersisted", ticksPersisted);
	output.putInt("ticksatmaturity", ticksAtMaturity);
	output.putInt("movementticks", movementTicks);
	output.putInt("ticksmoving", ticksMoving);
	// 1.21.5 wrote "moivng" here while the loader reads "moving"; the mismatch is
	// preserved so
	// existing saves keep behaving exactly as they did before the upgrade.
	output.putBoolean("moivng", moving);
	output.putBoolean("shouldpersist", shouldPersist);
	output.putBoolean("hasmatured", hasMatured);
	output.putBoolean("visualsSent", visualsSent);
	if (ownerUUID != null) {
	    // Volt's putUUID writes a four element int array rather than the int list that
	    // UUIDUtil.CODEC produces. putIntArray keeps that exact shape so owners stored
	    // before the upgrade still resolve.
	    output.putIntArray("Owner", UUIDUtil.uuidToIntArray(ownerUUID));
	}

    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
	input.read("type", Identifier.CODEC).ifPresent(id -> blastId = id);
	callcount = input.getIntOr("callcount", 0);
	IBlast type = getIBlastType();
	if (type != null) {
	    setBlastType(type);
	}
	persistanceTicks = input.getIntOr("persistanceticks", 0);
	ticksPersisted = input.getIntOr("tickspersisted", 0);
	ticksAtMaturity = input.getIntOr("ticksatmaturity", 0);
	shouldPersist = input.getBooleanOr("shouldpersist", false);
	hasMatured = input.getBooleanOr("hasmatured", false);
	visualsSent = input.getBooleanOr("visualsSent", false);
	movementTicks = input.getIntOr("movementticks", 0);
	moving = input.getBooleanOr("moving", false);
	ticksMoving = input.getIntOr("ticksmoving", 0);
	int[] owner = input.getIntArray("Owner").filter(data -> data.length == 4).orElse(null);
	if (owner != null) {
	    ownerUUID = UUIDUtil.uuidFromIntArray(owner);
	    cachedOwner = null;
	}
    }

    public void sendDetonationEffects(ServerLevel level, BlockPos position, SubtypeBlast type, double radius) {
	if (!visualsSent) {
	    visualsSent = true;
	    PacketStartBlastEffects.send(level, position, type, radius);
	}
    }

    public @Nullable Blast getBlast() {
	return blast;
    }

    @EventBusSubscriber(modid = Ballistix.ID)
    private static final class ChunkloaderManager {

	private static final TicketController TICKET_CONTROLLER = new TicketController(Ballistix.rl("blastcontroller"));

	@SubscribeEvent
	public static void register(RegisterTicketControllersEvent event) {
	    event.register(TICKET_CONTROLLER);
	}

    }

    // 1.21.4: Entity.hurtServer became abstract (Entity.hurt is now final), so
    // every concrete
    // entity must supply its own damage entry point. This reproduces the 1.21.1
    // inherited
    // default verbatim: mark the entity as hurt unless the source cannot hurt it at
    // all, and
    // never consume the hit -- these are non-living projectiles with no health
    // pool.
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
	if (!this.isInvulnerableToBase(source)) {
	    this.markHurt();
	}
	return false;
    }
}
