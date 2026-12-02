package ballistix.datagen.server.tags.types;

import java.util.concurrent.CompletableFuture;

import ballistix.Ballistix;
import ballistix.registers.BallistixDamageTypes;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.DamageTypeTagsProvider;
import net.minecraft.tags.DamageTypeTags;

public class BallistixDamageTagsProvider extends DamageTypeTagsProvider {

    // 1.21.4: trailing ExistingFileHelper constructor argument is gone along with
    // the helper.
    public BallistixDamageTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider) {
	super(output, lookupProvider, Ballistix.ID);
    }

    @Override
    protected void addTags(Provider provider) {
	tag(DamageTypeTags.BYPASSES_ARMOR).add(BallistixDamageTypes.CHEMICAL_GAS, BallistixDamageTypes.TOXIN,
		BallistixDamageTypes.FROSTBITE);
	tag(DamageTypeTags.BYPASSES_EFFECTS).add(BallistixDamageTypes.CHEMICAL_GAS, BallistixDamageTypes.SHRAPNEL,
		BallistixDamageTypes.CIWS_BULLET, BallistixDamageTypes.LASER_TURRET,
		BallistixDamageTypes.RAILGUN_ROUND); // bypasses magic
	tag(DamageTypeTags.NO_KNOCKBACK).add(BallistixDamageTypes.CHEMICAL_GAS, BallistixDamageTypes.LASER_TURRET,
		BallistixDamageTypes.VIRUS, BallistixDamageTypes.TOXIN, BallistixDamageTypes.FROSTBITE);
	// tag(DamageTypeTags.BYPASSES_COOLDOWN).add(BallistixDamageTypes.CIWS_BULLET,
	// BallistixDamageTypes.LASER_TURRET);
    }

}
