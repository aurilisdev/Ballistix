package ballistix.client.event;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmos;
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

    /*
     * MC 26.2: MultiBufferSource, ShapeRenderer and Minecraft#renderBuffers are
     * gone and level-stage events expose no submit collector, so the outlines go
     * through the per-frame gizmo pipeline - the sanctioned world-overlay route
     * (same substitution Modular-Forcefields' FortronBeamRenderer makes). Gizmos
     * are world-space, which drops the old camera translation; the white outline is
     * drawn edge by edge at the original 1 px line width.
     */
    @Override
    public void render(Camera camera, Frustum frustum, LevelRenderer levelRenderer, PoseStack poseStack,
	    Matrix4f matrix4f, Minecraft minecraft, int i, DeltaTracker deltaTracker) {

	if (outlines.isEmpty())
	    return;

	try (var _ = minecraft.levelRenderer.collectPerFrameRenderThreadGizmos()) {
	    for (Map.Entry<BlockPos, AABB> en : outlines.entrySet()) {
		AABB box = en.getValue().deflate(0.001);
		Vec3 minX = new Vec3(box.minX, box.minY, box.minZ);
		Vec3 maxX = new Vec3(box.maxX, box.maxY, box.maxZ);
		// Edges along X (y and z corners held fixed).
		outlineEdge(minX, maxX, 0, 0, 0, 1, 0, 0);
		outlineEdge(minX, maxX, 0, 0, 1, 1, 0, 1);
		outlineEdge(minX, maxX, 0, 1, 0, 1, 1, 0);
		outlineEdge(minX, maxX, 0, 1, 1, 1, 1, 1);
		// Edges along Y (x and z corners held fixed).
		outlineEdge(minX, maxX, 0, 0, 0, 0, 1, 0);
		outlineEdge(minX, maxX, 1, 0, 0, 1, 1, 0);
		outlineEdge(minX, maxX, 0, 0, 1, 0, 1, 1);
		outlineEdge(minX, maxX, 1, 0, 1, 1, 1, 1);
		// Edges along Z (x and y corners held fixed).
		outlineEdge(minX, maxX, 0, 0, 0, 0, 0, 1);
		outlineEdge(minX, maxX, 1, 0, 0, 1, 0, 1);
		outlineEdge(minX, maxX, 0, 1, 0, 0, 1, 1);
		outlineEdge(minX, maxX, 1, 1, 0, 1, 1, 1);
	    }
	}

    }

    /**
     * Draws one AABB edge; the axis flags pick which min/max corner each endpoint
     * uses.
     */
    private static void outlineEdge(Vec3 min, Vec3 max, int ax0, int ay0, int az0, int ax1, int ay1, int az1) {
	Gizmos.line(corner(min, max, ax0, ay0, az0), corner(min, max, ax1, ay1, az1), 0xFFFFFFFF, 1.0F);
    }

    private static Vec3 corner(Vec3 min, Vec3 max, int ax, int ay, int az) {
	return new Vec3(ax == 0 ? min.x : max.x, ay == 0 ? min.y : max.y, az == 0 ? min.z : max.z);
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
