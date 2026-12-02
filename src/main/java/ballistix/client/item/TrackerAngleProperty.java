package ballistix.client.item;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import ballistix.Ballistix;
import ballistix.common.item.ItemTracker;
import ballistix.registers.BallistixDataComponentTypes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Numeric item model property that turns the tracker into a compass: it returns
 * the normalised angle between the entity the item is viewed from and the
 * tracked target. The value feeds the range dispatch in
 * assets/ballistix/items/tracker.json, which selects one of 32 direction
 * textures.
 *
 * <p>
 * In 1.21.1 this was an {@code ItemProperties.register} callback consumed by
 * the {@code "overrides"} list of the item model. 1.21.4 removed both item
 * model predicates and model overrides, so the same value is now exposed as a
 * range select item model property (registered through
 * {@code RegisterRangeSelectItemModelPropertyEvent}) and consumed by a client
 * item definition. Picking the largest threshold that is less than or equal to
 * the value reproduces the old override resolution exactly, because 1.21.1
 * resolved overrides from the last declaration backwards and required
 * {@code value >= threshold}.
 */
@OnlyIn(Dist.CLIENT)
public class TrackerAngleProperty implements RangeSelectItemModelProperty {
    public static final ResourceLocation ID = Ballistix.rl("tracker_angle");

    public static final MapCodec<TrackerAngleProperty> MAP_CODEC = MapCodec.unit(new TrackerAngleProperty());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
	Entity sourceEntity = entity != null ? entity : stack.getEntityRepresentation();
	if (sourceEntity == null || !stack.has(BallistixDataComponentTypes.TRACKER_TARGET)) {
	    return 0F;
	}

	ItemTracker.Target target = stack.get(BallistixDataComponentTypes.TRACKER_TARGET);

	double angleOfSource = 0.0D;
	if (entity instanceof Player player && player.isLocalPlayer()) {
	    angleOfSource = entity.getYRot();
	} else if (sourceEntity instanceof ItemFrame itemFrameEntity) {
	    Direction direction = itemFrameEntity.getDirection();
	    int j = direction.getAxis().isVertical() ? 90 * direction.getAxisDirection().getStep() : 0;
	    angleOfSource = Mth
		    .wrapDegrees(180 + direction.get2DDataValue() * 90L + itemFrameEntity.getRotation() * 45L + j);
	} else if (sourceEntity instanceof ItemEntity item) {
	    // ItemEntity.getSpin became static and now also takes the bob offset, which is
	    // exactly
	    // what vanilla folds into getVisualRotationYInDegrees for dropped items.
	    angleOfSource = item.getVisualRotationYInDegrees();
	} else if (entity != null) {
	    angleOfSource = entity.yBodyRot;
	}

	double rawAngleToTarget = Math.atan2(target.z() - sourceEntity.getZ(), target.x() - sourceEntity.getX())
		/ ((float) Math.PI * 2F);
	double adjustedAngleToTarget = 0.5D
		- (Mth.positiveModulo(angleOfSource / 360.0D, 1.0D) - 0.25D - rawAngleToTarget);

	return Mth.positiveModulo((float) adjustedAngleToTarget, 1.0F);
    }

    @Override
    public MapCodec<? extends RangeSelectItemModelProperty> type() {
	return MAP_CODEC;
    }
}
