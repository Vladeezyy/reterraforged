package raccoonman.reterraforged.world.worldgen.cell.terrain;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.List;

public class TerrainType {
    private static final Object LOCK = new Object();
    private static final List<Terrain> REGISTRY = new CopyOnWriteArrayList<>();
    public static final Terrain NONE = register("none", TerrainCategory.NONE);
    public static final Terrain DEEP_OCEAN = register("deep_ocean", TerrainCategory.DEEP_OCEAN);
    public static final Terrain SHALLOW_OCEAN = register("ocean", TerrainCategory.SHALLOW_OCEAN);
    public static final Terrain COAST = register("coast", TerrainCategory.COAST);
    public static final Terrain BEACH = register("beach", TerrainCategory.BEACH);
    public static final Terrain RIVER = register("river", TerrainCategory.RIVER);
    public static final Terrain LAKE = register("lake", TerrainCategory.LAKE);
    public static final Terrain WETLAND = registerWetlands("wetland", TerrainCategory.WETLAND);
    public static final Terrain FLATS = register("flats", TerrainCategory.FLATLAND);
    public static final Terrain BADLANDS = registerBadlands("badlands", TerrainCategory.FLATLAND);
    public static final Terrain STEPPE = register("steppe", TerrainCategory.FLATLAND);
    public static final Terrain PLATEAU = register("plateau", TerrainCategory.LOWLAND);
    public static final Terrain HILLS = register("hills", TerrainCategory.LOWLAND);
    public static final Terrain MOUNTAINS_1 = registerMountain("mountains_1", TerrainCategory.HIGHLAND);
    public static final Terrain MOUNTAINS_2 = registerMountain("mountains_2", TerrainCategory.HIGHLAND);
    public static final Terrain MOUNTAINS_3 = registerMountain("mountains_3", TerrainCategory.HIGHLAND);
    public static final Terrain MOUNTAIN_CHAIN = registerMountain("mountain_chain", TerrainCategory.HIGHLAND);
    public static final Terrain VOLCANO = registerVolcano("volcano", TerrainCategory.HIGHLAND);
    public static final Terrain VOLCANO_PIPE = registerVolcano("volcano_pipe", TerrainCategory.HIGHLAND);

    public static final Terrain REMOTE_ISLANDS = register("remote_islands", TerrainCategory.ISLAND);
    public static final Terrain LAGOON = register("lagoon", TerrainCategory.ISLAND);
    public static final Terrain DEEP_LAGOON = register("deep_lagoon", TerrainCategory.ISLAND);
    public static final Terrain ARCHIPELAGO = register("archipelago", TerrainCategory.ISLAND);
    public static final Terrain MUSHROOM_ARCHIPELAGO = register("mushroom_archipelago", TerrainCategory.ISLAND);
    public static final Terrain MUSHROOM_FIELDS = register("mushroom_fields", TerrainCategory.ISLAND);
    public static final Terrain ISLAND = register("island", TerrainCategory.ISLAND);
    public static final Terrain ISLAND_BEACH = register("island_beach", TerrainCategory.ISLAND);
    public static final Terrain ISLAND_MOUNTAINS = registerMountain("island_mountains", TerrainCategory.ISLAND);
    // last: the numbers of the others stay the same
    public static final Terrain DELTA = registerDelta("delta", TerrainCategory.WETLAND);
    // generation version 6 (#76), a volcano from its foot (VOLCANO) up: its lower slope, the cone above that and the crater
    // inside the rim (instead of VOLCANO_PIPE)
    public static final Terrain VOLCANO_SLOPE = registerVolcano("volcano_slope", TerrainCategory.HIGHLAND);
    public static final Terrain VOLCANO_CONE = registerVolcano("volcano_cone", TerrainCategory.HIGHLAND);
    public static final Terrain VOLCANO_CRATER = registerVolcano("volcano_crater", TerrainCategory.HIGHLAND);
    // a caldera's lake (high above the sea) and the ground at its water (Volcanoes)
    public static final Terrain VOLCANO_LAKE = registerVolcano("volcano_lake", TerrainCategory.HIGHLAND);
    public static final Terrain VOLCANO_SHORE = registerVolcano("volcano_shore", TerrainCategory.HIGHLAND);

    public static void forEach(Consumer<Terrain> action) {
        TerrainType.REGISTRY.forEach(action);
    }
    
    
    public static Terrain get(String name) {
        for (Terrain terrain : TerrainType.REGISTRY) {
            if (terrain.getName().equalsIgnoreCase(name)) {
                return terrain;
            }
        }
        return null;
    }
    
    
    
    public static Terrain registerComposite(Terrain a, Terrain b) {
        if (a == b) {
            return a;
        }
        synchronized (TerrainType.LOCK) {
            Terrain min = (a.getId() < b.getId()) ? a : b;
            Terrain max = (a.getId() > b.getId()) ? a : b;
            Terrain current = get(min.getName() + "-" + max.getName());
            if (current != null) {
                return current;
            }
            CompositeTerrain mix = new CompositeTerrain(TerrainType.REGISTRY.size(), min, max);
            TerrainType.REGISTRY.add(mix);
            return mix;
        }
    }
    
    private static Terrain register(String name, TerrainCategory type) {
        synchronized (TerrainType.LOCK) {
            Terrain terrain = new Terrain(TerrainType.REGISTRY.size(), name, type);
            TerrainType.REGISTRY.add(terrain);
            return terrain;
        }
    }
    
    private static Terrain registerWetlands(String name, TerrainCategory type) {
        synchronized (TerrainType.LOCK) {
            Terrain terrain = new ConfiguredTerrain(TerrainType.REGISTRY.size(), name, type, true);
            TerrainType.REGISTRY.add(terrain);
            return terrain;
        }
    }
    
    private static Terrain registerBadlands(String name, TerrainCategory type) {
        synchronized (TerrainType.LOCK) {
            Terrain terrain = new ConfiguredTerrain(TerrainType.REGISTRY.size(), name, type, 0.3f);
            TerrainType.REGISTRY.add(terrain);
            return terrain;
        }
    }
    
    private static Terrain registerMountain(String name, TerrainCategory type) {
        synchronized (TerrainType.LOCK) {
            Terrain terrain = new ConfiguredTerrain(TerrainType.REGISTRY.size(), name, type, true, true);
            TerrainType.REGISTRY.add(terrain);
            return terrain;
        }
    }
    
    // it lies on the coast, but keeps the swamps of the wetlands and their ground
    private static Terrain registerDelta(String name, TerrainCategory type) {
        synchronized (TerrainType.LOCK) {
            Terrain terrain = new ConfiguredTerrain(TerrainType.REGISTRY.size(), name, type, true) {
                @Override
                public boolean overridesCoast() {
                    return true;
                }
            };
            TerrainType.REGISTRY.add(terrain);
            return terrain;
        }
    }

    private static Terrain registerVolcano(String name, TerrainCategory type) {
        synchronized (TerrainType.LOCK) {
            Terrain terrain = new ConfiguredTerrain(TerrainType.REGISTRY.size(), name, type, true, true) {
                @Override
                public boolean isVolcano() {
                    return true;
                }
                
                @Override
                public boolean overridesCoast() {
                    return true;
                }
            };
            TerrainType.REGISTRY.add(terrain);
            return terrain;
        }
    }
}
