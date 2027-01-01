package raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter;

import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;
import raccoonman.reterraforged.world.worldgen.util.Seed;

/** The dunes of DesertGround as a field over the whole world: long ridges across the wind */
public final class DuneField {
	// the wind turns over about half this many blocks, and how far: the crests run ahead or stay behind by up to this part of it
	private static final int TURN = 1100;
	private static final float SWEEP = 0.6F;

	/** From one crest to the next, in blocks */
	public final float length;
	private final float windX, windZ, sweep;
	private final Noise bend, ripple, size, turn;

	/** turning: how far the wind turns over the land (MiscellaneousSettings.duneWind), 0: one wind everywhere */
	public DuneField(Seed seed, float length, float turning) {
		this.length = length;
		float wind = (seed.next() & 1023) / 1024.0F * NoiseUtil.PI2;
		this.windX = NoiseUtil.cos(wind);
		this.windZ = NoiseUtil.sin(wind);
		this.bend = Noises.perlin2(seed.next(), Math.round(length * 4.0F), 1);
		this.ripple = Noises.perlin2(seed.next(), Math.round(length * 0.9F), 1);
		this.size = Noises.perlin2(seed.next(), Math.round(length * 1.7F), 1);
		this.turn = Noises.simplex(seed.offset(811).next(), TURN, 1);
		this.sweep = NoiseUtil.clamp(turning, 0.0F, 1.0F) * SWEEP * TURN;
	}

	/** 0 in the troughs, 1 on the highest crests */
	public float at(float x, float z) {
		float along = (x * this.windX + z * this.windZ) / this.length, lower = 1.0F;
		if (this.sweep > 0.0F) {
			// along the wind the noise changes four times slower than across it: the crests turn, their distance stays nearly the same
			float ahead = (x * this.windX + z * this.windZ) * 0.25F, across = z * this.windX - x * this.windZ, here = this.turn.compute(ahead, across, 0);
			along += here * this.sweep / this.length;
			// closer together where they run askew: lower, or their slopes would be steeper
			float askew = (this.turn.compute(ahead, across + 16.0F, 0) - here) / 16.0F * this.sweep;
			lower = 1.0F / NoiseUtil.sqrt(1.0F + askew * askew);
		}
		along += this.bend.compute(x, z, 0) * 1.5F + this.ripple.compute(x, z, 0) * 0.15F;
		return lower * DesertGround.profile(along - NoiseUtil.floor(along)) * (0.35F + 0.65F * DesertGround.fade(this.size.compute(x, z, 0), 0.25F, 0.7F));
	}
}
