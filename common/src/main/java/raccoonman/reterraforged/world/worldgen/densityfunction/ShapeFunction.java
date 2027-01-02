package raccoonman.reterraforged.world.worldgen.densityfunction;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.Interval;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.biome.Continentalness;
import raccoonman.reterraforged.world.worldgen.biome.Erosion;
import raccoonman.reterraforged.world.worldgen.biome.Weirdness;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.WorldLookup;
import raccoonman.reterraforged.world.worldgen.sky.FloatingLand;
import raccoonman.reterraforged.world.worldgen.sky.SkyIslands;
import raccoonman.reterraforged.world.worldgen.underground.ChunkVoids;

/**
 * A density function with the mod's own shapes cut out of it or added to it. They are worked out once for a chunk, column by
 * column: a block costs a comparison of its y, and a chunk with none near none.
 */
public record ShapeFunction(Kind kind, DensityFunction input) implements DensityFunction {
	public static final MapCodec<ShapeFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
		Kind.CODEC.fieldOf("kind").forGetter(ShapeFunction::kind),
		DensityFunction.CODEC.fieldOf("input").forGetter(ShapeFunction::input)
	).apply(instance, ShapeFunction::new));
	// what is left of the rock: little, so that the ground a structure brings along stays
	private static final float VOID = -0.1F;

	@Override
	public DensitySampler compileSampler(CompileContext context) {
		DensitySampler input = this.input.compileSampler(context);
		RTFRandomState randomState = RTFCompileContext.randomState(context);
		return randomState == null ? input : new Sampler(randomState, this.kind, input);
	}

	@Override
	public DensityFunction rewriteChildren(DfRewriteRule rule) {
		DensityFunction input = rule.rewrite(this.input);
		return input == this.input ? this : new ShapeFunction(this.kind, input);
	}

	@Override
	public Interval range() {
		Interval range = this.input.range();
		return range.isNaI() ? range : Interval.of(Math.min(range.min(), this.kind.min), Math.max(range.max(), this.kind.max));
	}

	@Override
	public int domainAxes() {
		return AXIS_X | AXIS_Y | AXIS_Z;
	}

	@Override
	public MapCodec<ShapeFunction> codec() {
		return CODEC;
	}

	// the context is there only when the world is: read for each volume (as CellSampler)
	private record Sampler(RTFRandomState randomState, Kind kind, DensitySampler input) implements DensitySampler {

		@Override
		public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
			this.input.sampleVolume(context, outputBuffer, volume);
			@Nullable
			GeneratorContext generatorContext = this.randomState.generatorContext();
			if (generatorContext == null) {
				return;
			}
			boolean inChunk = WorldLookup.baseColumnReadsTiles();
			for (int x = 0; x < volume.sizeX(); x++) {
				for (int z = 0; z < volume.sizeZ(); z++) {
					this.kind.column(generatorContext, outputBuffer, volume.indexUnchecked(x, 0, z), volume, volume.blockX(x), volume.blockZ(z), inChunk);
				}
			}
		}

		@Override
		public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
			float value = this.input.sampleValue(context, blockX, blockY, blockZ);
			GeneratorContext generatorContext = this.randomState.generatorContext();
			return generatorContext == null ? value : this.kind.apply(generatorContext, value, blockX, blockY, blockZ);
		}
	}

	public enum Kind implements StringRepresentable {
		/** The room of the tunnels and halls under the ground (Underground) */
		VOIDS("voids", VOID, VOID) {
			@Override
			float apply(GeneratorContext ctx, float value, int x, int y, int z) {
				return value > VOID && ctx.underground != null && ctx.underground.at(ctx, x >> 4, z >> 4).is(x, y, z) ? VOID : value;
			}

			@Override
			void column(GeneratorContext ctx, DensityBuffer values, int at, DensityVolume volume, int x, int z, boolean inChunk) {
				ChunkVoids voids = ctx.underground == null || !inChunk ? null : ctx.underground.at(ctx, x >> 4, z >> 4);
				if (voids == null || voids.isEmpty()) {
					return;
				}
				for (int i = 0; i < volume.sizeY(); i++) {
					int y = volume.blockY(i);
					if (y >= voids.lowest() && y <= voids.highest() && values.get(at + i) > VOID && voids.is(x, y, z)) {
						values.set(at + i, VOID);
					}
				}
			}
		},
		/** The aquifers' share of water: none around the tunnels and halls, they have their own */
		DRY("dry", -1.0F, -1.0F) {
			@Override
			float apply(GeneratorContext ctx, float value, int x, int y, int z) {
				return ctx.underground != null && ctx.underground.isDry(ctx, x, y, z) ? -1.0F : value;
			}

			@Override
			void column(GeneratorContext ctx, DensityBuffer values, int at, DensityVolume volume, int x, int z, boolean inChunk) {
				if (ctx.underground != null && inChunk) {
					this.blocks(ctx, values, at, volume, x, z, Integer.MIN_VALUE);
				}
			}
		},
		/** The land of a floating world: nothing under it and nothing between its pieces (FloatingLand) */
		FLOATING("floating", -1.0F, -1.0F) {
			@Override
			float apply(GeneratorContext ctx, float value, int x, int y, int z) {
				FloatingLand land = ctx.generator.getHeightmap().floatingLand();
				return value > 0.0F && land != null && y < land.bottom(CellSampler.cell(ctx.lookup, x, z), x, z) ? -1.0F : value;
			}

			@Override
			void column(GeneratorContext ctx, DensityBuffer values, int at, DensityVolume volume, int x, int z, boolean inChunk) {
				FloatingLand land = ctx.generator.getHeightmap().floatingLand();
				if (land == null) {
					return;
				}
				int bottom = land.bottom(inChunk ? ctx.cache.provideAtChunk(x >> 4, z >> 4).getChunkReader(x >> 4, z >> 4).getCell(x & 15, z & 15) : CellSampler.cell(ctx.lookup, x, z), x, z);
				for (int i = 0; i < volume.sizeY() && volume.blockY(i) < bottom; i++) {
					values.set(at + i, -1.0F);
				}
			}
		},
		/** The rock of the islands in the air (SkyIslands) */
		SKY("sky", 1.0F, 1.0F) {
			@Override
			float apply(GeneratorContext ctx, float value, int x, int y, int z) {
				return ctx.skyIslands != null && y >= ctx.skyIslands.climateFrom() && ctx.skyIslands.at(ctx.generator.getHeightmap(), x >> 4, z >> 4).isRock(x, y, z) ? 1.0F : value;
			}
		},
		SKY_TEMPERATURE("sky_temperature", -1.0F, 1.0F) {
			@Override
			float climate(SkyIslands.Look look) {
				return look.temperature;
			}
		},
		SKY_MOISTURE("sky_moisture", -1.0F, 1.0F) {
			@Override
			float climate(SkyIslands.Look look) {
				return look.moisture;
			}
		},
		SKY_CONTINENTS("sky_continents", -1.0F, 1.0F) {
			@Override
			float climate(SkyIslands.Look look) {
				return Continentalness.MID_INLAND.mid();
			}
		},
		SKY_EROSION("sky_erosion", -1.0F, 1.0F) {
			@Override
			float climate(SkyIslands.Look look) {
				return Erosion.LEVEL_4.mid();
			}
		},
		SKY_RIDGES("sky_ridges", -1.0F, 1.0F) {
			@Override
			float climate(SkyIslands.Look look) {
				return Weirdness.MID_SLICE_NORMAL_DESCENDING.mid();
			}
		};

		public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

		private final String name;
		// what it can give besides the input's values
		final float min, max;

		Kind(String name, float min, float max) {
			this.name = name;
			this.min = min;
			this.max = max;
		}

		// the kinds for the climate of the islands in the air; the others have an apply of their own
		float climate(SkyIslands.Look look) {
			throw new UnsupportedOperationException();
		}

		float apply(GeneratorContext ctx, float value, int x, int y, int z) {
			SkyIslands.Look look = ctx.skyIslands == null ? null : ctx.skyIslands.look(ctx.generator.getHeightmap(), x, y, z);
			return look == null ? value : this.climate(look);
		}

		// the values of one column, the lowest block at "at"; inChunk: for a chunk that is made, not for the height of a place alone.
		// Here for what is only in the air near an island
		void column(GeneratorContext ctx, DensityBuffer values, int at, DensityVolume volume, int x, int z, boolean inChunk) {
			if (ctx.skyIslands != null && volume.maxBlockY() >= ctx.skyIslands.climateFrom() && ctx.skyIslands.look(ctx.generator.getHeightmap(), x >> 4, z >> 4) != null) {
				this.blocks(ctx, values, at, volume, x, z, ctx.skyIslands.climateFrom());
			}
		}

		final void blocks(GeneratorContext ctx, DensityBuffer values, int at, DensityVolume volume, int x, int z, int lowest) {
			for (int i = 0; i < volume.sizeY(); i++) {
				int y = volume.blockY(i);
				if (y >= lowest) {
					values.set(at + i, this.apply(ctx, values.get(at + i), x, y, z));
				}
			}
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}
	}
}
