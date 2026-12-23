package ballistix.client.render.entity;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.client.render.RecordedBuffers;
import ballistix.common.entity.EntityRailgunRound;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.AABB;
import voltaic.client.VoltaicClientRegister;
import voltaic.prefab.utilities.RenderingUtils;
import voltaic.prefab.utilities.math.Color;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderRailgunRound extends EntityRenderer<EntityRailgunRound, RenderRailgunRound.RenderRailgunRoundState> {

    private static final Color COLOR = new Color(85, 85, 85, 255);
    private static final AABB BOX = new AABB(0, 0, 0, 0.0625, 1, 0.0625);

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderRailgunRoundState extends EntityRenderState {
	public @Nullable EntityRailgunRound entity;
    }

    public RenderRailgunRound(EntityRendererProvider.Context context) {
	super(context);
    }

    @Override
    public RenderRailgunRoundState createRenderState() {
	return new RenderRailgunRoundState();
    }

    @Override
    public void extractRenderState(@SuppressWarnings("null") EntityRailgunRound entity,
	    @SuppressWarnings("null") RenderRailgunRoundState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
    }

    @Override
    public void submit(@SuppressWarnings("null") RenderRailgunRoundState state, PoseStack matrixStackIn,
	    SubmitNodeCollector collector, CameraRenderState camera) {
	EntityRailgunRound entity = state.entity;
	if (entity == null)
	    return;

	if (entity.getDeltaMovement().length() <= 0) {
	    return;
	}

	TextureAtlasSprite sprite = VoltaicClientRegister.whiteSprite();

	matrixStackIn.pushPose();

	matrixStackIn
		.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(entity.getYRot() + 90.0F, MathUtils.YP)));
	matrixStackIn
		.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(90 - entity.getXRot(), MathUtils.ZP)));

	RenderType railgunType = RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS);
	RecordedBuffers buffers = new RecordedBuffers();
	RenderingUtils.renderFilledBoxNoOverlay(matrixStackIn, buffers.getBuffer(railgunType), BOX, COLOR.rFloat(),
		COLOR.gFloat(), COLOR.bFloat(), COLOR.aFloat(), sprite.getU0(), sprite.getV0(), sprite.getU1(),
		sprite.getV1(), state.lightCoords, RenderingUtils.ALL_FACES);
	buffers.submit(collector, matrixStackIn);

	matrixStackIn.popPose();
    }

    @Override
    public boolean shouldRender(@SuppressWarnings("null") EntityRailgunRound livingEntity, Frustum camera, double camX,
	    double camY, double camZ, float partialTicks) {
	return true;
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone; this renderer draws a
    // coloured box and
    // binds no atlas texture of its own.
}
