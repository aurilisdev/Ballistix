package ballistix.common.block;

import org.jspecify.annotations.Nullable;

import ballistix.api.blast.IBlast;
import ballistix.common.entity.EntityExplosive;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import voltaic.common.block.states.VoltaicBlockStates;

public class BlockExplosive extends Block {

    public final IBlast explosive;

    public BlockExplosive(IBlast explosive, Identifier id) {
	super(Properties.ofFullCopy(Blocks.TNT).setId(ResourceKey.create(Registries.BLOCK, id)).instabreak()
		.sound(BlockSoundSets.GRASS).noOcclusion().isRedstoneConductor((a, b, c) -> false));
	this.explosive = explosive;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
	if (state.hasProperty(VoltaicBlockStates.FACING)) {
	    return explosive.getShape().getShape(state.getValue(VoltaicBlockStates.FACING));
	}
	return explosive.getShape().getShape(Direction.UP);
    }

    /*
     * 1.21.5 dropped this hook from Block; it now lives on NeoForge's
     * IBlockExtension and returns whether the block was successfully ignited, which
     * decides if a dispenser's flint and steel is damaged. The explosion behaviour
     * is unchanged.
     */
    @Override
    public boolean onCaughtFire(BlockState state, Level world, BlockPos pos, @Nullable Direction face,
	    @Nullable LivingEntity igniter, ItemStack ignitionItem) {
	explode(world, pos, explosive, igniter);
	return true;
    }

    @Override
    public void onPlace(BlockState state, Level worldIn, BlockPos pos, BlockState oldState, boolean isMoving) {
	if (!oldState.is(state.getBlock()) && worldIn.hasNeighborSignal(pos)) {
	    onCaughtFire(state, worldIn, pos, null, null, ItemStack.EMPTY);
	    worldIn.removeBlock(pos, false);
	}
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity ent,
	    InsideBlockEffectApplier effectApplier, boolean intersects) {
	super.entityInside(state, level, pos, ent, effectApplier, intersects);
	explosive.onEntityInside(state, level, pos, ent);
    }

    @Override
    public void neighborChanged(BlockState state, Level worldIn, BlockPos pos, Block blockIn,
	    @Nullable Orientation fromPos, boolean isMoving) {
	if (worldIn.hasNeighborSignal(pos)) {
	    onCaughtFire(state, worldIn, pos, null, null, ItemStack.EMPTY);
	    worldIn.removeBlock(pos, false);
	}

    }

    @Override
    public void wasExploded(ServerLevel worldIn, BlockPos pos, Explosion explosionIn) {
	if (!worldIn.isClientSide()) {
	    Entity owner = explosionIn.getIndirectSourceEntity();
	    if (owner == null) {
		owner = explosionIn.getDirectSourceEntity();
	    }
	    if (owner instanceof TraceableEntity trace) {
		owner = trace.getOwner();
	    }
	    explode(worldIn, pos, explosive, owner);
	}
    }

    public static void explode(Level worldIn, BlockPos pos, IBlast explosive, @Nullable Entity owner) {
	if (!worldIn.isClientSide()) {
	    EntityExplosive explosiveEntity = new EntityExplosive(worldIn, pos.getX() + 0.5D, pos.getY(),
		    pos.getZ() + 0.5D, owner);
	    explosiveEntity.setBlastType(explosive);
	    worldIn.addFreshEntity(explosiveEntity);
	    worldIn.playSound((Player) null, explosiveEntity.getX(), explosiveEntity.getY(), explosiveEntity.getZ(),
		    SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
	}
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
	    InteractionHand hand, BlockHitResult hitResult) {
	ItemStack itemstack = player.getItemInHand(hand);
	Item item = itemstack.getItem();
	if (item != Items.FLINT_AND_STEEL && item != Items.FIRE_CHARGE) {
	    return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
	}
	onCaughtFire(state, level, pos, hitResult.getDirection(), player, itemstack);
	level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
	if (!player.isCreative() && !level.isClientSide()) {
	    if (item == Items.FLINT_AND_STEEL) {
		itemstack.hurtAndBreak(1, player,
			hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
	    } else {
		itemstack.shrink(1);
	    }
	}
	return (level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME);
    }

    @Override
    public void onProjectileHit(Level worldIn, BlockState state, BlockHitResult hit, Projectile projectile) {
	if (!worldIn.isClientSide()) {
	    Entity entity = projectile.getOwner();
	    if (projectile.isOnFire()) {
		BlockPos blockpos = hit.getBlockPos();
		onCaughtFire(state, worldIn, blockpos, null, entity instanceof LivingEntity l ? l : null,
			ItemStack.EMPTY);
		worldIn.removeBlock(blockpos, false);
	    }
	}
    }

    @Override
    public boolean dropFromExplosion(Explosion explosionIn) {
	return false;
    }

    /*
     * 1.21.5 deleted Block#appendHoverText, and with it the BlockItem delegation
     * that used to show this line. The tier text moved to
     * BlockItemExplosive#appendHoverText so the tooltip is unchanged.
     */
}
