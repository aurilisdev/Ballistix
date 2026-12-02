package ballistix.datagen.client;

import java.util.Locale;

import ballistix.Ballistix;
import ballistix.common.block.subtype.SubtypeBallistixMachine;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.registers.BallistixBlocks;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import voltaic.Voltaic;
import voltaic.datagen.utils.client.BaseBlockstateProvider;
import voltaic.datagen.utils.client.model.ModelFile;

public class BallistixBlockStateProvider extends BaseBlockstateProvider {

    // 1.21.4: the ExistingFileHelper constructor parameter is gone along with the
    // helper,
    // and with it Volt's trackGenerated() cross-mod texture tracking - Voltaic's
    // ModelWriter documents that generated-model tracking and texture-existence
    // assertions are deliberately dropped rather than faked. The registration hook
    // was
    // renamed from registerStatesAndModels() to registerModels(), and
    // BaseModelProvider
    // declares getName() abstract so every provider supplies one.
    public BallistixBlockStateProvider(PackOutput output) {
	super(output, Ballistix.ID);
    }

    @Override
    public String getName() {
	return "Block States: " + modID;
    }

    @Override
    protected void registerModels() {

	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.attractive),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.breaching),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.chemical),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.condensive),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.contagious),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.debilitation),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.emp),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.fragmentation),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.incendiary),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.nuclear),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.obsidian),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.repulsive),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.shrapnel),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);
	// simpleExplosive(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.thermobaric),
	// ExplosiveParent.EXPLOSIVE_MODEL_ONE, true);

	// Tier 0
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.obsidian),
		existingBlock(blockLoc("explosiveobsidian")), true);
	// Tier 1
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.chemical),
		existingBlock(blockLoc("explosivechemical")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.attractive),
		existingBlock(blockLoc("explosiveattractive")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.repulsive),
		existingBlock(blockLoc("explosiverepulsive")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.incendiary),
		existingBlock(blockLoc("explosiveincendiary")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.shrapnel),
		existingBlock(blockLoc("explosiveshrapnel")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.condensive),
		existingBlock(blockLoc("explosivecondensive")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.anvil),
		existingBlock(blockLoc("explosiveanvil")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.infestive),
		existingBlock(blockLoc("explosiveinfestive")), true);
	// Tier 2
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.thermobaric),
		existingBlock(blockLoc("explosivethermobaric")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.breaching),
		existingBlock(blockLoc("explosivebreaching")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.debilitation),
		existingBlock(blockLoc("explosivedebilitation")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.contagious),
		existingBlock(blockLoc("explosivecontagious")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.fragmentation),
		existingBlock(blockLoc("explosivefragmentation")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.sonic),
		existingBlock(blockLoc("explosivesonic")), true);
	// Tier 3
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.antigravity),
		existingBlock(blockLoc("explosiveantigravity")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.emp),
		existingBlock(blockLoc("explosiveemp")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.exothermic),
		existingBlock(blockLoc("explosiveexothermic")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.endothermic),
		existingBlock(blockLoc("explosiveendothermic")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.ender),
		existingBlock(blockLoc("explosiveender")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.hypersonic),
		existingBlock(blockLoc("explosivehypersonic")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.rejuvination),
		existingBlock(blockLoc("explosiverejuvination")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.nuclear),
		existingBlock(blockLoc("explosivenuclear")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.antimatter),
		existingBlock(blockLoc("explosiveantimatter")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.darkmatter),
		existingBlock(blockLoc("explosivedarkmatter")), true);
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.largeantimatter),
		existingBlock(blockLoc("explosivelargeantimatter")), true);
	// Other
	simpleBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.landmine),
		existingBlock(BallistixBlocks.BLOCKS_EXPLOSIVE.getValue(SubtypeBlast.landmine)), true);

	horrRotatedBlock(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchercontrolpaneltier1),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE
			.getValue(SubtypeBallistixMachine.launchercontrolpaneltier1)),
		90, 0, false);
	horrRotatedBlock(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchercontrolpaneltier2),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE
			.getValue(SubtypeBallistixMachine.launchercontrolpaneltier2)),
		90, 0, false);
	horrRotatedBlock(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchercontrolpaneltier3),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE
			.getValue(SubtypeBallistixMachine.launchercontrolpaneltier3)),
		90, 0, false);

	horrRotatedBlock(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchersupportframetier1),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE
			.getValue(SubtypeBallistixMachine.launchersupportframetier1)),
		90, 0, false);
	horrRotatedBlock(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchersupportframetier2),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE
			.getValue(SubtypeBallistixMachine.launchersupportframetier2)),
		90, 0, false);
	horrRotatedBlock(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launchersupportframetier3),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE
			.getValue(SubtypeBallistixMachine.launchersupportframetier3)),
		90, 0, false);

	horrRotatedBlock(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launcherplatformtier1),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE
			.getValue(SubtypeBallistixMachine.launcherplatformtier1)),
		90, 0, false);
	horrRotatedBlock(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launcherplatformtier2),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE
			.getValue(SubtypeBallistixMachine.launcherplatformtier2)),
		90, 0, false);
	horrRotatedBlock(
		BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.launcherplatformtier3),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE
			.getValue(SubtypeBallistixMachine.launcherplatformtier3)),
		90, 0, false);

	horrRotatedBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.radar),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.radar)), 90, 0,
		false);
	horrRotatedBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.firecontrolradar),
		existingBlock(
			BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.firecontrolradar)),
		90, 0, false);
	horrRotatedBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.samturret),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.samturret)),
		false);
	horrRotatedBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.esmtower),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.esmtower)),
		false);
	horrRotatedBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.ciwsturret),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.ciwsturret)),
		false);
	horrRotatedBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.laserturret),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.laserturret)),
		false);
	horrRotatedBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.railgunturret),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.railgunturret)),
		false);
	ModelFile block = simpleBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.vls),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.vls)), true);
	if (block != null) {
	    block.transforms().transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(0, -2.8F, 0)
		    .scale(0.4F).end();
	}
	horrRotatedLitBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.airraidsiren),
		existingBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.airraidsiren)),
		existingBlock(blockLoc("airraidsirenon")), 90, 0, true);
	simpleBlock(BallistixBlocks.BLOCKS_BALLISTIXMACHINE.getValue(SubtypeBallistixMachine.proximitydetector), //
		// 1.21.4: NeoForge's models().cube(...) DSL is gone. Voltaic's ModelWriter
		// keeps the
		// same vanilla parent/texture contract, so this reproduces the committed output
		// (parent minecraft:block/cube with down/up/north/south/west/east) exactly.
		models.withExistingParent(SubtypeBallistixMachine.proximitydetector.tag(), "block/cube")
			.texture("down", blockLoc("proximitydetector_bottom"))
			.texture("up", blockLoc("proximitydetector_top"))
			.texture("north", blockLoc("proximitydetector_side"))
			.texture("south", blockLoc("proximitydetector_side"))
			.texture("west", blockLoc("proximitydetector_side"))
			.texture("east", blockLoc("proximitydetector_side"))
			.texture("particle", Voltaic.rl("block/steelcasing")),
		//
		true);

    }

    @SuppressWarnings("unused")
    private void simpleExplosive(Block block, ExplosiveParent parent, boolean registerItem) {
	// 1.21.4: the variant builder
	// (getVariantBuilder().partialState().setModels(...)) is gone
	// with NeoForge's model DSL. Voltaic's simpleBlock points a property-less
	// blockstate at a
	// model file, which is exactly what that chain did for a block with no
	// properties.
	ModelFile builder = models.withExistingParent(name(block), blockLoc(parent.toString()))
		.texture("3", blockLoc(name(block) + "base")).texture("particle", "#3");
	simpleBlock(block, builder);
	if (registerItem) {
	    simpleBlockItem(block, builder);
	}
    }

    public enum ExplosiveParent {

	EXPLOSIVE_MODEL_ONE;

	@Override
	public String toString() {
	    return super.toString().toLowerCase(Locale.ROOT).replaceAll("_", "");
	}

    }

}
