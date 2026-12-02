package ballistix.common.blast.util.thread;

import java.util.AbstractSet;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Random;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.core.BlockPos;

/**
 * One index per accepted (signed X, unsigned Y/Z) group, bucketed into
 * outward-moving shells.
 */
public class MirroredBlastShape extends AbstractSet<BlockPos> {
    private final IntArrayList[] shells;
    private final int radius;
    private final int width;
    private final int count;

    public MirroredBlastShape(int radius, double strictness, Random random) {
	this.radius = radius;
	width = radius + 1;
	shells = new IntArrayList[width];
	for (int i = 0; i < width; i++) {
	    shells[i] = new IntArrayList();
	}
	int radiusSq = radius * radius;
	double threshold = radiusSq * strictness;
	int accepted = 0;
	for (int x = -radius; x <= radius; x++) {
	    for (int z = 0; x * x + z * z <= radiusSq; z++) {
		int horizontal = x * x + z * z;
		for (int y = 0; horizontal + y * y <= radiusSq; y++) {
		    int distance = horizontal + y * y;
		    if (random.nextFloat() * radiusSq < threshold - distance) {
			shells[(int) Math.sqrt(distance)].add(((x + radius) * width + z) * width + y);
			accepted += (y == 0 ? 1 : 2) * (z == 0 ? 1 : 2);
		    }
		}
	    }
	}
	count = accepted;
    }

    @Override
    public int size() {
	return count;
    }

    @Override
    public Iterator<BlockPos> iterator() {
	return new Iterator<>() {
	    private int shell, index, reflection;

	    @Override
	    public boolean hasNext() {
		while (shell < shells.length && index == shells[shell].size()) {
		    shell++;
		    index = 0;
		}
		return shell < shells.length;
	    }

	    @Override
	    public BlockPos next() {
		if (!hasNext()) {
		    throw new NoSuchElementException();
		}
		int packed = shells[shell].getInt(index);
		int y = packed % width;
		int row = packed / width;
		int z = row % width;
		int signs = reflection;
		do {
		    reflection++;
		} while (reflection < 4 && (y == 0 && (reflection & 1) != 0 || z == 0 && (reflection & 2) != 0));
		if (reflection == 4) {
		    reflection = 0;
		    index++;
		}
		return new BlockPos(row / width - radius, (signs & 1) == 0 ? y : -y, (signs & 2) == 0 ? z : -z);
	    }
	};
    }
}