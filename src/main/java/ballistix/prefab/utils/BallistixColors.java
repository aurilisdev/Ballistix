package ballistix.prefab.utils;

import net.minecraft.util.Mth;

/**
 * Packed ARGB colour helpers.
 *
 * <p>
 * 1.21.4 removed {@code net.minecraft.util.FastColor}, which the blast particle
 * effects used for per-channel blending. These replicate the four methods the
 * effects actually called, using the exact 1.21.1 {@code FastColor.ARGB32}
 * arithmetic so the rendered colours do not shift: alpha is the unsigned top
 * byte, red/green/blue are the following bytes in that order, and {@link #lerp}
 * blends every channel independently with {@link Mth#lerpInt}.
 * </p>
 */
public final class BallistixColors {

    private BallistixColors() {
    }

    public static int alpha(int argb) {
	return argb >>> 24;
    }

    public static int red(int argb) {
	return argb >> 16 & 0xFF;
    }

    public static int green(int argb) {
	return argb >> 8 & 0xFF;
    }

    public static int blue(int argb) {
	return argb & 0xFF;
    }

    public static int color(int alpha, int red, int green, int blue) {
	return alpha << 24 | red << 16 | green << 8 | blue;
    }

    public static int lerp(float delta, int from, int to) {
	int alpha = Mth.lerpInt(delta, BallistixColors.alpha(from), BallistixColors.alpha(to));
	int red = Mth.lerpInt(delta, BallistixColors.red(from), BallistixColors.red(to));
	int green = Mth.lerpInt(delta, BallistixColors.green(from), BallistixColors.green(to));
	int blue = Mth.lerpInt(delta, BallistixColors.blue(from), BallistixColors.blue(to));
	return color(alpha, red, green, blue);
    }
}