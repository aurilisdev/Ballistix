package ballistix.datagen.server.tags;

import java.util.concurrent.CompletableFuture;

import ballistix.datagen.server.tags.types.BallistixBlockTagsProvider;
import ballistix.datagen.server.tags.types.BallistixDamageTagsProvider;
import ballistix.datagen.server.tags.types.BallistixItemTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public class BallistixTagsProvider {

    // 1.21.4: must go through the event's addProvider(T). DataGenerator.addProvider
    // still
    // requires the leading boolean and is not what GatherDataEvent exposes. The
    // ExistingFileHelper parameter is gone along with the helper itself.
    public static void addTagProviders(GatherDataEvent.Client event, PackOutput output,
	    CompletableFuture<HolderLookup.Provider> lookupProvider) {
	BallistixBlockTagsProvider blockProvider = new BallistixBlockTagsProvider(output, lookupProvider);
	event.addProvider(blockProvider);
	event.addProvider(new BallistixItemTagsProvider(output, lookupProvider, blockProvider));
	event.addProvider(new BallistixDamageTagsProvider(output, lookupProvider));
    }

}
