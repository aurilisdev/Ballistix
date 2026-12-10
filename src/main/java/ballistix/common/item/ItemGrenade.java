package ballistix.common.item;

import ballistix.api.blast.IBlast;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.entity.EntityGrenade;
import ballistix.registers.BallistixCreativeTabs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import voltaic.api.ISubtype;
import voltaic.common.item.ItemVoltaic;

public class ItemGrenade extends ItemVoltaic {

    private final IBlast grenade;

    public ItemGrenade(IBlast grenade, ResourceLocation id) {
	super(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16),
		BallistixCreativeTabs.MAIN);
	this.grenade = grenade;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
	return ItemUseAnimation.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
	return 60;
    }

    @Override
    public InteractionResult use(Level worldIn, Player playerIn, InteractionHand handIn) {
	playerIn.startUsingItem(handIn);
	return InteractionResult.SUCCESS;
    }

    @Override
    public boolean releaseUsing(ItemStack itemStack, Level world, LivingEntity entityLiving, int timeLeft) {
	if (world.isClientSide) {
	    return false;
	}
	world.playSound(null, entityLiving.getX(), entityLiving.getY(), entityLiving.getZ(), SoundEvents.TNT_PRIMED,
		SoundSource.BLOCKS, 0.5F, 0.4F / (world.random.nextFloat() * 0.4F + 0.8F));

	float throwEnergy = (float) (getUseDuration(itemStack, entityLiving) - timeLeft)
		/ (float) getUseDuration(itemStack, entityLiving) + 0.7f;

	EntityGrenade grenade = new EntityGrenade(world, entityLiving);
	grenade.snapTo(entityLiving.getX(), entityLiving.getY() + entityLiving.getEyeHeight() * 0.8,
		entityLiving.getZ(), entityLiving.getYRot(), entityLiving.getXRot());
	grenade.setExplosiveType(this.grenade);
	grenade.shootFromRotation(entityLiving, entityLiving.getXRot() - 20, entityLiving.getYRot(), 0.0F, throwEnergy,
		1.0F);
	world.addFreshEntity(grenade);
	if (entityLiving instanceof Player pl && !pl.isCreative() || !(entityLiving instanceof Player)) {
	    itemStack.shrink(1);
	}
	// 1.21.4 made Item.releaseUsing return boolean; false keeps the 1.21.1
	// behaviour of
	// skipping ItemStack.applyAfterUseComponentSideEffects, which did not exist
	// back then.
	return false;
    }

    public enum SubtypeGrenade implements ISubtype {
	attractive(SubtypeBlast.attractive),
	chemical(SubtypeBlast.chemical),
	condensive(SubtypeBlast.condensive),
	debilitation(SubtypeBlast.debilitation),
	incendiary(SubtypeBlast.incendiary),
	repulsive(SubtypeBlast.repulsive),
	anvil(SubtypeBlast.anvil),
	shrapnel(SubtypeBlast.shrapnel),
	infestive(SubtypeBlast.infestive);

	public final SubtypeBlast explosiveType;

	SubtypeGrenade(SubtypeBlast explosive) {
	    explosiveType = explosive;
	}

	@Override
	public String forgeTag() {
	    return "grenades/" + name();
	}

	@Override
	public boolean isItem() {
	    return true;
	}

	@Override
	public String tag() {
	    return "grenade" + name();
	}

    }

}
