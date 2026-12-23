package ballistix.client.render.entity;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import ballistix.client.BallistixClientRegister;
import ballistix.client.render.RecordedBuffers;
import ballistix.common.entity.EntityShrapnel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import voltaic.prefab.utilities.math.Color;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderShrapnel extends EntityRenderer<EntityShrapnel, RenderShrapnel.RenderShrapnelState> {

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderShrapnelState extends EntityRenderState {
	public @Nullable EntityShrapnel entity;
    }

    public RenderShrapnel(Context renderManagerIn) {
	super(renderManagerIn);
	shadowRadius = 0.1F;
    }

    @Override
    public RenderShrapnelState createRenderState() {
	return new RenderShrapnelState();
    }

    @Override
    public void extractRenderState(@SuppressWarnings("null")     EntityShrapnel entity, @SuppressWarnings("null")     RenderShrapnelState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
    }

    @Override
    public void submit(@SuppressWarnings("null")     RenderShrapnelState state, PoseStack stack, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	EntityShrapnel entityShrapnel = state.entity;
	if (entityShrapnel == null)
	    return;
	float partialticks = state.partialTick;
	stack.pushPose();
	stack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(
		Mth.lerp(partialticks, entityShrapnel.yRotO, entityShrapnel.getYRot()) - 90.0F, MathUtils.YP)));
	stack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(
		Mth.lerp(partialticks, entityShrapnel.xRotO, entityShrapnel.getXRot()), MathUtils.ZP)));
	stack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(45.0F, MathUtils.XP)));
	// stack.mulPose(Vector3f.YP.rotationDegrees(Mth.lerp(partialticks,
	// entityShrapnel.yRotO, entityShrapnel.getYRot()) - 90.0F));
	// stack.mulPose(Vector3f.ZP.rotationDegrees(Mth.lerp(partialticks,
	// entityShrapnel.xRotO, entityShrapnel.getXRot())));
	// stack.mulPose(new Matrix4f().set(Vector3f.XP.rotationDegrees(45.0F)));
	stack.scale(0.05625F, 0.05625F, 0.05625F);
	stack.translate(-4.0D, 0.0D, 0.0D);
	RecordedBuffers buffers = new RecordedBuffers();
	int light = state.lightCoords;
	VertexConsumer vertexconsumer = buffers
		.getBuffer(RenderTypes.entityCutout(BallistixClientRegister.TEXTURE_SHRAPNEL));
	PoseStack.Pose pose = stack.last();
	Matrix4f matrix4f = pose.pose();
	vertex(matrix4f, pose, vertexconsumer, -7, -2, -2, 0.0F, 0.15625F, -1, 0, 0, light);
	vertex(matrix4f, pose, vertexconsumer, -7, -2, 2, 0.15625F, 0.15625F, -1, 0, 0, light);
	vertex(matrix4f, pose, vertexconsumer, -7, 2, 2, 0.15625F, 0.3125F, -1, 0, 0, light);
	vertex(matrix4f, pose, vertexconsumer, -7, 2, -2, 0.0F, 0.3125F, -1, 0, 0, light);
	vertex(matrix4f, pose, vertexconsumer, -7, 2, -2, 0.0F, 0.15625F, 1, 0, 0, light);
	vertex(matrix4f, pose, vertexconsumer, -7, 2, 2, 0.15625F, 0.15625F, 1, 0, 0, light);
	vertex(matrix4f, pose, vertexconsumer, -7, -2, 2, 0.15625F, 0.3125F, 1, 0, 0, light);
	vertex(matrix4f, pose, vertexconsumer, -7, -2, -2, 0.0F, 0.3125F, 1, 0, 0, light);
	for (int j = 0; j < 4; ++j) {
	    stack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(90.0F, MathUtils.XP)));
	    // stack.mulPose(new Matrix4f().set(Vector3f.XP.rotationDegrees(90.0F)));
	    vertex(matrix4f, pose, vertexconsumer, -8, -2, 0, 0.0F, 0.0F, 0, 1, 0, light);
	    vertex(matrix4f, pose, vertexconsumer, 8, -2, 0, 0.5F, 0.0F, 0, 1, 0, light);
	    vertex(matrix4f, pose, vertexconsumer, 8, 2, 0, 0.5F, 0.15625F, 0, 1, 0, light);
	    vertex(matrix4f, pose, vertexconsumer, -8, 2, 0, 0.0F, 0.15625F, 0, 1, 0, light);
	}

	buffers.submit(collector, stack);
	stack.popPose();
	super.submit(state, stack, collector, camera);
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone; the shrapnel sprite is now
    // referenced
    // directly where the render type is built.
    public void vertex(Matrix4f matrix, PoseStack.Pose pose, VertexConsumer consumer, int pOffsetX, int pOffsetY,
	    int pOffsetZ, float pTextureX, float pTextureY, int pNormalX, int ny, int nx, int pPackedLight) {
	consumer.addVertex(matrix, pOffsetX, pOffsetY, pOffsetZ).setColor(Color.WHITE.color())
		.setUv(pTextureX, pTextureY).setOverlay(OverlayTexture.NO_OVERLAY).setLight(pPackedLight)
		.setNormal(pose, pNormalX, nx, ny);
    }
}
