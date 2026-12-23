package ballistix.client.render.entity;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import ballistix.client.render.RecordedBuffers;
import ballistix.common.entity.EntityMinecart;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.cart.MinecartModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.MinecartRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.minecart.MinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.OldMinecartBehavior;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import voltaic.Voltaic;
import voltaic.client.render.GeometryBufferSource;
import voltaic.prefab.utilities.math.Color;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderMinecart extends EntityRenderer<EntityMinecart, RenderMinecart.RenderMinecartState> {
    private static final Identifier MINECART_LOCATION = Voltaic.vanillarl("textures/entity/minecart.png");
    protected final MinecartModel model;

    /**
     * Carries the minecart itself plus the position on the rail resolved from its
     * behavior. 1.21.1 exposed EntityMinecart.getPos/getPosOffs; 1.21.4 moved those
     * to OldMinecartBehavior, so they are resolved here instead.
     */
    public static class RenderMinecartState extends MinecartRenderState {
	public @Nullable EntityMinecart entity;
	public float yaw;
	public float pitch;
	public @Nullable Vec3 posOnRail;
	public @Nullable Vec3 frontPos;
	public @Nullable Vec3 backPos;
    }

    public RenderMinecart(EntityRendererProvider.Context context) {
	super(context);
	shadowRadius = 0.7F;
	model = new MinecartModel(context.bakeLayer(ModelLayers.MINECART));
    }

    @Override
    public RenderMinecartState createRenderState() {
	return new RenderMinecartState();
    }

    @Override
    public void extractRenderState(@SuppressWarnings("null")     EntityMinecart entity, @SuppressWarnings("null")     RenderMinecartState state, float partial) {
	super.extractRenderState(entity, state, partial);
	state.entity = entity;
	// 1.21.1 received the interpolated body yaw as a render parameter;
	// EntityMinecart has no
	// yHeadRotO (that field is on LivingEntity), so read the interpolated body yaw
	// directly.
	state.yaw = entity.getYRot(partial);
	state.pitch = Mth.lerp(partial, entity.xRotO, entity.getXRot());
	double d0 = Mth.lerp(partial, entity.xOld, entity.getX());
	double d1 = Mth.lerp(partial, entity.yOld, entity.getY());
	double d2 = Mth.lerp(partial, entity.zOld, entity.getZ());
	state.posOnRail = getPos(entity, d0, d1, d2);
	state.frontPos = null;
	state.backPos = null;
	if (state.posOnRail != null) {
	    Vec3 front = getPosOffs(entity, d0, d1, d2, 0.3F);
	    Vec3 back = getPosOffs(entity, d0, d1, d2, -0.3F);
	    state.frontPos = front == null ? state.posOnRail : front;
	    state.backPos = back == null ? state.posOnRail : back;
	}
    }

    @Override
    public void submit(@SuppressWarnings("null")     RenderMinecartState state, PoseStack stack, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	EntityMinecart entity = state.entity;
	if (entity == null)
	    return;
	float yaw = state.yaw;
	float partial = state.partialTick;
	int light = state.lightCoords;
	RecordedBuffers buffers = new RecordedBuffers();
	super.submit(state, stack, collector, camera);
	stack.pushPose();
	long i = entity.getId() * 493286711L;
	i = i * i * 4392167121L + i * 98761L;
	float f = (((i >> 16 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
	float f1 = (((i >> 20 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
	float f2 = (((i >> 24 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
	stack.translate(f, f1, f2);
	double d0 = Mth.lerp(partial, entity.xOld, entity.getX());
	double d1 = Mth.lerp(partial, entity.yOld, entity.getY());
	double d2 = Mth.lerp(partial, entity.zOld, entity.getZ());
	Vec3 vec3 = state.posOnRail;
	float f3 = state.pitch;
	Vec3 vec31 = state.frontPos;
	Vec3 vec32 = state.backPos;
	if (vec3 != null && vec31 != null && vec32 != null) {

	    stack.translate(vec3.x - d0, (vec31.y + vec32.y) / 2.0D - d1, vec3.z - d2);
	    Vec3 vec33 = vec32.add(-vec31.x, -vec31.y, -vec31.z);
	    if (vec33.length() != 0.0D) {
		vec33 = vec33.normalize();
		yaw = (float) (Math.atan2(vec33.z, vec33.x) * 180.0D / Math.PI);
		f3 = (float) (Math.atan(vec33.y) * 73.0D);
	    }
	}

	stack.translate(0.0D, 0.375D, 0.0D);
	stack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(180.0F - yaw, MathUtils.YP)));
	stack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(-f3, MathUtils.ZP)));
	// stack.mulPose(new Matrix4f().set(Vector3f.YP.rotationDegrees(180.0F - yaw)));
	// stack.mulPose(new Matrix4f().set(Vector3f.ZP.rotationDegrees(-f3)));
	float f5 = entity.getHurtTime() - partial;
	float f6 = entity.getDamage() - partial;
	if (f6 < 0.0F) {
	    f6 = 0.0F;
	}

	if (f5 > 0.0F) {
	    stack.mulPose(new Matrix4f().set(MathUtils
		    .rotVectorQuaternionRad(Mth.sin(f5) * f5 * f6 / 10.0F * entity.getHurtDir(), MathUtils.XP)));
	    // stack.mulPose(Vector3f.XP.rotationDegrees(Mth.sin(f5) * f5 * f6 / 10.0F *
	    // entity.getHurtDir()));
	}

	int j = entity.getDisplayOffset();
	var explosive = entity.getExplosiveType();
	if (explosive != null) {
	    BlockState blockstate = explosive.getExplosiveBlock().get().defaultBlockState();
	    if (blockstate.getRenderShape() != RenderShape.INVISIBLE) {
		stack.pushPose();
		stack.scale(0.75F, 0.75F, 0.75F);
		stack.translate(-0.5D, (j - 8) / 16.0F, 0.5D);
		stack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionDeg(90.0F, MathUtils.YP)));
		// stack.mulPose(new Matrix4f().set(Vector3f.YP.rotationDegrees(90.0F)));
		renderMinecartContents(entity, partial, blockstate, stack, buffers, light);
		stack.popPose();
	    }
	}

	stack.scale(-1.0F, -1.0F, 1.0F);
	model.setupAnim(state);
	VertexConsumer vertexconsumer = buffers.getBuffer(model.renderType(MINECART_LOCATION));
	model.renderToBuffer(stack, vertexconsumer, light, OverlayTexture.NO_OVERLAY, Color.WHITE.color());
	buffers.submit(collector, stack);
	stack.popPose();
    }

    protected void renderMinecartContents(EntityMinecart entity, float p1, BlockState state, PoseStack stack,
	    GeometryBufferSource source, int p2) {
	int i = entity.getFuse();
	if (i > -1 && i - p1 + 1.0F < 10.0F) {
	    float f = 1.0F - (i - p1 + 1.0F) / 10.0F;
	    f = Math.clamp(f, 0.0F, 1.0F);
	    f *= f;
	    f *= f;
	    float f1 = 1.0F + f * 0.3F;
	    stack.scale(f1, f1, f1);
	}
	RenderExplosive.renderTntFlash(state, stack, source, p2, i > -1 && i / 5 % 2 == 0);
    }

    /**
     * 1.21.1's EntityMinecart.getPos; the rail position moved to
     * OldMinecartBehavior in 1.21.4.
     */
    private static @Nullable Vec3 getPos(EntityMinecart entity, double x, double y, double z) {
	MinecartBehavior behavior = entity.getBehavior();
	return behavior instanceof OldMinecartBehavior old ? old.getPos(x, y, z) : null;
    }

    /**
     * 1.21.1's EntityMinecart.getPosOffs; the rail position moved to
     * OldMinecartBehavior in 1.21.4.
     */
    private static @Nullable Vec3 getPosOffs(EntityMinecart entity, double x, double y, double z, double offs) {
	MinecartBehavior behavior = entity.getBehavior();
	return behavior instanceof OldMinecartBehavior old ? old.getPosOffs(x, y, z, offs) : null;
    }
}
