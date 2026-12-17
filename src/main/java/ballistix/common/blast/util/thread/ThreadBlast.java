package ballistix.common.blast.util.thread;

import java.util.HashSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public abstract class ThreadBlast extends Thread {

    public Set<BlockPos> results = new HashSet<>();

    public final BlockPos position;
    public final @Nullable Level level;
    public int explosionRadius;
    public float explosionEnergy;
    public @Nullable Entity explosionSource;

    public volatile boolean isComplete = false;

    protected ThreadBlast(@Nullable Level world, BlockPos pos, int radius, float energy,
	    @Nullable Entity source) {
	level = world;
	position = pos;
	explosionRadius = radius;
	explosionEnergy = energy;
	explosionSource = source;
	setPriority(Thread.MAX_PRIORITY);
    }

    @Override
    public void run() {
	isComplete = true;
	super.run();
    }
}