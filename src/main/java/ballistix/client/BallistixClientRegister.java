package ballistix.client;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.Ballistix;
import ballistix.client.effect.GravitationalLens;
import ballistix.client.effect.OrbitingDebris;
import ballistix.client.event.RegisterBlastRenderersEvent;
import ballistix.client.guidebook.ModuleBallistix;
import ballistix.client.item.TrackerAngleProperty;
import ballistix.client.particle.ParticleBlastSmoke;
import ballistix.client.particle.ParticleMissileSmoke;
import ballistix.client.particle.ParticleShockwave;
import ballistix.client.render.entity.RenderBallistixFallingBlock;
import ballistix.client.render.entity.RenderBlast;
import ballistix.client.render.entity.RenderBullet;
import ballistix.client.render.entity.RenderExplosive;
import ballistix.client.render.entity.RenderGrenade;
import ballistix.client.render.entity.RenderMinecart;
import ballistix.client.render.entity.RenderMissile;
import ballistix.client.render.entity.RenderRailgunRound;
import ballistix.client.render.entity.RenderSAM;
import ballistix.client.render.entity.RenderShrapnel;
import ballistix.client.render.tile.RenderCIWSTurret;
import ballistix.client.render.tile.RenderESMTower;
import ballistix.client.render.tile.RenderFireControlRadar;
import ballistix.client.render.tile.RenderLaserTurret;
import ballistix.client.render.tile.RenderLauncherPlatform;
import ballistix.client.render.tile.RenderRadar;
import ballistix.client.render.tile.RenderRailgunTurret;
import ballistix.client.render.tile.RenderSAMTurret;
import ballistix.client.screen.ScreenAirRaidSiren;
import ballistix.client.screen.ScreenCIWSTurret;
import ballistix.client.screen.ScreenESMTower;
import ballistix.client.screen.ScreenFireControlRadar;
import ballistix.client.screen.ScreenLaserTurret;
import ballistix.client.screen.ScreenLauncherControlPanelT1;
import ballistix.client.screen.ScreenLauncherControlPanelT2;
import ballistix.client.screen.ScreenLauncherControlPanelT3;
import ballistix.client.screen.ScreenLauncherPlatformT1;
import ballistix.client.screen.ScreenLauncherPlatformT2;
import ballistix.client.screen.ScreenLauncherPlatformT3;
import ballistix.client.screen.ScreenProximityDetector;
import ballistix.client.screen.ScreenRailgunTurret;
import ballistix.client.screen.ScreenSAMTurret;
import ballistix.client.screen.ScreenSearchRadar;
import ballistix.client.screen.ScreenVLS;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.entity.EntityBlast;
import ballistix.common.settings.BallistixConfig;
import ballistix.registers.BallistixEntities;
import ballistix.registers.BallistixMenuTypes;
import ballistix.registers.BallistixParticles;
import ballistix.registers.BallistixTiles;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.block.model.SimpleModelWrapper;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BeaconBeamOwner;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelBaker;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import voltaic.client.guidebook.ScreenGuidebook;
import voltaic.prefab.utilities.RenderingUtils;
import voltaic.prefab.utilities.math.Color;
import voltaic.prefab.utilities.math.MathUtils;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Ballistix.ID, value = { Dist.CLIENT })
public class BallistixClientRegister {

    public static final ResourceLocation TEXTURE_SHRAPNEL = Ballistix.rl("textures/model/shrapnel.png");
    public static final ResourceLocation TEXTURE_MISSILECLOSERANGE = Ballistix
	    .rl("textures/model/missilecloserange.png");
    public static final ResourceLocation TEXTURE_MISSILEMEDIUMRANGE = Ballistix
	    .rl("textures/model/missilemediumrange.png");
    public static final ResourceLocation TEXTURE_MISSILELONGRANGE = Ballistix.rl("textures/model/missilelongrange.png");

    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_RADARDISH = new StandaloneModelKey<>(
	    Ballistix.rl("block/radardish"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_FIRECONTROLRADARDISH = new StandaloneModelKey<>(
	    Ballistix.rl("block/firecontrolradardish"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_MISSILETIER1 = new StandaloneModelKey<>(
	    Ballistix.rl("entity/missiles/missiletier1"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_MISSILETIER2 = new StandaloneModelKey<>(
	    Ballistix.rl("entity/missiles/missiletier2"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_MISSILETIER3 = new StandaloneModelKey<>(
	    Ballistix.rl("entity/missiles/missiletier3"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_MISSILECLUSTER = new StandaloneModelKey<>(
	    Ballistix.rl("entity/missiles/missilecluster"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_MISSILECLUSTERSHARD = new StandaloneModelKey<>(
	    Ballistix.rl("entity/missiles/missileclustershard"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_DARKMATTERDISK = new StandaloneModelKey<>(
	    Ballistix.rl("entity/darkmatterdisk"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_FIREBALL = new StandaloneModelKey<>(
	    Ballistix.rl("entity/explosionsphere"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_EMP = new StandaloneModelKey<>(
	    Ballistix.rl("entity/emp"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_BLACKHOLECUBE = new StandaloneModelKey<>(
	    Ballistix.rl("entity/blackhole"));
    /**
     * Einstein radius of the black hole's lens, in blocks, once the blast's ball
     * has reached its full size.
     */
    private static final float EINSTEIN_RADIUS_AT_FULL_SIZE = 16;
    /**
     * Half the width of the legacy black hole's cube, in blocks, per unit of its
     * growth.
     */
    private static final float LEGACY_CORE_RADIUS_PER_SCALE = 3;

    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_AAMISSILE = new StandaloneModelKey<>(
	    Ballistix.rl("entity/aamissile"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_AAMISSILE_MK2 = new StandaloneModelKey<>(
	    Ballistix.rl("entity/missileantiballistic"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_SAMTURRET_BALLJOINT = new StandaloneModelKey<>(
	    Ballistix.rl("block/samturretballjoint"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_SAMTURRET_RAIL = new StandaloneModelKey<>(
	    Ballistix.rl("block/samturretrail"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_ESMTOWER = new StandaloneModelKey<>(
	    Ballistix.rl("block/esmtower"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_CIWSTURRET_BALLJOINT = new StandaloneModelKey<>(
	    Ballistix.rl("block/ciwsturretballjoint"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_CIWSTURRET_HEAD = new StandaloneModelKey<>(
	    Ballistix.rl("block/ciwsturrethead"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_CIWSTURRET_BARREL = new StandaloneModelKey<>(
	    Ballistix.rl("block/ciwsturretbarrel"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_LASERTURRET_BALLJOINT = new StandaloneModelKey<>(
	    Ballistix.rl("block/laserturretballjoint"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_LASERTURRET_HEAD = new StandaloneModelKey<>(
	    Ballistix.rl("block/laserturrethead"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_RAILGUNTURRET_BALLJOINT = new StandaloneModelKey<>(
	    Ballistix.rl("block/railgunturretballjoint"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_RAILGUNTURRET_HEAD = new StandaloneModelKey<>(
	    Ballistix.rl("block/railgunturretgun"));

    /**
     * 1.21.5 bakes every model registered through {@link RegisterStandalone} into a
     * {@link SimpleModelWrapper} and hands it back keyed by the identity-compared
     * {@link StandaloneModelKey} it was registered with, so callers must pass one
     * of the constants above rather than a fresh key or a resource location.
     */
    public static BlockModelPart standaloneModel(StandaloneModelKey<SimpleModelWrapper> model) {
	return Minecraft.getInstance().getModelManager().getStandaloneModel(model);
    }

    /**
     * Wraps a single baked part so {@link ModelBlockRenderer#renderModel} can draw
     * it without a block model or world context.
     */
    private static BlockStateModel singlePartModel(SimpleModelWrapper part) {
	return new BlockStateModel() {

	    @Override
	    public void collectParts(RandomSource random, List<BlockModelPart> parts) {
		parts.add(part);
	    }

	    @Override
	    public TextureAtlasSprite particleIcon() {
		return part.particleIcon();
	    }
	};
    }

    public static void setup() {
	RegisterBlastRenderersEvent registerBlastRenderers = new RegisterBlastRenderersEvent();
	ModLoader.postEvent(registerBlastRenderers);
	registerBlastRenderers.process();

	BallistixClientEvents.init();

	ScreenGuidebook.addGuidebookModule(new ModuleBallistix());
    }

    @SubscribeEvent
    public static void registerItemModelProperties(RegisterRangeSelectItemModelPropertyEvent event) {
	event.register(TrackerAngleProperty.ID, TrackerAngleProperty.MAP_CODEC);
    }

    @SubscribeEvent
    public static void registerMenus(RegisterMenuScreensEvent event) {
	event.register(BallistixMenuTypes.CONTAINER_LAUNCHER_CONTROL_PANEL_T1.get(), ScreenLauncherControlPanelT1::new);
	event.register(BallistixMenuTypes.CONTAINER_LAUNCHER_CONTROL_PANEL_T2.get(), ScreenLauncherControlPanelT2::new);
	event.register(BallistixMenuTypes.CONTAINER_LAUNCHER_CONTROL_PANEL_T3.get(), ScreenLauncherControlPanelT3::new);
	event.register(BallistixMenuTypes.CONTAINER_LAUNCHER_PLATFORM_T1.get(), ScreenLauncherPlatformT1::new);
	event.register(BallistixMenuTypes.CONTAINER_LAUNCHER_PLATFORM_T2.get(), ScreenLauncherPlatformT2::new);
	event.register(BallistixMenuTypes.CONTAINER_LAUNCHER_PLATFORM_T3.get(), ScreenLauncherPlatformT3::new);
	event.register(BallistixMenuTypes.CONTAINER_VLS.get(), ScreenVLS::new);
	event.register(BallistixMenuTypes.CONTAINER_SAMTURRET.get(), ScreenSAMTurret::new);
	event.register(BallistixMenuTypes.CONTAINER_FIRECONTROLRADAR.get(), ScreenFireControlRadar::new);
	event.register(BallistixMenuTypes.CONTAINER_SEARCHRADAR.get(), ScreenSearchRadar::new);
	event.register(BallistixMenuTypes.CONTAINER_ESMTOWER.get(), ScreenESMTower::new);
	event.register(BallistixMenuTypes.CONTAINER_CIWSTURRET.get(), ScreenCIWSTurret::new);
	event.register(BallistixMenuTypes.CONTAINER_LASERTURRET.get(), ScreenLaserTurret::new);
	event.register(BallistixMenuTypes.CONTAINER_RAILGUNTURRET.get(), ScreenRailgunTurret::new);
	event.register(BallistixMenuTypes.CONTAINER_PROXIMITYDETECTOR.get(), ScreenProximityDetector::new);
	event.register(BallistixMenuTypes.CONTAINER_AIRRAIDSIREN.get(), ScreenAirRaidSiren::new);
    }

    @SubscribeEvent
    public static void onModelEvent(RegisterStandalone event) {
	event.register(MODEL_RADARDISH, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_FIRECONTROLRADARDISH, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_MISSILETIER1, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_MISSILETIER2, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_MISSILETIER3, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_MISSILECLUSTER, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_MISSILECLUSTERSHARD, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_DARKMATTERDISK, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_FIREBALL, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_EMP, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_BLACKHOLECUBE, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_AAMISSILE, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_AAMISSILE_MK2, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_SAMTURRET_BALLJOINT, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_SAMTURRET_RAIL, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_ESMTOWER, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_CIWSTURRET_BALLJOINT, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_CIWSTURRET_HEAD, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_CIWSTURRET_BARREL, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_LASERTURRET_BALLJOINT, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_LASERTURRET_HEAD, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_RAILGUNTURRET_BALLJOINT, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_RAILGUNTURRET_HEAD, StandaloneModelBaker.simpleModelWrapper());
    }

    @SubscribeEvent
    public static void registerEntities(EntityRenderersEvent.RegisterRenderers event) {
	event.registerEntityRenderer(BallistixEntities.ENTITY_EXPLOSIVE.get(), RenderExplosive::new);
	event.registerEntityRenderer(BallistixEntities.ENTITY_GRENADE.get(), RenderGrenade::new);
	event.registerEntityRenderer(BallistixEntities.ENTITY_BLAST.get(), RenderBlast::new);
	event.registerEntityRenderer(BallistixEntities.ENTITY_SHRAPNEL.get(), RenderShrapnel::new);
	event.registerEntityRenderer(BallistixEntities.ENTITY_MISSILE.get(), RenderMissile::new);
	event.registerEntityRenderer(BallistixEntities.ENTITY_MINECART.get(), RenderMinecart::new);
	event.registerEntityRenderer(BallistixEntities.ENTITY_SAM.get(), RenderSAM::new);
	event.registerEntityRenderer(BallistixEntities.ENTITY_BULLET.get(), RenderBullet::new);
	event.registerEntityRenderer(BallistixEntities.ENTITY_RAILGUNROUND.get(), RenderRailgunRound::new);
	event.registerEntityRenderer(BallistixEntities.ENTITY_BALLISTIXFALLINGBLOCK.get(),
		RenderBallistixFallingBlock::new);
	event.registerBlockEntityRenderer(BallistixTiles.TILE_LAUNCHER_PLATFORM_TIER1.get(),
		RenderLauncherPlatform::new);
	event.registerBlockEntityRenderer(BallistixTiles.TILE_LAUNCHER_PLATFORM_TIER2.get(),
		RenderLauncherPlatform::new);
	event.registerBlockEntityRenderer(BallistixTiles.TILE_LAUNCHER_PLATFORM_TIER3.get(),
		RenderLauncherPlatform::new);
	event.registerBlockEntityRenderer(BallistixTiles.TILE_RADAR.get(), RenderRadar::new);
	event.registerBlockEntityRenderer(BallistixTiles.TILE_FIRECONTROLRADAR.get(), RenderFireControlRadar::new);
	event.registerBlockEntityRenderer(BallistixTiles.TILE_SAMTURRET.get(), RenderSAMTurret::new);
	event.registerBlockEntityRenderer(BallistixTiles.TILE_ESMTOWER.get(), RenderESMTower::new);
	event.registerBlockEntityRenderer(BallistixTiles.TILE_CIWSTURRET.get(), RenderCIWSTurret::new);
	event.registerBlockEntityRenderer(BallistixTiles.TILE_LASERTURRET.get(), RenderLaserTurret::new);
	event.registerBlockEntityRenderer(BallistixTiles.TILE_RAILGUNTURRET.get(), RenderRailgunTurret::new);
    }

    @SubscribeEvent
    public static void registerParticleFactories(RegisterParticleProvidersEvent event) {
	event.registerSpriteSet(BallistixParticles.PARTICLE_BLAST_SMOKE.get(), ParticleBlastSmoke.Factory::new);
	event.registerSpriteSet(BallistixParticles.PARTICLE_MISSILE_SMOKE.get(), ParticleMissileSmoke.Factory::new);
	event.registerSpriteSet(BallistixParticles.PARTICLE_SHOCKWAVE.get(), ParticleShockwave.Factory::new);
    }

    /**
     * The gravitational lens needs Fancy or Fabulous graphics, a loaded shader, and
     * the legacy option off. Otherwise the old cube and disk are drawn.
     */
    private static boolean usesLens() {
	return !BallistixConfig.INSTANCE.BLAST_LEGACY_BLACK_HOLE.get() && GravitationalLens.isAvailable()
		&& Minecraft.getInstance().options.graphicsMode().get() != GraphicsStatus.FAST;
    }

    /**
     * Draws the dark matter black hole and the blocks circling it. The hole is as
     * big as the blast's ball currently is, so it starts small and grows with the
     * blast; the blocks are picked up at the ball's edge.
     */
    private static void renderBlackHole(EntityBlast blast, float partialTick, PoseStack pose, MultiBufferSource buffer,
	    int light) {
	float fraction = blast.hasMatured ? 1 : blast.radiusFraction;
	Vec3 centre = blast.getPosition(partialTick).add(0, 0.5, 0);
	float coreRadius;
	if (usesLens()) {
	    float einstein = EINSTEIN_RADIUS_AT_FULL_SIZE * fraction;
	    if (einstein >= 0.1f)
		GravitationalLens.submit(blast.getId(), centre, einstein, blast.tickCount, partialTick);
	    coreRadius = GravitationalLens.shadowRadius(einstein);
	} else {
	    float scale = renderLegacyBlackHole(blast, partialTick, pose, buffer, light);
	    coreRadius = LEGACY_CORE_RADIUS_PER_SCALE * scale;
	}
	OrbitingDebris.submit(blast.getId(), centre,
		fraction * (float) BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_RADIUS.getAsDouble(), coreRadius);
	OrbitingDebris.render(blast.getId(), pose, buffer, partialTick);
    }

    /**
     * The original black hole: a spinning cube, an accretion disk and rays. Returns
     * how far it has grown.
     */
    private static float renderLegacyBlackHole(EntityBlast blast, float partialTick, PoseStack matrixStack,
	    MultiBufferSource bufferIn, int packedLightIn) {
	double x = blast.hasMatured ? blast.ticksAtMaturity : blast.tickCount;
	double time = 4.0 / 3.0 * Math.PI
		* Math.pow(BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_RADIUS.getAsDouble(), 3)
		/ BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_DURATION.getAsDouble();
	float scale = (float) (0.1 * Math.log(x * x) + x / (time * 2));
	if ((scale <= 0) || !Float.isFinite(scale))
	    return 0;
	BlockModelPart modelDisk = Minecraft.getInstance().getModelManager().getStandaloneModel(MODEL_DARKMATTERDISK);
	BlockModelPart modelSphere = Minecraft.getInstance().getModelManager().getStandaloneModel(MODEL_BLACKHOLECUBE);

	// tweaked to prevent weird behavior with Integer.MAX_VALUE
	float animationRadians = Math.abs(blast.tickCount * 0.05F + partialTick * 0.05F);

	matrixStack.pushPose();
	matrixStack.scale(scale * 6, scale * 6, scale * 6);
	matrixStack.mulPose(MathUtils.rotVectorQuaternionRad(-animationRadians, MathUtils.YP));
	matrixStack.mulPose(MathUtils.rotVectorQuaternionRad(-animationRadians, MathUtils.XP));
	matrixStack.mulPose(MathUtils.rotVectorQuaternionRad(-animationRadians, MathUtils.ZP));
	RenderingUtils.renderModel(modelSphere, RenderType.solid(), matrixStack, bufferIn, packedLightIn,
		packedLightIn);
	matrixStack.popPose();

	matrixStack.pushPose();
	matrixStack.translate(0, 0.5, 0);
	matrixStack.scale(scale, scale, scale);
	matrixStack.mulPose(MathUtils.rotVectorQuaternionRad(-animationRadians, MathUtils.YP));
	matrixStack.scale(1.25f, 1.25f, 1.25f);
	RenderingUtils.renderModel(modelDisk, RenderType.translucent(), matrixStack, bufferIn, packedLightIn,
		packedLightIn);
	matrixStack.popPose();

	matrixStack.pushPose();
	matrixStack.scale(scale, scale, scale);
	RenderingUtils.renderStar(matrixStack, bufferIn, blast.tickCount + partialTick, 60, 1, 1, 1, 0.3f, true);
	matrixStack.popPose();
	return scale;
    }

    @SubscribeEvent
    public static void registerBlastRenderers(RegisterBlastRenderersEvent event) {
	event.register(SubtypeBlast.darkmatter, (entityIn, entityYaw, partialTicks, matrixStack, bufferIn,
		packedLightIn) -> renderBlackHole(entityIn, partialTicks, matrixStack, bufferIn, packedLightIn));

	event.register(SubtypeBlast.emp, (entityIn, entityYaw, partialTicks, matrixStack, bufferIn, packedLightIn) -> {

	    if (!entityIn.shouldRenderCustom) {
		return;
	    }

	    float scale = (float) ((entityIn.tickCount + partialTicks - entityIn.ticksWhenCustomRender)
		    / BallistixConfig.INSTANCE.EXPLOSIVE_ANTIMATTER_DURATION.getAsDouble()
		    * BallistixConfig.INSTANCE.EXPLOSIVE_EMP_RADIUS.getAsDouble() * 1.2) / 8.0f;
	    matrixStack.scale(scale, scale, scale);
	    /*
	     * The EMP sphere keeps using ModelBlockRenderer#renderModel rather than Volt's
	     * RenderingUtils seam: the old instance overload drew the model in place with
	     * fixed lighting, while the seam translates by half a block and shades from the
	     * world. 1.21.5 only keeps the static overload, which takes a BlockStateModel,
	     * hence singlePartModel below.
	     */
	    SimpleModelWrapper modelSphere = (SimpleModelWrapper) standaloneModel(MODEL_EMP);
	    ModelBlockRenderer.renderModel(matrixStack.last(), bufferIn.getBuffer(RenderType.translucent()),
		    singlePartModel(modelSphere), 1, 1, 1, 0, OverlayTexture.NO_OVERLAY);

	});

	event.register(SubtypeBlast.antimatter,
		(entityIn, entityYaw, partialTicks, matrixStack, bufferIn, packedLightIn) -> {

		    if (!entityIn.shouldRenderCustom) {
			return;
		    }

		    // TODO implement?

		});

	event.register(SubtypeBlast.largeantimatter,
		(entityIn, entityYaw, partialTicks, matrixStack, bufferIn, packedLightIn) -> {

		    if (!entityIn.shouldRenderCustom) {
			return;
		    }

		    // TODO implement?

		});

	event.register(SubtypeBlast.endothermic,
		(entityIn, entityYaw, partialTicks, matrixStack, bufferIn, packedLightIn) -> {

		    if (!entityIn.shouldRenderCustom) {
			return;
		    }

		    int height = (int) Math.ceil(entityIn.level().getMaxY() - entityIn.getY());

		    long i = entityIn.level().getGameTime();
		    int j = 0;

		    matrixStack.pushPose();
		    matrixStack.translate(-0.5, -0.5, -0.5);

		    int g = entityIn.level().random.nextIntBetweenInclusive(0, 70) + 102;

		    for (int k = 0; k <= height; k++) {
			BeaconBeamOwner.Section section = new BeaconBeamOwner.Section(
				new Color(0, g, 255, 255).color());
			BeaconRenderer.renderBeaconBeam(matrixStack, bufferIn, BeaconRenderer.BEAM_LOCATION,
				partialTicks, 1.0F, i, j, k == height - 1 ? 1024 : section.getHeight(),
				section.getColor(), 0.4F, 0.45F);
			j += section.getHeight();
		    }

		    matrixStack.popPose();

		});

	event.register(SubtypeBlast.exothermic,
		(entityIn, entityYaw, partialTicks, matrixStack, bufferIn, packedLightIn) -> {

		    if (!entityIn.shouldRenderCustom) {
			return;
		    }

		    int height = (int) Math.ceil(entityIn.level().getMaxY() - entityIn.getY());

		    long i = entityIn.level().getGameTime();
		    int j = 0;

		    matrixStack.pushPose();
		    matrixStack.translate(-0.5, -0.5, -0.5);

		    int g = entityIn.level().random.nextIntBetweenInclusive(0, 70) + 60;

		    for (int k = 0; k <= height; k++) {
			BeaconBeamOwner.Section section = new BeaconBeamOwner.Section(
				new Color(255, g, 0, 255).color());
			BeaconRenderer.renderBeaconBeam(matrixStack, bufferIn, BeaconRenderer.BEAM_LOCATION,
				partialTicks, 1.0F, i, j, k == height - 1 ? 1024 : section.getHeight(),
				section.getColor(), 0.4F, 0.45F);
			j += section.getHeight();
		    }

		    matrixStack.popPose();

		});

    }

}
