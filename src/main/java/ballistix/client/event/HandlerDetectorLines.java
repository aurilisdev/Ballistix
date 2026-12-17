package ballistix.client.event;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import voltaic.client.event.AbstractLevelStageHandler;

public class HandlerDetectorLines extends AbstractLevelStageHandler {

    public static final HandlerDetectorLines INSTANCE = new HandlerDetectorLines();

    private final HashMap<BlockPos, AABB> outlines = new HashMap<>();

    /*
     * 1.21.8: RenderLevelStageEvent.Stage is gone - each render stage is now its
     * own event subclass, so the enum gate has nowhere to live. This handler used
     * to filter on AFTER_TRIPWIRE_BLOCKS, so it is invoked from
     * BallistixClientEvents.handleRenderAfterTripwireBlocks and needs no state of
     * its own here. Same pattern as Nuclear-Science's HandlerCloudChamber. See
     * PORTING_NOTES_1.21.8.md.
     */
    @Override
    public boolean shouldRender() {
	return true;
    }

    @Override
    public void render(Camera camera, Frustum frustum, LevelRenderer levelRenderer, PoseStack poseStack,
	    Matrix4f matrix4f, Minecraft minecraft, int i, DeltaTracker deltaTracker) {

	MultiBufferSource.BufferSource buffer = minecraft.renderBuffers().bufferSource();
	VertexConsumer builder = buffer.getBuffer(RenderTypes.LINES);
	Vec3 camPos = camera.position();

	poseStack.pushPose();
	poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

	for (Map.Entry<BlockPos, AABB> en : outlines.entrySet()) {
	    AABB box = en.getValue().deflate(0.001);
	    ShapeRenderer.renderShape(poseStack, builder, Block.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ), 0.0, 0.0, 0.0, ARGB.colorFromFloat(1.0F, 1.0F, 1.0F, 1.0F), 1.0F);
	}

	buffer.endBatch(RenderTypes.LINES);
	poseStack.popPose();

    }

    @Override
    public void clear() {
	outlines.clear();
    }

    public static boolean containsLines(BlockPos pos) {
	return INSTANCE.outlines.containsKey(pos);
    }

    public static void addLines(BlockPos pos, AABB lines) {
	INSTANCE.outlines.put(pos, lines);
    }

    public static void removeLines(BlockPos pos) {
	INSTANCE.outlines.remove(pos);
    }

}
