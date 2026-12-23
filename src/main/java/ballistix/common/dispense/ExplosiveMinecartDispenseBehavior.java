package ballistix.common.dispense;

import com.mojang.serialization.MapCodec;

import ballistix.common.entity.EntityMinecart;
import ballistix.common.item.ItemMinecart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

/**
 * MC 26.4: replaces the old DefaultDispenseItemBehavior anonymous class. The
 * drop fallback is kept by returning failure() on a non-rail target, which lets
 * the next behavior in the item's dispense list run -
 * BallistixDispenseBehaviors lists DropItemDispenseBehavior right after this
 * one. The old playSound(levelEvent 1000) override matches the interface
 * default success sound, so it is not repeated here.
 */
public class ExplosiveMinecartDispenseBehavior implements DispenseBehavior {

    public static final ExplosiveMinecartDispenseBehavior INSTANCE = new ExplosiveMinecartDispenseBehavior();
    public static final MapCodec<ExplosiveMinecartDispenseBehavior> MAP_CODEC = MapCodec.unit(INSTANCE);

    private ExplosiveMinecartDispenseBehavior() {
    }

    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
	Direction direction = source.state().getValue(DispenserBlock.FACING);
	Level level = source.level();
	double d0 = source.pos().getX() + direction.getStepX() * 1.125D;
	double d1 = Math.floor(source.pos().getY()) + direction.getStepY();
	double d2 = source.pos().getZ() + direction.getStepZ() * 1.125D;
	BlockPos blockpos = source.pos().relative(direction);
	BlockState blockstate = level.getBlockState(blockpos);
	RailShape railshape = getRailShape(blockstate, level, blockpos);
	double d3;
	if (blockstate.is(BlockTags.RAILS)) {
	    if (railshape.isSlope()) {
		d3 = 0.6D;
	    } else {
		d3 = 0.1D;
	    }
	} else {
	    if (!blockstate.isAir() || !level.getBlockState(blockpos.below()).is(BlockTags.RAILS)) {
		return DispenseResult.failure();
	    }

	    BlockState blockstate1 = level.getBlockState(blockpos.below());
	    RailShape railshape1 = getRailShape(blockstate1, level, blockpos.below());
	    if (direction != Direction.DOWN && railshape1.isSlope()) {
		d3 = -0.4D;
	    } else {
		d3 = -0.9D;
	    }
	}

	EntityMinecart cart = new EntityMinecart(level, null);
	cart.setPos(d0, d1 + d3, d2);
	if (stack.has(DataComponents.CUSTOM_NAME)) {
	    cart.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
	}
	cart.setExplosiveType(((ItemMinecart) stack.getItem()).blast());
	level.addFreshEntity(cart);
	stack.shrink(1);
	return DispenseResult.success(stack);
    }

    // MC 26.4 Neo: the rail shape lookup takes the level context now, same as
    // BaseRailBlock itself.
    private static RailShape getRailShape(BlockState state, Level level, BlockPos pos) {
	return state.getBlock() instanceof BaseRailBlock rail ? rail.getRailShape(state, level, pos, null)
		: RailShape.NORTH_SOUTH;
    }

    @Override
    public MapCodec<ExplosiveMinecartDispenseBehavior> codec() {
	return MAP_CODEC;
    }

}