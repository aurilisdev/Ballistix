package ballistix.datagen;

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
import ballistix.registers.BallistixDispenseBehaviors;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import voltaic.datagen.utils.client.BaseLangKeyProvider;

/**
 * MC 26.3 port (mirrors nuclearscience.datagen.DataGenerators): the damage-type
 * registry, block loot tables and the recipe provider ride the shared
 * registry-entries pipeline via GatherDataRegistryEntriesEvent instead of a
 * local DatapackBuiltinEntriesProvider and addProvider wiring; the gatherer
 * routes each registry to the right layer automatically. Client assets and the
 * tag providers still run from GatherDataEvent.Client in one clientData run;
 * getLookupProvider() is gone and the reloadable lookup chain covers the tag
 * providers (the builtin damage-type entries resolve through the same pipeline,
 * so no explicit DataGenComponents binding is needed anymore).
 */
@EventBusSubscriber(modid = Ballistix.ID, value = Dist.CLIENT)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherDataRegistryEntries(GatherDataRegistryEntriesEvent event) {
	event.add(Registries.DAMAGE_TYPE, BallistixDamageTypes::registerTypes)
		// MC 26.4: the per-item dispenser behavior map is now these datapack-synced
		// lists;
		// the codec types ride UnifiedBallistixRegister's DeferredRegister instead.
		.add(Registries.DISPENSE_BEHAVIOR, BallistixDispenseBehaviors::registerDatapackEntries)
		.lootTable(new LootTableProvider.SubProviderEntry(BallistixLootTablesProvider::new,
			LootContextParamSets.BLOCK))
		//
		.recipe(BallistixRecipeProvider::new);
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
	// MC 26.4: providers are registered through factory lambdas that receive the
	// mod-bound
	// PackOutput, so no generator/output is held here any more. The reloadable
	// lookup chain
	// resolves the world registries too, so this one future covers the tag
	// providers.
	CompletableFuture<HolderLookup.Provider> lookupProvider = event.registries();

	BallistixTagsProvider.addTagProviders(event, lookupProvider);

	// --- client assets ---

	event.addProvider(output -> new BallistixBlockStateProvider(output));
	event.addProvider(output -> new BallistixItemModelsProvider(output));
	event.addProvider(output -> new BallistixLangKeyProvider(output, BaseLangKeyProvider.Locale.EN_US));
	event.addProvider(output -> new BallistixSoundProvider(output));

    }

}