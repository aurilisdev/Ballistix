package ballistix.client.render.tile;

import org.jetbrains.annotations.NotNull;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.client.BallistixClientRegister;
import ballistix.common.tile.TileESMTower;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import voltaic.client.render.AbstractTileRenderer;
import voltaic.prefab.utilities.RenderingUtils;

public class RenderESMTower extends AbstractTileRenderer<TileESMTower> {

    public RenderESMTower(BlockEntityRendererProvider.Context context) {
	super(context);
    }

    @Override
    public void render(@NotNull TileESMTower tileEntityIn, float partialTicks, PoseStack matrixStackIn,
	    MultiBufferSource bufferIn, int combinedLightIn, int combinedOverlayIn, Vec3 cameraPos) {

	matrixStackIn.pushPose();

	matrixStackIn.translate(0.5, 1.5, 0.5);

	RenderingUtils.renderModel(BallistixClientRegister.standaloneModel(BallistixClientRegister.MODEL_ESMTOWER),
		ChunkSectionLayer.SOLID, matrixStackIn, bufferIn, combinedLightIn, combinedOverlayIn);

	matrixStackIn.popPose();

    }

    @Override
    public AABB getRenderBoundingBox(TileESMTower blockEntity) {
	return super.getRenderBoundingBox(blockEntity).inflate(0, 2, 0);
    }
}
