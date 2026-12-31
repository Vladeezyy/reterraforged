package raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter;

import net.minecraft.core.QuartPos;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainCategory;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Size;

// atolls: whether the world has any
public record NoiseCorrection(Levels levels, boolean atolls) implements Filter {
    
    @Override
    public void apply(Filterable map, int seedX, int seedZ, int iterations) {
        Size size = map.getBlockSize();
        int total = size.total();
        
        int quartTotal = QuartPos.fromBlock(total);
        for(int quartX = 0; quartX < quartTotal; quartX++) {
        	for(int quartZ = 0; quartZ < quartTotal; quartZ++) {
        		int startX = QuartPos.toBlock(quartX);
        		int startZ = QuartPos.toBlock(quartZ);
        		int endX = QuartPos.toBlock(quartX + 1);
        		int endZ = QuartPos.toBlock(quartZ + 1);
        		
        		Cell beach = null;
        		
        		beachTest:
        		for(int x = startX; x < endX; x++) {
        			for(int z = startZ; z < endZ; z++) {
        				Cell cell = map.getCellRaw(x, z);
        				if(cell.terrain.getDelegate() == TerrainCategory.BEACH || ((cell.terrain.isShallowOcean() || cell.terrain.isDeepOcean()) && cell.height > this.levels.water)) {            				
        					beach = cell;
        					break beachTest;
        				}
            		}
        		}
        		
        		if(beach != null) {
        			// an atoll's islet (Heightmap.applyClimate: no beach noise): the reef beside it has the open sea's climate, whose
        			// continentalness is on the border of the oceans and the coasts
        			boolean islet = this.atolls && beach.beachNoise == 0.0F;
            		for(int x = startX; x < endX; x++) {
            			for(int z = startZ; z < endZ; z++) {
            				Cell cell = map.getCellRaw(x, z);
            				cell.terrain = TerrainType.BEACH;
            				if(islet) {
            					cell.continentEdge = beach.continentEdge;
            					cell.temperature = beach.temperature;
            					cell.erosion = beach.erosion;
            					cell.weirdness = beach.weirdness;
            					cell.beachNoise = 0.0F;
            				}
            			}
            		}
        		}
            }
        }
    }
}
