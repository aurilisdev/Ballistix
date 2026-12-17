package ballistix.common.item;

import ballistix.Ballistix;
import ballistix.common.world.TrackerSecurityData;
import ballistix.prefab.utils.BallistixTextUtils;
import ballistix.registers.BallistixCreativeTabs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import voltaic.prefab.item.ElectricItemProperties;
import voltaic.prefab.item.ItemElectric;
import voltaic.prefab.utilities.object.TransferPack;

@EventBusSubscriber(modid = Ballistix.ID)
public class ItemScanner extends ItemElectric {

    public static final double USAGE = 150.0;

    public ItemScanner(Identifier id) {
	super((ElectricItemProperties) new ElectricItemProperties().capacity(1666666.66667)
		.receive(TransferPack.joulesVoltage(1666666.66667 / (120.0 * 20.0), 120))
		.extract(TransferPack.joulesVoltage(1666666.66667 / (120.0 * 20.0), 120)).stacksTo(1)
		.setId(ResourceKey.create(Registries.ITEM, id)), BallistixCreativeTabs.MAIN, item -> Items.AIR);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {

	ItemStack stack = player.getItemInHand(hand);

	InteractionResult result = scanEntity(stack, player, player);

	return result;
    }

    public InteractionResult scanEntity(ItemStack stack, Player player, LivingEntity target) {

	if (getJoulesStored(stack) < USAGE) {
	    return InteractionResult.PASS;
	}

	if (player.level() instanceof ServerLevel serverLevel) {

	    var server = serverLevel.getServer();
	    if (server == null)
		return InteractionResult.PASS;
	    TrackerSecurityData.get(server).incrementRevision(target.getUUID());

	    extractPower(stack, USAGE, false);

	    // MC 26.1 removed Player#displayClientMessage; the action-bar variant is gone.
	    player.sendSystemMessage(BallistixTextUtils
		    .chatMessage("scanner.cleared", target.getName().copy().withStyle(ChatFormatting.YELLOW))
		    .withStyle(ChatFormatting.WHITE));
	}

	return player.level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {

	Player player = event.getEntity();
	ItemStack stack = player.getItemInHand(event.getHand());

	if (!(stack.getItem() instanceof ItemScanner scanner) || !(event.getTarget() instanceof LivingEntity target)) {
	    return;
	}

	InteractionResult result = scanner.scanEntity(stack, player, target);

	if (result.consumesAction()) {
	    event.setCancellationResult(result);
	    event.setCanceled(true);
	}
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
	return !oldStack.is(newStack.getItem());
    }
}
