package ballistix.common.entity;

import org.jspecify.annotations.Nullable;

import ballistix.api.blast.IBlast;
import ballistix.api.entity.IDefusable;
import ballistix.common.blast.util.Blast;
import ballistix.registers.BallistixEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class EntityGrenade extends ThrowableProjectile implements IDefusable {

    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(EntityGrenade.class,
	    EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> TYPE = SynchedEntityData.defineId(EntityGrenade.class,
	    EntityDataSerializers.STRING);
    private @Nullable Identifier blastId;
    private int fuse = 80;

    public EntityGrenade(EntityType<? extends EntityGrenade> type, Level worldIn) {
	super(type, worldIn);
    }

    public EntityGrenade(Level worldIn, @Nullable LivingEntity owner) {
	this(BallistixEntities.ENTITY_GRENADE.get(), worldIn);
	setOwner(owner);
    }

    public void setExplosiveType(IBlast explosive) {
	blastId = explosive.id();
	fuse = explosive.fuse();
    }

    @Nullable
    public IBlast getExplosiveType() {
	return blastId == null ? null : Blast.BLAST_MAP.get(blastId);
    }

    @Override
    public void defuse() {
	remove(RemovalReason.DISCARDED);
	IBlast explosive = getExplosiveType();
	if (explosive != null) {
	    ItemEntity item = new ItemEntity(level(), getBlockX() + 0.5, getBlockY() + 0.5, getBlockZ() + 0.5,
		    new ItemStack(explosive.getExplosiveItem().get()));
	    level().addFreshEntity(item);
	}
    }

    @Override
    public boolean isPickable() {
	return !isRemoved();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
	builder.define(FUSE, 80);
	builder.define(TYPE, "");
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
	--fuse;
	if (fuse <= 0) {
	    remove(RemovalReason.DISCARDED);
	    IBlast explosive = getExplosiveType();
	    if (explosive != null) {
		explosive.createBlast(level(), blockPosition(), getOwner(), this).performExplosion();
	    }
	} else {
	    // MC 26.1: the water-state/fluid-push step is now updateFluidInteraction().
	    updateFluidInteraction();
	    if (level().isClientSide()) {
		level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.5D, getZ(), 0.0D, 0.0D, 0.0D);
	    }
	}
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
	super.addAdditionalSaveData(output);
	output.putInt("Fuse", fuse);
	output.storeNullable("type", Identifier.CODEC, blastId);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
	super.readAdditionalSaveData(input);
	fuse = input.getIntOr("Fuse", 0);
	input.read("type", Identifier.CODEC).ifPresent(value -> blastId = value);
    }

}
