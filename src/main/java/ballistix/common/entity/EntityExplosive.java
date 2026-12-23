package ballistix.common.entity;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import ballistix.api.blast.IBlast;
import ballistix.api.entity.IDefusable;
import ballistix.common.blast.tier3.BlastDarkmatter;
import ballistix.common.blast.util.Blast;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.registers.BallistixEntities;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoveSimulationType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class EntityExplosive extends Entity implements IDefusable, TraceableEntity {
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(EntityExplosive.class,
	    EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> TYPE = SynchedEntityData.defineId(EntityExplosive.class,
	    EntityDataSerializers.STRING);
    public @Nullable Identifier blastId;
    public int fuse = 80;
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
	Entity pCachedOwner = cachedOwner;
	if (pCachedOwner != null && !pCachedOwner.isRemoved()) {
	    return pCachedOwner;
	}
	UUID pOwnerUUID = ownerUUID;
	if (pOwnerUUID != null && level() instanceof ServerLevel serverlevel) {
	    pCachedOwner = cachedOwner = serverlevel.getEntity(pOwnerUUID);
	    return pCachedOwner;
	}
	return null;
    }

    protected boolean ownedBy(Entity entity) {
	return entity.getUUID().equals(ownerUUID);
    }

    public EntityExplosive(EntityType<? extends EntityExplosive> type, Level worldIn) {
	super(type, worldIn);
	blocksBuilding = true;
    }

    public EntityExplosive(Level worldIn, double x, double y, double z, @Nullable Entity owner) {
	this(BallistixEntities.ENTITY_EXPLOSIVE.get(), worldIn);
	setPos(x, y, z);
	double d0 = worldIn.getRandom().nextDouble() * ((float) Math.PI * 2F);
	this.setDeltaMovement(-Math.sin(d0) * 0.02D, 0.2F, -Math.cos(d0) * 0.02D);
	xo = x;
	yo = y;
	zo = z;
	setOwner(owner);
    }

    @Override
    public boolean isPickable() {
	return !isRemoved();
    }

    public void setBlastType(IBlast explosive) {
	blastId = explosive.id();
	fuse = explosive.fuse();
    }

    public @Nullable IBlast getBlastType() {
	return blastId == null ? null : Blast.BLAST_MAP.get(blastId);
    }

    @Override
    public void defuse() {
	remove(RemovalReason.DISCARDED);
	IBlast blast = getBlastType();
	if (blast != null) {
	    ItemEntity item = new ItemEntity(level(), getBlockX() + 0.5, getBlockY() + 0.5, getBlockZ() + 0.5,
		    new ItemStack(blast.getExplosiveItem().get()));
	    level().addFreshEntity(item);
	}
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
	builder.define(FUSE, 80);
	builder.define(TYPE, "");
    }

    @Override
    public MoveSimulationType getMoveSimulationType() {
	// Like vanilla primed TNT, the fuse tick simulates gravity and bounce on both
	// sides.
	return MoveSimulationType.SERVER_AND_CLIENT;
    }

    @Override
    public void tick() {
	if (!level().isClientSide()) {
	    if (blastId != null) {
		entityData.set(TYPE, blastId.toString());
	    }
	    entityData.set(FUSE, fuse);
	} else {
	    String str = entityData.get(TYPE);
	    if (!str.isEmpty()) {
		blastId = Identifier.parse(str);
	    }
	    fuse = entityData.get(FUSE);
	}
	if (!isNoGravity()) {
	    this.setDeltaMovement(getDeltaMovement().add(0.0D, -0.04D, 0.0D));
	}

	move(MoverType.SELF, getDeltaMovement());
	this.setDeltaMovement(getDeltaMovement().scale(0.98D));
	if (onGround()) {
	    this.setDeltaMovement(getDeltaMovement().multiply(0.7D, -0.5D, 0.7D));
	}

	if (!level().isClientSide() && getBlastType() == SubtypeBlast.largeantimatter) {

	    for (EntityBlast entity : level().getEntitiesOfClass(EntityBlast.class,
		    getBoundingBox().inflate(getDeltaMovement().length()))) {
		if (entity.getIBlastType() == SubtypeBlast.darkmatter
			&& entity.getBlast() instanceof BlastDarkmatter blast) {
		    blast.canceled = true;
		    entity.remove(RemovalReason.DISCARDED);
		    SubtypeBlast.largeantimatter.createBlast(level(), blockPosition(), getOwner(), this)
			    .performExplosion();
		    removeAfterChangingDimensions();
		    return;
		}
	    }

	}

	--fuse;
	if (fuse <= 0) {
	    if (!level().isClientSide()) {
		remove(RemovalReason.DISCARDED);
	    }
	    IBlast explosive = getBlastType();
	    if (explosive != null) {
		explosive.createBlast(level(), blockPosition(), getOwner(), this).performExplosion();
	    }
	} else {
	    // MC 26.1: the water-state/fluid-push step is now updateFluidInteraction().
	    updateFluidInteraction();
	    if (level().isClientSide()) {
		level().addParticle(ParticleTypes.LAVA, getX(), getY() + 0.5D, getZ(), 0.0D, 0.0D, 0.0D);
	    }
	}

    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
	output.putInt("Fuse", fuse);
	UUID pOwnerUUID = ownerUUID;
	if (pOwnerUUID != null) {
	    // Volt's putUUID writes a four element int array rather than the int list that
	    // UUIDUtil.CODEC produces. putIntArray keeps that exact shape so owners stored
	    // before the upgrade still resolve.
	    output.putIntArray("Owner", UUIDUtil.uuidToIntArray(pOwnerUUID));
	}
	output.storeNullable("type", Identifier.CODEC, blastId);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
	fuse = input.getIntOr("Fuse", 0);
	int[] owner = input.getIntArray("Owner").filter(data -> data.length == 4).orElse(null);
	if (owner != null) {
	    ownerUUID = UUIDUtil.uuidFromIntArray(owner);
	    cachedOwner = null;
	}
	input.read("type", Identifier.CODEC).ifPresent(id -> blastId = id);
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
