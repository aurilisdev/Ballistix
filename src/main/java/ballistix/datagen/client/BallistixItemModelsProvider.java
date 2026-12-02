package ballistix.datagen.client;

import ballistix.Ballistix;
import ballistix.common.block.subtype.SubtypeBallistixMachine;
import ballistix.common.block.subtype.SubtypeMissile;
import ballistix.common.item.ItemGrenade.SubtypeGrenade;
import ballistix.common.item.ItemMinecart.SubtypeMinecart;
import ballistix.registers.BallistixBlocks;
import ballistix.registers.BallistixItems;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import voltaic.datagen.utils.client.BaseItemModelsProvider;

public class BallistixItemModelsProvider extends BaseItemModelsProvider {

    // 1.21.4: the ExistingFileHelper constructor parameter is gone along with the
    // helper,
    // and BaseModelProvider declares getName() abstract so every provider supplies
    // one.
    public BallistixItemModelsProvider(PackOutput output) {
	super(output, Ballistix.ID);
    }

    @Override
    public String getName() {
	return "Item Models: " + modID;
    }

    @Override
    protected void registerModels() {

	for (SubtypeGrenade grenade : SubtypeGrenade.values()) {
	    layeredItem(BallistixItems.ITEMS_GRENADE.getValue(grenade), Parent.GENERATED,
		    itemLoc("grenade/" + name(BallistixItems.ITEMS_GRENADE.getValue(grenade))));
	}

	for (SubtypeMinecart minecart : SubtypeMinecart.values()) {
	    layeredItem(BallistixItems.ITEMS_MINECART.getValue(minecart), Parent.GENERATED,
		    itemLoc("minecart/" + name(BallistixItems.ITEMS_MINECART.getValue(minecart))));

	}

	layeredItem(BallistixItems.ITEM_DEFUSER, Parent.GENERATED, itemLoc(name(BallistixItems.ITEM_DEFUSER)));
	layeredItem(BallistixItems.ITEM_DUSTPOISON, Parent.GENERATED, itemLoc(name(BallistixItems.ITEM_DUSTPOISON)));
	layeredItem(BallistixItems.ITEM_LASERDESIGNATOR, Parent.GENERATED,
		itemLoc(name(BallistixItems.ITEM_LASERDESIGNATOR)));
	layeredItem(BallistixItems.ITEM_RADARGUN, Parent.GENERATED, itemLoc(name(BallistixItems.ITEM_RADARGUN)));
	layeredItem(BallistixItems.ITEM_SCANNER, Parent.GENERATED, itemLoc(name(BallistixItems.ITEM_SCANNER)));
	layeredItem(BallistixItems.ITEM_BULLET, Parent.GENERATED, itemLoc(name(BallistixItems.ITEM_BULLET)));

	simpleBlockItem(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchercontrolpaneltier1),
		existingBlock(blockLoc("launchercontrolpaneltier1"))).transforms().transform(ItemDisplayContext.GUI)
		.scale(0.6f).rotation(30.0F, 225.0F, 0.0F).translation(0, -1, 0).end();
	simpleBlockItem(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchercontrolpaneltier2),
		existingBlock(blockLoc("launchercontrolpaneltier2"))).transforms().transform(ItemDisplayContext.GUI)
		.scale(0.6f).rotation(30.0F, 225.0F, 0.0F).translation(0, -1, 0).end();
	simpleBlockItem(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchercontrolpaneltier3),
		existingBlock(blockLoc("launchercontrolpaneltier3"))).transforms().transform(ItemDisplayContext.GUI)
		.scale(0.6f).rotation(30.0F, 225.0F, 0.0F).translation(0, -1, 0).end();

	simpleBlockItem(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchersupportframetier1),
		existingBlock(blockLoc("launchersupportframetier1"))).transforms().transform(ItemDisplayContext.GUI)
		.scale(0.45F).rotation(30.0F, 225.0F, 0.0F).translation(0, -3.2f, 0).end();
	simpleBlockItem(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchersupportframetier2),
		existingBlock(blockLoc("launchersupportframetier2"))).transforms().transform(ItemDisplayContext.GUI)
		.scale(0.45F).rotation(30.0F, 225.0F, 0.0F).translation(0, -3.2f, 0).end();
	simpleBlockItem(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchersupportframetier3),
		existingBlock(blockLoc("launchersupportframetier3"))).transforms().transform(ItemDisplayContext.GUI)
		.scale(0.45F).rotation(30.0F, 225.0F, 0.0F).translation(0, -3.2f, 0).end();

	simpleBlockItem(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launcherplatformtier1),
		existingBlock(blockLoc("launcherplatformtier1"))).transforms().transform(ItemDisplayContext.GUI)
		.scale(0.4F).translation(0, -2.2f, 0).rotation(30.0F, 225.0F, 0.0F).end();
	simpleBlockItem(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launcherplatformtier2),
		existingBlock(blockLoc("launcherplatformtier2"))).transforms().transform(ItemDisplayContext.GUI)
		.scale(0.4F).translation(0, -2.2f, 0).rotation(30.0F, 225.0F, 0.0F).end();
	simpleBlockItem(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launcherplatformtier3),
		existingBlock(blockLoc("launcherplatformtier3"))).transforms().transform(ItemDisplayContext.GUI)
		.scale(0.4F).translation(0, -2.2f, 0).rotation(30.0F, 225.0F, 0.0F).end();
	simpleBlockItem(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.radar),
		existingBlock(blockLoc("radarfull"))).transforms()
		//
		.transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(0, -1.5F, 0).scale(0.45F).end()
		//
		.transform(ItemDisplayContext.GROUND).rotation(0, 0, 0).translation(0, 3, 0).scale(0.25F).end()
		//
		.transform(ItemDisplayContext.FIXED).rotation(0, 0, 0).translation(0, 0, 0).scale(0.5F).end()
		//
		.transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 2.5F, 0)
		.scale(0.375F).end()
		//
		.transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).translation(0, 0, 0)
		.scale(0.40F).end()
		//
		.transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).rotation(75, 225, 0).translation(0, 2.5F, 0)
		.scale(0.375F).end()
		//
		.transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).translation(0, 0, 0)
		.scale(0.40F).end();

	simpleBlockItem(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.firecontrolradar),
		existingBlock(blockLoc("firecontrolradarfull"))).transforms()
		//
		.transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(0, -1.5F, 0).scale(0.45F).end()
		//
		.transform(ItemDisplayContext.GROUND).rotation(0, 0, 0).translation(0, 3, 0).scale(0.25F).end()
		//
		.transform(ItemDisplayContext.FIXED).rotation(0, 0, 0).translation(0, 0, 0).scale(0.5F).end()
		//
		.transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 2.5F, 0)
		.scale(0.375F).end()
		//
		.transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).translation(0, 0, 0)
		.scale(0.40F).end()
		//
		.transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).rotation(75, 225, 0).translation(0, 2.5F, 0)
		.scale(0.375F).end()
		//
		.transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).translation(0, 0, 0)
		.scale(0.40F).end();

	simpleBlockItem(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.samturret),
		existingBlock(blockLoc("samturretitem"))).transforms().transform(ItemDisplayContext.GUI).scale(0.5F)
		.rotation(30.0F, 225.0F, 0.0F).end();
	simpleBlockItem(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.esmtower),
		existingBlock(blockLoc("esmtower"))).transforms().transform(ItemDisplayContext.GUI).scale(0.3F)
		.rotation(30.0F, 225.0F, 0.0F).end();
	simpleBlockItem(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.ciwsturret),
		existingBlock(blockLoc("ciwsturretitem"))).transforms().transform(ItemDisplayContext.GUI).scale(0.5F)
		.rotation(30.0F, 225.0F, 0.0F).end();
	simpleBlockItem(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.laserturret),
		existingBlock(blockLoc("laserturretitem"))).transforms().transform(ItemDisplayContext.GUI).scale(0.5F)
		.rotation(30.0F, 225.0F, 0.0F).end();
	simpleBlockItem(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.railgunturret),
		existingBlock(blockLoc("railgunturretitem"))).transforms().transform(ItemDisplayContext.GUI).scale(0.5F)
		.rotation(30.0F, 225.0F, 0.0F).end();

	// layeredBuilder(name(BallistixItems.ITEM_RANGEUPGRADE), Parent.GENERATED,
	// itemLoc("upgrade/" +
	// SubtypeItemUpgrade.range.tag())).transforms().transform(ItemDisplayContext.GUI).scale(0.8F).end();

	// 1.21.4: an item only gets a baked model when a client item definition exists
	// for it, and
	// the datagen helpers above only emit one for models they generate themselves.
	// These items
	// keep their hand-written models under models/item/, so point definitions at
	// them here.
	specialItem(BallistixItems.ITEM_AAMISSILE.get());
	specialItem(BallistixItems.ITEM_AAMISSILEMK2.get());
	specialItem(BallistixItems.ITEM_ROCKETLAUNCHER.get());
	for (SubtypeMissile missile : SubtypeMissile.values()) {
	    specialItem(BallistixItems.ITEMS_MISSILE.getValue(missile));
	}
    }

    /**
     * Registers the 1.21.4 client item definition of an item whose model JSON is
     * committed by hand under {@code models/item/}. 1.21.4 no longer resolves an
     * item's model from a file named after it, so without this definition the item
     * renders as nothing.
     */
    private void specialItem(Item item) {
	String itemName = name(item);
	models.clientItem(itemName, models.getExistingFile(Ballistix.rl("item/" + itemName)));
    }

}
