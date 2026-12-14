package ballistix.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.api.blast.IBlast;
import ballistix.common.entity.EntityExplosive;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderExplosive extends EntityRenderer<EntityExplosive, RenderExplosive.RenderExplosiveState> {

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderExplosiveState extends EntityRenderState {
	public EntityExplosive entity;
    }

    public RenderExplosive(Context renderManagerIn) {
	super(renderManagerIn);
	shadowRadius = 0.5F;
    }

    @Override
    public RenderExplosiveState createRenderState() {
	return new RenderExplosiveState();
    }

    @Override
    public void extractRenderState(EntityExplosive entity, RenderExplosiveState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
    }

    @Override
    public void submit(RenderExplosiveState state, PoseStack matrixStackIn, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	EntityExplosive entityIn = state.entity;
	float partialTicks = state.partialTick;
	IBlast blast = entityIn.getBlastType();
	if (blast != null) {
	    matrixStackIn.pushPose();
	    matrixStackIn.translate(0.0D, 0.5D, 0.0D);
	    if (entityIn.fuse - partialTicks + 1.0F < 10.0F) {
		float f = 1.0F - (entityIn.fuse - partialTicks + 1.0F) / 10.0F;
		f = Mth.clamp(f, 0.0F, 1.0F);
		f = f * f;
		f = f * f;
		float f1 = 1.0F + f * 0.3F;
		matrixStackIn.scale(f1, f1, f1);
	    }

	    matrixStackIn.mulPose(MathUtils.rotVectorQuaternionDeg(-90.0F, MathUtils.YP));
	    // matrixStackIn.mulPose(Vector3f.YP.rotationDegrees(-90.0F));
	    matrixStackIn.translate(-0.5D, -0.5D, 0.5D);
	    matrixStackIn.mulPose(MathUtils.rotVectorQuaternionDeg(90.0F, MathUtils.YP));
	    // matrixStackIn.mulPose(Vector3f.YP.rotationDegrees(90.0F));
	    MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
	    renderTntFlash(blast.getExplosiveBlock().get().defaultBlockState(), matrixStackIn, buffers, state.lightCoords,
		    entityIn.fuse / 5 % 2 == 0);
	    buffers.endBatch();
	    matrixStackIn.popPose();
	}
	super.submit(state, matrixStackIn, collector, camera);
    }

    public static void renderTntFlash(BlockState blockStateIn, PoseStack matrixStackIn,
	    MultiBufferSource renderTypeBuffer, int combinedLight, boolean doFullBright) {
	int i;
	if (doFullBright) {
	    i = OverlayTexture.pack(OverlayTexture.u(1.0F), 10);
	} else {
	    i = OverlayTexture.NO_OVERLAY;
	}

	Minecraft.getInstance().getBlockRenderer().renderSingleBlock(blockStateIn, matrixStackIn, renderTypeBuffer,
		combinedLight, i);
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone. Explosives are drawn from
    // their block
    // model via renderTntFlash, so the block atlas it used to report was never
    // bound here.
}
