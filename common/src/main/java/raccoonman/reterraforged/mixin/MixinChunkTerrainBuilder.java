package raccoonman.reterraforged.mixin;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.ChunkTerrainBuilder;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;
import raccoonman.reterraforged.world.worldgen.feature.TerrainErosion;
import raccoonman.reterraforged.world.worldgen.surface.TerrainBuild;

// 26.4: a chunk's noise, surface (material rules) and carvers are one pass, column by column (fillColumn). The strata read
// the column's top (TerrainBuild.columnTop), the erosion runs after each column (TerrainErosion). A mixin: no event or API
// is called per column, and the material rules have no chunk
@Mixin(ChunkTerrainBuilder.class)
abstract class MixinChunkTerrainBuilder {
	@Shadow
	@Final
	private MaterialRuleContext ruleContext;
	@Shadow
	@Final
	private RuleEvaluator ruleEvaluator;

	// the column the erosion is working on (uncarved)
	@Unique
	@Nullable
	private NoiseColumn reterraforged$column;
	@Unique
	private int reterraforged$blockX, reterraforged$blockZ;
	@Unique
	@Nullable
	private TerrainErosion.Uncarved reterraforged$uncarved;

	@WrapOperation(
		method = "fillChunk",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/ChunkTerrainBuilder;fillColumn(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/NoiseColumn;IILnet/minecraft/world/level/chunk/CarvingMask$Column;Lnet/minecraft/world/level/levelgen/Aquifer;)V")
	)
	private void reterraforged$fillColumn(ChunkTerrainBuilder builder, ChunkAccess chunk, NoiseColumn column, int blockX, int blockZ, CarvingMask.@Nullable Column carving, Aquifer aquifer, Operation<Void> original) {
		TerrainBuild build = TerrainBuild.current();
		if(build == null) {
			original.call(builder, chunk, column, blockX, blockZ, carving, aquifer);
			return;
		}
		build.columnTop = column.topBlockY();
		original.call(builder, chunk, column, blockX, blockZ, carving, aquifer);
		TerrainErosion erosion = build.erosion;
		if(erosion != null) {
			if(this.reterraforged$uncarved == null) {
				this.reterraforged$uncarved = this::reterraforged$uncarved;
			}
			this.reterraforged$column = column;
			this.reterraforged$blockX = blockX;
			this.reterraforged$blockZ = blockZ;
			try {
				erosion.erode(chunk, column, blockX, blockZ, carving, this.reterraforged$uncarved);
			} finally {
				this.reterraforged$column = null;
			}
		}
	}

	// The block the material rule gives a carved solid block of the column before the cut (the erosion ran before the
	// carvers until 26.4): the rule at that place with the depths fillColumn counts down the column (solid blocks above
	// since the last air, the fluid's height above them, solid blocks below). Null for the noise's air and fluids, which
	// the carvers leave as they were
	@Unique
	@Nullable
	private BlockState reterraforged$uncarved(int blockY) {
		NoiseColumn column = this.reterraforged$column;
		if(column == null) {
			return null;
		}
		int index = blockY - column.minBlockY();
		if(index < 0 || index > column.topIndexY() || column.getBlockForIndex(index) != NoiseColumn.SOLID) {
			return null;
		}
		int solidAboveDepth = 0;
		int fluidHeight = Integer.MIN_VALUE;
		for(int y = column.topIndexY(); y >= index; y--) {
			BlockState noiseBlock = column.getBlockForIndex(y);
			if(noiseBlock == NoiseColumn.AIR) {
				solidAboveDepth = 0;
				fluidHeight = Integer.MIN_VALUE;
			} else if(noiseBlock != NoiseColumn.SOLID) {
				if(fluidHeight == Integer.MIN_VALUE) {
					fluidHeight = column.blockY(y) + 1;
				}
			} else {
				solidAboveDepth++;
			}
		}
		int solidBelowDepth = index - column.getCeilingBelowIndex(index) + 1;
		this.ruleContext.updateY(solidAboveDepth, solidBelowDepth, fluidHeight, blockY);
		return this.ruleEvaluator.tryApply(this.reterraforged$blockX, blockY, this.reterraforged$blockZ);
	}
}
