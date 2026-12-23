package ballistix.client.render.entity;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.common.entity.EntityBallistixFallingBlock;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

public class RenderBallistixFallingBlock extends
	EntityRenderer<EntityBallistixFallingBlock, RenderBallistixFallingBlock.RenderBallistixFallingBlockState> {

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderBallistixFallingBlockState extends EntityRenderState {
	public @Nullable EntityBallistixFallingBlock entity;
	// MC 26.1: the falling-block model pass moved into a render state that
	// vanilla's own FallingBlockRenderer extracts alongside the entity data.
	public final MovingBlockRenderState movingBlock = new MovingBlockRenderState();
    }

    public RenderBallistixFallingBlock(EntityRendererProvider.Context context) {
	super(context);
	shadowRadius = 0.5F;
    }

    @Override
    public RenderBallistixFallingBlockState createRenderState() {
	return new RenderBallistixFallingBlockState();
    }

    @Override
    public void extractRenderState(@SuppressWarnings("null")     EntityBallistixFallingBlock entity, @SuppressWarnings("null")     RenderBallistixFallingBlockState state,
	    float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;

	BlockPos blockpos = BlockPos.containing(entity.getX(), entity.getBoundingBox().maxY, entity.getZ());
	state.movingBlock.randomSeedPos = entity.getStartPos();
	state.movingBlock.blockPos = blockpos;
	state.movingBlock.blockState = entity.getBlockState();
	if (entity.level() instanceof ClientLevel clientLevel) {
	    state.movingBlock.biome = clientLevel.getBiome(blockpos);
	    state.movingBlock.cardinalLighting = clientLevel.cardinalLighting();
	    state.movingBlock.lightEngine = clientLevel.getLightEngine();
	}
    }

    @Override
    public void submit(@SuppressWarnings("null")     RenderBallistixFallingBlockState state, PoseStack poseStack, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	EntityBallistixFallingBlock entity = state.entity;
	if (entity == null)
	    return;
	BlockState blockstate = entity.getBlockState();
	if (blockstate.getRenderShape() == RenderShape.MODEL) {
	    Level level = entity.level();
	    if (blockstate != level.getBlockState(entity.blockPosition())
		    && blockstate.getRenderShape() != RenderShape.INVISIBLE) {
		poseStack.pushPose();
		poseStack.translate(-0.5, 0.0, -0.5);
		/*
		 * MC 26.1: BlockRenderDispatcher and the submit-time tesselation are gone; the
		 * moving block is submitted through the node collector exactly like vanilla's
		 * FallingBlockRenderer does with its MovingBlockRenderState.
		 */
		// MC 26.2: submitMovingBlock gained a trailing outline-colour argument;
		// vanilla's
		// FallingBlockRenderer passes its state's outline colour, an unlit block keeps
		// 0.
		collector.submitMovingBlock(poseStack, state.movingBlock, 0);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	    }
	}
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone; the falling block is
    // tesselated straight
    // from its own block model, so no atlas location was ever bound here.

    @Override
    public boolean shouldRender(@SuppressWarnings("null")     EntityBallistixFallingBlock livingEntity, Frustum camera, double camX, double camY,
	    double camZ, float partialTicks) {
	return camera.isVisible(livingEntity.getBoundingBox());
    }
}
