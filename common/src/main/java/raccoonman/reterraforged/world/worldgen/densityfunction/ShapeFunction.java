package raccoonman.reterraforged.world.worldgen.densityfunction;

import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import org.jetbrains.annotations.Nullable;
import raccoonman.reterraforged.world.worldgen.biome.Continentalness;
import raccoonman.reterraforged.world.worldgen.biome.Erosion;
import raccoonman.reterraforged.world.worldgen.biome.Weirdness;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.sky.FloatingLand;
import raccoonman.reterraforged.world.worldgen.sky.SkyIslands;
import raccoonman.reterraforged.world.worldgen.underground.ChunkVoids;

/**
 * A density function with the mod's own shapes cut out of it or added to it. They are worked out once for a chunk, column by
 * column: a block costs a comparison of its y, and a chunk with none near gets the function as it was (MixinNoiseChunk).
 */
public record ShapeFunction(Supplier<GeneratorContext> context, Kind kind, DensityFunction input) implements DensityFunction {
	// what is left of the rock: little, so that the ground a structure brings along stays
	private static final double VOID = -0.1D;

	@Override
	public double compute(FunctionContext ctx) {
		GeneratorContext context = this.context.get();
		double value = this.input.compute(ctx);
		return context == null ? value : this.kind.apply(context, value, ctx.blockX(), ctx.blockY(), ctx.blockZ());
	}

	@Override
	public void fillArray(double[] values, ContextProvider provider) {
		this.input.fillArray(values, provider);
		GeneratorContext context = this.context.get();
		for (int i = 0; context != null && i < values.length; i++) {
			FunctionContext at = provider.forIndex(i);
			values[i] = this.kind.apply(context, values[i], at.blockX(), at.blockY(), at.blockZ());
		}
	}

	@Override
	public DensityFunction mapChildren(Visitor visitor) {
		// 26.2: mapAll walks the tree itself and passes its recursive visitor here; apply it to the direct children
		return new ShapeFunction(this.context, this.kind, visitor.apply(this.input));
	}

	/** The function for one chunk; oneCell: a query for the height of a place, without its chunk */
	public DensityFunction inChunk(int chunkX, int chunkZ, boolean oneCell) {
		GeneratorContext context = this.context.get();
		return context == null ? this.input : this.kind.inChunk(context, this.input, chunkX, chunkZ, oneCell);
	}

	@Override
	public double minValue() {
		return Math.min(this.input.minValue(), this.kind.min);
	}

	@Override
	public double maxValue() {
		return Math.max(this.input.maxValue(), this.kind.max);
	}

	@Override
	public KeyDispatchDataCodec<? extends DensityFunction> codec() {
		throw new UnsupportedOperationException();
	}

	public enum Kind implements StringRepresentable {
		/** The room of the tunnels and halls under the ground (Underground) */
		VOIDS("voids", VOID, VOID) {
			@Override
			double apply(GeneratorContext ctx, double value, int x, int y, int z) {
				return value > VOID && ctx.underground != null && ctx.underground.at(ctx, x >> 4, z >> 4).is(x, y, z) ? VOID : value;
			}

			@Override
			DensityFunction inChunk(GeneratorContext ctx, DensityFunction input, int chunkX, int chunkZ, boolean oneCell) {
				if (ctx.underground == null || oneCell) {
					return input;
				}
				ChunkVoids voids = ctx.underground.at(ctx, chunkX, chunkZ);
				return voids.isEmpty() ? input : new Voids(input, voids);
			}
		},
		/** The aquifers' share of water: none around the tunnels and halls, they have their own */
		DRY("dry", -1.0D, -1.0D) {
			@Override
			double apply(GeneratorContext ctx, double value, int x, int y, int z) {
				return ctx.underground != null && ctx.underground.isDry(ctx, x, y, z) ? -1.0D : value;
			}

			@Override
			DensityFunction inChunk(GeneratorContext ctx, DensityFunction input, int chunkX, int chunkZ, boolean oneCell) {
				return ctx.underground == null || oneCell ? input : new InWorld(ctx, this, input);
			}
		},
		/** The land of a floating world: nothing under it and nothing between its pieces (FloatingLand) */
		FLOATING("floating", -1.0D, -1.0D) {
			@Override
			double apply(GeneratorContext ctx, double value, int x, int y, int z) {
				FloatingLand land = ctx.generator.getHeightmap().floatingLand();
				return value > 0.0D && land != null && y < land.bottom(CellSampler.cell(ctx.lookup, x, z), x, z) ? -1.0D : value;
			}

			@Override
			DensityFunction inChunk(GeneratorContext ctx, DensityFunction input, int chunkX, int chunkZ, boolean oneCell) {
				FloatingLand land = ctx.generator.getHeightmap().floatingLand();
				return land == null ? input : oneCell ? new InWorld(ctx, this, input) : new Floating(ctx, land, input, chunkX, chunkZ);
			}
		},
		/** The rock of the islands in the air (SkyIslands) */
		SKY("sky", 1.0D, 1.0D) {
			@Override
			double apply(GeneratorContext ctx, double value, int x, int y, int z) {
				return ctx.skyIslands != null && y >= ctx.skyIslands.climateFrom() && ctx.skyIslands.at(ctx.generator.getHeightmap(), x >> 4, z >> 4).isRock(x, y, z) ? 1.0D : value;
			}

			@Override
			DensityFunction inChunk(GeneratorContext ctx, DensityFunction input, int chunkX, int chunkZ, boolean oneCell) {
				return ctx.skyIslands == null || !oneCell && ctx.skyIslands.look(ctx.generator.getHeightmap(), chunkX, chunkZ) == null ? input : new InWorld(ctx, this, input);
			}
		},
		SKY_TEMPERATURE("sky_temperature", -1.0D, 1.0D) {
			@Override
			double climate(SkyIslands.Look look) {
				return look.temperature;
			}
		},
		SKY_MOISTURE("sky_moisture", -1.0D, 1.0D) {
			@Override
			double climate(SkyIslands.Look look) {
				return look.moisture;
			}
		},
		SKY_CONTINENTS("sky_continents", -1.0D, 1.0D) {
			@Override
			double climate(SkyIslands.Look look) {
				return Continentalness.MID_INLAND.mid();
			}
		},
		SKY_EROSION("sky_erosion", -1.0D, 1.0D) {
			@Override
			double climate(SkyIslands.Look look) {
				return Erosion.LEVEL_4.mid();
			}
		},
		SKY_RIDGES("sky_ridges", -1.0D, 1.0D) {
			@Override
			double climate(SkyIslands.Look look) {
				return Weirdness.MID_SLICE_NORMAL_DESCENDING.mid();
			}
		};

		public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

		private final String name;
		// what it can give besides the input's values
		final double min, max;

		Kind(String name, double min, double max) {
			this.name = name;
			this.min = min;
			this.max = max;
		}

		// the kinds for the climate of the islands in the air; the others have an apply and an inChunk of their own
		double climate(SkyIslands.Look look) {
			throw new UnsupportedOperationException();
		}

		double apply(GeneratorContext ctx, double value, int x, int y, int z) {
			SkyIslands.Look look = ctx.skyIslands == null ? null : ctx.skyIslands.look(ctx.generator.getHeightmap(), x, y, z);
			return look == null ? value : this.climate(look);
		}

		DensityFunction inChunk(GeneratorContext ctx, DensityFunction input, int chunkX, int chunkZ, boolean oneCell) {
			return ctx.skyIslands == null || !oneCell && ctx.skyIslands.look(ctx.generator.getHeightmap(), chunkX, chunkZ) == null ? input : new InWorld(ctx, this, input);
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}
	}

	/** In the preset's data */
	public record Marker(Kind kind, DensityFunction input) implements DensityFunction {
		public static final MapCodec<Marker> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Kind.CODEC.fieldOf("kind").forGetter(Marker::kind),
			DensityFunction.CODEC.fieldOf("input").forGetter(Marker::input)
		).apply(instance, Marker::new));

		@Override
		public double compute(FunctionContext ctx) {
			return this.input.compute(ctx);
		}

		@Override
		public void fillArray(double[] values, ContextProvider provider) {
			this.input.fillArray(values, provider);
		}

		@Override
		public DensityFunction mapChildren(Visitor visitor) {
			return new Marker(this.kind, visitor.apply(this.input));
		}

		@Override
		public double minValue() {
			return Math.min(this.input.minValue(), this.kind.min);
		}

		@Override
		public double maxValue() {
			return Math.max(this.input.maxValue(), this.kind.max);
		}

		@Override
		public KeyDispatchDataCodec<Marker> codec() {
			return new KeyDispatchDataCodec<>(CODEC);
		}
	}

	// of one noise chunk: never mapped or saved
	abstract static class InChunk implements DensityFunction {
		final DensityFunction input;

		InChunk(DensityFunction input) {
			this.input = input;
		}

		@Override
		public void fillArray(double[] values, ContextProvider provider) {
			// not fillAllDirectly: the game's caches in the input would answer with the cell's first block for all of it
			this.input.fillArray(values, provider);
			for (int i = 0; i < values.length; i++) {
				values[i] = this.shape(values[i], provider.forIndex(i));
			}
		}

		@Override
		public double compute(FunctionContext at) {
			return this.shape(this.input.compute(at), at);
		}

		abstract double shape(double value, FunctionContext at);

		@Override
		public DensityFunction mapChildren(Visitor visitor) {
			return this;
		}

		@Override
		public double minValue() {
			return Math.min(this.input.minValue(), -1.0D);
		}

		@Override
		public double maxValue() {
			return Math.max(this.input.maxValue(), 1.0D);
		}

		@Override
		public KeyDispatchDataCodec<? extends DensityFunction> codec() {
			throw new UnsupportedOperationException();
		}
	}

	private static final class InWorld extends InChunk {
		private final GeneratorContext ctx;
		private final Kind kind;

		InWorld(GeneratorContext ctx, Kind kind, DensityFunction input) {
			super(input);
			this.ctx = ctx;
			this.kind = kind;
		}

		@Override
		double shape(double value, FunctionContext at) {
			return this.kind.apply(this.ctx, value, at.blockX(), at.blockY(), at.blockZ());
		}
	}

	private static final class Floating extends InChunk {
		private final GeneratorContext ctx;
		private final FloatingLand land;
		private final int chunkX, chunkZ;
		@Nullable
		private int[] bottoms;

		Floating(GeneratorContext ctx, FloatingLand land, DensityFunction input, int chunkX, int chunkZ) {
			super(input);
			this.ctx = ctx;
			this.land = land;
			this.chunkX = chunkX;
			this.chunkZ = chunkZ;
		}

		private int bottom(int x, int z) {
			// the aquifers and the surface ask about places beside the chunk
			if (x >> 4 != this.chunkX || z >> 4 != this.chunkZ) {
				return this.land.bottom(CellSampler.cell(this.ctx.lookup, x, z), x, z);
			}
			if (this.bottoms == null) {
				Tile.Chunk tile = this.ctx.cache.provideAtChunk(this.chunkX, this.chunkZ).getChunkReader(this.chunkX, this.chunkZ);
				int[] bottoms = new int[256];
				for (int at = 0; at < 256; at++) {
					bottoms[at] = this.land.bottom(tile.getCell(at & 15, at >> 4), (this.chunkX << 4) + (at & 15), (this.chunkZ << 4) + (at >> 4));
				}
				this.bottoms = bottoms;
			}
			return this.bottoms[(z & 15) << 4 | x & 15];
		}

		@Override
		double shape(double value, FunctionContext at) {
			return value > 0.0D && at.blockY() < this.bottom(at.blockX(), at.blockZ()) ? -1.0D : value;
		}
	}

	private static final class Voids extends InChunk {
		private final ChunkVoids voids;
		private final int lowest, highest;

		Voids(DensityFunction input, ChunkVoids voids) {
			super(input);
			this.voids = voids;
			this.lowest = voids.lowest();
			this.highest = voids.highest();
		}

		@Override
		double shape(double value, FunctionContext at) {
			int y = at.blockY();
			return value > VOID && y >= this.lowest && y <= this.highest && this.voids.is(at.blockX(), y, at.blockZ()) ? VOID : value;
		}
	}
}
