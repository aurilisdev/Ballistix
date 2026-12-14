package ballistix.client.render.tile;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.api.silo.ILauncherPlatform;
import ballistix.client.BallistixClientRegister;
import ballistix.common.item.ItemMissile;
import ballistix.registers.BallistixItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import voltaic.client.render.AbstractTileRenderer;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.type.ComponentInventory;

public class RenderLauncherPlatform<T extends GenericTile & ILauncherPlatform> extends AbstractTileRenderer<T> {

    public RenderLauncherPlatform(BlockEntityRendererProvider.Context context) {
	super(context);
    }

    @Override
    public void render(T tileEntityIn, float partialTicks, PoseStack matrixStackIn, MultiBufferSource bufferIn,
	    int combinedLightIn, int combinedOverlayIn, Vec3 cameraPos) {

	// level may be null in some contexts; guard against NPE
	var level = tileEntityIn.getLevel();
	if (level == null) {
	    return;
	}

	ItemStack stack = tileEntityIn.<ComponentInventory>getComponent(IComponentType.Inventory)
		.map(inv -> inv.getItem(0)).orElse(ItemStack.EMPTY);

	if (stack.isEmpty()) {
	    return;
	}

	if (stack.getItem() instanceof ItemMissile missile) {

	    matrixStackIn.pushPose();

	    BlockModelPart model;

	    if (missile.missile.ordinal() == 0) {

		model = Minecraft.getInstance().getModelManager()
			.getStandaloneModel(BallistixClientRegister.MODEL_MISSILETIER1);
		matrixStackIn.translate(0.5f, 0.87, 0.5f);
		matrixStackIn.scale(1f, 0.75f, 1f);

	    } else if (missile.missile.ordinal() == 1) {

		model = Minecraft.getInstance().getModelManager()
			.getStandaloneModel(BallistixClientRegister.MODEL_MISSILETIER2);
		matrixStackIn.translate(0.5f, 1.1f, 0.5f);
		matrixStackIn.scale(1f, 1f, 1f);

	    } else {
		if (missile.missile.ordinal() == 2) {

		    model = BallistixClientRegister.standaloneModel(BallistixClientRegister.MODEL_MISSILETIER3);

		} else {
		    model = BallistixClientRegister.standaloneModel(BallistixClientRegister.MODEL_MISSILECLUSTER);
		}
		matrixStackIn.translate(0.5f, 1.1f, 0.5f);
		matrixStackIn.scale(1f, 1.25f, 1f);
	    }

	    Minecraft.getInstance().getBlockRenderer().getModelRenderer().tesselateBlock(level, List.of(model),
		    tileEntityIn.getBlockState(), tileEntityIn.getBlockPos(), matrixStackIn,
		    bufferIn.getBuffer(Sheets.solidBlockSheet()), false, 0);

	    matrixStackIn.popPose();

	} else if (stack.is(BallistixItems.ITEM_AAMISSILEMK2)) {

	    matrixStackIn.pushPose();

	    BlockModelPart model = BallistixClientRegister.standaloneModel(BallistixClientRegister.MODEL_AAMISSILE_MK2);

	    matrixStackIn.translate(0.5f, 1F, 0.5f);
	    // matrixStackIn.scale(1.5f, 2.5f, 1.5f);

	    Minecraft.getInstance().getBlockRenderer().getModelRenderer().tesselateBlock(level, List.of(model),
		    tileEntityIn.getBlockState(), tileEntityIn.getBlockPos(), matrixStackIn,
		    bufferIn.getBuffer(Sheets.solidBlockSheet()), false, 0);

	    matrixStackIn.popPose();

	}

    }

    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
	return super.getRenderBoundingBox(blockEntity).inflate(10);
    }
}
