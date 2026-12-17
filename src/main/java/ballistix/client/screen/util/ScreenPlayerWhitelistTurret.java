package ballistix.client.screen.util;

import com.mojang.blaze3d.platform.InputConstants;

import ballistix.common.tile.turret.GenericTileTurret;
import ballistix.prefab.screen.WrapperPlayerWhitelistTurret;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import voltaic.prefab.inventory.container.types.GenericContainerBlockEntity;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.screen.component.types.ScreenComponentSimpleLabel;
import voltaic.prefab.screen.component.types.ScreenComponentVerticalSlider;
import voltaic.prefab.screen.component.utils.AbstractScreenComponentInfo;

public abstract class ScreenPlayerWhitelistTurret<T extends GenericContainerBlockEntity<? extends GenericTileTurret>>
	extends GenericScreen<T> {

    public final ScreenComponentVerticalSlider whitelistSlider;
    public final WrapperPlayerWhitelistTurret whitelistWrapper;

    public ScreenPlayerWhitelistTurret(T container, Inventory inv, Component title) {
	this(container, inv, title, 176, 166);
    }

    // MC 26.1: imageWidth/imageHeight are final ctor parameters of
    // AbstractContainerScreen, so subclasses that grow the panel must pass the
    // resulting size here instead of assigning the fields afterwards.
    protected ScreenPlayerWhitelistTurret(T container, Inventory inv, Component title, int imageWidth,
	    int imageHeight) {
	this(container, inv, title, imageWidth, imageHeight, AbstractScreenComponentInfo.SIZE + 2);
    }

    protected ScreenPlayerWhitelistTurret(T container, Inventory inv, Component title, int imageWidth,
	    int imageHeight, int whitelistY) {
	super(container, inv, title, imageWidth, imageHeight);
	whitelistWrapper = new WrapperPlayerWhitelistTurret(this, -AbstractScreenComponentInfo.SIZE + 1,
		whitelistY, 0, 0);
	whitelistSlider = new ScreenComponentVerticalSlider(11, 80, 75)
		.setClickConsumer(whitelistWrapper.getSliderClickedConsumer())
		.setDragConsumer(whitelistWrapper.getSliderDraggedConsumer());
	addComponent(whitelistSlider);
	whitelistSlider.setVisible(false);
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
	if (scrollY > 0) {
	    whitelistWrapper.handleMouseScroll(-1);
	} else if (scrollY < 0) {
	    whitelistWrapper.handleMouseScroll(1);
	}
	return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
	if (whitelistSlider.isVisible()) {
	    whitelistSlider.mouseClicked(event, doubleClick);
	}
	return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
	if (whitelistSlider.isVisible()) {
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
	if (minecraft.options.keyInventory.isActiveAndMatches(mouseKey) && whitelistWrapper.addEditBox.isVisible()
		&& whitelistWrapper.addEditBox.isFocused()) {
	    return false;
	}
	return super.keyPressed(event);
    }

}
