package ballistix.client.render.entity;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.client.BallistixClientRegister;
import ballistix.common.entity.EntitySAM;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderSAM extends EntityRenderer<EntitySAM, RenderSAM.RenderSAMState> {

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderSAMState extends EntityRenderState {
	public EntitySAM entity;
	public float entityYaw;
    }

    public RenderSAM(EntityRendererProvider.Context context) {
	super(context);
    }

    @Override
    public RenderSAMState createRenderState() {
	return new RenderSAMState();
    }

    @Override
    public void extractRenderState(EntitySAM entity, RenderSAMState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
	// what the 1.21.1 dispatcher used to hand in as the entityYaw argument
	state.entityYaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
    }

    @Override
    public void submit(RenderSAMState state, PoseStack matrixStackIn, SubmitNodeCollector collector, CameraRenderState camera) {
	EntitySAM entity = state.entity;
	float entityYaw = state.entityYaw;
	float partialTicks = state.partialTick;

	Level world = entity.level();

	if (entity.getDeltaMovement().length() <= 0) {
	    return;
	}

	matrixStackIn.pushPose();

	float pitch = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());

	matrixStackIn.mulPose(MathUtils.rotVectorQuaternionDeg(entityYaw + 90.0F, MathUtils.YP));

	matrixStackIn.mulPose(MathUtils.rotVectorQuaternionDeg(90.0F - pitch, MathUtils.ZP));

	BlockModelPart model;
	if (entity.variant == 0) {
	    model = Minecraft.getInstance().getModelManager()
		    .getStandaloneModel(BallistixClientRegister.MODEL_AAMISSILE);

	} else {
	    model = Minecraft.getInstance().getModelManager()
		    .getStandaloneModel(BallistixClientRegister.MODEL_AAMISSILE_MK2);

	    matrixStackIn.translate(0, 1.05f, 0);
	    matrixStackIn.scale(1f, 1f, 1f);

	}
	MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
	RenderType samType = RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS);
	Minecraft.getInstance().getBlockRenderer().getModelRenderer().tesselateWithoutAO(world, List.of(model),
		Blocks.AIR.defaultBlockState(), entity.blockPosition(), matrixStackIn,
		buffers.getBuffer(samType), false, 0);
	buffers.endBatch(samType);

	matrixStackIn.popPose();

    }

    @Override
    public boolean shouldRender(EntitySAM livingEntityIn, Frustum camera, double camX, double camY, double camZ) {
	return true;
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone; SAM models are tesselated
    // directly from
    // the model manager and bind no atlas texture of their own.
}
