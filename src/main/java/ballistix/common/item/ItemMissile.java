package ballistix.common.item;

import java.util.List;
import java.util.function.Consumer;

import ballistix.common.block.subtype.SubtypeMissile;
import ballistix.prefab.utils.BallistixTextUtils;
import ballistix.registers.BallistixCreativeTabs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import voltaic.common.item.ItemVoltaic;

public class ItemMissile extends ItemVoltaic {

    public final SubtypeMissile missile;

    public ItemMissile(SubtypeMissile missile, ResourceLocation id) {
	super(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)), BallistixCreativeTabs.MAIN);
	this.missile = missile;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
	    Consumer<Component> tooltipAdder, TooltipFlag tooltipFlag) {
	super.appendHoverText(stack, context, display, tooltipAdder, tooltipFlag);
	if (missile != SubtypeMissile.clustershard) {
	    tooltipAdder.accept(BallistixTextUtils
		    .tooltip("missile.maxbombtier",
			    Component.literal("" + missile.tier()).withStyle(ChatFormatting.GRAY))
		    .withStyle(ChatFormatting.DARK_GRAY));
	    tooltipAdder.accept(BallistixTextUtils
		    .tooltip("missile.range", Component.literal("" + missile.range()).withStyle(ChatFormatting.GRAY))
		    .withStyle(ChatFormatting.DARK_GRAY));
	}
    }

    @Override
    public void addCreativeModeItems(CreativeModeTab tab, List<ItemStack> items) {
	if (missile != SubtypeMissile.clustershard) {
	    super.addCreativeModeItems(tab, items);
	}
    }
}
