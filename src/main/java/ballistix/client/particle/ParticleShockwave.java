package ballistix.client.particle;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

public class ParticleShockwave extends SingleQuadParticle {
    private final SpriteSet sprites;
    private double friction = 0.95;
    private final float startQuadSize;
    private final float startAlpha;

    public ParticleShockwave(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
	    double zSpeed, ParticleOptionsShockwave type, SpriteSet set) {
	super(level, x, y, z, 0.0, 0.0, 0.0, set.first());
	friction = 0.96F;
	speedUpWhenYMotionIsBlocked = true;
	sprites = set;
	xd = xSpeed;
	yd = ySpeed;
	zd = zSpeed;
	rCol = type.r;
	gCol = type.g;
	bCol = type.b;
	alpha = 0;
	startAlpha = type.a;
	quadSize = type.scale;
	startQuadSize = type.scale;
	lifetime = type.lifetime;
	setSpriteFromAge(sprites);
	hasPhysics = type.hasPhysics;
	friction = type.friction;

	// Randomize values so particles don't look the same. Could be done in
	// explosives, but this needs to be done for every explosive. Thus this saves
	// space...
	double brightnessRandom = 0.4 * level.getRandom().nextDouble();
	rCol *= 0.6 + brightnessRandom;
	gCol *= 0.6 + brightnessRandom;
	bCol *= 0.6 + brightnessRandom;
    }

    @Override
    public Layer getLayer() {
	// 1.21.8 ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT
	return Layer.TRANSLUCENT;
    }

    @Override
    protected int getLightCoords(float partialTicks) {
	return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    public void tick() {
	xd *= friction;
	yd *= friction;
	zd *= friction;
	super.tick();
    }

    @Override
    public void extract(QuadParticleRenderState renderState, Camera renderInfo, float partialTicks) {
	// 1.21.11 extracts quads to a render state instead of drawing directly, so the
	// old per-frame
	// render() animation stays here; super.extract() submits the quad using the
	// fields set below.
	float lifeProgress = Math.clamp((age + partialTicks) / lifetime, 0f, 1f);
	quadSize = startQuadSize * (0.65f + lifeProgress * 0.65f);
	alpha = startAlpha * (1f - lifeProgress) * (1f - lifeProgress);
	super.extract(renderState, renderInfo, partialTicks);
    }

    public static class Factory implements ParticleProvider<ParticleOptionsShockwave>,
	    ParticleResources.SpriteParticleRegistration<ParticleOptionsShockwave> {

	private final SpriteSet sprites;

	public Factory(SpriteSet sprites) {
	    this.sprites = sprites;
	}

	@Override
	public @Nullable Particle createParticle(@SuppressWarnings("null") ParticleOptionsShockwave type, ClientLevel level, double x, double y,
		double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
	    return new ParticleShockwave(level, x, y, z, xSpeed, ySpeed, zSpeed, type, sprites);
	}

	@Override
	public ParticleProvider<ParticleOptionsShockwave> create(SpriteSet sprites) {
	    return new ParticleShockwave.Factory(sprites);
	}

    }
}
