package ballistix.client;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.api.silo.ILauncherControlPanel;
import ballistix.client.event.HandlerDetectorLines;
import ballistix.common.item.ItemLaserDesignator;
import ballistix.common.item.ItemRadarGun;
import ballistix.prefab.utils.BallistixTextUtils;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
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
    // MC 26.1: the AFTER_TRIPWIRE_BLOCKS stage was dropped;
    // AfterTranslucentParticles is
    // the next stage after translucent blocks (same substitution as
    // Electrodynamics).
    @SubscribeEvent
    public static void handleRenderAfterTripwireBlocks(RenderLevelStageEvent.AfterTranslucentParticles event) {
	// MC 1.21.11 removed getCamera/getFrustum/getRenderTick/getPartialTick from
	// RenderLevelStageEvent. The camera comes from the game renderer; the culling
	// frustum
	// is rebuilt with vanilla's view-rotation matrix and the render state's actual
	// frame
	// projection matrix (GameRenderer#getProjectionMatrix is gone in MC 26.1), so
	// no
	// options-FOV widening is required. The render tick passes world game time and
	// the
	// delta tracker the frame tracker; no current handler reads either. Same
	// pattern as
	// ElectrodynamicsClientEvents.
	PoseStack poseStack = event.getPoseStack();
	Minecraft minecraft = Minecraft.getInstance();
	// MC 26.2: GameRenderer#getMainCamera is now mainCamera.
	Camera camera = minecraft.gameRenderer.mainCamera();
	Frustum frustum = new Frustum(new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf())),
		new Matrix4f(event.getLevelRenderState().cameraRenderState.projectionMatrix));
	Vec3 cameraPosition = camera.position();
	frustum.prepare(cameraPosition.x, cameraPosition.y, cameraPosition.z);
	int renderTick = (int) event.getLevelRenderState().gameTime;
	LEVEL_STAGE_RENDER_HANDLERS.forEach(handler -> {
	    if (handler.shouldRender()) {
		// MC 26.1: getModelViewMatrix() returns the immutable Matrix4fc; the handler
		// contract takes a mutable Matrix4f, so copy the snapshot.
		handler.render(camera, frustum, event.getLevelRenderer(), poseStack,
			new Matrix4f(event.getModelViewMatrix()), minecraft, renderTick, minecraft.getDeltaTracker());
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

	// MC 26.4: show the held-item coordinates as an overlay.
	player.sendOverlayMessage(BallistixTextUtils.chatMessage("radargun.text", trace.toBlockPos().toShortString()));
    }

    @SubscribeEvent
    public static void wipeRenderHashes(ClientPlayerNetworkEvent.LoggingOut event) {
	Player player = event.getPlayer();
	if (player != null) {
	    LEVEL_STAGE_RENDER_HANDLERS.forEach(AbstractLevelStageHandler::clear);
	}
    }

}
