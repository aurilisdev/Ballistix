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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class ParticleBlastSmoke extends SingleQuadParticle {
    private final SpriteSet sprites;
    private final boolean burning;
    private int burningTime;
    private double friction = 0.95;
    private float startRed = 1.0F, startGreen = 0.7F, startBlue = 0.2F;
    private float endRed = 0.6F, endGreen = 0.2f, endBlue = 0.2f;
    private float endGray = 0.325F;
    private final float startQuadSize;

    public static double smoothStep(double u) {
	// clamp u to [0, 1] to be safe, though ideally caller ensures that
	if (u < 0)
	    u = 0;
	if (u > 1)
	    u = 1;
	return Math.pow((1 - Mth.cos((float) (Mth.PI * u))) / 2.0, 5.0);
    }

    public static float smoothTransition(float time, float x, float y, float z, int t1, int t2) {
	// Handle out-of-range times if needed
	if (time <= 0) {
	    return x;
	} else if (time >= t1 + t2) {
	    return z;
	}

	// Phase 1: time in [0, t1], transition x -> y
	if (time <= t1) {
	    double u = time / (double) t1; // goes from 0 to 1
	    double s = smoothStep(u); // smooth interpolation factor
	    return (float) (x + (y - x) * s); // smoothly interpolate from x to y
	}
	// Phase 2: time in [t1, t1 + t2], transition y -> z
	double u = (time - t1) / (double) t2; // goes from 0 to 1
	double s = smoothStep(u);
	return (float) (y + (z - y) * s); // smoothly interpolate from y to z
    }

    public ParticleBlastSmoke(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
	    double zSpeed, ParticleOptionsBlastSmoke options, SpriteSet set) {
	super(level, x, y, z, 0.0, 0.0, 0.0, set.first());
	friction = 0.96F;
	gravity = options.gravity;
	speedUpWhenYMotionIsBlocked = true;
	burningTime = options.burningTime;
	sprites = set;
	xd = xSpeed;
	yd = ySpeed;
	zd = zSpeed;
	rCol = options.r;
	gCol = options.g;
	bCol = options.b;
	quadSize = options.scale;
	startQuadSize = options.scale;
	lifetime = options.lifetime;
	setSprite(sprites.get(level.getRandom()));
	hasPhysics = options.hasPhysics;
	burning = options.burning;
	friction = options.friction;

	// Randomize values so particles don't look the same. Could be done in
	// explosives, but this needs to be done for every explosive. Thus this saves
	// space...
	double brightnessRandom = 0.2 * level.getRandom().nextDouble();
	burningTime *= 0.9 + brightnessRandom;
	startRed *= 0.8 + brightnessRandom;
	startGreen *= 0.8 + brightnessRandom;
	startBlue *= 0.8 + brightnessRandom;
	endRed *= 0.8 + brightnessRandom;
	endGreen *= 0.8 + brightnessRandom;
	endBlue *= 0.8 + brightnessRandom;
	rCol *= 0.4 + brightnessRandom;
	gCol *= 0.4 + brightnessRandom;
	bCol *= 0.4 + brightnessRandom;
	endGray *= 0.8 + brightnessRandom;
	gravity *= burning ? 0.75 + level.getRandom().nextDouble() * 0.5 : 1.5 * level.getRandom().nextDouble();
    }

    @Override
    public Layer getLayer() {
	// 1.21.8 ParticleRenderType.PARTICLE_SHEET_OPAQUE
	return Layer.OPAQUE;
    }

    @Override
    public void tick() {
	xd *= friction;
	yd *= friction;
	zd *= friction;

	// Proceed with default ticking (position update, age increment, etc.)
	super.tick();

    }

    @Override
    public void extract(QuadParticleRenderState renderState, Camera renderInfo, float partialTicks) {
	// 1.21.11 extracts quads to a render state instead of drawing directly; the
	// per-frame
	// colour/size animation stays here and super.extract() submits the quad
	// afterwards.
	float lifeProgress = (age + partialTicks) / lifetime;
	if (lifeProgress <= 1 && lifeProgress >= 0) {
	    if (burning) {

		int orangeLast = (int) (burningTime / 1.4);

		rCol = smoothTransition(age + partialTicks, startRed, endRed, endGray, orangeLast,
			burningTime - orangeLast);
		gCol = smoothTransition(age + partialTicks, startGreen, endGreen, endGray, orangeLast,
			burningTime - orangeLast);
		bCol = smoothTransition(age + partialTicks, startBlue, endBlue, endGray, orangeLast,
			burningTime - orangeLast);
	    }

	    // Gradually shrink the particle
	    quadSize = startQuadSize * Mth.cos((float) (Mth.PI / 2f * Math.pow(1 - lifeProgress - 1, 5)));

	}
	super.extract(renderState, renderInfo, partialTicks);
    }

    public static class Factory implements ParticleProvider<ParticleOptionsBlastSmoke>,
	    ParticleResources.SpriteParticleRegistration<ParticleOptionsBlastSmoke> {

	private final SpriteSet sprites;

	public Factory(SpriteSet sprites) {
	    this.sprites = sprites;
	}

	@Override
	public @Nullable Particle createParticle(@SuppressWarnings("null") ParticleOptionsBlastSmoke type, ClientLevel level, double x, double y,
		double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
	    return new ParticleBlastSmoke(level, x, y, z, xSpeed, ySpeed, zSpeed, type, sprites);
	}

	@Override
	public ParticleProvider<ParticleOptionsBlastSmoke> create(SpriteSet sprites) {
	    return new ParticleBlastSmoke.Factory(sprites);
	}

    }
}
