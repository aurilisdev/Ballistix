package ballistix.datagen.server.tags;

import java.util.concurrent.CompletableFuture;

import ballistix.datagen.server.tags.types.BallistixBlockTagsProvider;
import ballistix.datagen.server.tags.types.BallistixDamageTagsProvider;
import ballistix.datagen.server.tags.types.BallistixItemTagsProvider;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public class BallistixTagsProvider {

    // MC 26.4: addProvider takes a factory lambda that receives the mod-bound
    // PackOutput, so no
    // shared output is held here. The ExistingFileHelper era stays gone.
    // Registering the block
    // provider first keeps the historical ordering.
    public static void addTagProviders(GatherDataEvent.Client event,
	    CompletableFuture<HolderLookup.Provider> lookupProvider) {
	event.addProvider(tagOutput -> new BallistixBlockTagsProvider(tagOutput, lookupProvider));
	// 1.21.8: NeoForge's ItemTagsProvider resolves the block-tag side on its own,
	// so the block
	// provider is no longer threaded into the item provider.
	event.addProvider(tagOutput -> new BallistixItemTagsProvider(tagOutput, lookupProvider));
	event.addProvider(tagOutput -> new BallistixDamageTagsProvider(tagOutput, lookupProvider));
    }

}
