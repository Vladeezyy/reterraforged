package raccoonman.reterraforged.world.worldgen.cell.climate;

import raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings.ControlPoints;
import raccoonman.reterraforged.world.worldgen.biome.Humidity;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.continent.Continent;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainCategory;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil.Vec2f;
import raccoonman.reterraforged.world.worldgen.noise.function.DistanceFunction;
import raccoonman.reterraforged.world.worldgen.noise.function.EdgeFunction;
import raccoonman.reterraforged.world.worldgen.noise.module.LegacyMoisture;
import raccoonman.reterraforged.world.worldgen.noise.module.LegacyTemperature;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;
import raccoonman.reterraforged.world.worldgen.util.Seed;

public class ClimateModule {
	private final int seed;
	private final float biomeFreq;
	private final float warpStrength;
	private final Noise warpX;
	private final Noise warpZ;
	private Noise moisture;
	private Noise temperature;
	private final Noise macroBiomeNoise;
	// ClimateSettings.warmRainforestOceans
	private final boolean warmRainforestOceans;
	// ClimateSettings.forests: the share of the temperate forest and temperate rainforest regions that are forests
	private final float forests;
	private final float rainforests;
	private final boolean legacyForests;
	// ClimateSettings.snowyTundra: the tundra regions at least this warm are cold without snow; above the tundra's
	// warmest (1, as in 0.0.6) none
	private final float snowyTundraTop;
	// generation version 3 (biome balance): the cold steppe (0.0.6 gave the dry cold steppe the wettest cold pair, a
	// taiga) is cold, dry land without snow
	private final boolean biomeBalance;
	private final Continent continent;
	private final ThreadLocal<Region> region = ThreadLocal.withInitial(Region::new);

	/** The last biome cell of a thread and its values */
	private static final class Region {
		private boolean valid;
		private int cellX, cellZ;
		private float id, moisture, temperature, macroBiome, continentEdge;
	}
	private final ControlPoints controlPoints;
	private final Levels levels;
	// Latitude Climate (ClimateSettings.latitude); null when off
	private final LatitudeTemperature latitude;
	
	public ClimateModule(Seed seed, Continent continent, WorldSettings.ControlPoints controlPoints, ClimateSettings climateSettings, Levels levels, boolean biomeBalance) {
		int biomeSize = climateSettings.biomeShape.biomeSize;
		
		float tempScaler = (float) climateSettings.temperature.scale;
		float moistScaler = climateSettings.moisture.scale * 2.5F;
		float biomeFreq = 1.0F / biomeSize;
		float moistureSize = moistScaler * biomeSize;
		float temperatureSize = tempScaler * biomeSize;
		
		int moistScale = NoiseUtil.round(moistureSize * biomeFreq);
		int tempScale = NoiseUtil.round(temperatureSize * biomeFreq);
		int warpScale = climateSettings.biomeShape.biomeWarpScale;
		
		this.continent = continent;
		this.warmRainforestOceans = climateSettings.warmRainforestOceans;
		float forests = NoiseUtil.clamp(climateSettings.forests, 0.0F, 1.0F);
		this.forests = forests;
		// the rainforests follow the slider from 0.0.6's tenth at 0.25 to all of them at 1
		this.rainforests = forests <= ClimateSettings.LEGACY_FORESTS ? forests * 0.4F : 0.1F + (forests - ClimateSettings.LEGACY_FORESTS) * 1.2F;
		// 0.0.6's pair lists themselves, so that its worlds stay the same to the last column
		this.legacyForests = forests == ClimateSettings.LEGACY_FORESTS;
		this.snowyTundraTop = climateSettings.snowyTundra >= 1.0F ? Float.MAX_VALUE : Math.max(0.0F, climateSettings.snowyTundra) * ClimateSettings.TUNDRA_MAX_TEMPERATURE;
		this.biomeBalance = biomeBalance;
		this.seed = seed.next();
		this.biomeFreq = 1.0F / biomeSize;
		this.controlPoints = controlPoints;
		this.warpStrength = (float) climateSettings.biomeShape.biomeWarpStrength;
		this.levels = levels;
		this.latitude = LatitudeTemperature.of(climateSettings);
		
		Noise warpX = Noises.simplex(seed.next(), warpScale, 2);
		warpX = Noises.add(warpX, -0.5F);
		this.warpX = warpX;
		
		Noise warpZ = Noises.simplex(seed.next(), warpScale, 2);
		warpZ = Noises.add(warpZ, -0.5F);
		this.warpZ = warpZ;
		
		Seed moistureSeed = seed.offset(climateSettings.moisture.seedOffset);
		
		Noise moistureSource = Noises.simplex(moistureSeed.next(), moistScale, 1);
		moistureSource = Noises.clamp(moistureSource, 0.125F, 0.875F);
		moistureSource = Noises.map(moistureSource, 0.0F, 1.0F);
		moistureSource = Noises.frequency(moistureSource, 0.5F, 1.0F);
		
		Noise moisture = new LegacyMoisture(moistureSource, climateSettings.moisture.falloff);
		moisture = climateSettings.moisture.apply(moisture);
		moisture = Noises.warpPerlin(moisture, moistureSeed.next(), Math.max(1, moistScale / 2), 1, moistScale / 4.0F);
		moisture = Noises.warpPerlin(moisture, moistureSeed.next(), Math.max(1, moistScale / 6), 2, moistScale / 12.0F);
		this.moisture = moisture;
		
		Seed tempSeed = seed.offset(climateSettings.temperature.seedOffset);
		Noise temperature = new LegacyTemperature(1.0F / tempScale, climateSettings.temperature.falloff);
		temperature = climateSettings.temperature.apply(temperature);
		temperature = Noises.warpPerlin(temperature, tempSeed.next(), tempScale * 4, 2, tempScale * 4);
		temperature = Noises.warpPerlin(temperature, tempSeed.next(), tempScale, 1, tempScale);
		this.temperature = temperature;
		
		Noise macroBiomeNoise = Noises.worley(seed.next(), climateSettings.biomeShape.macroNoiseSize);
		this.macroBiomeNoise = macroBiomeNoise;
	}

	public void apply(Cell cell, float x, float z, float originalX, float originalZ) {
		this.apply(cell, x, z, originalX, originalZ, true);
	}

	public void apply(Cell cell, float x, float z, float originalX, float originalZ, boolean mask) {
		float ox = this.warpX.compute(x, z, 0) * this.warpStrength;
		float oz = this.warpZ.compute(x, z, 0) * this.warpStrength;
		x += ox;
		z += oz;
		x *= this.biomeFreq;
		z *= this.biomeFreq;
		int xr = NoiseUtil.floor(x);
		int zr = NoiseUtil.floor(z);
		int cellX = xr;
		int cellZ = zr;
		float centerX = x;
		float centerZ = z;
		float edgeDistance = 999999.0F;
		float edgeDistance2 = 999999.0F;
		DistanceFunction dist = DistanceFunction.EUCLIDEAN;
		for (int dz = -1; dz <= 1; ++dz) {
			for (int dx = -1; dx <= 1; ++dx) {
				int cx = xr + dx;
				int cz = zr + dz;
				Vec2f vec = NoiseUtil.cell(this.seed, cx, cz);
				float cxf = cx + vec.x();
				float czf = cz + vec.y();
				float distance = dist.apply(cxf - x, czf - z);
				if (distance < edgeDistance) {
					edgeDistance2 = edgeDistance;
					edgeDistance = distance;
					centerX = cxf;
					centerZ = czf;
					cellX = cx;
					cellZ = cz;
				} else if (distance < edgeDistance2) {
					edgeDistance2 = distance;
				}
			}
		}
		// what depends on the biome cell only (its center): worked out once while the cells stay in the same one
		Region region = this.region.get();
		if (!region.valid || region.cellX != cellX || region.cellZ != cellZ) {
			region.id = this.cellValue(this.seed , cellX, cellZ);
			region.moisture = this.moisture.compute(centerX, centerZ, 0);
			region.temperature = this.temperature.compute(centerX, centerZ, 0);
			region.macroBiome = this.macroBiomeNoise.compute(centerX, centerZ, 0);
			int posX = NoiseUtil.floor(centerX / this.biomeFreq);
			int posZ = NoiseUtil.floor(centerZ / this.biomeFreq);
			// Latitude Climate: the region's temperature, before all that reads it (its biome type, Snowy Tundra, an
			// island's climate, the cooling with height), so they work as with the noise alone
			if (this.latitude != null) {
				region.temperature = this.latitude.apply(region.temperature, posZ);
			}
			region.continentEdge = this.continent.getLandValue(posX, posZ);
			region.cellX = cellX;
			region.cellZ = cellZ;
			region.valid = true;
		}
		cell.biomeRegionId = region.id;
		cell.regionMoisture = region.moisture;
		cell.regionTemperature = region.temperature;
		cell.macroBiomeId = region.macroBiome;
		float continentEdge = region.continentEdge;
		if (mask) {
			cell.biomeRegionEdge = this.edgeValue(edgeDistance, edgeDistance2);
			this.modifyTerrain(cell, continentEdge);
		}
		cell.regionMoisture = this.modifyMoisture(cell.regionMoisture, continentEdge);

		cell.biome = this.biomeType(cell.regionTemperature, cell.regionMoisture);
		cell.regionTemperature = this.modifyTemp(cell.height, cell.regionTemperature, originalX, originalZ);

        this.setClimate(cell);
        this.coldClimate(cell, region.temperature);
        // the ocean of a rainforest region as warm as a desert's (#35): only the sea, the land keeps its biomes
        if (this.warmRainforestOceans && cell.biome == BiomeType.TROPICAL_RAINFOREST && (cell.terrain.isDeepOcean() || cell.terrain.isShallowOcean())) {
        	cell.temperature = Temperature.LEVEL_4.mid();
        }

		// as in ReTerraForged 0.0.6: a mountain keeps the climate of its biome cell (no single biome type from the
		// region's center, which made snowy peaks next to deserts)

		if (cell.terrain == TerrainType.ISLAND || cell.terrain == TerrainType.ISLAND_BEACH || cell.terrain == TerrainType.ISLAND_MOUNTAINS || cell.terrain == TerrainType.MUSHROOM_FIELDS) {
			float islTemp = region.temperature;
			float islMoist = region.moisture;
			cell.biome = this.biomeType(islTemp, islMoist);
			this.setClimate(cell);
			this.coldClimate(cell, islTemp);
			// a beach has the climate of its island (a snowy beach on a snowy one); this colour shows it in the preset screen's preview
			if (cell.terrain == TerrainType.ISLAND_BEACH) {
				cell.biome = BiomeType.SAVANNA;
			}
		}
	}

	private BiomeType biomeType(float temperature, float moisture) {
		return this.latitude == null ? BiomeType.get(temperature, moisture) : LatitudeTemperature.biomeType(temperature, moisture);
	}

	// the climate of the cell's biome type, one of its pairs picked by the region's id. Forests (ClimateSettings.forests):
	// a temperate forest region is a forest below its share of the ids and plains above it, a temperate rainforest region
	// a dark forest or plains. Two of three forests are forest and one a birch forest, as vanilla's are about (0.0.6's
	// pair lists made it one to two: more birch forests than forests)
	private void setClimate(Cell cell) {
		BiomeType biome = cell.biome;
		float id = cell.biomeRegionId;
		if (!this.legacyForests && (biome == BiomeType.TEMPERATE_FOREST || biome == BiomeType.TEMPERATE_RAINFOREST)) {
			Humidity humidity;
			if (biome == BiomeType.TEMPERATE_FOREST) {
				humidity = id < this.forests || this.forests >= 1.0F ? (id * 3.0F < this.forests * 2.0F ? Humidity.LEVEL_2 : Humidity.LEVEL_3) : Humidity.LEVEL_1;
			} else {
				humidity = id < this.rainforests || this.rainforests >= 1.0F ? Humidity.LEVEL_4 : Humidity.LEVEL_1;
			}
			cell.temperature = Temperature.LEVEL_2.mid();
			cell.moisture = humidity.mid();
			return;
		}
		cell.temperature = biome.getTemperature(id);
		cell.moisture = biome.getMoisture(id);
	}

	// Snowy Tundra: a tundra region warmer than the setting's share of the tundra's temperatures is cold, not snowy
	// (vanilla's temperature 1, the moisture of its pair: plains, forests, taigas); the cold steppe with the biome balance
	private void coldClimate(Cell cell, float regionTemperature) {
		if (cell.biome == BiomeType.TUNDRA && regionTemperature >= this.snowyTundraTop) {
			cell.temperature = Temperature.LEVEL_1.mid();
		} else if (this.biomeBalance && cell.biome == BiomeType.COLD_STEPPE) {
			cell.temperature = Temperature.LEVEL_1.mid();
			cell.moisture = Humidity.LEVEL_1.mid();
		}
	}

	private float modifyTemp(float height, float temp, float x, float z) {
		if (height > 0.75F) {
			return Math.max(0.0F, temp - 0.05F);
		}
		if (height > 0.45F) {
			float delta = (height - 0.45F) / 0.3F;
			return Math.max(0.0F, temp - delta * 0.05F);
		}
		height = Math.max(this.levels.ground, height);
		if (height >= this.levels.ground) {
			float delta = 1.0F - (height - this.levels.ground) / (0.45F - this.levels.ground);
			return Math.min(1.0F, temp + delta * 0.05F);
		}
		return temp;
	}

	private float modifyMoisture(float moisture, float continentEdge) {
		float limit = 0.75F;
		float range = 1.0F - limit;
		if (continentEdge < limit) {
			float alpha = (limit - continentEdge) / range;
			float multiplier = 1.0F + alpha * range;
			return NoiseUtil.clamp(moisture * multiplier, 0.0F, 1.0F);
		} else {
			float alpha = (continentEdge - limit) / range;
			float multiplier = 1.0F - alpha * range;
			return moisture *= multiplier;
		}
	}

	private void modifyTerrain(Cell cell, float continentEdge) {
		if (cell.terrain.isOverground() && !cell.terrain.overridesCoast() && continentEdge <= this.controlPoints.coastMarker()
			&& cell.terrain != TerrainType.ISLAND && cell.terrain != TerrainType.ISLAND_BEACH && cell.terrain != TerrainType.ISLAND_MOUNTAINS
			&& cell.terrain != TerrainType.MUSHROOM_FIELDS) {
			cell.terrain = TerrainType.COAST;
		}
	}

	private float cellValue(int seed, int cellX, int cellY) {
		float value = NoiseUtil.valCoord2D(seed, cellX, cellY);
		return NoiseUtil.map(value, -1.0F, 1.0F, 2.0F);
	}

	private float edgeValue(float distance, float distance2) {
		EdgeFunction edge = EdgeFunction.DISTANCE_2_DIV;
		float value = edge.apply(distance, distance2);
		value = 1.0F - NoiseUtil.map(value, edge.min(), edge.max(), edge.range());
		return value;
	}
}
