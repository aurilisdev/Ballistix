package ballistix.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.common.entity.EntityRailgunRound;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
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
	public EntityRailgunRound entity;
    }

    public RenderRailgunRound(EntityRendererProvider.Context context) {
	super(context);
    }

    @Override
    public RenderRailgunRoundState createRenderState() {
	return new RenderRailgunRoundState();
    }

    @Override
    public void extractRenderState(EntityRailgunRound entity, RenderRailgunRoundState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
    }

    @Override
    public void render(RenderRailgunRoundState state, PoseStack matrixStackIn, MultiBufferSource bufferIn,
	    int packedLightIn) {
	EntityRailgunRound entity = state.entity;

	if (entity.getDeltaMovement().length() <= 0) {
	    return;
	}

	TextureAtlasSprite sprite = VoltaicClientRegister.whiteSprite();

	matrixStackIn.pushPose();

	matrixStackIn.mulPose(MathUtils.rotVectorQuaternionDeg(entity.getYRot() + 90.0F, MathUtils.YP));
	matrixStackIn.mulPose(MathUtils.rotVectorQuaternionDeg(90 - entity.getXRot(), MathUtils.ZP));

	RenderingUtils.renderFilledBoxNoOverlay(matrixStackIn, bufferIn.getBuffer(RenderType.solid()), BOX,
		COLOR.rFloat(), COLOR.gFloat(), COLOR.bFloat(), COLOR.aFloat(), sprite.getU0(), sprite.getV0(),
		sprite.getU1(), sprite.getV1(), packedLightIn, RenderingUtils.ALL_FACES);

	matrixStackIn.popPose();
    }

    @Override
    public boolean shouldRender(EntityRailgunRound livingEntity, Frustum camera, double camX, double camY,
	    double camZ) {
	return true;
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone; this renderer draws a
    // coloured box and
    // binds no atlas texture of its own.
}
