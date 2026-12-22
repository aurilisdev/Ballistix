package ballistix.client.render.tile;

import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.client.BallistixClientRegister;
import ballistix.common.tile.turret.antimissile.TileTurretCIWS;
import ballistix.common.tile.turret.antimissile.TileTurretSAM;
import voltaic.client.render.GeometryBufferSource;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import voltaic.client.render.AbstractTileRenderer;
import voltaic.prefab.utilities.RenderingUtils;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderCIWSTurret extends AbstractTileRenderer<TileTurretCIWS> {
    public RenderCIWSTurret(BlockEntityRendererProvider.Context context) {
	super(context);
    }

    @Override
    public void render(TileTurretCIWS tileEntityIn, float partialTicks, PoseStack matrixStackIn,
	    GeometryBufferSource bufferIn, int combinedLightIn, int combinedOverlayIn, Vec3 cameraPos) {

	Level level = tileEntityIn.getLevel();
	if (level == null)
	    return;

	BlockStateModelPart model = BallistixClientRegister
		.standaloneModel(BallistixClientRegister.MODEL_CIWSTURRET_BALLJOINT);

	Vec3 rotVec = tileEntityIn.turretRotation.getValue();

	double yRot = TileTurretSAM.getXZAngleRadians(rotVec) / Math.PI * 180.0;

	double yAng = Math.asin(rotVec.y);

	float elevRot = (float) (yAng / Math.PI * 180.0F);

	matrixStackIn.pushPose();
	// matrixStackIn.translate(7.75 / 16.0, 11.0 / 16.0, 7.75 / 16.0);
	matrixStackIn.translate(0.5, 0.5, 0.5);
	matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotQuaternionDeg(0, (float) -yRot, 0)));
	matrixStackIn.translate(-0.5, -0.5, -0.5);

	// matrixStackIn.mulPose(new Quaternion(0,(float)
	// ((tileEntityIn.savedTickRotation + partial)), 0, true));
	RenderingUtils.renderModel(model, ChunkSectionLayer.SOLID, matrixStackIn, bufferIn, 0, 0);

	matrixStackIn.popPose();

	matrixStackIn.pushPose();

	matrixStackIn.translate(0.5, 0.8125, 0.5);
	matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotQuaternionDeg(0, (float) -yRot, elevRot)));
	matrixStackIn.translate(-0.5, -0.8125, -0.5);

	model = BallistixClientRegister.standaloneModel(BallistixClientRegister.MODEL_CIWSTURRET_HEAD);

	RenderingUtils.renderModel(model, ChunkSectionLayer.SOLID, matrixStackIn, bufferIn, 0, 0);

	matrixStackIn.popPose();

	matrixStackIn.pushPose();

	float rotation = tileEntityIn.firing.getValue() ? System.currentTimeMillis() % 100L / 100.0F * 360.0F : 0.0F;

	// matrixStackIn.translate(0.5, 0.84375, 0.5);

	// matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotQuaternionDeg(rotation, 0, 0)));

	// matrixStackIn.translate(-0.5, -0.84375, -0.5);

	matrixStackIn.translate(0.5, 0.84375, 0.5);
	matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotQuaternionDeg(0, (float) -yRot, elevRot)));
	matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotQuaternionDeg(rotation, 0, 0)));
	matrixStackIn.translate(-0.5, -0.84375, -0.5);

	model = BallistixClientRegister.standaloneModel(BallistixClientRegister.MODEL_CIWSTURRET_BARREL);

	RenderingUtils.renderModel(model, ChunkSectionLayer.SOLID, matrixStackIn, bufferIn, 0, 0);

	matrixStackIn.popPose();

    }

    @Override
    public AABB getRenderBoundingBox(TileTurretCIWS blockEntity) {
	return super.getRenderBoundingBox(blockEntity).inflate(3);
    }
}
