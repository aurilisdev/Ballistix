package ballistix.prefab.screen;

import org.jspecify.annotations.Nullable;

import ballistix.common.block.subtype.SubtypeBallistixMachine;
import ballistix.common.inventory.container.ContainerESMTower;
import ballistix.common.tile.TileESMTower;
import ballistix.registers.BallistixItems;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import voltaic.api.screen.ITexture;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.screen.component.ScreenComponentGeneric;
import voltaic.prefab.screen.component.editbox.ScreenComponentEditBox;
import voltaic.prefab.utilities.math.Color;

public class ScreenComponentFireControlRadar extends ScreenComponentGeneric {

    private @Nullable BlockPos pos;

    public ScreenComponentFireControlRadar(int x, int y, int width, int height) {
	super(x, y, width, height);
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {

	if (!isVisible()) {
	    return;
	}
	GenericScreen<ContainerESMTower> screen = (GenericScreen<ContainerESMTower>) gui;

	if (screen == null) {
	    return;
	}

	TileESMTower tile = screen.getMenu().getSafeHost().orElse(null);

	if (tile == null) {
	    return;
	}

	ITexture texture = RadarTextures.FREQUENCY;

	ScreenComponentEditBox.drawExpandedBox(graphics, texture.getLocation(), xLocation + guiWidth,
		yLocation + guiHeight, width, height);

	BlockPos currentPos = pos;
	if (currentPos == null) {
	    return;
	}

	graphics.item(
		new ItemStack(BallistixItems.ITEMS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.firecontrolradar)),
		guiWidth + xLocation + 2, guiHeight + yLocation + 4);

	Font font = screen.getFontRenderer();

	Component text = Component.literal(currentPos.toShortString());

	int x = xLocation + 20;
	int y = yLocation + 8;

	int maxWidth = width - x - 2;

	int width = font.width(text);

	float scale = 1.0F;

	if (width > maxWidth) {
	    scale = (float) maxWidth / (float) width;
	    y += (int) ((font.lineHeight - font.lineHeight * scale) / 2.0F);
	}

	graphics.pose().pushMatrix();

	graphics.pose().translate(guiWidth + x, guiHeight + y);

	graphics.pose().scale(scale, scale);

	graphics.text(font, text, 0, 0, Color.TEXT_GRAY.color(), false);

	graphics.pose().popMatrix();

    }

    public void setBlockPos(@Nullable BlockPos pos) {
	this.pos = pos;
    }

}
