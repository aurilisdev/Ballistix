package ballistix.common.item;

import ballistix.api.blast.IBlast;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.entity.EntityMinecart;
import ballistix.registers.BallistixCreativeTabs;
import ballistix.registers.BallistixDispenseBehaviors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.gameevent.GameEvent;
import voltaic.api.ISubtype;
import voltaic.common.item.ItemVoltaic;

public class ItemMinecart extends ItemVoltaic {

    private final IBlast blast;

    public ItemMinecart(IBlast blast, Identifier id) {
	// MC 26.4: the old DispenserBlock.registerBehavior map is gone; the minecart
	// binds its
	// dispense list through the item's data components instead (lazily, so datagen
	// resolves).
	super(BallistixDispenseBehaviors.dispense(
		new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1),
		BallistixDispenseBehaviors.EXPLOSIVE_MINECART), BallistixCreativeTabs.MAIN);
	this.blast = blast;
    }

    public IBlast blast() {
	return blast;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
	Level level = context.getLevel();
	BlockPos blockpos = context.getClickedPos();
	BlockState blockstate = level.getBlockState(blockpos);
	if (!blockstate.is(BlockTags.RAILS)) {
	    return InteractionResult.FAIL;
	}
	ItemStack itemstack = context.getItemInHand();
	if (!level.isClientSide()) {
	    RailShape railshape = blockstate.getBlock() instanceof BaseRailBlock rail
		    ? rail.getRailShape(blockstate, level, blockpos, null)
		    : RailShape.NORTH_SOUTH;
	    double d0 = 0.0D;
	    if (railshape.isSlope()) {
		d0 = 0.5D;
	    }

	    EntityMinecart cart = new EntityMinecart(level, context.getPlayer());
	    cart.setPos(blockpos.getX() + 0.5D, blockpos.getY() + 0.0625D + d0, blockpos.getZ() + 0.5D);
	    if (itemstack.has(DataComponents.CUSTOM_NAME)) {
		cart.setCustomName(itemstack.get(DataComponents.CUSTOM_NAME));
	    }
	    cart.setExplosiveType(blast);

	    level.addFreshEntity(cart);
	    level.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, blockpos);
	}

	itemstack.shrink(1);
	return (level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME);
    }

    public enum SubtypeMinecart implements ISubtype {
	// Tier 1
	obsidian(SubtypeBlast.obsidian),
	condensive(SubtypeBlast.condensive),
	attractive(SubtypeBlast.attractive),
	repulsive(SubtypeBlast.repulsive),
	incendiary(SubtypeBlast.incendiary),
	shrapnel(SubtypeBlast.shrapnel),
	anvil(SubtypeBlast.anvil),
	chemical(SubtypeBlast.chemical),
	infestive(SubtypeBlast.infestive),
	debilitation(SubtypeBlast.debilitation),
	// Tier 2
	fragmentation(SubtypeBlast.fragmentation),
	contagious(SubtypeBlast.contagious),
	sonic(SubtypeBlast.sonic),
	breaching(SubtypeBlast.breaching),
	thermobaric(SubtypeBlast.thermobaric),
	// Tier 3
	antigravity(SubtypeBlast.antigravity),
	emp(SubtypeBlast.emp),
	endothermic(SubtypeBlast.endothermic),
	exothermic(SubtypeBlast.exothermic),
	ender(SubtypeBlast.ender),
	hypersonic(SubtypeBlast.hypersonic),
	rejuvination(SubtypeBlast.rejuvination),
	nuclear(SubtypeBlast.nuclear),
	antimatter(SubtypeBlast.antimatter),
	largeantimatter(SubtypeBlast.largeantimatter),
	darkmatter(SubtypeBlast.darkmatter);

	public final SubtypeBlast explosiveType;

	SubtypeMinecart(SubtypeBlast explosive) {
	    explosiveType = explosive;
	}

	@Override
	public String forgeTag() {
	    return "explosive_minecarts/" + name();
	}

	@Override
	public boolean isItem() {
	    return true;
	}

	@Override
	public String tag() {
	    return "minecart" + name();
	}

    }

}
