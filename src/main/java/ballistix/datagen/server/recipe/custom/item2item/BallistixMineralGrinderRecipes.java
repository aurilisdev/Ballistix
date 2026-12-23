package ballistix.datagen.server.recipe.custom.item2item;

import ballistix.Ballistix;
import ballistix.registers.BallistixItems;
import electrodynamics.datagen.server.recipe.types.custom.item2item.ElectrodynamicsMineralGrinderRecipes;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.worldgen.BootstrapContextAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;

public class BallistixMineralGrinderRecipes extends ElectrodynamicsMineralGrinderRecipes {

    public BallistixMineralGrinderRecipes() {
	super(Ballistix.ID);
    }

    // 1.21.4: AbstractRecipeGenerator.addRecipes now also receives the registry
    // lookup,
    // because Volt's recipe builders take registries as a trailing argument.
    @Override
    public void addRecipes(RecipeOutput output, BootstrapContextAccess registries) {

	newRecipe(new ItemStack(BallistixItems.ITEM_DUSTPOISON.get(), 2), 0.1F, MINERALGRINDER_REQUIRED_TICKS,
		MINERALGRINDER_USAGE_PER_TICK, "poison_dust_from_rotten_flesh", modID, registries)
		//
		.addItemStackInput(new ItemStack(Items.ROTTEN_FLESH))
		//
		.save(output.withConditions(new ModLoadedCondition("electrodynamics")));

    }

}
