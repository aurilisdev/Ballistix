package ballistix.client.render.tile;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.client.BallistixClientRegister;
import ballistix.common.tile.radar.TileFireControlRadar;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import voltaic.client.render.AbstractTileRenderer;
import voltaic.client.render.GeometryBufferSource;
import voltaic.prefab.utilities.RenderingUtils;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderFireControlRadar extends AbstractTileRenderer<TileFireControlRadar> {

    public RenderFireControlRadar(BlockEntityRendererProvider.Context context) {
	super(context);
    }

    @Override
    public void render(TileFireControlRadar tileEntityIn, float partialTicks, PoseStack matrixStackIn,
	    GeometryBufferSource bufferIn, int combinedLightIn, int combinedOverlayIn, Vec3 cameraPos) {

	Level level = tileEntityIn.getLevel();
	if (level == null)
	    return;

	BlockStateModelPart radardish = BallistixClientRegister
		.standaloneModel(BallistixClientRegister.MODEL_FIRECONTROLRADARDISH);

	float partial = (float) (partialTicks * tileEntityIn.clientRotationSpeed);

	double yRot = tileEntityIn.clientRotation + partial;

	Direction facing = tileEntityIn.getFacing();

	if (facing == Direction.EAST || facing == Direction.WEST) {
	    yRot += facing.toYRot();
	} else if (facing == Direction.SOUTH) {
	    yRot -= 180.0;
	}

	matrixStackIn.translate(7.75 / 16.0, 11.0 / 16.0, 7.75 / 16.0);
	matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotQuaternionDeg(0, (float) -yRot, 0)));
	// matrixStackIn.mulPose(new Quaternion(0,(float)
	// ((tileEntityIn.savedTickRotation + partial)), 0, true));
	RenderingUtils.renderModel(radardish, ChunkSectionLayer.SOLID, matrixStackIn, bufferIn, 0, 0);
    }
}
