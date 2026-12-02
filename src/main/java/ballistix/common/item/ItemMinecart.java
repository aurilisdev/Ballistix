package ballistix.common.item;

import ballistix.api.blast.IBlast;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.entity.EntityMinecart;
import ballistix.registers.BallistixCreativeTabs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.gameevent.GameEvent;
import voltaic.api.ISubtype;
import voltaic.common.item.ItemVoltaic;

public class ItemMinecart extends ItemVoltaic {

    private final IBlast blast;

    public ItemMinecart(IBlast blast, ResourceLocation id) {
	super(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1),
		BallistixCreativeTabs.MAIN);
	this.blast = blast;
	DispenserBlock.registerBehavior(this, DISPENSE_ITEM_BEHAVIOR);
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
	if (!level.isClientSide) {
	    @SuppressWarnings("null")
	    RailShape railshape = blockstate.getBlock() instanceof BaseRailBlock rail
		    ? rail.getRailDirection(blockstate, level, blockpos, null)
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
	return (level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.CONSUME);
    }

    private static final DispenseItemBehavior DISPENSE_ITEM_BEHAVIOR = new DefaultDispenseItemBehavior() {
	private final DefaultDispenseItemBehavior defaultDispenseItemBehavior = new DefaultDispenseItemBehavior();

	@SuppressWarnings("null")
	@Override
	public ItemStack execute(BlockSource source, ItemStack stack) {
	    Direction direction = source.state().getValue(DispenserBlock.FACING);
	    Level level = source.level();
	    double d0 = source.pos().getX() + direction.getStepX() * 1.125D;
	    double d1 = Math.floor(source.pos().getY()) + direction.getStepY();
	    double d2 = source.pos().getZ() + direction.getStepZ() * 1.125D;
	    BlockPos blockpos = source.pos().relative(direction);
	    BlockState blockstate = level.getBlockState(blockpos);
	    RailShape railshape = blockstate.getBlock() instanceof BaseRailBlock rail
		    ? rail.getRailDirection(blockstate, level, blockpos, null)
		    : RailShape.NORTH_SOUTH;
	    double d3;
	    if (blockstate.is(BlockTags.RAILS)) {
		if (railshape.isSlope()) {
		    d3 = 0.6D;
		} else {
		    d3 = 0.1D;
		}
	    } else {
		if (!blockstate.isAir() || !level.getBlockState(blockpos.below()).is(BlockTags.RAILS)) {
		    return defaultDispenseItemBehavior.dispense(source, stack);
		}

		BlockState blockstate1 = level.getBlockState(blockpos.below());
		RailShape railshape1 = blockstate1.getBlock() instanceof BaseRailBlock rail
			? blockstate1.getValue(rail.getShapeProperty())
			: RailShape.NORTH_SOUTH;
		if (direction != Direction.DOWN && railshape1.isSlope()) {
		    d3 = -0.4D;
		} else {
		    d3 = -0.9D;
		}
	    }

	    EntityMinecart cart = new EntityMinecart(level, null);
	    cart.setPos(d0, d1 + d3, d2);
	    if (stack.has(DataComponents.CUSTOM_NAME)) {
		cart.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
	    }
	    cart.setExplosiveType(((ItemMinecart) stack.getItem()).blast);
	    level.addFreshEntity(cart);
	    stack.shrink(1);
	    return stack;
	}

	@Override
	protected void playSound(BlockSource source) {
	    source.level().levelEvent(1000, source.pos(), 0);
	}
    };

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
