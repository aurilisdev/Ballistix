package ballistix.client;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.serialization.MapCodec;

import ballistix.Ballistix;
import ballistix.client.effect.GravitationalLens;
import ballistix.client.effect.OrbitingDebris;
import ballistix.client.event.RegisterBlastRenderersEvent;
import ballistix.client.guidebook.ModuleBallistix;
import ballistix.client.item.TrackerAngleProperty;
import ballistix.client.particle.ParticleBlastSmoke;
import ballistix.client.particle.ParticleMissileSmoke;
import ballistix.client.particle.ParticleShockwave;
import ballistix.client.render.RecordedBuffers;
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
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BeaconBeamOwner;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister;
import voltaic.client.guidebook.ScreenGuidebook;
import voltaic.client.render.GeometryBufferSource;
import voltaic.prefab.utilities.RenderingUtils;
import voltaic.prefab.utilities.math.Color;
import voltaic.prefab.utilities.math.MathUtils;

@EventBusSubscriber(modid = Ballistix.ID, value = { Dist.CLIENT })
public class BallistixClientRegister {

    public static final Identifier TEXTURE_SHRAPNEL = Ballistix.rl("textures/model/shrapnel.png");
    public static final Identifier TEXTURE_MISSILECLOSERANGE = Ballistix.rl("textures/model/missilecloserange.png");
    public static final Identifier TEXTURE_MISSILEMEDIUMRANGE = Ballistix.rl("textures/model/missilemediumrange.png");
    public static final Identifier TEXTURE_MISSILELONGRANGE = Ballistix.rl("textures/model/missilelongrange.png");

    public static final StandaloneModelKey<BlockStateModelPart> MODEL_RADARDISH = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/radardish").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_FIRECONTROLRADARDISH = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/firecontrolradardish").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_MISSILETIER1 = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/missiles/missiletier1").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_MISSILETIER2 = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/missiles/missiletier2").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_MISSILETIER3 = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/missiles/missiletier3").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_MISSILECLUSTER = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/missiles/missilecluster").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_MISSILECLUSTERSHARD = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/missiles/missileclustershard").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_DARKMATTERDISK = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/darkmatterdisk").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_FIREBALL = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/explosionsphere").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_EMP = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/emp").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_BLACKHOLECUBE = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/blackhole").toString());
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

    public static final StandaloneModelKey<BlockStateModelPart> MODEL_AAMISSILE = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/aamissile").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_AAMISSILE_MK2 = new StandaloneModelKey<>(
	    () -> Ballistix.rl("entity/missileantiballistic").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_SAMTURRET_BALLJOINT = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/samturretballjoint").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_SAMTURRET_RAIL = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/samturretrail").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_ESMTOWER = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/esmtower").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_CIWSTURRET_BALLJOINT = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/ciwsturretballjoint").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_CIWSTURRET_HEAD = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/ciwsturrethead").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_CIWSTURRET_BARREL = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/ciwsturretbarrel").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_LASERTURRET_BALLJOINT = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/laserturretballjoint").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_LASERTURRET_HEAD = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/laserturrethead").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_RAILGUNTURRET_BALLJOINT = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/railgunturretballjoint").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_RAILGUNTURRET_HEAD = new StandaloneModelKey<>(
	    () -> Ballistix.rl("block/railgunturretgun").toString());

    /**
     * MC 26.1 bakes every model registered through {@link RegisterStandalone} with
     * a baker typed {@code SimpleUnbakedStandaloneModel<BlockStateModelPart>} and
     * hands the baked part back keyed by the identity-compared
     * {@link StandaloneModelKey} it was registered with, so callers must pass one
     * of the constants above rather than a fresh key or a resource location.
     */
    public static @Nullable BlockStateModelPart standaloneModel(StandaloneModelKey<BlockStateModelPart> model) {
	return Minecraft.getInstance().getModelManager().getStandaloneModel(model);
    }

    // MC 26.4: RegisterMenuScreensEvent, RegisterParticleProvidersEvent and
    // EntityRenderersEvent.RegisterRenderers were removed; these deferred registers
    // replace
    // them and are bound to the mod bus from the Ballistix constructor.
    private static final DependentDeferredRegister.MenuScreen MENUS = DependentDeferredRegister
	    .createMenuScreens(Ballistix.ID);
    private static final DependentDeferredRegister.EntityRenderers ENTITY_RENDERERS = DependentDeferredRegister
	    .createEntityRenderers(Ballistix.ID);
    private static final DependentDeferredRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS = DependentDeferredRegister
	    .createBlockEntityRenderers(Ballistix.ID);
    private static final DependentDeferredRegister.ParticleProviders PARTICLE_PROVIDERS = DependentDeferredRegister
	    .createParticleProviders(Ballistix.ID);
    // MC 26.4: RegisterRangeSelectItemModelPropertyEvent was removed; the property
    // type is a
    // plain client registry holding MapCodecs directly (same shape as 26.4's rule
    // tests).
    private static final DeferredRegister<MapCodec<? extends RangeSelectItemModelProperty>> RANGE_SELECT_PROPERTIES = DeferredRegister
	    .create(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Ballistix.ID);

    public static void registerClientRegistries(IEventBus bus) {
	MENUS.register(bus);
	ENTITY_RENDERERS.register(bus);
	BLOCK_ENTITY_RENDERERS.register(bus);
	PARTICLE_PROVIDERS.register(bus);
	RANGE_SELECT_PROPERTIES.register(bus);

	registerItemModelProperties();
	registerScreens();
	registerEntityRenderers();
	registerBlockEntityRenderers();
	registerParticleProviders();
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
	event.enqueueWork(BallistixClientRegister::setup);
    }

    public static void setup() {
	RegisterBlastRenderersEvent registerBlastRenderers = new RegisterBlastRenderersEvent();
	ModLoader.postEvent(registerBlastRenderers);
	registerBlastRenderers.process();

	BallistixClientEvents.init();

	ScreenGuidebook.addGuidebookModule(new ModuleBallistix());
    }

    private static void registerItemModelProperties() {
	RANGE_SELECT_PROPERTIES.register(TrackerAngleProperty.ID.getPath(), () -> TrackerAngleProperty.MAP_CODEC);
    }

    private static void registerScreens() {
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_LAUNCHER_CONTROL_PANEL_T1, ScreenLauncherControlPanelT1::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_LAUNCHER_CONTROL_PANEL_T2, ScreenLauncherControlPanelT2::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_LAUNCHER_CONTROL_PANEL_T3, ScreenLauncherControlPanelT3::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_LAUNCHER_PLATFORM_T1, ScreenLauncherPlatformT1::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_LAUNCHER_PLATFORM_T2, ScreenLauncherPlatformT2::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_LAUNCHER_PLATFORM_T3, ScreenLauncherPlatformT3::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_VLS, ScreenVLS::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_SAMTURRET, ScreenSAMTurret::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_FIRECONTROLRADAR, ScreenFireControlRadar::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_SEARCHRADAR, ScreenSearchRadar::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_ESMTOWER, ScreenESMTower::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_CIWSTURRET, ScreenCIWSTurret::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_LASERTURRET, ScreenLaserTurret::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_RAILGUNTURRET, ScreenRailgunTurret::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_PROXIMITYDETECTOR, ScreenProximityDetector::new);
	MENUS.registerScreen(BallistixMenuTypes.CONTAINER_AIRRAIDSIREN, ScreenAirRaidSiren::new);
    }

    @SubscribeEvent
    public static void onModelEvent(RegisterStandalone event) {
	event.register(MODEL_RADARDISH,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/radardish")));
	event.register(MODEL_FIRECONTROLRADARDISH,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/firecontrolradardish")));
	event.register(MODEL_MISSILETIER1,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/missiles/missiletier1")));
	event.register(MODEL_MISSILETIER2,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/missiles/missiletier2")));
	event.register(MODEL_MISSILETIER3,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/missiles/missiletier3")));
	event.register(MODEL_MISSILECLUSTER,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/missiles/missilecluster")));
	event.register(MODEL_MISSILECLUSTERSHARD,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/missiles/missileclustershard")));
	event.register(MODEL_DARKMATTERDISK,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/darkmatterdisk")));
	event.register(MODEL_FIREBALL,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/explosionsphere")));
	event.register(MODEL_EMP, SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/emp")));
	event.register(MODEL_BLACKHOLECUBE,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/blackhole")));
	event.register(MODEL_AAMISSILE,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/aamissile")));
	event.register(MODEL_AAMISSILE_MK2,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("entity/missileantiballistic")));
	event.register(MODEL_SAMTURRET_BALLJOINT,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/samturretballjoint")));
	event.register(MODEL_SAMTURRET_RAIL,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/samturretrail")));
	event.register(MODEL_ESMTOWER, SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/esmtower")));
	event.register(MODEL_CIWSTURRET_BALLJOINT,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/ciwsturretballjoint")));
	event.register(MODEL_CIWSTURRET_HEAD,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/ciwsturrethead")));
	event.register(MODEL_CIWSTURRET_BARREL,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/ciwsturretbarrel")));
	event.register(MODEL_LASERTURRET_BALLJOINT,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/laserturretballjoint")));
	event.register(MODEL_LASERTURRET_HEAD,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/laserturrethead")));
	event.register(MODEL_RAILGUNTURRET_BALLJOINT,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/railgunturretballjoint")));
	event.register(MODEL_RAILGUNTURRET_HEAD,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(Ballistix.rl("block/railgunturretgun")));
    }

    private static void registerEntityRenderers() {
	ENTITY_RENDERERS.registerRenderer(BallistixEntities.ENTITY_EXPLOSIVE, RenderExplosive::new);
	ENTITY_RENDERERS.registerRenderer(BallistixEntities.ENTITY_GRENADE, RenderGrenade::new);
	ENTITY_RENDERERS.registerRenderer(BallistixEntities.ENTITY_BLAST, RenderBlast::new);
	ENTITY_RENDERERS.registerRenderer(BallistixEntities.ENTITY_SHRAPNEL, RenderShrapnel::new);
	ENTITY_RENDERERS.registerRenderer(BallistixEntities.ENTITY_MISSILE, RenderMissile::new);
	ENTITY_RENDERERS.registerRenderer(BallistixEntities.ENTITY_MINECART, RenderMinecart::new);
	ENTITY_RENDERERS.registerRenderer(BallistixEntities.ENTITY_SAM, RenderSAM::new);
	ENTITY_RENDERERS.registerRenderer(BallistixEntities.ENTITY_BULLET, RenderBullet::new);
	ENTITY_RENDERERS.registerRenderer(BallistixEntities.ENTITY_RAILGUNROUND, RenderRailgunRound::new);
	ENTITY_RENDERERS.registerRenderer(BallistixEntities.ENTITY_BALLISTIXFALLINGBLOCK,
		RenderBallistixFallingBlock::new);
    }

    private static void registerBlockEntityRenderers() {
	BLOCK_ENTITY_RENDERERS.registerRenderer(BallistixTiles.TILE_LAUNCHER_PLATFORM_TIER1,
		RenderLauncherPlatform::new);
	BLOCK_ENTITY_RENDERERS.registerRenderer(BallistixTiles.TILE_LAUNCHER_PLATFORM_TIER2,
		RenderLauncherPlatform::new);
	BLOCK_ENTITY_RENDERERS.registerRenderer(BallistixTiles.TILE_LAUNCHER_PLATFORM_TIER3,
		RenderLauncherPlatform::new);
	BLOCK_ENTITY_RENDERERS.registerRenderer(BallistixTiles.TILE_RADAR, RenderRadar::new);
	BLOCK_ENTITY_RENDERERS.registerRenderer(BallistixTiles.TILE_FIRECONTROLRADAR, RenderFireControlRadar::new);
	BLOCK_ENTITY_RENDERERS.registerRenderer(BallistixTiles.TILE_SAMTURRET, RenderSAMTurret::new);
	BLOCK_ENTITY_RENDERERS.registerRenderer(BallistixTiles.TILE_ESMTOWER, RenderESMTower::new);
	BLOCK_ENTITY_RENDERERS.registerRenderer(BallistixTiles.TILE_CIWSTURRET, RenderCIWSTurret::new);
	BLOCK_ENTITY_RENDERERS.registerRenderer(BallistixTiles.TILE_LASERTURRET, RenderLaserTurret::new);
	BLOCK_ENTITY_RENDERERS.registerRenderer(BallistixTiles.TILE_RAILGUNTURRET, RenderRailgunTurret::new);
    }

    private static void registerParticleProviders() {
	PARTICLE_PROVIDERS.registerSpriteRegistration(BallistixParticles.PARTICLE_BLAST_SMOKE,
		ParticleBlastSmoke.Factory::new);
	PARTICLE_PROVIDERS.registerSpriteRegistration(BallistixParticles.PARTICLE_MISSILE_SMOKE,
		ParticleMissileSmoke.Factory::new);
	PARTICLE_PROVIDERS.registerSpriteRegistration(BallistixParticles.PARTICLE_SHOCKWAVE,
		ParticleShockwave.Factory::new);
    }

    /**
     * The gravitational lens needs Fancy or Fabulous graphics, a loaded shader, and
     * the legacy option off. Otherwise the old cube and disk are drawn.
     */
    private static boolean usesLens() {
	return !BallistixConfig.INSTANCE.BLAST_LEGACY_BLACK_HOLE.get() && GravitationalLens.isAvailable()
		&& Minecraft.getInstance().options.graphicsPreset().get() != GraphicsPreset.FAST;
    }

    /**
     * Draws the dark matter black hole and the blocks circling it. The hole is as
     * big as the blast's ball currently is, so it starts small and grows with the
     * blast; the blocks are picked up at the ball's edge.
     */
    private static void renderBlackHole(EntityBlast blast, float partialTick, PoseStack pose,
	    GeometryBufferSource buffer, int light) {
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
	    GeometryBufferSource bufferIn, int packedLightIn) {
	double x = blast.hasMatured ? blast.ticksAtMaturity : blast.tickCount;
	double time = 4.0 / 3.0 * Math.PI
		* Math.pow(BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_RADIUS.getAsDouble(), 3)
		/ BallistixConfig.INSTANCE.EXPLOSIVE_DARKMATTER_DURATION.getAsDouble();
	float scale = (float) (0.1 * Math.log(x * x) + x / (time * 2));
	if ((scale <= 0) || !Float.isFinite(scale))
	    return 0;
	BlockStateModelPart modelDisk = Minecraft.getInstance().getModelManager()
		.getStandaloneModel(MODEL_DARKMATTERDISK);
	BlockStateModelPart modelSphere = Minecraft.getInstance().getModelManager()
		.getStandaloneModel(MODEL_BLACKHOLECUBE);

	// tweaked to prevent weird behavior with Integer.MAX_VALUE
	float animationRadians = Math.abs(blast.tickCount * 0.05F + partialTick * 0.05F);

	matrixStack.pushPose();
	matrixStack.scale(scale * 6, scale * 6, scale * 6);
	matrixStack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionRad(-animationRadians, MathUtils.YP)));
	matrixStack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionRad(-animationRadians, MathUtils.XP)));
	matrixStack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionRad(-animationRadians, MathUtils.ZP)));
	RenderingUtils.renderModel(modelSphere, ChunkSectionLayer.SOLID, matrixStack, bufferIn, packedLightIn,
		packedLightIn);
	matrixStack.popPose();

	matrixStack.pushPose();
	matrixStack.translate(0, 0.5, 0);
	matrixStack.scale(scale, scale, scale);
	matrixStack.mulPose(new Matrix4f().set(MathUtils.rotVectorQuaternionRad(-animationRadians, MathUtils.YP)));
	matrixStack.scale(1.25f, 1.25f, 1.25f);
	// TODO(1.21.8-open-question): RenderType.translucent() is gone;
	// ChunkSectionLayer.TRANSLUCENT is the
	// layer enum equivalent and RenderingUtils.renderModel converts it via
	// RenderTypeHelper.getEntityRenderType.
	// Translucency parity for this entity-rendered accretion disk is unverified.
	RenderingUtils.renderModel(modelDisk, ChunkSectionLayer.TRANSLUCENT, matrixStack, bufferIn, packedLightIn,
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
	event.register(SubtypeBlast.darkmatter,
		(entityIn, entityYaw, partialTicks, matrixStack, collector, packedLightIn) -> {
		    RecordedBuffers buffers = new RecordedBuffers();
		    renderBlackHole(entityIn, partialTicks, matrixStack, buffers, packedLightIn);
		    buffers.submit(collector, matrixStack);
		});

	event.register(SubtypeBlast.emp, (entityIn, entityYaw, partialTicks, matrixStack, collector, packedLightIn) -> {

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
	    BlockStateModelPart modelSphere = standaloneModel(MODEL_EMP);
	    if (modelSphere == null)
		return;
	    // TODO(1.21.8-open-question): RenderType.translucent() is gone;
	    // entityTranslucent over the block
	    // atlas is the campaign-agreed stand-in (same choice Electrodynamics made for
	    // its tank renderers).
	    // Translucency parity for this EMP sphere is unverified.
	    RecordedBuffers buffers = new RecordedBuffers();
	    // MC 26.1: the static ModelBlockRenderer#renderModel overloads are gone; the
	    // baked standalone quads go straight into the buffer through
	    // putBakedQuad with a white QuadInstance, exactly like Modular-Forcefields'
	    // field projector does. The model is unlit (self-shaded emissive sphere), so
	    // the removed fixed-light and overlay arguments have no consumer left.
	    RenderType empType = RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
	    QuadInstance quadInstance = new QuadInstance();
	    quadInstance.setColor(0xFFFFFFFF);
	    for (BakedQuad quad : modelSphere.getQuads(null)) {
		buffers.getBuffer(empType).putBakedQuad(matrixStack.last(), quad, quadInstance);
	    }
	    buffers.submit(collector, matrixStack);

	});

	event.register(SubtypeBlast.antimatter,
		(entityIn, entityYaw, partialTicks, matrixStack, collector, packedLightIn) -> {

		    if (!entityIn.shouldRenderCustom) {
			return;
		    }

		    // TODO implement?

		});

	event.register(SubtypeBlast.largeantimatter,
		(entityIn, entityYaw, partialTicks, matrixStack, collector, packedLightIn) -> {

		    if (!entityIn.shouldRenderCustom) {
			return;
		    }

		    // TODO implement?

		});

	event.register(SubtypeBlast.endothermic,
		(entityIn, entityYaw, partialTicks, matrixStack, collector, packedLightIn) -> {

		    if (!entityIn.shouldRenderCustom) {
			return;
		    }

		    int height = (int) Math.ceil(entityIn.level().getMaxY() - entityIn.getY());

		    long i = entityIn.level().getGameTime();
		    int j = 0;

		    matrixStack.pushPose();
		    matrixStack.translate(-0.5, -0.5, -0.5);

		    int g = entityIn.level().getRandom().nextIntBetweenInclusive(0, 70) + 102;

		    for (int k = 0; k <= height; k++) {
			BeaconBeamOwner.Section section = new BeaconBeamOwner.Section(
				new Color(0, g, 255, 255).color());
			BeaconRenderer.submitBeaconBeam(matrixStack, collector, BeaconRenderer.BEAM_LOCATION, 1.0F,
				i + partialTicks, j, k == height - 1 ? 1024 : section.getHeight(), section.getColor(),
				0.4F, 0.45F);
			j += section.getHeight();
		    }

		    matrixStack.popPose();

		});

	event.register(SubtypeBlast.exothermic,
		(entityIn, entityYaw, partialTicks, matrixStack, collector, packedLightIn) -> {

		    if (!entityIn.shouldRenderCustom) {
			return;
		    }

		    int height = (int) Math.ceil(entityIn.level().getMaxY() - entityIn.getY());

		    long i = entityIn.level().getGameTime();
		    int j = 0;

		    matrixStack.pushPose();
		    matrixStack.translate(-0.5, -0.5, -0.5);

		    int g = entityIn.level().getRandom().nextIntBetweenInclusive(0, 70) + 60;

		    for (int k = 0; k <= height; k++) {
			BeaconBeamOwner.Section section = new BeaconBeamOwner.Section(
				new Color(255, g, 0, 255).color());
			BeaconRenderer.submitBeaconBeam(matrixStack, collector, BeaconRenderer.BEAM_LOCATION, 1.0F,
				i + partialTicks, j, k == height - 1 ? 1024 : section.getHeight(), section.getColor(),
				0.4F, 0.45F);
			j += section.getHeight();
		    }

		    matrixStack.popPose();

		});

    }

}
