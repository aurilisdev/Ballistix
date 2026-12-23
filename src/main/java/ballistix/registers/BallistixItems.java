package ballistix.registers;

import java.util.ArrayList;
import java.util.List;

import ballistix.Ballistix;
import ballistix.common.block.subtype.SubtypeBallistixMachine;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.block.subtype.SubtypeMissile;
import ballistix.common.blockitem.BlockItemExplosive;
import ballistix.common.item.ItemAAMissile;
import ballistix.common.item.ItemDefuser;
import ballistix.common.item.ItemGrenade;
import ballistix.common.item.ItemGrenade.SubtypeGrenade;
import ballistix.common.item.ItemLaserDesignator;
import ballistix.common.item.ItemMinecart;
import ballistix.common.item.ItemMinecart.SubtypeMinecart;
import ballistix.common.item.ItemMissile;
import ballistix.common.item.ItemRadarGun;
import ballistix.common.item.ItemRocketLauncher;
import ballistix.common.item.ItemScanner;
import ballistix.common.item.ItemTracker;
import ballistix.common.settings.BallistixConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import voltaic.api.creativetab.CreativeTabSupplier;
import voltaic.api.registration.BulkDeferredHolder;
import voltaic.common.blockitem.BlockItemDescriptable;
import voltaic.common.item.ItemVoltaic;

public class BallistixItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Ballistix.ID);

    /*
     * 1.21.4: Item.<init> consumes Properties.setId(...), so every item
     * registration injects the namespace-prefixed id through DeferredRegister's
     * Function overload. Block items are exempt - Volt's BlockItemVoltaic derives
     * the item id from its block key.
     */
    private static Item.Properties itemProps(Identifier id) {
	return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
    }

    public static final BulkDeferredHolder<Item, BlockItemDescriptable, SubtypeBallistixMachine> ITEMS_BALLISTIXMACHINE = new BulkDeferredHolder<>(
	    SubtypeBallistixMachine.values(),
	    subtype -> ITEMS.register(subtype.tag(),
		    () -> new BlockItemDescriptable(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(subtype),
			    new Item.Properties(), BallistixCreativeTabs.MAIN)));
    public static final BulkDeferredHolder<Item, BlockItemDescriptable, SubtypeBlast> ITEMS_EXPLOSIVE = new BulkDeferredHolder<>(
	    SubtypeBlast.values(), subtype -> ITEMS.register(subtype.tag(), () -> {
		if (subtype == SubtypeBlast.antimatter || subtype == SubtypeBlast.darkmatter
			|| subtype == SubtypeBlast.largeantimatter) {
		    return new BlockItemExplosive(subtype, BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(subtype),
			    explosiveProps(new Item.Properties().rarity(Rarity.EPIC), subtype),
			    BallistixCreativeTabs.MAIN);
		} else if (subtype == SubtypeBlast.nuclear || subtype == SubtypeBlast.rejuvination) {
		    return new BlockItemExplosive(subtype, BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(subtype),
			    explosiveProps(new Item.Properties().rarity(Rarity.UNCOMMON), subtype),
			    BallistixCreativeTabs.MAIN);
		} else {
		    return new BlockItemExplosive(subtype, BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(subtype),
			    explosiveProps(new Item.Properties(), subtype), BallistixCreativeTabs.MAIN);
		}
	    }));

    // MC 26.4: dispenser binding moved from DispenserBlock.registerBehavior to a
    // data component on
    // the item's properties. Landmines intentionally keep the vanilla DEFAULT
    // equip/drop list, as
    // before. The list entries and codec types live in BallistixDispenseBehaviors,
    // whose dispense()
    // helper binds lazily so datagen - which cannot see mod datapack registries -
    // does not fail.
    private static Item.Properties explosiveProps(Item.Properties properties, SubtypeBlast subtype) {
	if (subtype != SubtypeBlast.landmine) {
	    properties = BallistixDispenseBehaviors.dispense(properties, BallistixDispenseBehaviors.EXPLOSIVE_BLOCK);
	}
	return properties;
    }

    public static final BulkDeferredHolder<Item, ItemGrenade, SubtypeGrenade> ITEMS_GRENADE = new BulkDeferredHolder<>(
	    SubtypeGrenade.values(),
	    subtype -> ITEMS.register(subtype.tag(), id -> new ItemGrenade(subtype.explosiveType, id)));
    public static final BulkDeferredHolder<Item, ItemMinecart, SubtypeMinecart> ITEMS_MINECART = new BulkDeferredHolder<>(
	    SubtypeMinecart.values(),
	    subtype -> ITEMS.register(subtype.tag(), id -> new ItemMinecart(subtype.explosiveType, id)));
    public static final BulkDeferredHolder<Item, ItemMissile, SubtypeMissile> ITEMS_MISSILE = new BulkDeferredHolder<>(
	    SubtypeMissile.values(), subtype -> ITEMS.register(subtype.tag(), id -> new ItemMissile(subtype, id)));

    public static final DeferredHolder<Item, ItemVoltaic> ITEM_AAMISSILE = ITEMS.register("aamissile",
	    id -> new ItemAAMissile(itemProps(id).stacksTo(10), BallistixCreativeTabs.MAIN,
		    () -> BallistixConfig.INSTANCE.SAM_CHANCE_TO_DESTROY.get()));
    public static final DeferredHolder<Item, ItemVoltaic> ITEM_AAMISSILEMK2 = ITEMS.register("aamissilemk2",
	    id -> new ItemAAMissile(itemProps(id).stacksTo(5), BallistixCreativeTabs.MAIN,
		    () -> BallistixConfig.INSTANCE.ANTIBALLISTICMISSILE_CHANCE_TO_DESTROY.get()));
    public static final DeferredHolder<Item, ItemVoltaic> ITEM_BULLET = ITEMS.register("bullet",
	    id -> new ItemVoltaic(itemProps(id).stacksTo(64), BallistixCreativeTabs.MAIN));
    public static final DeferredHolder<Item, ItemVoltaic> ITEM_DUSTPOISON = ITEMS.register("dustpoison",
	    id -> new ItemVoltaic(itemProps(id), BallistixCreativeTabs.MAIN));
    public static final DeferredHolder<Item, ItemRocketLauncher> ITEM_ROCKETLAUNCHER = ITEMS.register("rocketlauncher",
	    id -> new ItemRocketLauncher(id));
    public static final DeferredHolder<Item, ItemRadarGun> ITEM_RADARGUN = ITEMS.register("radargun",
	    id -> new ItemRadarGun(id));
    public static final DeferredHolder<Item, ItemTracker> ITEM_TRACKER = ITEMS.register("tracker",
	    id -> new ItemTracker(id));
    public static final DeferredHolder<Item, ItemScanner> ITEM_SCANNER = ITEMS.register("scanner",
	    id -> new ItemScanner(id));
    public static final DeferredHolder<Item, ItemLaserDesignator> ITEM_LASERDESIGNATOR = ITEMS
	    .register("laserdesignator", id -> new ItemLaserDesignator(id));
    public static final DeferredHolder<Item, ItemDefuser> ITEM_DEFUSER = ITEMS.register("defuser",
	    id -> new ItemDefuser(id));

    @EventBusSubscriber(value = Dist.CLIENT, modid = Ballistix.ID)
    private static class BallistixCreativeRegistry {

	@SubscribeEvent
	public static void registerItems(BuildCreativeModeTabContentsEvent event) {

	    ITEMS.getEntries().forEach(reg -> {

		if (reg.get() instanceof CreativeTabSupplier supplier && supplier.hasCreativeTab()
			&& supplier.isAllowedInCreativeTab(event.getTab())) {
		    List<ItemStack> toAdd = new ArrayList<>();
		    supplier.addCreativeModeItems(event.getTab(), toAdd);
		    event.acceptAll(toAdd);
		}

	    });

	}

    }

}
