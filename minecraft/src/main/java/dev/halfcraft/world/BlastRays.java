package dev.halfcraft.world;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Minecraft's explosions against Half-Life's collision triangles (pure math, like {@link HostRay}):
 * walls hide bodies behind them from a blast, and stop its block-breaking rays.
 */
public final class BlastRays {
	private BlastRays() {
	}

	/**
	 * How far above its centre an explosion looks from. A creeper's centre is its feet, right on the
	 * floor: rays from there would all start in the floor's plane, and the floor would hide everything.
	 */
	public static final double LIFT = 0.05;
	/** Triangles this close to the body's end of a ray don't hide it: its feet stand on them. */
	public static final double BODY_MARGIN = 0.05;
	/** A cell's occupancy is 8 x 8 x 8 eighths (HostCollision.layersAt: layer y, bit z * 8 + x). */
	private static final int EIGHTHS = 8;

	/**
	 * Where an explosion looks from: its centre, or, when that is inside Half-Life's geometry, the middle
	 * of the nearest open eighth of its cell. A block placed on a Half-Life floor sinks into it
	 * ({@link HostRay#placementCell}), and TNT lit there goes off at the bottom of its cell, under the
	 * floor's surface: every ray would start behind the floor, and the blast would break nothing.
	 *
	 * @param layers - the centre's cell's occupancy (HostCollision.layersAt), or null: no geometry there
	 * @return {x, y, z}
	 */
	public static double[] origin(long @Nullable [] layers, int cellX, int cellY, int cellZ, double cx, double cy, double cz) {
		double[] centre = { cx, cy, cz };
		if (layers == null || !solid(layers, eighth(cx - cellX), eighth(cy - cellY), eighth(cz - cellZ))) {
			return centre;
		}
		double best = Double.POSITIVE_INFINITY;
		double[] out = centre;
		for (int y = 0; y < EIGHTHS; y++) {
			for (int z = 0; z < EIGHTHS; z++) {
				for (int x = 0; x < EIGHTHS; x++) {
					if (solid(layers, x, y, z)) {
						continue;
					}
					double ox = cellX + (x + 0.5) / EIGHTHS, oy = cellY + (y + 0.5) / EIGHTHS, oz = cellZ + (z + 0.5) / EIGHTHS;
					double d = (ox - cx) * (ox - cx) + (oy - cy) * (oy - cy) + (oz - cz) * (oz - cz);
					if (d < best) {
						best = d;
						out = new double[] { ox, oy, oz };
					}
				}
			}
		}
		return out;
	}

	private static int eighth(double within) {
		return Math.clamp((int) Math.floor(within * EIGHTHS), 0, EIGHTHS - 1);
	}

	private static boolean solid(long[] layers, int x, int y, int z) {
		return (layers[y] >>> (z * EIGHTHS + x) & 1L) != 0;
	}

	/** Whether Half-Life's geometry hides the point (bx, by, bz) of a body from a blast at (cx, cy, cz). */
	public static boolean hidden(List<HostTri> tris, double cx, double cy, double cz, double bx, double by, double bz) {
		double oy = cy + LIFT;
		double dx = bx - cx, dy = by - oy, dz = bz - cz;
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (length <= BODY_MARGIN) {
			return false;
		}
		double limit = 1.0 - BODY_MARGIN / length;
		for (HostTri tri : tris) {
			if (tri.stairHelper) {
				continue;
			}
			double t = HostRay.intersect(tri, cx, oy, cz, dx, dy, dz);
			if (t >= 0.0 && t < limit) {
				return true;
			}
		}
		return false;
	}

	/**
	 * How far a blast ray from (cx, cy, cz) along the unit direction (dx, dy, dz) gets before Half-Life's
	 * geometry stops it; {@code max} when nothing does.
	 */
	public static double reach(List<HostTri> tris, double cx, double cy, double cz, double dx, double dy, double dz, double max) {
		double oy = cy + LIFT;
		double best = max;
		for (HostTri tri : tris) {
			if (tri.stairHelper) {
				continue;
			}
			double t = HostRay.intersect(tri, cx, oy, cz, dx * max, dy * max, dz * max);
			if (t >= 0.0 && t <= 1.0) {
				best = Math.min(best, t * max);
			}
		}
		return best;
	}
}
