package ballistix.datagen.server.tags.types;

import java.util.concurrent.CompletableFuture;

import ballistix.Ballistix;
import ballistix.common.tags.BallistixTags;
import ballistix.datagen.server.tags.ValueTagAppender;
import ballistix.registers.BallistixBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import voltaic.common.block.BlockMachine;

public class BallistixBlockTagsProvider extends BlockTagsProvider {

    // 1.21.4: BlockTagsProvider's trailing ExistingFileHelper constructor argument
    // is gone
    // along with the helper itself, and addTags takes a HolderLookup.Provider.
    public BallistixBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
	super(output, lookupProvider, Ballistix.ID);
    }

    // MC 26.2: tag datagen adds ResourceKeys, not runtime values. The covariant appender keeps the
    // value-based add(...) call sites below unchanged (same pattern as Electrodynamics/Nuclear-Science/Modular-Forcefields).
    @Override
    protected ValueTagAppender<Block> tag(TagKey<Block> tag) {
	return new ValueTagAppender<>(super.tag(tag),
		value -> ResourceKey.create(Registries.BLOCK, BuiltInRegistries.BLOCK.getKey(value)));
    }

    @Override
    protected void addTags(Provider provider) {

	tag(BlockTags.MINEABLE_WITH_PICKAXE)
		.add(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getAllValuesArray(new BlockMachine[0]));

	tag(BlockTags.NEEDS_STONE_TOOL)
		.add(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getAllValuesArray(new BlockMachine[0]));

	tag(BallistixTags.Blocks.WHITELISTED_TURRET_BLOCKS)
		//
		// MC 26.2: BlockTags no longer re-exports every shared tag; the sapling tag lives on as
		// BlockItemTags.SAPLINGS and its block-side key comes off the record accessor.
		.addTags(BlockTags.FLOWERS, BlockTags.CORALS, BlockTags.FIRE, BlockItemTags.SAPLINGS.block(),
			BlockTags.CROPS, BlockTags.BUTTONS, BlockTags.PRESSURE_PLATES, BlockTags.CLIMBABLE)
		//
		.add(Blocks.SNOW, Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM,
			Blocks.VINE, Blocks.CAKE);

    }

}
