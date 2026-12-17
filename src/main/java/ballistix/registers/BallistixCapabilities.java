package ballistix.registers;

import ballistix.Ballistix;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import voltaic.Voltaic;
import voltaic.prefab.item.CapabilityForgeEnergyItem;
import voltaic.prefab.tile.GenericTile;
import voltaic.registers.VoltaicCapabilities;

@EventBusSubscriber(modid = Ballistix.ID)
public class BallistixCapabilities {

    @SubscribeEvent
    public static void register(RegisterCapabilitiesEvent event) {

	BallistixTiles.BLOCK_ENTITY_TYPES.getEntries().forEach(entry -> {
	    BlockEntityType<? extends GenericTile> type = (BlockEntityType<? extends GenericTile>) entry.get();
	    if (type == null) {
		throw new IllegalStateException("Missing block entity type: " + entry.getId());
	    }
	    event.registerBlockEntity(VoltaicCapabilities.CAPABILITY_ELECTRODYNAMIC_BLOCK,
		    type, GenericTile::getElectrodynamicCapability);
	    event.registerBlockEntity(Capabilities.Fluid.BLOCK,
		    type, GenericTile::getFluidHandlerCapability);
	    event.registerBlockEntity(VoltaicCapabilities.CAPABILITY_GASHANDLER_BLOCK,
		    type, GenericTile::getGasHandlerCapability);
	    event.registerBlockEntity(Capabilities.Item.BLOCK,
		    type, GenericTile::getItemHandlerCapability);
	    event.registerBlockEntity(Capabilities.Energy.BLOCK,
		    type, GenericTile::getForgeEnergyCapability);
	});

	event.registerItem(Capabilities.Energy.ITEM,
		(itemstack, context) -> !Voltaic.isForgeEnergyEnabled() ? null
			: new CapabilityForgeEnergyItem(itemstack, true, false),
		BallistixItems.ITEM_DEFUSER.get(), BallistixItems.ITEM_LASERDESIGNATOR.get(),
		BallistixItems.ITEM_RADARGUN.get(), BallistixItems.ITEM_SCANNER.get(),
		BallistixItems.ITEM_TRACKER.get());
    }

}
