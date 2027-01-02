package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.awt.Color;

import raccoonman.reterraforged.world.worldgen.biome.Erosion;
import raccoonman.reterraforged.world.worldgen.biome.Humidity;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.sky.FloatingLand;

public enum RenderMode {
    // the maps drawn as a whole (isWhole, MapSketch); a point alone has the colour of its biome type
    JOURNEYMAP {

        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            return BIOME_TYPE.getColor(cell, levels, scale, bias);
        }
    },
    XAERO {

        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            return BIOME_TYPE.getColor(cell, levels, scale, bias);
        }
    },
    RELIEF {

        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            return BIOME_TYPE.getColor(cell, levels, scale, bias);
        }
    },
    BIOME_TYPE {
    	
        @Override
        public boolean handlesWater() {
            return true;
        }

        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            switch (cell.terrain.getCategory()) {
                case DEEP_OCEAN:
                case SHALLOW_OCEAN:
                    return RenderMode.getWaterColor(cell, levels);
                case BEACH:
                    return rgba(0.2F, 0.4F, 0.75F);
                default:
                    if (cell.height < levels.water || cell.terrain == TerrainType.VOLCANO_LAKE) {
                        return RenderMode.getWaterColor(cell, levels);
                    } else {
                        // a forest climate that the Forests slider made plains has the grassland's colour (PresetMapDrawer.climateColor)
                        boolean plains = (cell.biome == BiomeType.TEMPERATE_FOREST || cell.biome == BiomeType.TEMPERATE_RAINFOREST) && cell.moisture == Humidity.LEVEL_1.mid();
                        Color color = (plains ? BiomeType.GRASSLAND : cell.biome).getColor();
                        float[] hsb = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), new float[3]);
                        return rgba(hsb[0], hsb[1], (hsb[2] * scale) + bias);
                    }
            }
        }
    },
    // the vanilla biome each place's climate picks (PreviewBiomes), the colour of its look in the game; without the
    // generator's heightmap (the preset list's pictures) the climate's colour, as BIOME_TYPE
    BIOMES {

        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            return BIOME_TYPE.getColor(cell, levels, scale, bias);
        }
    },
    // how steep the ground is, and rock where the erosion makes it (PreviewSlope)
    SLOPE {

        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            return BIOME_TYPE.getColor(cell, levels, scale, bias);
        }
    },
    // the river network on grey land: rivers, lakes and wetlands, and their valleys lighter
    RIVERS {

        @Override
        public boolean handlesWater() {
            return true;
        }

        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            if (cell.terrain.isWetland()) {
                return rgba(70, 150, 120);
            }
            if (cell.terrain.isRiver() || cell.terrain.isLake() || cell.terrain == TerrainType.VOLCANO_LAKE) {
                return rgba(60, 170, 255);
            }
            if (cell.height < levels.water) {
                return rgba(24, 44, 84);
            }
            // a river narrower than the map's points falls between them: the bottom of its valley shows where it runs
            float valley = 1.0F - NoiseUtil.clamp(cell.riverMask, 0.0F, 1.0F);
            float line = NoiseUtil.clamp((valley - 0.85F) / 0.15F, 0.0F, 1.0F);
            float grey = 70.0F + 500.0F * bias + 45.0F * valley;
            return rgba((int) NoiseUtil.lerp(grey, 60, line * 0.8F), (int) NoiseUtil.lerp(grey, 170, line * 0.8F), (int) NoiseUtil.lerp(grey, 255, line * 0.8F));
        }
    },
    TRANSITION_POINTS {
    	
        @Override
        public boolean handlesWater() {
            return true;
        }

        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            switch (cell.terrain.getCategory()) {
                case DEEP_OCEAN:
                    return rgba(0.63F, 0.65F, 0.8F);
                case SHALLOW_OCEAN:
                    return rgba(0.6F, 0.6F, 0.8F);
                case BEACH:
                    return rgba(0.2F, 0.4F, 0.75F);
                case COAST:
                    return rgba(0.35F, 0.75F, 0.65F);
                default:
                    if (cell.terrain.isRiver() || cell.terrain.isWetland()) {
                        return rgba(0.6F, 0.6F, 0.8F);
                    }
                    // the parts of an island that Island Coast and Island Inland set: its beaches, its inland
                    if (cell.terrain == TerrainType.ISLAND_BEACH) {
                        return rgba(0.2F, 0.4F, 0.75F);
                    }
                    if ((cell.terrain == TerrainType.ISLAND || cell.terrain == TerrainType.ISLAND_MOUNTAINS) && cell.erosion == Erosion.LEVEL_2.mid()) {
                        return rgba(0.2F, 0.7F, 0.5F);
                    }
                    return rgba(0.3F, 0.7F, 0.5F);
            }
        }
    },
    TEMPERATURE {
    	
        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            float saturation = 0.7F;
            float brightness = 0.8F;
            return rgba(step(1 - cell.regionTemperature, 8) * 0.65F, saturation, brightness);
        }
    },
    MOISTURE {
    	
        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            float saturation = 0.7F;
            float brightness = 0.8F;
            return rgba(step(cell.regionMoisture, 8) * 0.65F, saturation, brightness);
        }
    },
    BIOME {
    	
        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            float saturation = 0.7F;
            float brightness = 0.8F;
            return rgba(cell.biomeRegionId, saturation, brightness);
        }
    },
    MACRO_NOISE {
    	
        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            float saturation = 0.7F;
            float brightness = 0.8F;
            return rgba(cell.macroBiomeId, saturation, brightness);
        }
    },
    TERRAIN_REGION {
    	
        @Override
        public int getColor(Cell cell, Levels levels, float scale, float bias) {
            float saturation = 0.7F;
            float brightness = 0.8F;
            return rgba(cell.terrain.getRenderHue(), saturation, brightness);
        }
    };

    // the air between the pieces of a floating world
    static final int VOID = rgba(176, 205, 235);

    // topY: the world's top. Terrain above it (cut flat there in the world) is magenta in every mode (#12)
    public int getColor(Cell cell, Levels levels, int topY) {
        if (FloatingLand.isVoid(cell)) {
            return VOID;
        }
        int y = levels.scale(cell.height);
        if (y > topY) {
            return rgba(230, 30, 200);
        }
        if (!this.handlesWater() && (cell.height < levels.water || cell.terrain == TerrainType.VOLCANO_LAKE)) {
            return getWaterColor(cell, levels);
        }
        float bands = 10.0F;
        float alpha = 0.2F;
        // from sea level to the world's top: it went to y 256 whatever the world height, so with a higher world all
        // mountains above it had the same colour (#12); past the top the bands also spilled into the other colour
        // channels (white, purple and blue specks)
        float elevation = NoiseUtil.clamp((y - levels.waterLevel) / (float) Math.max(1, topY - levels.waterLevel), 0.0F, 1.0F);
        int band = NoiseUtil.round(elevation * bands);
        float scale = 1.0F - alpha;
        float bias = alpha * (band / bands);
        return getColor(cell, levels, scale, bias);
    }

    // as getColor(cell, levels, topY); BIOMES: the colour of the cell's vanilla biome, lighter with its height
    public int getColor(Cell cell, Levels levels, int topY, PreviewBiomes biomes) {
        if (this != BIOMES || biomes == null) {
            return this.getColor(cell, levels, topY);
        }
        if (FloatingLand.isVoid(cell)) {
            return VOID;
        }
        int y = levels.scale(cell.height);
        if (y > topY) {
            return rgba(230, 30, 200);
        }
        if (cell.height < levels.water || cell.terrain == TerrainType.VOLCANO_LAKE) {
            return getWaterColor(cell, levels);
        }
        Color color = new Color(PreviewBiomes.color(biomes.biome(cell)));
        float[] hsb = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), new float[3]);
        float elevation = NoiseUtil.clamp((y - levels.waterLevel) / (float) Math.max(1, topY - levels.waterLevel), 0.0F, 1.0F);
        return rgba(hsb[0], hsb[1], hsb[2] * (0.85F + 0.15F * elevation));
    }

    public abstract int getColor(Cell cell, Levels levels, float scale, float bias);

    public boolean handlesWater() {
        return false;
    }

    /** A map whose points take their light and patterns from the land around them: not drawn point by point */
    public boolean isWhole() {
        return this == JOURNEYMAP || this == XAERO || this == RELIEF;
    }

    /** Needs the biome of each point (PreviewBiomes) */
    public boolean showsBiomes() {
        return this == JOURNEYMAP || this == XAERO || this == BIOMES;
    }

    // darker the deeper, down to 112 blocks below sea level: the ocean depth slider showed nothing in the preview when
    // all water had one colour. Smooth and soft: the sea floor varies within a preview pixel (50 blocks), with bands
    // the neighbouring pixels flickered between them and the ocean looked like noise
    private static int getWaterColor(Cell cell, Levels levels) {
        // a lake in a caldera lies high above the sea
        float depth = cell.terrain == TerrainType.VOLCANO_LAKE ? 12.0F : (levels.water - cell.height) * levels.worldHeight;
        float t = NoiseUtil.clamp(depth / 112.0F, 0.0F, 1.0F);
        return rgba((int) NoiseUtil.lerp(48, 18, t), (int) NoiseUtil.lerp(150, 70, t), (int) NoiseUtil.lerp(210, 150, t));
    }

    private static float step(float value, int steps) {
        return ((float) NoiseUtil.round(value * steps)) / steps;
    }

    private static int rgba(float h, float s, float b) {
        int argb = Color.HSBtoRGB(h, s, NoiseUtil.clamp(b, 0.0F, 1.0F));
        int red = (argb >> 16) & 0xFF;
        int green = (argb >> 8) & 0xFF;
        int blue =  argb & 0xFF;
        return rgba(red, green, blue);
    }

    private static int rgba(int r, int g, int b) {
        return r + (g << 8) + (b << 16) + (255 << 24);
    }
}
