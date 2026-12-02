package ballistix.datagen.server.recipe;

import java.util.concurrent.CompletableFuture;

import ballistix.datagen.server.recipe.custom.item2item.BallistixMineralGrinderRecipes;
import ballistix.datagen.server.recipe.vanilla.BallistixCraftingTableRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import voltaic.datagen.utils.server.recipe.BaseRecipeProvider;

/**
 * MC 1.21.4 port.
 *
 * RecipeProvider is no longer a DataProvider, so DataGenerators can no longer
 * hand it to addProvider directly. RecipeProvider.Runner is the DataProvider
 * now: it owns the PackOutput and creates the real provider once the registry
 * lookup future completes. This mirrors NeoForge's own
 * NeoForgeRecipeProvider.Runner and the Voltaic / Electrodynamics / Nuclear
 * Science / Modular Forcefields ports.
 *
 * The generator list moved into the inner provider, because BaseRecipeProvider
 * already owns generators plus the registries/output those
 * AbstractRecipeGenerator instances need.
 */
public class BallistixRecipeProvider extends RecipeProvider.Runner {

    public BallistixRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
	super(output, lookupProvider);
    }

    @Override
    protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
	return new BallistixRecipes(registries, output);
    }

    @Override
    public String getName() {
	return "Ballistix Recipes";
    }

    private static class BallistixRecipes extends BaseRecipeProvider {

	protected BallistixRecipes(HolderLookup.Provider registries, RecipeOutput output) {
	    super(registries, output);
	}

	@Override
	public void addRecipes() {
	    generators.add(new BallistixCraftingTableRecipes());
	    generators.add(new BallistixMineralGrinderRecipes());
	}

    }

}