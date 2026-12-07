package ballistix;

import java.util.List;

import com.mojang.logging.LogUtils;

import ballistix.api.blast.RegisterBlastEvent;
import ballistix.client.BallistixClientRegister;
import ballistix.client.event.RegisterBlastRenderersEvent;
import ballistix.common.blast.util.thread.ThreadSimpleBlast;
import ballistix.common.block.BallistixVoxelShapes;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.item.ItemGrenade;
import ballistix.common.item.ItemMinecart;
import ballistix.common.packet.NetworkHandler;
import ballistix.common.settings.BallistixConstants;
import ballistix.common.tags.BallistixTags;
import ballistix.registers.BallistixItems;
import ballistix.registers.UnifiedBallistixRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.progress.ProgressMeter;
import net.minecraftforge.fml.loading.progress.StartupNotificationManager;
import voltaic.prefab.configuration.ConfigurationHandler;

@Mod(Ballistix.ID)
@EventBusSubscriber(modid = Ballistix.ID, bus = EventBusSubscriber.Bus.MOD)
public class Ballistix {

    public static final String ID = "ballistix";
    public static final String NAME = "Ballistix";

    public static final String NUCLEAR_SCIENCE_ID = "nuclearscience";
    public static final String GRIEF_DEFENDER_ID = "griefdefender";

    public static final boolean MFFS_LOADED = ModList.get().isLoaded("modularforcefields");

    public Ballistix() {
	ConfigurationHandler.registerConfig(BallistixConstants.class);
	BallistixVoxelShapes.init();
	IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
	UnifiedBallistixRegister.register(bus);
	// bus.register(bus);
	bus.register(RegisterBlastEvent.class);
	bus.register(RegisterBlastRenderersEvent.class);
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void onClientSetup(FMLClientSetupEvent event) {
	event.enqueueWork(() -> { BallistixClientRegister.setup(); });
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
	NetworkHandler.init();
	BallistixTags.init();
	event.enqueueWork(() -> {
	    // Voltaic loads the 1.20 config in parallel common setup. Read it after that phase.
	    if (BallistixConstants.SHOULD_CACHE_EXPLOSIONS) preloadBlastShapes();
	    RegisterBlastEvent registerBlastEvent = new RegisterBlastEvent();
	    ModLoader.get().postEvent(registerBlastEvent);
	    registerBlastEvent.stashBlasts();
	});
    }

    @SubscribeEvent
    public static void registerBlasts(RegisterBlastEvent event) {
	for (SubtypeBlast blast : SubtypeBlast.values()) {
	    event.registerBlast(blast);
	}
	for (ItemGrenade.SubtypeGrenade grenade : ItemGrenade.SubtypeGrenade.values()) {
	    event.registerGrenade(grenade.explosiveType, BallistixItems.ITEMS_GRENADE.getValue(grenade));
	}
	for (ItemMinecart.SubtypeMinecart minecart : ItemMinecart.SubtypeMinecart.values()) {
	    event.registerMinecart(minecart.explosiveType, BallistixItems.ITEMS_MINECART.getValue(minecart));
	}
    }

    private record BlastShape(SubtypeBlast type, double radius, boolean sorted) {
    }

    private static void preloadBlastShapes() {
	List<BlastShape> shapes = List.of(
		new BlastShape(SubtypeBlast.antimatter, BallistixConstants.EXPLOSIVE_ANTIMATTER_RADIUS, false),
		new BlastShape(SubtypeBlast.darkmatter, BallistixConstants.EXPLOSIVE_DARKMATTER_RADIUS, false),
		new BlastShape(SubtypeBlast.largeantimatter, BallistixConstants.EXPLOSIVE_LARGEANTIMATTER_RADIUS,
			false),
		new BlastShape(SubtypeBlast.nuclear, BallistixConstants.EXPLOSIVE_NUCLEAR_RADIATION_RADIUS, false),
		new BlastShape(SubtypeBlast.emp, BallistixConstants.EXPLOSIVE_EMP_RADIUS, false),
		new BlastShape(SubtypeBlast.sonic, BallistixConstants.EXPLOSIVE_SONIC_RADIUS, true),
		new BlastShape(SubtypeBlast.hypersonic, BallistixConstants.EXPLOSIVE_HYPERSONIC_RADIUS, true),
		new BlastShape(SubtypeBlast.endothermic, BallistixConstants.EXPLOSIVE_ENDOTHERMIC_RADIUS, true),
		new BlastShape(SubtypeBlast.infestive, BallistixConstants.EXPLOSIVE_INFESTIVE_RADIUS, false),
		new BlastShape(SubtypeBlast.exothermic, BallistixConstants.EXPLOSIVE_EXOTHERMIC_RADIUS, false));
	long start = System.nanoTime();
	StartupNotificationManager.addModMessage("Ballistix: preparing explosion shapes");
	ProgressMeter progress = StartupNotificationManager.prependProgressBar("Ballistix: preparing explosion shapes",
		shapes.size());
	try {
	    for (BlastShape shape : shapes) {
		progress.label("Ballistix: preparing " + shape.type().id().getPath());
		new ThreadSimpleBlast(null, BlockPos.ZERO, (int) shape.radius(), Integer.MAX_VALUE, null,
			shape.type().id(), shape.sorted()).run();
		progress.increment();
	    }
	    String summary = "Ballistix: prepared " + shapes.size() + " explosion shapes in "
		    + (System.nanoTime() - start) / 1_000_000L + " ms";
	    StartupNotificationManager.addModMessage(summary);
	    LogUtils.getLogger().info(summary);
	} finally {
	    progress.complete();
	}
    }

    public static final ResourceLocation rl(String path) {
	return new ResourceLocation(Ballistix.ID, path);
    }

}
