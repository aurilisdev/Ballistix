package ballistix.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.common.entity.EntityBullet;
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

public class RenderBullet extends EntityRenderer<EntityBullet, RenderBullet.RenderBulletState> {

    private static final Color COLOR = new Color(181, 166, 66, 255);
    private static final AABB BOX = new AABB(0, 0, 0, 0.0625, 0.0625, 0.0625);

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderBulletState extends EntityRenderState {
	public EntityBullet entity;
    }

    public RenderBullet(EntityRendererProvider.Context context) {
	super(context);
    }

    @Override
    public RenderBulletState createRenderState() {
	return new RenderBulletState();
    }

    @Override
    public void extractRenderState(EntityBullet entity, RenderBulletState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
    }

    @Override
    public void render(RenderBulletState state, PoseStack matrixStackIn, MultiBufferSource bufferIn,
	    int packedLightIn) {
	EntityBullet entity = state.entity;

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
    public boolean shouldRender(EntityBullet livingEntity, Frustum camera, double camX, double camY, double camZ) {
	return true;
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone; this renderer binds no
    // atlas texture
    // of its own, it draws a coloured box through
    // VoltaicClientRegister.whiteSprite().
}
