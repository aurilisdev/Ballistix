package ballistix.common.dispense;

import com.mojang.serialization.MapCodec;

import ballistix.common.blockitem.BlockItemExplosive;
import ballistix.common.entity.EntityExplosive;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * MC 26.4: dispenser behaviors are stateless singletons registered through the
 * datapack-synced DISPENSE_BEHAVIOR registries and bound to items via
 * Item.Properties#dispensed - the old DispenserBlock.registerBehavior(Item,
 * DispenseItemBehavior) hook is gone. The per-item blast is recovered from the
 * dispensed stack exactly like the old shared behavior did. Note that droppers
 * now always run the fixed DROPPER list, so this behavior is dispenser-only by
 * design.
 */
public class ExplosiveBlockDispenseBehavior implements DispenseBehavior {

    public static final ExplosiveBlockDispenseBehavior INSTANCE = new ExplosiveBlockDispenseBehavior();
    public static final MapCodec<ExplosiveBlockDispenseBehavior> MAP_CODEC = MapCodec.unit(INSTANCE);

    private ExplosiveBlockDispenseBehavior() {
    }

    @Override
    public DispenseResult execute(BlockSource source, ItemStack item) {

	Level level = source.level();
	Direction direction = source.state().getValue(DispenserBlock.FACING);
	BlockPos pos = source.pos().relative(direction);

	if (item.getItem() instanceof BlockItemExplosive explosive && !source.level().isClientSide()) {

	    EntityExplosive explosiveEntity = new EntityExplosive(level, pos.getX() + 0.5D, pos.getY(),
		    pos.getZ() + 0.5D, null);
	    explosiveEntity.setBlastType(explosive.blast());
	    level.addFreshEntity(explosiveEntity);
	    level.playSound((Player) null, explosiveEntity.getX(), explosiveEntity.getY(), explosiveEntity.getZ(),
		    SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);

	}
	item.shrink(1);
	return DispenseResult.success(item);
    }

    @Override
    public MapCodec<ExplosiveBlockDispenseBehavior> codec() {
	return MAP_CODEC;
    }

}