package ballistix.client.render.entity;

import java.util.HashMap;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.api.blast.IBlast;
import ballistix.client.event.RegisterBlastRenderersEvent;
import ballistix.common.entity.EntityBlast;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class RenderBlast extends EntityRenderer<EntityBlast, RenderBlast.RenderBlastState> {

    public static final HashMap<Identifier, RegisterBlastRenderersEvent.BlastRenderer> RENDERERS = new HashMap<>();

    /**
     * 1.21.4 hands render() a reused state instead of the entity, but Ballistix's
     * blast renderer API is public and still takes the entity, so the state carries
     * it across. The state is reused per renderer, so this retains at most one
     * entity per renderer instance.
     */
    public static class RenderBlastState extends EntityRenderState {
	public @Nullable EntityBlast entity;
	public float entityYaw;
    }

    public RenderBlast(Context renderManagerIn) {
	super(renderManagerIn);
	shadowRadius = 0.5F;
    }

    @Override
    public RenderBlastState createRenderState() {
	return new RenderBlastState();
    }

    @Override
    public void extractRenderState(@SuppressWarnings("null")     EntityBlast entity, @SuppressWarnings("null")     RenderBlastState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
	// what the 1.21.1 dispatcher used to hand in as the entityYaw argument
	state.entityYaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
    }

    @Override
    public void submit(@SuppressWarnings("null")     RenderBlastState state, PoseStack matrixStack, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	EntityBlast entityIn = state.entity;
	if (entityIn == null)
	    return;
	float entityYaw = state.entityYaw;
	float partialTicks = state.partialTick;

	IBlast blast = entityIn.getIBlastType();

	if (blast == null) {
	    super.submit(state, matrixStack, collector, camera);
	    return;
	}

	RegisterBlastRenderersEvent.BlastRenderer renderer = RENDERERS.get(blast.id());

	if (renderer == null) {
	    super.submit(state, matrixStack, collector, camera);
	    return;
	}

	matrixStack.pushPose();

	renderer.render(entityIn, entityYaw, partialTicks, matrixStack, collector, state.lightCoords);

	matrixStack.popPose();

	super.submit(state, matrixStack, collector, camera);
    }

    @Override
    public boolean shouldRender(@SuppressWarnings("null")     EntityBlast b, Frustum f, double x, double y, double z, float partialTicks) {
	return true;
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone. This renderer only
    // dispatches to the
    // registered blast renderers, none of which used the block atlas it used to
    // report.
}
