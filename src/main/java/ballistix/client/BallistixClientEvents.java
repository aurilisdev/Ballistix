package ballistix.client;

import java.util.ArrayList;
import java.util.List;

import ballistix.api.silo.ILauncherControlPanel;
import ballistix.client.event.HandlerDetectorLines;
import ballistix.common.item.ItemLaserDesignator;
import ballistix.common.item.ItemRadarGun;
import ballistix.prefab.utils.BallistixTextUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import voltaic.client.event.AbstractLevelStageHandler;
import voltaic.prefab.utilities.math.MathUtils;
import voltaic.prefab.utilities.object.Location;

@EventBusSubscriber(value = Dist.CLIENT)
public class BallistixClientEvents {

    private static final List<AbstractLevelStageHandler> LEVEL_STAGE_RENDER_HANDLERS = new ArrayList<>();

    public static void init() {
	LEVEL_STAGE_RENDER_HANDLERS.add(HandlerDetectorLines.INSTANCE);
    }

    /*
     * 1.21.8: RenderLevelStageEvent became abstract, lost getStage() and the Stage
     * enum, and every render stage is now its own event subclass. Stage gating
     * therefore moved from shouldRender(Stage) into per-subclass subscription:
     * HandlerDetectorLines used to filter on AFTER_TRIPWIRE_BLOCKS, so it is
     * invoked from that subclass only. Same pattern as Electrodynamics and
     * Nuclear-Science client events. See PORTING_NOTES_1.21.8.md.
     */
    @SubscribeEvent
    public static void handleRenderAfterTripwireBlocks(RenderLevelStageEvent.AfterTripwireBlocks event) {
	LEVEL_STAGE_RENDER_HANDLERS.forEach(handler -> {
	    if (handler.shouldRender()) {
		// TODO(1.21.8-open-question): RenderLevelStageEvent.getProjectionMatrix() was
		// removed in 1.21.8; only
		// getModelViewMatrix() remains on the event. HandlerDetectorLines draws line
		// boxes through the event
		// PoseStack and does not consume this matrix, so the substitution is expected
		// to preserve behaviour, but
		// visual parity is unverified (a fresh world has no detector lines to exercise
		// it).
		handler.render(event.getCamera(), event.getFrustum(), event.getLevelRenderer(), event.getPoseStack(),
			event.getModelViewMatrix(), Minecraft.getInstance(), event.getRenderTick(),
			event.getPartialTick());
	    }
	});
    }

    /*
     * 1.21.5 ticks items on the logical server only, so ItemLaserDesignator and
     * ItemRadarGun no longer receive a client-side inventoryTick. Reproduce their
     * held-item raytrace message here instead, paused-gated exactly like vanilla
     * client entity ticking is.
     */
    @SubscribeEvent
    public static void tickHeldItemMessages(ClientTickEvent.Post event) {
	Minecraft minecraft = Minecraft.getInstance();
	Player player = minecraft.player;
	if (player == null || minecraft.isPaused()) {
	    return;
	}

	ItemStack held = player.getMainHandItem();
	if (!(held.getItem() instanceof ItemLaserDesignator) && !(held.getItem() instanceof ItemRadarGun)) {
	    return;
	}

	Location trace = MathUtils.getRaytracedBlock(player);
	if (trace == null) {
	    return;
	}

	if (held.getItem() instanceof ItemRadarGun
		&& player.level().getBlockEntity(trace.toBlockPos()) instanceof ILauncherControlPanel) {
	    return;
	}

	player.displayClientMessage(BallistixTextUtils.chatMessage("radargun.text", trace.toBlockPos().toShortString()),
		true);
    }

    @SubscribeEvent
    public static void wipeRenderHashes(ClientPlayerNetworkEvent.LoggingOut event) {
	Player player = event.getPlayer();
	if (player != null) {
	    LEVEL_STAGE_RENDER_HANDLERS.forEach(AbstractLevelStageHandler::clear);
	}
    }

}
