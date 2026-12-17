package ballistix.prefab.screen;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import voltaic.api.screen.IScreenWrapper;
import voltaic.api.screen.ITexture;
import voltaic.prefab.screen.component.ScreenComponentGeneric;
import voltaic.prefab.screen.component.editbox.ScreenComponentEditBox;
import voltaic.prefab.utilities.math.Color;

public class ScreenComponentWhitelistedPlayer extends ScreenComponentGeneric {

    private @Nullable String playerName;

    public ScreenComponentWhitelistedPlayer(int x, int y, int width, int height) {
	super(x, y, width, height);
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	if (!isVisible()) {
	    return;
	}

	IScreenWrapper pGui = gui;
	if (pGui == null) {
	    return;
	}

	ITexture texture = RadarTextures.FREQUENCY;

	ScreenComponentEditBox.drawExpandedBox(graphics, texture.getLocation(), xLocation + guiWidth,
		yLocation + guiHeight, width, height);

	String name = playerName;
	if (name == null) {
	    return;
	}

	graphics.text(pGui.getFontRenderer(), Component.literal(name), guiWidth + xLocation + 5,
		guiHeight + yLocation + 5, Color.WHITE.color(), false);

    }

    public void setFrequency(@Nullable String name) {
	playerName = name;
    }

    public @Nullable String getName() {
	return playerName;
    }

}
