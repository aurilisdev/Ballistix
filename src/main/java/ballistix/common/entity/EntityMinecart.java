package ballistix.common.entity;

import java.util.UUID;

import javax.annotation.Nullable;

import ballistix.api.blast.IBlast;
import ballistix.api.entity.IDefusable;
import ballistix.common.blast.util.Blast;
import ballistix.registers.BallistixEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class EntityMinecart extends AbstractMinecart implements IDefusable, TraceableEntity {

    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(EntityMinecart.class,
	    EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> TYPE = SynchedEntityData.defineId(EntityMinecart.class,
	    EntityDataSerializers.STRING);
    private Identifier blastId = null;
    private int fuse = -1;
    private boolean exploded;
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
	UUID pOwnerUUID = ownerUUID;
	if (pOwnerUUID != null && level() instanceof ServerLevel serverlevel) {
	    cachedOwner = serverlevel.getEntity(pOwnerUUID);
	    return cachedOwner;
	}
	return null;
    }

    protected boolean ownedBy(Entity entity) {
	return entity.getUUID().equals(ownerUUID);
    }

    public EntityMinecart(EntityType<? extends EntityMinecart> type, Level worldIn) {
	super(type, worldIn);
    }

    // 1.21.4: AbstractMinecart.Type and its getMinecartType() hook are both gone.
    // This cart
    // was unconditionally a TNT-type minecart and nothing in Ballistix read the
    // value, so
    // there is no behaviour to preserve here; vanilla models the same cart with
    // MinecartTNT.

    public EntityMinecart(Level worldIn, @Nullable Entity owner) {
	this(BallistixEntities.ENTITY_MINECART.get(), worldIn);
	setOwner(owner);
    }

    public void setExplosiveType(IBlast explosive) {
	blastId = explosive.id();
    }

    public IBlast getExplosiveType() {
	if (Blast.BLAST_MAP.get(blastId) == null) {
	    return Blast.BLAST_MAP.get(Blast.BLAST_MAP.keySet().iterator().next());
	}
	throw new IllegalStateException("No explosive type set for minecart");
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
	super.defineSynchedData(builder);
	builder.define(FUSE, -1);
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
	super.tick();
	if (fuse > 0) {
	    --fuse;
	    level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.5D, this.getZ(), 0.0D, 0.0D, 0.0D);
	} else if (fuse == 0) {
	    explode(getDeltaMovement().horizontalDistanceSqr());
	}
	if (horizontalCollision) {
	    double d0 = getDeltaMovement().horizontalDistanceSqr();
	    if (d0 >= 0.01F) {
		explode(d0);
	    }
	}
    }

    // 1.21.4: Entity.hurt(DamageSource, float) is final and now delegates to the
    // abstract
    // hurtServer(ServerLevel, DamageSource, float). This mirrors vanilla
    // MinecartTNT.
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
	Entity entity = source.getDirectEntity();
	if (entity instanceof AbstractArrow abstractarrow) {
	    if (abstractarrow.isOnFire()) {
		explode(abstractarrow.getDeltaMovement().lengthSqr());
	    }
	}
	return super.hurtServer(level, source, damage);
    }

    @Override
    public void destroy(ServerLevel level, DamageSource source) {
	double d0 = getDeltaMovement().horizontalDistanceSqr();

	if (!source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypeTags.IS_EXPLOSION) && d0 < 0.01F) {
	    super.destroy(level, source);

	} else if (fuse < 0) {
	    primeFuse();
	    fuse = random.nextInt(20) + random.nextInt(20);
	}
    }

    // 1.21.4: AbstractMinecart.getPickResult() became abstract (it used to switch
    // on the
    // removed Type enum). This cart always dropped/represented as a minecart of its
    // blast.
    @Override
    public ItemStack getPickResult() {
	return new ItemStack(getDropItem());
    }

    protected void explode(double val) {
	if (!level().isClientSide()) {
	    exploded = true;
	    remove(RemovalReason.DISCARDED);
	    if (blastId != null) {
		IBlast explosive = Blast.BLAST_MAP.get(blastId);
		Blast b = explosive.createBlast(level(), blockPosition(), getOwner(), this);
		if (b != null) {
		    b.performExplosion();
		}
	    }
	}
    }

    @Override
    public void defuse() {
	if (!exploded) {
	    fuse = -1;
	    entityData.set(FUSE, fuse);
	}
    }

    @Override
    public boolean causeFallDamage(double par1, float par2, DamageSource source) {
	if (par1 >= 3.0F) {
	    double f = par1 / 10.0F;
	    explode(f * f);
	}

	return super.causeFallDamage(par1, par2, source);
    }

    @Override
    protected Item getDropItem() {
	if (blastId != null) {
	    return Blast.BLAST_TO_MINECART_MAP.get(Blast.BLAST_MAP.get(blastId));
	}
	return Items.MINECART;
    }

    @Override
    public void activateMinecart(ServerLevel level, int par1, int par2, int par3, boolean toggle) {
	if (toggle && fuse < 0) {
	    primeFuse();
	}
    }

    @Override
    public void handleEntityEvent(byte b) {
	if (b == 10) {
	    primeFuse();
	} else {
	    super.handleEntityEvent(b);
	}
    }

    public void primeFuse() {
	fuse = 80;
	if (!level().isClientSide()) {
	    level().broadcastEntityEvent(this, (byte) 10);
	    if (!isSilent()) {
		level().playSound((Player) null, this.getX(), this.getY(), this.getZ(), SoundEvents.TNT_PRIMED,
			SoundSource.BLOCKS, 1.0F, 1.0F);
	    }
	}
    }

    public int getFuse() {
	return fuse;
    }

    public boolean isPrimed() {
	return fuse > -1;
    }

    @Override
    public float getBlockExplosionResistance(Explosion ex, BlockGetter getter, BlockPos pos, BlockState state,
	    FluidState fluidState, float val) {
	return !isPrimed() || !state.is(BlockTags.RAILS) && !getter.getBlockState(pos.above()).is(BlockTags.RAILS)
		? super.getBlockExplosionResistance(ex, getter, pos, state, fluidState, val)
		: 0.0F;
    }

    @Override
    public boolean shouldBlockExplode(Explosion ex, BlockGetter getter, BlockPos pos, BlockState state, float val) {
	return !isPrimed() || !state.is(BlockTags.RAILS) && !getter.getBlockState(pos.above()).is(BlockTags.RAILS)
		&& super.shouldBlockExplode(ex, getter, pos, state, val);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
	super.addAdditionalSaveData(output);
	output.putInt("Fuse", fuse);
	if (ownerUUID != null) {
	    // Volt's putUUID writes a four element int array rather than the int list that
	    // UUIDUtil.CODEC produces. putIntArray keeps that exact shape so owners stored
	    // before the upgrade still resolve.
	    output.putIntArray("Owner", UUIDUtil.uuidToIntArray(ownerUUID));
	}
	output.storeNullable("type", Identifier.CODEC, blastId);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
	super.readAdditionalSaveData(input);
	fuse = input.getIntOr("Fuse", 0);
	int[] owner = input.getIntArray("Owner").filter(data -> data.length == 4).orElse(null);
	if (owner != null) {
	    ownerUUID = UUIDUtil.uuidFromIntArray(owner);
	    cachedOwner = null;
	}
	blastId = input.read("type", Identifier.CODEC).orElse(blastId);
    }
}
