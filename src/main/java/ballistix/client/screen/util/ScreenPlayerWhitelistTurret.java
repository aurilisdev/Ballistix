package ballistix.client.screen.util;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

import ballistix.common.tile.turret.GenericTileTurret;
import ballistix.prefab.screen.WrapperPlayerWhitelistTurret;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import voltaic.prefab.inventory.container.types.GenericContainerBlockEntity;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.screen.component.types.ScreenComponentSimpleLabel;
import voltaic.prefab.screen.component.types.ScreenComponentVerticalSlider;

public abstract class ScreenPlayerWhitelistTurret<T extends GenericContainerBlockEntity<? extends GenericTileTurret>>
	extends GenericScreen<T> {

    public ScreenComponentVerticalSlider whitelistSlider;
    public WrapperPlayerWhitelistTurret whitelistWrapper;

    public ScreenPlayerWhitelistTurret(T container, Inventory inv, Component title) {
	super(container, inv, title);
    }

    public abstract void updateVisibility(boolean show);

    @Override
    protected void initializeComponents() {
	super.initializeComponents();

	ScreenComponentSimpleLabel pPlayerInvLabel = playerInvLabel;
	if (pPlayerInvLabel == null) {
	    return;
	}
	pPlayerInvLabel.setVisible(false);
    }

    @Override
    protected void containerTick() {
	super.containerTick();
	whitelistWrapper.tick();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
	if (whitelistWrapper != null) {
	    if (scrollY > 0) {
		// scroll up
		whitelistWrapper.handleMouseScroll(-1);
	    } else if (scrollY < 0) {
		// scroll down
		whitelistWrapper.handleMouseScroll(1);
	    }
	}
	return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
	if (whitelistSlider != null && whitelistSlider.isVisible()) {
	    whitelistSlider.mouseClicked(event, doubleClick);
	}
	return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
	if (whitelistSlider != null && whitelistSlider.isVisible()) {
	    whitelistSlider.mouseReleased(event);
	}
	return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
	if (whitelistSlider.isVisible()) {
	    return whitelistSlider.mouseDragged(event, dragX, dragY);
	}
	return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
	InputConstants.Key mouseKey = InputConstants.getKey(event);
	Minecraft minecraft = this.minecraft;
	if (minecraft != null) {
	    if (minecraft.options.keyInventory.isActiveAndMatches(mouseKey) && whitelistWrapper.addEditBox.isVisible()
		    && whitelistWrapper.addEditBox.isFocused()) {
		return false;
	    }
	}
	return super.keyPressed(event);
    }

}
