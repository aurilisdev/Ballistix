package ballistix.common.item;

import java.util.function.Consumer;

import ballistix.api.silo.ILauncherControlPanel;
import ballistix.common.tile.turret.antimissile.util.TileTurretAntimissile;
import ballistix.prefab.utils.BallistixTextUtils;
import ballistix.registers.BallistixCreativeTabs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import voltaic.api.multiblock.subnodebased.TileMultiSubnode;
import voltaic.prefab.item.ElectricItemProperties;
import voltaic.prefab.item.ItemElectric;
import voltaic.prefab.utilities.math.MathUtils;
import voltaic.prefab.utilities.object.Location;
import voltaic.prefab.utilities.object.TransferPack;
import voltaic.registers.VoltaicDataComponentTypes;

public class ItemRadarGun extends ItemElectric {

    public static final double USAGE = 150.0;

    public ItemRadarGun(Identifier id) {
	super((ElectricItemProperties) new ElectricItemProperties().capacity(1666666.66667)
		.receive(TransferPack.joulesVoltage(1666666.66667 / (120.0 * 20.0), 120))
		.extract(TransferPack.joulesVoltage(1666666.66667 / (120.0 * 20.0), 120)).stacksTo(1)
		.setId(ResourceKey.create(Registries.ITEM, id)), BallistixCreativeTabs.MAIN, item -> Items.AIR);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
	BlockPos pos = stack.get(VoltaicDataComponentTypes.BLOCK_POS);
	if (pos == null) {
	    return super.onItemUseFirst(stack, context);
	}
	BlockEntity tile = context.getLevel().getBlockEntity(context.getClickedPos());

	Player player = context.getPlayer();
	if (player == null) {
	    return super.onItemUseFirst(stack, context);
	}
	if (tile instanceof ILauncherControlPanel silo) {
	    silo.setTargetFromDesignator(pos);

	    // MC 26.1 removed Player#displayClientMessage; the action-bar variant is gone.
	    player.sendSystemMessage(BallistixTextUtils.chatMessage("radargun.inserted", pos.toShortString()));
	    return InteractionResult.FAIL;
	} else if (tile instanceof TileTurretAntimissile turret) {
	    if (turret.bindFireControlRadar(pos)) {
		// MC 26.1 removed Player#displayClientMessage; the action-bar variant is gone.
		player.sendSystemMessage(BallistixTextUtils.chatMessage("radargun.turretsucess"));
	    } else {
		player.sendSystemMessage(BallistixTextUtils.chatMessage("radargun.turrettoofar"));
	    }
	}

	return super.onItemUseFirst(stack, context);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
	return super.useOn(context);
    }

    @Override
    public InteractionResult use(Level worldIn, Player playerIn, InteractionHand handIn) {

	if (worldIn.isClientSide()) {
	    return super.use(worldIn, playerIn, handIn);
	}

	Location trace = MathUtils.getRaytracedBlock(playerIn);

	if (trace == null) {
	    return super.use(worldIn, playerIn, handIn);
	}

	ItemStack radarGun = playerIn.getItemInHand(handIn);

	if (getJoulesStored(radarGun) < USAGE) {
	    return super.use(worldIn, playerIn, handIn);
	}

	// prevents using the radar gun on missile silo from overriding the stored
	// coords

	BlockEntity tile = trace.getTile(playerIn.level());

	boolean isLauncherControlPanel = tile instanceof ILauncherControlPanel;

	if (!isLauncherControlPanel && tile instanceof TileMultiSubnode subnode) {
	    Level subnodeLevel = subnode.getLevel();

	    isLauncherControlPanel = subnodeLevel != null
		    && subnodeLevel.getBlockEntity(subnode.parentPos.getValue()) instanceof ILauncherControlPanel;
	}

	if (isLauncherControlPanel || trace.getTile(worldIn) instanceof TileTurretAntimissile)
	    return super.use(worldIn, playerIn, handIn);

	radarGun.set(VoltaicDataComponentTypes.BLOCK_POS, trace.toBlockPos());

	extractPower(radarGun, USAGE, false);

	return super.use(worldIn, playerIn, handIn);
    }

    // 1.21.5 ticks items on the logical server only, so the raytrace message that
    // used to be shown
    // while holding this item moved to BallistixClientEvents#tickHeldItemMessages.

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
	    Consumer<Component> tooltipAdder, TooltipFlag flagIn) {
	super.appendHoverText(stack, context, display, tooltipAdder, flagIn);
	BlockPos pos = stack.get(VoltaicDataComponentTypes.BLOCK_POS);
	if (pos != null) {
	    tooltipAdder.accept(
		    BallistixTextUtils.tooltip("radargun.pos", pos.toShortString()).withStyle(ChatFormatting.GRAY));
	} else {
	    tooltipAdder.accept(BallistixTextUtils.tooltip("radargun.notag").withStyle(ChatFormatting.GRAY));
	}
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
	return !oldStack.is(newStack.getItem());
    }
}
