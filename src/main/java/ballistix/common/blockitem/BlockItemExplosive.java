package ballistix.common.blockitem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import ballistix.api.blast.IBlast;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.entity.EntityExplosive;
import ballistix.prefab.utils.BallistixTextUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import voltaic.common.blockitem.BlockItemDescriptable;

public class BlockItemExplosive extends BlockItemDescriptable {

    private final IBlast blast;

    public BlockItemExplosive(IBlast blast, Block block, Properties properties, Holder<CreativeModeTab> creativeTab) {
	super(block, properties, creativeTab);
	this.blast = blast;
	if (blast != SubtypeBlast.landmine) {
	    DispenserBlock.registerBehavior(this, DISPENSER_BEHAVIOR);
	}
    }

    /*
     * 1.21.5 deleted Block#appendHoverText, so the tier line that BlockExplosive
     * used to contribute through BlockItem's delegation is added here instead.
     * Volt's base buffers its own lines, and 1.21.4 emitted the block's line before
     * them, so they are replayed after it to keep the order players see unchanged.
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
	    Consumer<Component> tooltipAdder, TooltipFlag flagIn) {

	List<Component> base = new ArrayList<>();
	super.appendHoverText(stack, context, display, base::add, flagIn);

	if (blast.tier() >= 0) {
	    tooltipAdder.accept(BallistixTextUtils
		    .tooltip("explosive.tier", Component.literal(blast.tier() + "").withStyle(ChatFormatting.GRAY))
		    .withStyle(ChatFormatting.DARK_GRAY));
	}

	base.forEach(tooltipAdder::accept);
    }

    public static final DispenseItemBehavior DISPENSER_BEHAVIOR = new DispenseItemBehavior() {
	@Override
	public ItemStack dispense(BlockSource source, ItemStack item) {

	    Level level = source.level();
	    Direction direction = source.state().getValue(DispenserBlock.FACING);
	    BlockPos pos = source.pos().relative(direction);

	    if (item.getItem() instanceof BlockItemExplosive explosive && !source.level().isClientSide()) {

		EntityExplosive explosiveEntity = new EntityExplosive(level, pos.getX() + 0.5D, pos.getY(),
			pos.getZ() + 0.5D, null);
		explosiveEntity.setBlastType(explosive.blast);
		level.addFreshEntity(explosiveEntity);
		level.playSound((Player) null, explosiveEntity.getX(), explosiveEntity.getY(), explosiveEntity.getZ(),
			SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);

	    }
	    item.shrink(1);
	    return item;
	}

    };

}
