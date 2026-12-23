package ballistix.client.render.entity;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.api.blast.IBlast;
import ballistix.common.blast.util.Blast;
import ballistix.common.entity.EntityGrenade;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

public class RenderGrenade extends EntityRenderer<EntityGrenade, RenderGrenade.RenderGrenadeState> {
    private @Nullable ItemEntity itemEntity;
    private final ItemEntityRenderer itemRenderer;

    /**
     * 1.21.4 render states are reused per renderer, so holding the entity here
     * retains at most one entity per renderer instance and is refreshed on every
     * extraction.
     */
    public static class RenderGrenadeState extends EntityRenderState {
	public @Nullable EntityGrenade entity;
	public float entityYaw;
    }

    public RenderGrenade(Context renderManagerIn) {
	super(renderManagerIn);
	itemRenderer = new ItemEntityRenderer(renderManagerIn);
	shadowRadius = 0.15F;
	shadowStrength = 0.75F;
    }

    @Override
    public RenderGrenadeState createRenderState() {
	return new RenderGrenadeState();
    }

    @Override
    public void extractRenderState(@SuppressWarnings("null")     EntityGrenade entity, @SuppressWarnings("null")     RenderGrenadeState state, float partialTick) {
	super.extractRenderState(entity, state, partialTick);
	state.entity = entity;
	state.partialTick = partialTick;
	// what the 1.21.1 dispatcher used to hand in as the entityYaw argument
	state.entityYaw = net.minecraft.util.Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
    }

    @Override
    public void submit(@SuppressWarnings("null")     RenderGrenadeState state, PoseStack matrixStackIn, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	EntityGrenade entityIn = state.entity;
	if (entityIn == null)
	    return;
	float partialTicks = state.partialTick;
	IBlast blast = entityIn.getExplosiveType();
	if (blast != null) {
	    matrixStackIn.pushPose();
	    ItemEntity itemEntity = this.itemEntity;
	    if (itemEntity == null || itemEntity.level() != entityIn.level()) {
		itemEntity = new ItemEntity(EntityTypes.ITEM, entityIn.level());
		this.itemEntity = itemEntity;
	    }
	    // This item entity is render-only and is not registered with the level.
	    // 26.4 item model resolution still requires an assigned entity ID.
	    itemEntity.setId(entityIn.getId());
	    itemEntity.setPos(entityIn.getX(), entityIn.getY(), entityIn.getZ());
	    itemEntity.setItem(new ItemStack(Blast.BLAST_TO_GRENADE_MAP.get(blast)));
	    matrixStackIn.translate(0, -0.5 / 16.0, 0);
	    // 1.21.4: ItemEntityRenderer.render now takes an extracted item render state
	    ItemEntityRenderState itemState = itemRenderer.createRenderState(itemEntity, partialTicks);
	    itemState.lightCoords = state.lightCoords;
	    itemRenderer.submit(itemState, matrixStackIn, collector, camera);
	    matrixStackIn.popPose();
	}
	super.submit(state, matrixStackIn, collector, camera);
    }

    // 1.21.4: EntityRenderer.getTextureLocation is gone. The grenade draws through
    // ItemEntityRenderer, which resolves its own texture from the item stack.
}
