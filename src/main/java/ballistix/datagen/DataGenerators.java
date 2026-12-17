package ballistix.datagen;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import ballistix.Ballistix;
import ballistix.datagen.client.BallistixBlockStateProvider;
import ballistix.datagen.client.BallistixItemModelsProvider;
import ballistix.datagen.client.BallistixLangKeyProvider;
import ballistix.datagen.client.BallistixSoundProvider;
import ballistix.datagen.server.BallistixLootTablesProvider;
import ballistix.datagen.server.recipe.BallistixRecipeProvider;
import ballistix.datagen.server.tags.BallistixTagsProvider;
import ballistix.registers.BallistixDamageTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import voltaic.datagen.utils.client.BaseLangKeyProvider;
import voltaic.datagen.utils.server.DataGenComponents;

/**
 * MC 1.21.4 split datagen into GatherDataEvent.Client / GatherDataEvent.Server
 * and replaced the Gradle "data" run with clientData / serverData. Split
 * generation is supported but discouraged (two runs, two output folders), so
 * Ballistix - like Voltaic, Electrodynamics, Nuclear Science and Modular
 * Forcefields - generates BOTH client assets and server data from one
 * clientData run via GatherDataEvent.Client.
 *
 * Consequences of the split applied here: - event.includeClient() /
 * event.includeServer() were removed; the run type alone decides what runs, so
 * the two if-blocks collapsed into one. - event.getExistingFileHelper() was
 * removed together with net.neoforged.neoforge.common.data.ExistingFileHelper;
 * no helper is threaded in. - addProvider no longer takes a leading boolean
 * "enabled" flag, and it hangs off the event rather than the DataGenerator. -
 * the listener is registered on the client dist only, since it hangs off
 * GatherDataEvent.Client.
 */
@EventBusSubscriber(modid = Ballistix.ID, value = Dist.CLIENT)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {

	PackOutput output = event.getGenerator().getPackOutput();

	// MC 26.1: bind default data components before any provider runs, so the
	// new ItemStack(...) constructions in the recipe providers do not hit
	// "Components not bound yet" (Holder.Reference#components() is null until
	// bound; pure datagen never loads server resources). Same wiring as the
	// Electrodynamics and Nuclear-Science data generators.
	CompletableFuture<HolderLookup.Provider> lookupProvider = DataGenComponents.bindDefaultComponents(
		event.getLookupProvider());

	DatapackBuiltinEntriesProvider datapacks = new DatapackBuiltinEntriesProvider(output, lookupProvider,
		new RegistrySetBuilder()
			//
			.add(Registries.DAMAGE_TYPE, BallistixDamageTypes::registerTypes),
		//
		Set.of(Ballistix.ID));

	event.addProvider(new LootTableProvider(output, Collections.emptySet(), List.of(
		new LootTableProvider.SubProviderEntry(BallistixLootTablesProvider::new, LootContextParamSets.BLOCK)),
		lookupProvider));
	event.addProvider(new BallistixRecipeProvider(output, lookupProvider));
	event.addProvider(datapacks);
	// The damage-type tags must see the builtin entries this run contributes, so
	// they
	// chain off the datapack provider's registry view rather than the raw lookup.
	BallistixTagsProvider.addTagProviders(event, output, datapacks.getRegistryProvider());

	event.addProvider(new BallistixBlockStateProvider(output));
	event.addProvider(new BallistixItemModelsProvider(output));
	event.addProvider(new BallistixLangKeyProvider(output, BaseLangKeyProvider.Locale.EN_US));
	event.addProvider(new BallistixSoundProvider(output));

    }

}