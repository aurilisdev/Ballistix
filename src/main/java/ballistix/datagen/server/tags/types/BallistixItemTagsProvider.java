package ballistix.datagen.server.tags.types;

import java.util.concurrent.CompletableFuture;

import ballistix.Ballistix;
import ballistix.common.tags.BallistixTags;
import ballistix.datagen.server.tags.ValueTagAppender;
import ballistix.registers.BallistixItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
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

    // MC 26.2: tag datagen adds ResourceKeys, not runtime values. The covariant appender keeps the
    // value-based add(...) call site below unchanged (same pattern as the block provider and
    // Electrodynamics/Nuclear-Science/Modular-Forcefields).
    @Override
    protected ValueTagAppender<Item> tag(TagKey<Item> tag) {
	return new ValueTagAppender<>(super.tag(tag),
		value -> ResourceKey.create(Registries.ITEM, BuiltInRegistries.ITEM.getKey(value)));
    }

    @Override
    protected void addTags(Provider pProvider) {

	tag(BallistixTags.Items.DUST_POISON).add(BallistixItems.ITEM_DUSTPOISON.get());

    }

}
