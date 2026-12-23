package ballistix;

import java.util.List;

import com.mojang.logging.LogUtils;

import ballistix.api.blast.RegisterBlastEvent;
import ballistix.client.BallistixClientRegister;
import ballistix.common.blast.util.thread.ThreadSimpleBlast;
import ballistix.common.block.BallistixVoxelShapes;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.item.ItemGrenade;
import ballistix.common.item.ItemMinecart;
import ballistix.common.settings.BallistixConfig;
import ballistix.common.tags.BallistixTags;
import ballistix.registers.BallistixItems;
import ballistix.registers.UnifiedBallistixRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.progress.ProgressMeter;
import net.neoforged.fml.loading.progress.StartupNotificationManager;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(Ballistix.ID)
@EventBusSubscriber(modid = Ballistix.ID)
public final class Ballistix {

    public static final String ID = "ballistix";
    public static final String NAME = "Ballistix";

    public static final String NUCLEAR_SCIENCE_ID = "nuclearscience";
    public static final String GRIEF_DEFENDER_ID = "griefdefender";

    public static final boolean MFFS_LOADED = ModList.get().isLoaded("modularforcefields");

    public Ballistix(IEventBus bus, ModContainer container) {
	// 26.3: COMMON removed; LOCAL keeps both-sides loading without sync. Historical
	// filename preserved on purpose.
	container.registerConfig(ModConfig.Type.LOCAL, BallistixConfig.INSTANCE.SPEC, "ballistix-local.toml");
	if (FMLEnvironment.getDist() == Dist.CLIENT) {
	    container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
	}
	BallistixVoxelShapes.init();
	UnifiedBallistixRegister.register(bus);
	// MC 26.4: menu screens, particle providers, entity/BER renderers and the
	// range-select
	// item model property are deferred registers that must bind while mod
	// construction runs.
	if (FMLEnvironment.getDist() == Dist.CLIENT) {
	    BallistixClientRegister.registerClientRegistries(bus);
	}
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
	BallistixTags.init();
	// Shape generation is world-independent. Leave the client thread free to draw
	// the loading overlay.
	if (BallistixConfig.INSTANCE.SHOULD_CACHE_EXPLOSIONS.get()) {
	    preloadBlastShapes();
	} else {
	    LogUtils.getLogger().info("Ballistix: explosion shape preload disabled");
	}
	// Moved here due to config file not being loaded until now
	event.enqueueWork(() -> {
	    RegisterBlastEvent registerBlastEvent = new RegisterBlastEvent();
	    ModLoader.postEvent(registerBlastEvent);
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
	BallistixConfig config = BallistixConfig.INSTANCE;
	List<BlastShape> shapes = List.of(
		new BlastShape(SubtypeBlast.antimatter, config.EXPLOSIVE_ANTIMATTER_RADIUS.getAsDouble(), false),
		new BlastShape(SubtypeBlast.darkmatter, config.EXPLOSIVE_DARKMATTER_RADIUS.getAsDouble(), false),
		new BlastShape(SubtypeBlast.largeantimatter, config.EXPLOSIVE_LARGEANTIMATTER_RADIUS.getAsDouble(),
			false),
		new BlastShape(SubtypeBlast.nuclear, config.EXPLOSIVE_NUCLEAR_RADIATION_RADIUS.getAsDouble(), false),
		new BlastShape(SubtypeBlast.emp, config.EXPLOSIVE_EMP_RADIUS.getAsDouble(), false),
		new BlastShape(SubtypeBlast.sonic, config.EXPLOSIVE_SONIC_RADIUS.getAsDouble(), true),
		new BlastShape(SubtypeBlast.hypersonic, config.EXPLOSIVE_HYPERSONIC_RADIUS.getAsDouble(), true),
		new BlastShape(SubtypeBlast.endothermic, config.EXPLOSIVE_ENDOTHERMIC_RADIUS.getAsDouble(), true),
		new BlastShape(SubtypeBlast.infestive, config.EXPLOSIVE_INFESTIVE_RADIUS.getAsDouble(), false),
		new BlastShape(SubtypeBlast.exothermic, config.EXPLOSIVE_EXOTHERMIC_RADIUS.getAsDouble(), false));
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

    public static final Identifier rl(String path) {
	return Identifier.fromNamespaceAndPath(Ballistix.ID, path);
    }

}
