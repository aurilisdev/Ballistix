package ballistix.client.render.entity;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;

import ballistix.api.blast.IBlast;
import ballistix.client.render.RecordedBuffers;
import ballistix.common.entity.EntityExplosive;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import voltaic.client.render.GeometryBufferSource;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderExplosive extends EntityRenderer<EntityExplosive, RenderExplosive.RenderExplosiveState> {

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderExplosiveState extends EntityRenderState {
	public @Nullable EntityExplosive entity;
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
    public void extractRenderState(@SuppressWarnings("null")     EntityExplosive entity, @SuppressWarnings("null")     RenderExplosiveState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
    }

    @Override
    public void submit(@SuppressWarnings("null")     RenderExplosiveState state, PoseStack matrixStackIn, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	EntityExplosive entityIn = state.entity;
	if (entityIn == null)
	    return;
	float partialTicks = state.partialTick;
	IBlast blast = entityIn.getBlastType();
	if (blast != null) {
	    matrixStackIn.pushPose();
	    matrixStackIn.translate(0.0D, 0.5D, 0.0D);
	    if (entityIn.fuse - partialTicks + 1.0F < 10.0F) {
		float f = 1.0F - (entityIn.fuse - partialTicks + 1.0F) / 10.0F;
		f = Math.clamp(f, 0.0F, 1.0F);
		f = f * f;
		f = f * f;
		float f1 = 1.0F + f * 0.3F;
		matrixStackIn.scale(f1, f1, f1);
	    }

	    matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(-90.0F, MathUtils.YP)));
	    // matrixStackIn.mulPose(new
	    // Matrix4f().set(Vector3f.YP.rotationDegrees(-90.0F)));
	    matrixStackIn.translate(-0.5D, -0.5D, 0.5D);
	    matrixStackIn.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(90.0F, MathUtils.YP)));
	    // matrixStackIn.mulPose(new
	    // Matrix4f().set(Vector3f.YP.rotationDegrees(90.0F)));
	    RecordedBuffers buffers = new RecordedBuffers();
	    renderTntFlash(blast.getExplosiveBlock().get().defaultBlockState(), matrixStackIn, buffers,
		    state.lightCoords, entityIn.fuse / 5 % 2 == 0);
	    buffers.submit(collector, matrixStackIn);
	    matrixStackIn.popPose();
	}
	super.submit(state, matrixStackIn, collector, camera);
    }

    public static void renderTntFlash(BlockState blockStateIn, PoseStack matrixStackIn,
	    GeometryBufferSource renderTypeBuffer, int combinedLight, boolean doFullBright) {
	// MC 26.1: BlockRenderDispatcher#renderSingleBlock is gone; the state's baked
	// BlockStateModel is tessellated with vanilla's ModelBlockRenderer (same seam
	// Electrodynamics' RenderConnectBlock uses). The old combinedLight/overlay
	// arguments
	// no longer reach the tesselator - lighting is baked into the quads, and
	// standalone
	// model geometry carries no light at all. The 1.21.1 full-bright flicker
	// therefore
	// now multiplies white into every vertex on lit frames; unlit frames keep the
	// model's own texture colours, which reads as the same pulse.
	ClientLevel level = Minecraft.getInstance().level;
	if (level == null)
	    return;

	BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(blockStateIn);
	ModelBlockRenderer tesselator = new ModelBlockRenderer(true, false, Minecraft.getInstance().getBlockColors());
	QuadInstance instance = new QuadInstance();
	if (doFullBright) {
	    instance.setColor(0xFFFFFFFF);
	}
	tesselator.tesselateBlock(
		(x, y, z, quad, quadInstance) -> renderTypeBuffer.getBuffer(RenderTypes.translucentMovingBlock())
			.putBakedQuad(matrixStackIn.last(), quad, doFullBright ? instance : quadInstance),
		0.0F, 0.0F, 0.0F, level, BlockPos.ZERO, blockStateIn, model, blockStateIn.getSeed(BlockPos.ZERO));
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone. Explosives are drawn from
    // their block
    // model via renderTntFlash, so the block atlas it used to report was never
    // bound here.
}
