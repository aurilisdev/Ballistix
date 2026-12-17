package ballistix.compatibility.jei;

import ballistix.Ballistix;
import ballistix.compatibility.jei.util.psuedorecipes.BallistixPsuedoRecipes;
import ballistix.registers.BallistixItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.Identifier;
import voltaic.api.item.IItemElectric;
import voltaic.compatibility.jei.VoltaicJEIPlugin;

@JeiPlugin
public class BallistixJEIPlugin implements IModPlugin {

    public static final Identifier ID = Ballistix.rl("jei");

    @Override
    public Identifier getPluginUid() {
	return ID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
	for (var entry : BallistixItems.ITEMS.getEntries()) {
	    if (entry.get() instanceof IItemElectric) {
		VoltaicJEIPlugin.registerItemVariants(registration, entry.get());
	    }
	}
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
	BallistixPsuedoRecipes.addBallistixRecipes();

	ballistixInfoTabs(registration);

    }

    private static void ballistixInfoTabs(IRecipeRegistration registration) {

//		for (ItemStack itemStack : BallistixPsuedoRecipes.BALLISTIX_ITEMS) {
//			//registration.addIngredientInfo(itemStack, VanillaTypes.ITEM_STACK, Component.translatable("jei.info.item." + BuiltInRegistries.ITEM.getKey(itemStack.getItem()).getPath()));
//		}

    }

}
