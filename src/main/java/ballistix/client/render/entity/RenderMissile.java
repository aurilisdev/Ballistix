package ballistix.client.render.entity;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.client.BallistixClientRegister;
import ballistix.client.render.RecordedBuffers;
import ballistix.common.entity.EntityMissile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderMissile extends EntityRenderer<EntityMissile, RenderMissile.RenderMissileState> {

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderMissileState extends EntityRenderState {
	public @Nullable EntityMissile entity;
	public float entityYaw;
    }

    public RenderMissile(Context renderManagerIn) {
	super(renderManagerIn);
	shadowRadius = 0.15F;
	shadowStrength = 0.75F;
    }

    @Override
    public RenderMissileState createRenderState() {
	return new RenderMissileState();
    }

    @Override
    public void extractRenderState(@SuppressWarnings("null")     EntityMissile entity, @SuppressWarnings("null")     RenderMissileState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
	// what the 1.21.1 dispatcher used to hand in as the entityYaw argument
	state.entityYaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
    }

    @Override
    public void submit(@SuppressWarnings("null")     RenderMissileState state, PoseStack matrixStackIn, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	EntityMissile entity = state.entity;
	if (entity == null)
	    return;
	float entityYaw = state.entityYaw;
	float partialTicks = state.partialTick;

	int type = entity.missileType;
	// MC 26.1: tesselateBlock takes a BlockAndTintGetter, which only ClientLevel
	// implements; an entity's level on the client is always one.
	ClientLevel world = (ClientLevel) entity.level();

	// matrixStackIn.mulPose(new Quaternion(new Vector3f(0, 1, 0), entity.getYRot()
	// + 90.0F, true));
	// matrixStackIn.mulPose(new Quaternion(new Vector3f(0, 0, 1), 90 -
	// entity.getXRot(), true));

	if (type < 1) {
	    return;
	}

	matrixStackIn.pushPose();

	float pitch = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());

	matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(entityYaw + 90.0F, MathUtils.YP)));

	matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(90.0F - pitch, MathUtils.ZP)));

	BlockStateModelPart model = null;
	if (type == 1) {

	    model = Minecraft.getInstance().getModelManager()
		    .getStandaloneModel(BallistixClientRegister.MODEL_MISSILETIER1);
	    matrixStackIn.translate(0, 0.82, 0);
	    matrixStackIn.scale(1f, 0.75f, 1f);

	} else if (type == 2) {

	    model = Minecraft.getInstance().getModelManager()
		    .getStandaloneModel(BallistixClientRegister.MODEL_MISSILETIER2);
	    matrixStackIn.translate(0, 1.05f, 0);
	    matrixStackIn.scale(1f, 1f, 1f);

	} else if (type == 3) {

	    model = Minecraft.getInstance().getModelManager()
		    .getStandaloneModel(BallistixClientRegister.MODEL_MISSILETIER3);
	    matrixStackIn.translate(0, 1.05f, 0);
	    matrixStackIn.scale(1f, 1.25f, 1f);

	} else if (type == 4) {

	    model = Minecraft.getInstance().getModelManager()
		    .getStandaloneModel(BallistixClientRegister.MODEL_MISSILECLUSTER);
	    matrixStackIn.translate(0, 1.05f, 0);
	    matrixStackIn.scale(1f, 1.25f, 1f);

	} else if (type == 5) {
	    model = BallistixClientRegister.standaloneModel(BallistixClientRegister.MODEL_MISSILECLUSTERSHARD);
	    matrixStackIn.translate(0, 0.82, 0);
	    matrixStackIn.scale(1f, 0.75f, 1f);
	}

	if (model != null) {
	    RecordedBuffers buffers = new RecordedBuffers();
	    RenderType missileType = RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS);
	    // MC 26.1: BlockRenderDispatcher#tesselateWithoutAO is gone; vanilla's
	    // ModelBlockRenderer with ambient occlusion disabled reproduces it (same choice
	    // Electrodynamics' RenderConnectBlock makes).
	    ModelBlockRenderer tesselator = new ModelBlockRenderer(false, false,
		    Minecraft.getInstance().getBlockColors());
	    // MC 26.1: tesselateBlock consumes a BlockStateModel; vanilla's public
	    // SingleVariant wraps a single baked part, the same shape Voltaic's
	    // RenderingUtils seam uses for standalone models.
	    tesselator.tesselateBlock(
		    (x, y, z, quad, instance) -> buffers.getBuffer(missileType).putBakedQuad(matrixStackIn.last(), quad,
			    instance),
		    0.0F, 0.0F, 0.0F, world, entity.blockPosition(), Blocks.AIR.defaultBlockState(),
		    new SingleVariant(model), 0L);
	    buffers.submit(collector, matrixStackIn);
	}

	matrixStackIn.popPose();
    }

    @Override
    public boolean shouldRender(@SuppressWarnings("null")     EntityMissile livingEntityIn, Frustum camera, double camX, double camY, double camZ,
	    float partialTicks) {
	return true;
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone; missile models are
    // tesselated directly
    // from the model manager and bind no atlas texture of their own.
}
