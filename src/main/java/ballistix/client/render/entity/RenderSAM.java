package ballistix.client.render.entity;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.client.BallistixClientRegister;
import ballistix.client.render.RecordedBuffers;
import ballistix.common.entity.EntitySAM;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderSAM extends EntityRenderer<EntitySAM, RenderSAM.RenderSAMState> {

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderSAMState extends EntityRenderState {
	public @Nullable EntitySAM entity;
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
    public void extractRenderState(@SuppressWarnings("null")     EntitySAM entity, @SuppressWarnings("null")     RenderSAMState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
	// what the 1.21.1 dispatcher used to hand in as the entityYaw argument
	state.entityYaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
    }

    @Override
    public void submit(@SuppressWarnings("null")     RenderSAMState state, PoseStack matrixStackIn, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	EntitySAM entity = state.entity;
	if (entity == null)
	    return;
	float entityYaw = state.entityYaw;
	float partialTicks = state.partialTick;

	// MC 26.1: tesselateBlock takes a BlockAndTintGetter, which only ClientLevel
	// implements; an entity's level on the client is always one.
	ClientLevel world = (ClientLevel) entity.level();

	if (entity.getDeltaMovement().length() <= 0) {
	    return;
	}

	matrixStackIn.pushPose();

	float pitch = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());

	matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(entityYaw + 90.0F, MathUtils.YP)));

	matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(90.0F - pitch, MathUtils.ZP)));

	BlockStateModelPart model;
	if (entity.variant == 0) {
	    model = Minecraft.getInstance().getModelManager()
		    .getStandaloneModel(BallistixClientRegister.MODEL_AAMISSILE);

	} else {
	    model = Minecraft.getInstance().getModelManager()
		    .getStandaloneModel(BallistixClientRegister.MODEL_AAMISSILE_MK2);

	    matrixStackIn.translate(0, 1.05f, 0);
	    matrixStackIn.scale(1f, 1f, 1f);

	}
	if (model == null) {
	    matrixStackIn.popPose();
	    return;
	}
	RecordedBuffers buffers = new RecordedBuffers();
	RenderType samType = RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS);
	// MC 26.1: BlockRenderDispatcher#tesselateWithoutAO is gone; vanilla's
	// ModelBlockRenderer with ambient occlusion disabled reproduces it (same choice
	// Electrodynamics' RenderConnectBlock makes).
	ModelBlockRenderer tesselator = new ModelBlockRenderer(false, false, Minecraft.getInstance().getBlockColors());
	// MC 26.1: tesselateBlock consumes a BlockStateModel; vanilla's public
	// SingleVariant wraps a single baked part, the same shape Voltaic's
	// RenderingUtils seam uses for standalone models.
	tesselator.tesselateBlock(
		(x, y, z, quad, instance) -> buffers.getBuffer(samType).putBakedQuad(matrixStackIn.last(), quad,
			instance),
		0.0F, 0.0F, 0.0F, world, entity.blockPosition(), Blocks.AIR.defaultBlockState(),
		new SingleVariant(model), 0L);
	buffers.submit(collector, matrixStackIn);

	matrixStackIn.popPose();

    }

    @Override
    public boolean shouldRender(@SuppressWarnings("null")     EntitySAM livingEntityIn, Frustum camera, double camX, double camY, double camZ,
	    float partialTicks) {
	return true;
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone; SAM models are tesselated
    // directly from
    // the model manager and bind no atlas texture of their own.
}
