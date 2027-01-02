package raccoonman.reterraforged.world.worldgen;

import java.util.function.IntFunction;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.FilterSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.BeachDetect;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.DesertGround;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Erosion;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Filterable;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.NoiseCorrection;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Smoothing;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Steepness;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.SteepShores;

public class WorldFilters {
    private final Smoothing smoothing;
    private final Steepness steepness;
    private final BeachDetect beach;
    private final SteepShores shores;
    private final NoiseCorrection corrections;
    // null: no dunes and no dry rivers
    @Nullable
    private final DesertGround desert;
    // false in worlds made before: their dunes lie a border of the tile beside their desert
    private final boolean desertInPlace;
    private final Heightmap heightmap;
    private final FilterSettings settings;
    private final WorldErosion<Erosion> erosion;
    private final int erosionIterations;
    private final int smoothingIterations;
    
    public WorldFilters(GeneratorContext context, Heightmap heightmap) {
        IntFunction<Erosion> factory = Erosion.factory(context);
        this.settings = context.preset.filters();
        this.beach = BeachDetect.make(context);
        this.shores = new SteepShores(context.levels);
        this.smoothing = Smoothing.make(context.preset.filters().smoothing, context.levels);
        this.steepness = Steepness.make(1, Steepness.SCALER, context.levels);
        this.corrections = new NoiseCorrection(context.levels, heightmap.atolls() != null);
        this.desert = DesertGround.make(context, heightmap);
        this.desertInPlace = context.preset.world().properties.fixes(WorldSettings.Properties.DESERT_GROUND_VERSION);
        this.heightmap = heightmap;
        this.erosion = new WorldErosion<>(factory, (e, size) -> e.getSize() == size);
        this.erosionIterations = context.preset.filters().erosion.dropletsPerChunk;
        this.smoothingIterations = context.preset.filters().smoothing.iterations;
    }
    
    
    /** zoom, translateX, translateZ: the place of a column of the tile is its block times zoom, moved (1, 0, 0: a world's tile) */
    public void apply(Tile tile, boolean optionalFilters, float zoom, float translateX, float translateZ) {
        int regionX = tile.getX();
        int regionZ = tile.getZ();
        
        if (optionalFilters) {
            this.applyOptionalFilters(tile, regionX, regionZ);
        }
        this.applyRequiredFilters(tile, regionX, regionZ);
        if(optionalFilters) {
        	this.applyCorrections(tile, regionX, regionZ);
        }
        // the tile's first column is in its border, before its block position
        int border = tile.getBlockSize().border();
        // after the erosion, which would wash the dunes away
        if (this.desert != null) {
        	int moved = this.desertInPlace ? border : 0;
        	this.desert.apply(tile, (tile.getBlockX() - moved) * zoom + translateX, (tile.getBlockZ() - moved) * zoom + translateZ, zoom);
        }
        // the hollows of the oases, between the dunes
        if (this.heightmap.oases() != null) {
        	this.heightmap.oases().apply(this.heightmap, tile, (tile.getBlockX() - border) * zoom + translateX, (tile.getBlockZ() - border) * zoom + translateZ, zoom);
        }
        if (this.heightmap.rocks() != null && this.heightmap.rocks().tiltedStrata() != null) {
        	this.heightmap.rocks().tiltedStrata().apply(this.heightmap, tile, (tile.getBlockX() - border) * zoom + translateX, (tile.getBlockZ() - border) * zoom + translateZ, zoom);
        }
        if (this.heightmap.basaltColumns() != null) {
        	this.heightmap.basaltColumns().apply(this.heightmap, tile, (tile.getBlockX() - border) * zoom + translateX, (tile.getBlockZ() - border) * zoom + translateZ, zoom);
        }
        // after the columns: a flow runs over them
        if (this.heightmap.volcanoes() != null) {
        	this.heightmap.volcanoes().apply(this.heightmap, tile, (tile.getBlockX() - border) * zoom + translateX, (tile.getBlockZ() - border) * zoom + translateZ, zoom);
        }
        // last: on the beaches the corrections spread
        this.shores.apply(tile, regionX, regionZ, 1);
        if (this.heightmap.floatingLand() != null) {
        	this.heightmap.floatingLand().apply(tile, (tile.getBlockX() - border) * zoom + translateX, (tile.getBlockZ() - border) * zoom + translateZ, zoom);
        }
    }
    
    private void applyRequiredFilters(Filterable map, int seedX, int seedZ) {
        this.steepness.apply(map, seedX, seedZ, 1);
        this.beach.apply(map, seedX, seedZ, 1);
    }
    
    private void applyOptionalFilters(Filterable map, int seedX, int seedZ) {
        Erosion erosion = this.erosion.get(map.getBlockSize().total());
        erosion.apply(map, seedX, seedZ, this.erosionIterations);
        this.smoothing.apply(map, seedX, seedZ, this.smoothingIterations);
    }
    
    public void applyCorrections(Filterable map, int seedX, int seedZ) {
        this.corrections.apply(map, seedX, seedZ, 1);
    }
}
