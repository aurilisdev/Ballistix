package ballistix.prefab.screen;

import java.util.List;

import ballistix.client.screen.ScreenFireControlRadar;
import ballistix.common.settings.BallistixConfig;
import ballistix.common.tile.radar.TileFireControlRadar;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import voltaic.api.screen.IScreenWrapper;
import voltaic.prefab.screen.component.ScreenComponentGeneric;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.type.ComponentTickable;
import voltaic.prefab.utilities.math.Color;

public class ScreenComponentRadarGrid extends ScreenComponentGeneric {

    private static final Color RADAR_BLACK = new Color(0, 0, 0, 255);
    private static final Color RADAR_GRID_GREEN = new Color(19, 125, 62, 255);
    private static final Color RADAR_PULSE_GREEN = new Color(38, 253, 9, 255);

    public ScreenComponentRadarGrid(int x, int y, int width, int height) {
	super(x, y, width, height);
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {

	int x = xLocation + guiWidth;
	int y = yLocation + guiHeight;

	IScreenWrapper pGui = gui;
	if (pGui == null || !(pGui instanceof ScreenFireControlRadar)) {
	    return;
	}

	TileFireControlRadar tile = ((ScreenFireControlRadar) pGui).getMenu().getSafeHost().orElse(null);

	if (tile == null) {
	    return;
	}

	// BG

	graphics.fill(x, y, x + width, y + height, RADAR_BLACK.color());

	// GRID

	int gridWidth = 12;

	for (int i = 1; i < 10; i++) {

	    graphics.fill(x + 1, y + gridWidth * i, x + width - 1, y + 1 + gridWidth * i, RADAR_GRID_GREEN.color());

	}

	for (int i = 1; i < 10; i++) {

	    graphics.fill(x + +gridWidth * i, y + 1, x + 1 + gridWidth * i, y + height - 1, RADAR_GRID_GREEN.color());

	}

	if (!tile.running.getValue()) {

	    // OUTLINE

	    graphics.fill(x - 3, y - 3, x + 1, y + height + 3, Color.TEXT_GRAY.color());

	    graphics.fill(x + width - 1, y - 3, x + width + 3, y + height + 3, Color.TEXT_GRAY.color());

	    graphics.fill(x, y - 3, x + width, y + 1, Color.TEXT_GRAY.color());

	    graphics.fill(x, y + height - 1, x + width, y + height + 3, Color.TEXT_GRAY.color());

	    return;

	}

	float center = (width - 2) / 2.0F + 1.0F;

	java.util.Optional<ComponentTickable> tickableOpt = tile
		.<ComponentTickable>getComponent(IComponentType.Tickable);
	if (tickableOpt.isEmpty()) {
	    return;
	}
	ComponentTickable tickable = tickableOpt.get();
	float ratio = (float) (tickable.getTicks() % TileFireControlRadar.PULSE_TIME_TICKS)
		/ (float) TileFireControlRadar.PULSE_TIME_TICKS;

	float theta = ratio * 360.0F;

	// LINE

	float quad = theta % 90.0F;

	if (quad > 45.0F) {
	    quad = 90 - quad;
	}

	float angleRad = (float) (quad / 180.0F * Math.PI);

	float leg = (float) Math.abs(Math.tan(angleRad)) * center;

	float hyp = (float) Math.sqrt(leg * leg + center * center);

	float extra = hyp - center;

	graphics.pose().pushMatrix();

	// Rotating about the pivot in 3D (translate + quaternion about Z +
	// translate-back) collapses to a
	// 2D rotateAbout now that GuiGraphicsExtractor exposes an
	// org.joml.Matrix3x2fStack
	// instead of a PoseStack.
	graphics.pose().rotateAbout((float) (theta / 180.0F * Math.PI), x + center, y + center);

	graphics.fill((int) Math.floor(x + 1 - extra - 2), (int) Math.floor(y + center - 1),
		(int) Math.ceil(x + center), (int) Math.ceil(y + center + 1), RADAR_PULSE_GREEN.color());

	graphics.pose().popMatrix();

	// OUTLINE

	graphics.fill(x - 3, y - 3, x + 1, y + height + 3, Color.TEXT_GRAY.color());

	graphics.fill(x + width - 1, y - 3, x + width + 3, y + height + 3, Color.TEXT_GRAY.color());

	graphics.fill(x, y - 3, x + width, y + 1, Color.TEXT_GRAY.color());

	graphics.fill(x, y + height - 1, x + width, y + height + 3, Color.TEXT_GRAY.color());

	graphics.fill((int) Math.floor(x + center - 1), (int) Math.floor(y + center - 1),
		(int) Math.ceil(x + center + 1), (int) Math.ceil(y + center + 1), Color.JEI_TEXT_GRAY.color());

	// DOTS

	List<BlockPos> missiles = tile.trackedMissilePositions.getValue();

	if (missiles.isEmpty()) {
	    return;
	}

	for (int i = 0; i < missiles.size(); i++) {
	    BlockPos pos = missiles.get(i);

	    float deltaX = (pos.getX() - tile.getBlockPos().getX())
		    / (2.0f * BallistixConfig.INSTANCE.FIRE_CONTROL_RADAR_RANGE.get()) * width;

	    float deltaZ = (pos.getZ() - tile.getBlockPos().getZ())
		    / (2.0f * BallistixConfig.INSTANCE.FIRE_CONTROL_RADAR_RANGE.get()) * width;

	    double angleRads = Math.atan2(deltaZ, deltaX);

	    float dotTheta = (float) (angleRads / Math.PI * 180.0) + 180.0F;

	    int alpha = (int) ((dotTheta + 360.0F - theta) / 360.0F * 255.0F);

	    int colour = i == 0 ? new Color(255, 0, 0, alpha).color() : new Color(255, 255, 0, alpha).color();

	    int dotX = Math.round(x + center + deltaX);
	    int dotY = Math.round(y + center + deltaZ);

	    graphics.fill(dotX, dotY, dotX + 1, dotY + 1, colour);
	}
    }
}
