package ballistix.client;

import com.mojang.blaze3d.vertex.PoseStack;

import ballistix.Ballistix;
import ballistix.client.effect.GravitationalLens;
import ballistix.client.effect.OrbitingDebris;
import ballistix.client.event.RegisterBlastRenderersEvent;
import ballistix.client.guidebook.ModuleBallistix;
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
import ballistix.common.item.ItemTracker;
import ballistix.common.settings.BallistixConfig;
import ballistix.registers.BallistixDataComponentTypes;
import ballistix.registers.BallistixEntities;
import ballistix.registers.BallistixItems;
import ballistix.registers.BallistixMenuTypes;
import ballistix.registers.BallistixParticles;
import ballistix.registers.BallistixTiles;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import voltaic.Voltaic;
import voltaic.client.guidebook.ScreenGuidebook;
import voltaic.prefab.utilities.RenderingUtils;
import voltaic.prefab.utilities.math.Color;
import voltaic.prefab.utilities.math.MathUtils;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Ballistix.ID, value = { Dist.CLIENT })
public class BallistixClientRegister {

    public static final ResourceLocation ANGLE_PREDICATE = Voltaic.vanillarl("angle");

    public static final ResourceLocation TEXTURE_SHRAPNEL = Ballistix.rl("textures/model/shrapnel.png");
    public static final ResourceLocation TEXTURE_MISSILECLOSERANGE = Ballistix
	    .rl("textures/model/missilecloserange.png");
    public static final ResourceLocation TEXTURE_MISSILEMEDIUMRANGE = Ballistix
	    .rl("textures/model/missilemediumrange.png");
    public static final ResourceLocation TEXTURE_MISSILELONGRANGE = Ballistix.rl("textures/model/missilelongrange.png");

    public static final ModelResourceLocation MODEL_RADARDISH = ModelResourceLocation
	    .standalone(Ballistix.rl("block/radardish"));
    public static final ModelResourceLocation MODEL_FIRECONTROLRADARDISH = ModelResourceLocation
	    .standalone(Ballistix.rl("block/firecontrolradardish"));
    public static final ModelResourceLocation MODEL_MISSILETIER1 = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/missiles/missiletier1"));
    public static final ModelResourceLocation MODEL_MISSILETIER2 = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/missiles/missiletier2"));
    public static final ModelResourceLocation MODEL_MISSILETIER3 = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/missiles/missiletier3"));
    public static final ModelResourceLocation MODEL_MISSILECLUSTER = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/missiles/missilecluster"));
    public static final ModelResourceLocation MODEL_MISSILECLUSTERSHARD = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/missiles/missileclustershard"));
    public static final ModelResourceLocation MODEL_DARKMATTERSPHERE = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/darkmattersphere"));
    public static final ModelResourceLocation MODEL_DARKMATTERDISK = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/darkmatterdisk"));
    public static final ModelResourceLocation MODEL_FIREBALL = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/explosionsphere"));
    public static final ModelResourceLocation MODEL_EMP = ModelResourceLocation.standalone(Ballistix.rl("entity/emp"));
    public static final ModelResourceLocation MODEL_BLACKHOLECUBE = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/blackhole"));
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

    public static final ModelResourceLocation MODEL_AAMISSILE = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/aamissile"));
    public static final ModelResourceLocation MODEL_AAMISSILE_MK2 = ModelResourceLocation
	    .standalone(Ballistix.rl("entity/missileantiballistic"));
    public static final ModelResourceLocation MODEL_SAMTURRET_BALLJOINT = ModelResourceLocation
	    .standalone(Ballistix.rl("block/samturretballjoint"));
    public static final ModelResourceLocation MODEL_SAMTURRET_RAIL = ModelResourceLocation
	    .standalone(Ballistix.rl("block/samturretrail"));
    public static final ModelResourceLocation MODEL_ESMTOWER = ModelResourceLocation
	    .standalone(Ballistix.rl("block/esmtower"));
    public static final ModelResourceLocation MODEL_CIWSTURRET_BALLJOINT = ModelResourceLocation
	    .standalone(Ballistix.rl("block/ciwsturretballjoint"));
    public static final ModelResourceLocation MODEL_CIWSTURRET_HEAD = ModelResourceLocation
	    .standalone(Ballistix.rl("block/ciwsturrethead"));
    public static final ModelResourceLocation MODEL_CIWSTURRET_BARREL = ModelResourceLocation
	    .standalone(Ballistix.rl("block/ciwsturretbarrel"));
    public static final ModelResourceLocation MODEL_LASERTURRET_BALLJOINT = ModelResourceLocation
	    .standalone(Ballistix.rl("block/laserturretballjoint"));
    public static final ModelResourceLocation MODEL_LASERTURRET_HEAD = ModelResourceLocation
	    .standalone(Ballistix.rl("block/laserturrethead"));
    public static final ModelResourceLocation MODEL_RAILGUNTURRET_BALLJOINT = ModelResourceLocation
	    .standalone(Ballistix.rl("block/railgunturretballjoint"));
    public static final ModelResourceLocation MODEL_RAILGUNTURRET_HEAD = ModelResourceLocation
	    .standalone(Ballistix.rl("block/railgunturretgun"));

    public static void setup() {
	ItemProperties.register(BallistixItems.ITEM_TRACKER.get(), ANGLE_PREDICATE, (stack, level, entity, seed) -> {
	    //
	    Entity sourceEntity = entity != null ? entity : stack.getEntityRepresentation();
	    if (sourceEntity == null || !stack.has(BallistixDataComponentTypes.TRACKER_TARGET)) {
		return 0F;
	    }

	    ItemTracker.Target target = stack.get(BallistixDataComponentTypes.TRACKER_TARGET);

	    double angleOfSource = 0.0D;
	    if (entity instanceof Player player && player.isLocalPlayer()) {
		angleOfSource = entity.getYRot();
	    } else if (sourceEntity instanceof ItemFrame itemFrameEntity) {
		Direction direction = itemFrameEntity.getDirection();
		int j = direction.getAxis().isVertical() ? 90 * direction.getAxisDirection().getStep() : 0;
		angleOfSource = Mth
			.wrapDegrees(180 + direction.get2DDataValue() * 90L + itemFrameEntity.getRotation() * 45L + j);
	    } else if (sourceEntity instanceof ItemEntity item) {
		angleOfSource = 180.0F - item.getSpin(0.5F) / ((float) Math.PI * 2F) * 360.0F;
	    } else if (entity != null) {
		angleOfSource = entity.yBodyRot;
	    }

	    double rawAngleToTarget = Math.atan2(target.z() - sourceEntity.getZ(), target.x() - sourceEntity.getX())
		    / ((float) Math.PI * 2F);
	    double adjustedAngleToTarget = 0.5D
		    - (Mth.positiveModulo(angleOfSource / 360.0D, 1.0D) - 0.25D - rawAngleToTarget);

	    return Mth.positiveModulo((float) adjustedAngleToTarget, 1.0F);
	    //
	});

	RegisterBlastRenderersEvent registerBlastRenderers = new RegisterBlastRenderersEvent();
	ModLoader.postEvent(registerBlastRenderers);
	registerBlastRenderers.process();

	BallistixClientEvents.init();

	ScreenGuidebook.addGuidebookModule(new ModuleBallistix());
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
    public static void onModelEvent(ModelEvent.RegisterAdditional event) {
	event.register(MODEL_RADARDISH);
	event.register(MODEL_FIRECONTROLRADARDISH);
	event.register(MODEL_MISSILETIER1);
	event.register(MODEL_MISSILETIER2);
	event.register(MODEL_MISSILETIER3);
	event.register(MODEL_MISSILECLUSTER);
	event.register(MODEL_MISSILECLUSTERSHARD);
	event.register(MODEL_DARKMATTERSPHERE);
	event.register(MODEL_DARKMATTERDISK);
	event.register(MODEL_FIREBALL);
	event.register(MODEL_EMP);
	event.register(MODEL_BLACKHOLECUBE);
	event.register(MODEL_AAMISSILE);
	event.register(MODEL_AAMISSILE_MK2);
	event.register(MODEL_SAMTURRET_BALLJOINT);
	event.register(MODEL_SAMTURRET_RAIL);
	event.register(MODEL_ESMTOWER);
	event.register(MODEL_CIWSTURRET_BALLJOINT);
	event.register(MODEL_CIWSTURRET_HEAD);
	event.register(MODEL_CIWSTURRET_BARREL);
	event.register(MODEL_LASERTURRET_BALLJOINT);
	event.register(MODEL_LASERTURRET_HEAD);
	event.register(MODEL_RAILGUNTURRET_BALLJOINT);
	event.register(MODEL_RAILGUNTURRET_HEAD);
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
	BakedModel modelDisk = Minecraft.getInstance().getModelManager().getModel(MODEL_DARKMATTERDISK);
	BakedModel modelSphere = Minecraft.getInstance().getModelManager().getModel(MODEL_BLACKHOLECUBE);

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
	    BakedModel modelSphere = Minecraft.getInstance().getModelManager()
		    .getModel(BallistixClientRegister.MODEL_EMP);
	    Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(matrixStack.last(),
		    bufferIn.getBuffer(Sheets.translucentCullBlockSheet()),
		    Blocks.BLACK_STAINED_GLASS.defaultBlockState(), modelSphere, 1, 1, 1, 0, OverlayTexture.NO_OVERLAY,
		    ModelData.EMPTY, RenderType.translucent());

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

		    int height = (int) Math.ceil(entityIn.level().getMaxBuildHeight() - entityIn.getY());

		    long i = entityIn.level().getGameTime();
		    int j = 0;

		    matrixStack.pushPose();
		    matrixStack.translate(-0.5, -0.5, -0.5);

		    int g = entityIn.level().random.nextIntBetweenInclusive(0, 70) + 102;

		    for (int k = 0; k <= height; k++) {
			BeaconBlockEntity.BeaconBeamSection section = new BeaconBlockEntity.BeaconBeamSection(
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

		    int height = (int) Math.ceil(entityIn.level().getMaxBuildHeight() - entityIn.getY());

		    long i = entityIn.level().getGameTime();
		    int j = 0;

		    matrixStack.pushPose();
		    matrixStack.translate(-0.5, -0.5, -0.5);

		    int g = entityIn.level().random.nextIntBetweenInclusive(0, 70) + 60;

		    for (int k = 0; k <= height; k++) {
			BeaconBlockEntity.BeaconBeamSection section = new BeaconBlockEntity.BeaconBeamSection(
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
