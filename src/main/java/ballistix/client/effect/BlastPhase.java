package ballistix.client.effect;

import ballistix.client.effect.particle.BlastParticle;
import ballistix.client.effect.particle.ParticleKind;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Base for the phases: exposes the shared scene's values and particle spawning
 * under short names.
 */
public abstract class BlastPhase {

    public final BlastScene scene;
    public final ClientLevel level;
    public final Vec3 origin;
    public final BlastStyle style;
    public final BlastStyle.Palette palette;
    public final BlastScene.Timeline timeline;
    public final RandomSource random;
    public final Vec3 wind;
    public final float scale;
    public final float core;
    public final float detail;

    public BlastPhase(BlastScene scene) {
	this.scene = scene;
	level = scene.level;
	origin = scene.origin;
	style = scene.style;
	palette = scene.style.palette;
	timeline = scene.timeline;
	random = scene.random;
	wind = scene.wind;
	scale = scene.scale;
	core = scene.core;
	detail = scene.detail;
    }

    /**
     * Emits whatever this phase wants to show at the given age of the blast, in
     * ticks.
     */
    public abstract void tick(int age);

    /**
     * The last age at which the phase may still emit. The sequence ends once every
     * phase is past it.
     */
    public abstract int endTick();

    public BlastParticle puff(ParticleKind kind, Vec3 pos, Vec3 velocity, float size, int life, int hotColor,
	    int coolColor) {
	return scene.puff(kind, pos, velocity, size, life, hotColor, coolColor);
    }

    public int count(int fullCount) {
	return scene.count(fullCount);
    }

    public int lifetime(int ticks) {
	return scene.lifetime(ticks);
    }

    public boolean hasFineDetail() {
	return scene.hasFineDetail();
    }
}
