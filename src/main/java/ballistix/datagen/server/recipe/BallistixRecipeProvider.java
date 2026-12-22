package ballistix.datagen.server.recipe;

import ballistix.datagen.server.recipe.custom.item2item.BallistixMineralGrinderRecipes;
import ballistix.datagen.server.recipe.vanilla.BallistixCraftingTableRecipes;
import net.minecraft.advancements.Advancement;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;
import voltaic.datagen.utils.server.recipe.BaseRecipeProvider;

/**
 * MC 26.3 port (mirrors nuclearscience.datagen...NuclearScienceRecipeProvider).
 *
 * RecipeProvider.Runner is gone and providers are no longer DataProviders - the datapack
 * registry gatherer builds this one via .recipe(...) with the recipe and advancement
 * bootstrap contexts, wired in ballistix.datagen.DataGenerators. The generator list lives
 * directly in addRecipes(), exactly like the Voltaic / Electrodynamics / Nuclear Science /
 * Modular Forcefields ports.
 */
public class BallistixRecipeProvider extends BaseRecipeProvider {

    public BallistixRecipeProvider(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        super(recipes, advancements);
    }

    @Override
    public void addRecipes() {
        generators.add(new BallistixCraftingTableRecipes());
        generators.add(new BallistixMineralGrinderRecipes());
    }

}