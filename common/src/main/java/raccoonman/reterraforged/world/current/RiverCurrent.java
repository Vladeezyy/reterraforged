package raccoonman.reterraforged.world.current;

import java.util.Arrays;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.continent.Continent;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.Rivermap;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverCarver;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverWarp;
import raccoonman.reterraforged.world.worldgen.noise.domain.Domain;
import raccoonman.reterraforged.world.worldgen.noise.module.Line;
import raccoonman.reterraforged.world.worldgen.util.PosUtil;

/**
 * Which way a river of ReTerraForged runs at a block column (#47). A river is carved where a column, moved by the warps
 * of Network.carve (the region's, its parents', its own), lies near the straight line from its source (River x1, z1) to
 * its mouth (x2, z2: the coast, or where it joins its parent river). So its bed is where the moved column's distance
 * across that line (d) is 0, and the bed runs along the lines of equal d: at right angles to d's gradient, the way the
 * position along the river (t, 0 at the source, 1 at the mouth) grows. Those warps move a column mostly across the line,
 * so t alone grows along the straight line, not the meanders.
 * The river at a column is the one nearest it in its warped space, among those whose banks it is within.
 * A chunk's current is CELLS x CELLS directions, one per 4 x 4 blocks, each as two signed bytes (x and z times 127); all
 * zero = not on a river. Computed off the server thread (RiverCurrentServer), sent to the clients with the chunk.
 */
public final class RiverCurrent {
	public static final int CELLS = 4, CELL_SIZE = 16 / CELLS, BYTES = CELLS * CELLS * 2;
	private static final float STEP = 2.0F, MOUTH_MIN = 0.25F;
	// "rtf flowcheck" only: the water's flow without the current, as the game and other mods make it
	public static volatile boolean bypass;

	private RiverCurrent() {
	}

	/** The river nearest a column: the chain of networks from the region's top one down to it, its t and squared distance */
	public static final class Hit {
		Network[] chain = new Network[8];
		int depth;
		Network[] best;
		float mouth;
		public float t, d2 = Float.MAX_VALUE;

		public Network river() {
			return this.best == null ? null : this.best[this.best.length - 1];
		}

		/** The networks from the region's top one down to the river (as Network.carve goes through them) */
		public Network[] chain() {
			return this.best;
		}
	}

	/**
	 * The downstream direction at a block column into out (x, z, a unit vector): false when it is not within a river's
	 * banks. cell: the column's (Continent.apply), for how much wider the banks are at the coast (as RiverCarver.carve).
	 */
	public static boolean downstream(Rivermap rivermap, Cell cell, float x, float z, float[] out, Hit hit) {
		hit.best = null;
		hit.d2 = Float.MAX_VALUE;
		hit.depth = 0;
		// at most twice as wide: out in the sea the carver's banks have no end (the sea is deeper anyway)
		hit.mouth = Math.max(MOUTH_MIN, RiverCarver.getMouthModifier(cell));
		long warped = rivermap.riverWarp().warp(x, z, 0);
		float rx = Domain.offsetX(warped), rz = Domain.offsetZ(warped);
		for (Network network : rivermap.networks()) {
			if (network.contains(rx, rz)) {
				nearest(network, rx, rz, hit);
			}
		}
		if (hit.best == null) {
			return false;
		}
		long east = channel(rivermap, hit.best, x + STEP, z), west = channel(rivermap, hit.best, x - STEP, z);
		long south = channel(rivermap, hit.best, x, z + STEP), north = channel(rivermap, hit.best, x, z - STEP);
		// t's and d's gradients (times 2 * STEP)
		float tx = PosUtil.unpackLeftf(east) - PosUtil.unpackLeftf(west), tz = PosUtil.unpackLeftf(south) - PosUtil.unpackLeftf(north);
		float dx = PosUtil.unpackRightf(east) - PosUtil.unpackRightf(west), dz = PosUtil.unpackRightf(south) - PosUtil.unpackRightf(north);
		// along the lines of equal d, the way t grows
		float vx = dz, vz = -dx;
		float length = (float) Math.sqrt(vx * vx + vz * vz);
		if (!(length > 1.0E-3F)) {
			vx = tx;
			vz = tz;
			length = (float) Math.sqrt(vx * vx + vz * vz);
			if (!(length > 0.0F)) {
				return false;
			}
		} else if (vx * tx + vz * tz < 0.0F) {
			vx = -vx;
			vz = -vz;
		}
		out[0] = vx / length;
		out[1] = vz / length;
		return true;
	}

	/** A chunk's current (BYTES), or null when no column of it is on a river */
	public static byte[] chunk(Continent continent, int chunkX, int chunkZ) {
		Cell cell = new Cell();
		Hit hit = new Hit();
		float[] direction = new float[2];
		byte[] data = null;
		Rivermap rivermap = null;
		for (int i = 0; i < CELLS; i++) {
			for (int j = 0; j < CELLS; j++) {
				int x = (chunkX << 4) + i * CELL_SIZE + CELL_SIZE / 2, z = (chunkZ << 4) + j * CELL_SIZE + CELL_SIZE / 2;
				// reset: an ocean cell of the continent leaves the last column's continent in it
				continent.apply(cell.reset(), x, z);
				if (rivermap == null || rivermap.getX() != cell.continentX || rivermap.getZ() != cell.continentZ) {
					rivermap = continent.getRivermap(cell);
				}
				if (downstream(rivermap, cell, x, z, direction, hit)) {
					if (data == null) {
						data = new byte[BYTES];
					}
					int index = (i * CELLS + j) * 2;
					data[index] = (byte) Math.round(direction[0] * 127.0F);
					data[index + 1] = (byte) Math.round(direction[1] * 127.0F);
				}
			}
		}
		return data;
	}

	/** A chunk's key in the maps of the current (the same in every Minecraft version) */
	public static long key(int chunkX, int chunkZ) {
		return (long) chunkX & 0xFFFFFFFFL | (long) chunkZ << 32;
	}

	/** The cell of a chunk's current that holds a block (its x and z within the chunk), times 2 */
	public static int index(int blockX, int blockZ) {
		return (((blockX & 15) / CELL_SIZE) * CELLS + (blockZ & 15) / CELL_SIZE) * 2;
	}

	// as Network.carve: a river's own warp, then its children in the warped space; a river is a candidate where the
	// column is beside it (not past its ends) and within its banks
	private static void nearest(Network network, float x, float z, Hit hit) {
		RiverCarver carver = network.riverCarver();
		River river = carver.river;
		RiverWarp warp = carver.warp;
		float t = Line.distanceOnLine(x, z, river.x1, river.z1, river.x2, river.z2);
		float bend = river.bendAt(t);
		x -= river.normX * bend;
		z -= river.normZ * bend;
		if (warp.test(t)) {
			long offset = warp.getOffset(x, z, t, river);
			x += PosUtil.unpackLeftf(offset);
			z += PosUtil.unpackRightf(offset);
			t = Line.distanceOnLine(x, z, river.x1, river.z1, river.x2, river.z2);
		}
		if (hit.depth == hit.chain.length) {
			hit.chain = Arrays.copyOf(hit.chain, hit.chain.length * 2);
		}
		hit.chain[hit.depth++] = network;
		if (t > 0.0F && t < 1.0F) {
			float d2 = Line.distSq(x, z, river.x1 + t * river.dx, river.z1 + t * river.dz);
			if (d2 < hit.d2 && d2 * (carver.estuary ? hit.mouth : 1.0F) <= carver.bankWidth2(t)) {
				hit.d2 = d2;
				hit.t = t;
				hit.best = Arrays.copyOf(hit.chain, hit.depth);
			}
		}
		for (Network child : network.children()) {
			nearest(child, x, z, hit);
		}
		hit.depth--;
	}

	/**
	 * For the last river of a chain (Hit.chain): a column's t and its distance across the river's line (d, signed), with
	 * the column moved as Network.carve moves it; packed (PosUtil.packf)
	 */
	public static long channel(Rivermap rivermap, Network[] chain, float blockX, float blockZ) {
		long warped = rivermap.riverWarp().warp(blockX, blockZ, 0);
		float x = Domain.offsetX(warped), z = Domain.offsetZ(warped);
		float t = 0.0F;
		River river = null;
		for (Network network : chain) {
			river = network.riverCarver().river;
			RiverWarp warp = network.riverCarver().warp;
			t = Line.distanceOnLine(x, z, river.x1, river.z1, river.x2, river.z2);
			float bend = river.bendAt(t);
			x -= river.normX * bend;
			z -= river.normZ * bend;
			if (warp.test(t)) {
				long offset = warp.getOffset(x, z, t, river);
				x += PosUtil.unpackLeftf(offset);
				z += PosUtil.unpackRightf(offset);
				t = Line.distanceOnLine(x, z, river.x1, river.z1, river.x2, river.z2);
			}
		}
		float d = (x - river.x1) * river.normX + (z - river.z1) * river.normZ;
		return PosUtil.packf(t, d);
	}
}
