package ballistix.client.render.entity;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.client.render.RecordedBuffers;
import ballistix.common.entity.EntityBullet;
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

public class RenderBullet extends EntityRenderer<EntityBullet, RenderBullet.RenderBulletState> {

    private static final Color COLOR = new Color(181, 166, 66, 255);
    private static final AABB BOX = new AABB(0, 0, 0, 0.0625, 0.0625, 0.0625);

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderBulletState extends EntityRenderState {
	public @Nullable EntityBullet entity;
    }

    public RenderBullet(EntityRendererProvider.Context context) {
	super(context);
    }

    @Override
    public RenderBulletState createRenderState() {
	return new RenderBulletState();
    }

    @Override
    public void extractRenderState(@SuppressWarnings("null")     EntityBullet entity, @SuppressWarnings("null")     RenderBulletState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
    }

    @Override
    public void submit(@SuppressWarnings("null")     RenderBulletState state, PoseStack matrixStackIn, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	// MC 1.21.11 replaced render(...) with submit(...); super.submit keeps the
	// vanilla leash and name-tag handling that used to happen around the old hook.
	super.submit(state, matrixStackIn, collector, camera);
	EntityBullet entity = state.entity;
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
	// RenderType.solid() was removed; entitySolid on the blocks atlas keeps the
	// white
	// sprite UVs valid, and packed light now comes from the render state.
	RenderType bulletType = RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS);
	RecordedBuffers buffers = new RecordedBuffers();

	RenderingUtils.renderFilledBoxNoOverlay(matrixStackIn, buffers.getBuffer(bulletType), BOX, COLOR.rFloat(),
		COLOR.gFloat(), COLOR.bFloat(), COLOR.aFloat(), sprite.getU0(), sprite.getV0(), sprite.getU1(),
		sprite.getV1(), state.lightCoords, RenderingUtils.ALL_FACES);
	buffers.submit(collector, matrixStackIn);

	matrixStackIn.popPose();
    }

    @Override
    public boolean shouldRender(@SuppressWarnings("null")     EntityBullet livingEntity, Frustum camera, double camX, double camY, double camZ,
	    float partialTicks) {
	return true;
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone; this renderer binds no
    // atlas texture
    // of its own, it draws a coloured box through
    // VoltaicClientRegister.whiteSprite().
}
