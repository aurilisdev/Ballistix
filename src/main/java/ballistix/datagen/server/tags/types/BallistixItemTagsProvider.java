package ballistix.datagen.server.tags.types;

import java.util.concurrent.CompletableFuture;

import ballistix.Ballistix;
import ballistix.common.tags.BallistixTags;
import ballistix.registers.BallistixItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.ItemTagsProvider;

public class BallistixItemTagsProvider extends ItemTagsProvider {

    // 1.21.4: trailing ExistingFileHelper constructor argument is gone along with
    // the helper.
    //
    // 1.21.8: net.minecraft.data.tags.ItemTagsProvider no longer exists -
    // NeoForge's own
    // net.neoforged.neoforge.common.data.ItemTagsProvider replaces it and reads the
    // block-tag side
    // itself, so the BlockTagsProvider/contentsGetter argument is gone too (same as
    // Nuclear Science
    // and Modular Forcefields).
    public BallistixItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
	super(output, lookupProvider, Ballistix.ID);
    }

    @Override
    protected void addTags(Provider pProvider) {

	tag(BallistixTags.Items.DUST_POISON).add(BallistixItems.ITEM_DUSTPOISON.get());

    }

}
