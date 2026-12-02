package ballistix.common.effect;

import ballistix.registers.BallistixDamageTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import voltaic.prefab.utilities.math.Color;

public class EffectFrostbite extends MobEffect {

    public static final Color COLOR = new Color(0, 100, 256, 255);

    public EffectFrostbite(MobEffectCategory category, int color) {
	super(category, color);
    }

    public EffectFrostbite() {
	this(MobEffectCategory.HARMFUL, COLOR.color());
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
	int i = 25 >> amplifier;
	return i > 0 ? duration % i == 0 : true;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity livingEntity, int amplifier) {
	livingEntity.hurt(livingEntity.damageSources().source(BallistixDamageTypes.FROSTBITE),
		(float) (Math.pow(amplifier, 1.3) + 1));
	return true;
    }

}
