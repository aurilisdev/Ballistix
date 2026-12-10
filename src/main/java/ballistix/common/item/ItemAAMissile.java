package ballistix.common.item;

import java.util.function.Consumer;
import java.util.function.Supplier;

import ballistix.prefab.utils.BallistixTextUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import voltaic.api.electricity.formatting.ChatFormatter;
import voltaic.api.electricity.formatting.DisplayUnits;
import voltaic.common.item.ItemVoltaic;

public class ItemAAMissile extends ItemVoltaic {
    private final Supplier<Double> accuracy;

    public ItemAAMissile(Properties properties, Holder<CreativeModeTab> creativeTab, Supplier<Double> accuracy) {
	super(properties, creativeTab);
	this.accuracy = accuracy;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
	    Consumer<Component> tooltipAdder, TooltipFlag flagIn) {
	super.appendHoverText(stack, context, display, tooltipAdder, flagIn);
	tooltipAdder.accept(BallistixTextUtils.tooltip("aamissile.hitrate", ChatFormatter
		.getChatDisplayShort(accuracy.get() * 100.0, DisplayUnits.PERCENTAGE).withStyle(ChatFormatting.GRAY))
		.withStyle(ChatFormatting.DARK_GRAY));
    }

}
