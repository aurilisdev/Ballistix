package ballistix.client.render.entity;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.common.entity.EntityBallistixFallingBlock;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

public class RenderBallistixFallingBlock extends
	EntityRenderer<EntityBallistixFallingBlock, RenderBallistixFallingBlock.RenderBallistixFallingBlockState> {

    private final BlockRenderDispatcher dispatcher;

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderBallistixFallingBlockState extends EntityRenderState {
	public EntityBallistixFallingBlock entity;
    }

    public RenderBallistixFallingBlock(EntityRendererProvider.Context context) {
	super(context);
	shadowRadius = 0.5F;
	dispatcher = context.getBlockRenderDispatcher();
    }

    @Override
    public RenderBallistixFallingBlockState createRenderState() {
	return new RenderBallistixFallingBlockState();
    }

    @Override
    public void extractRenderState(EntityBallistixFallingBlock entity, RenderBallistixFallingBlockState state,
	    float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
    }

    @Override
    public void submit(RenderBallistixFallingBlockState state, PoseStack poseStack, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	EntityBallistixFallingBlock entity = state.entity;
	BlockState blockstate = entity.getBlockState();
	if (blockstate.getRenderShape() == RenderShape.MODEL) {
	    Level level = entity.level();
	    if (blockstate != level.getBlockState(entity.blockPosition())
		    && blockstate.getRenderShape() != RenderShape.INVISIBLE) {
		poseStack.pushPose();
		BlockPos blockpos = BlockPos.containing(entity.getX(), entity.getBoundingBox().maxY, entity.getZ());
		poseStack.translate(-0.5, 0.0, -0.5);
		/*
		 * 1.21.5 dropped BlockStateModel#getRenderTypes; vanilla's falling block
		 * renderer asks the block state for its moving render type instead and collects
		 * the parts from the model.
		 */
		List<BlockModelPart> parts = dispatcher.getBlockModel(blockstate)
			.collectParts(RandomSource.create(blockstate.getSeed(entity.getStartPos())));
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		dispatcher.getModelRenderer().tesselateBlock(level, parts, blockstate, blockpos, poseStack,
			buffers.getBuffer(ItemBlockRenderTypes.getMovingBlockRenderType(blockstate)), false,
			OverlayTexture.NO_OVERLAY);
		buffers.endBatch();
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	    }
	}
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone; the falling block is
    // tesselated straight
    // from its own block model, so no atlas location was ever bound here.

    @Override
    public boolean shouldRender(EntityBallistixFallingBlock livingEntity, Frustum camera, double camX, double camY,
	    double camZ) {
	return camera.isVisible(livingEntity.getBoundingBox());
    }
}
