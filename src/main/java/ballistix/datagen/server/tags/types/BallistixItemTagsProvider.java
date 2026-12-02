package ballistix.datagen.server.tags.types;

import java.util.concurrent.CompletableFuture;

import ballistix.Ballistix;
import ballistix.common.tags.BallistixTags;
import ballistix.registers.BallistixItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.neoforged.neoforge.common.data.BlockTagsProvider;

public class BallistixItemTagsProvider extends ItemTagsProvider {

    // 1.21.4: trailing ExistingFileHelper constructor argument is gone along with
    // the helper.
    public BallistixItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
	    BlockTagsProvider provider) {
	super(output, lookupProvider, provider.contentsGetter(), Ballistix.ID);
    }

    @Override
    protected void addTags(Provider pProvider) {

	tag(BallistixTags.Items.DUST_POISON).add(BallistixItems.ITEM_DUSTPOISON.get());

    }

}
