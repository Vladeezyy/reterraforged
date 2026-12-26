/*
 * MIT License
 *
 * Copyright (c) 2021 TerraForged
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package raccoonman.reterraforged.world.worldgen.feature.template.template;

import raccoonman.reterraforged.RTFCommon;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.nbt.*;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import raccoonman.reterraforged.world.worldgen.feature.template.StructureUtils;
import raccoonman.reterraforged.world.worldgen.feature.template.buffer.BufferIterator;
import raccoonman.reterraforged.world.worldgen.feature.template.buffer.PasteBuffer;
import raccoonman.reterraforged.world.worldgen.feature.template.buffer.TemplateBuffer;
import raccoonman.reterraforged.world.worldgen.feature.template.paste.Paste;
import raccoonman.reterraforged.world.worldgen.feature.template.paste.PasteConfig;
import raccoonman.reterraforged.world.worldgen.feature.template.paste.PasteType;
import raccoonman.reterraforged.world.worldgen.feature.template.placement.TemplatePlacement;
import raccoonman.reterraforged.world.worldgen.feature.util.BlockReader;

public class FeatureTemplate {
    public static final PasteType WORLD_GEN = FeatureTemplate::getWorldGenPaste;
    public static final PasteType CHECKED = FeatureTemplate::getCheckedPaste;
    public static final PasteType UNCHECKED = FeatureTemplate::getUnCheckedPaste;

    private static final int PASTE_FLAG = 3 | 16;
    private static final Direction[] directions = Direction.values();
    private static final ThreadLocal<PasteBuffer> PASTE_BUFFER = ThreadLocal.withInitial(PasteBuffer::new);
    private static final ThreadLocal<TemplateBuffer> TEMPLATE_BUFFER = ThreadLocal.withInitial(TemplateBuffer::new);
    private static final ThreadLocal<TemplateRegion> TEMPLATE_REGION = ThreadLocal.withInitial(TemplateRegion::new);

    private final BakedTemplate template;
    private final BakedDimensions dimensions;
    // Tree Variety: the highest layer of the plain trunk (only upright logs in it and below, no leaves), -1 when the
    // template has none to stretch (bushes, trees with branches or leaves at the bottom); and the leaves on the
    // outside of the crown, by the index of the block (the same in every mirror and rotation)
    private final int trunkTop;
    private final boolean[] outerLeaf;

    public FeatureTemplate(List<BlockInfo> blocks) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        BlockInfo[] blockArray = blocks.toArray(new BlockInfo[0]);

        for (int i = 0; i < blocks.size(); i++) {
            BlockInfo block = blocks.get(i);
            minX = Math.min(minX, block.pos().getX());
            minY = Math.min(minY, block.pos().getY());
            minZ = Math.min(minZ, block.pos().getZ());
            maxX = Math.max(maxX, block.pos().getX());
            maxY = Math.max(maxY, block.pos().getY());
            maxZ = Math.max(maxZ, block.pos().getZ());
            blockArray[i] = block;
        }

        Dimensions dimensions = new Dimensions(new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ));
        this.template = new BakedTemplate(blockArray);
        this.dimensions = new BakedDimensions(dimensions);
        this.trunkTop = trunkTop(blockArray, minY, maxY);
        this.outerLeaf = outerLeaves(blockArray);
    }

    private static boolean isTrunk(BlockState state) {
        return state.is(BlockTags.LOGS) && (!state.hasProperty(BlockStateProperties.AXIS) || state.getValue(BlockStateProperties.AXIS) == Direction.Axis.Y);
    }

    private static int trunkTop(BlockInfo[] blocks, int minY, int maxY) {
        if (blocks.length == 0) {
            return -1;
        }
        int top = -1;
        for (int y = Math.max(minY, 0); y <= maxY; y++) {
            boolean trunk = false;
            for (BlockInfo block : blocks) {
                if (block.pos().getY() != y || block.state().isAir()) {
                    continue;
                }
                if (!isTrunk(block.state())) {
                    return top;
                }
                trunk = true;
            }
            if (!trunk) {
                return top;
            }
            top = y;
        }
        return top;
    }

    // leaves with air on a side and no log next to them: the leaves covering a log's end or side stay, or the cut
    // ends of the trunk and branches would show through the crown
    private static boolean[] outerLeaves(BlockInfo[] blocks) {
        Set<BlockPos> solid = new HashSet<>();
        Set<BlockPos> logs = new HashSet<>();
        for (BlockInfo block : blocks) {
            if (!block.state().isAir()) {
                solid.add(block.pos());
            }
            if (block.state().is(BlockTags.LOGS)) {
                logs.add(block.pos());
            }
        }
        boolean[] outer = new boolean[blocks.length];
        for (int i = 0; i < blocks.length; i++) {
            if (!blocks[i].state().is(BlockTags.LEAVES)) {
                continue;
            }
            boolean open = false;
            boolean byLog = false;
            for (Direction direction : directions) {
                BlockPos next = blocks[i].pos().relative(direction);
                open |= !solid.contains(next);
                byLog |= logs.contains(next);
            }
            outer[i] = open && !byLog;
        }
        return outer;
    }

    // one tree's blocks and size in a mirror and rotation, varied by Tree Variety
    public record Variant(BlockInfo[] blocks, Dimensions dimensions) {
    }

    // the trunk taller by stretch blocks below the crown (nothing for a template without a plain trunk), and the
    // outer leaves dropped in 2 x 2 x 2 clumps with the chance trim, the clumps picked by seed
    public Variant vary(Mirror mirror, Rotation rotation, int stretch, float trim, long seed) {
        BlockInfo[] blocks = this.template.get(mirror, rotation);
        BlockInfo[] original = this.template.get(Mirror.NONE, Rotation.NONE);
        Dimensions dimensions = this.dimensions.get(mirror, rotation);
        if (this.trunkTop < 1) {
            stretch = 0;
        }
        if (stretch <= 0 && trim <= 0.0F) {
            return new Variant(blocks, dimensions);
        }
        List<BlockInfo> out = new ArrayList<>(blocks.length + stretch * 4);
        for (int i = 0; i < blocks.length; i++) {
            BlockInfo block = blocks[i];
            if (trim > 0.0F && this.outerLeaf[i] && trimmed(original[i].pos(), seed, trim)) {
                continue;
            }
            int y = block.pos().getY();
            if (stretch > 0 && y > this.trunkTop) {
                out.add(new BlockInfo(block.pos().above(stretch), block.state()));
                continue;
            }
            out.add(block);
            if (stretch > 0 && y == this.trunkTop && isTrunk(block.state())) {
                for (int dy = 1; dy <= stretch; dy++) {
                    out.add(new BlockInfo(block.pos().above(dy), block.state()));
                }
            }
        }
        if (stretch > 0) {
            dimensions = new Dimensions(dimensions.min(), dimensions.max().above(stretch));
        }
        return new Variant(out.toArray(new BlockInfo[0]), dimensions);
    }

    private static boolean trimmed(BlockPos pos, long seed, float chance) {
        long h = seed ^ ((long) (pos.getX() >> 1) * 0x9E3779B97F4A7C15L) ^ ((long) (pos.getY() >> 1) * 0xC2B2AE3D27D4EB4FL) ^ ((long) (pos.getZ() >> 1) * 0x165667B19E3779F9L);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return (h >>> 40) / (float) (1 << 24) < chance;
    }

    private static <T extends TemplateContext> BlockSetter setter(LevelAccessor world, T ctx) {
    	return (pos, state, flags) -> {
        	world.setBlock(pos, state, flags);
        	ctx.recordState(pos, state);
        };
    }
    
    public <T extends TemplateContext> boolean pasteWorldGen(LevelAccessor world, T ctx, BlockPos origin, Mirror mirror, Rotation rotation, TemplatePlacement<T> placement, PasteConfig config) {
        return this.pasteWorldGen(world, ctx, origin, new Variant(this.template.get(mirror, rotation), this.dimensions.get(mirror, rotation)), placement, config);
    }

    public <T extends TemplateContext> boolean pasteWorldGen(LevelAccessor world, T ctx, BlockPos origin, Variant variant, TemplatePlacement<T> placement, PasteConfig config) {
        if (config.checkBounds()) {
            ChunkAccess chunk = world.getChunk(origin);
            if (StructureUtils.hasOvergroundStructure(world.holderLookup(Registries.STRUCTURE), chunk)) {
                return pasteChecked(world, ctx, origin, variant.blocks(), variant.dimensions(), placement, config);
            }
        }
        return this.pasteUnChecked(world, ctx, origin, variant.blocks(), placement, config);
    }

    private <T extends TemplateContext> boolean pasteUnChecked(LevelAccessor world, T ctx, BlockPos origin, BlockInfo[] blocks, TemplatePlacement<T> placement, PasteConfig config) {
        boolean placed = false;
        BlockReader reader = new BlockReader();
        PasteBuffer buffer = PASTE_BUFFER.get();
        TemplateRegion region = TEMPLATE_REGION.get().init(origin);
        // the buffer is the thread's: without clearing, the blocks of the pastes before (another template, another
        // place) were updated too, even in a far chunk
        buffer.clear();
        buffer.setRecording(config.updatePostPaste());

        BlockPos.MutableBlockPos pos1 = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos pos2 = new BlockPos.MutableBlockPos();

        BlockSetter setter = setter(world, ctx);
        
        for (int i = 0; i < blocks.length; i++) {
            BlockInfo block = blocks[i];
            addPos(pos1, origin, block.pos());

            // make sure we don't leak outside the region
            if (!region.containsBlock(world, pos1)) {
                continue;
            }

            // ignore air in the template
            if (!config.pasteAir() && block.state().getBlock() == Blocks.AIR) {
                continue;
            }

            // don't replace existing solids
            if (!config.replaceSolid() && !placement.canReplaceAt(world, pos1)) {
                continue;
            }

            // generate a base going downwards if necessary
            if (block.pos().getY() <= 0 && block.state().isCollisionShapeFullBlock(reader.setState(block.state()), BlockPos.ZERO)) {
            	this.placeBase(world, setter, placement, pos1, pos2, block.state(), config.baseDepth());
            }

            setter.setBlock(pos1, block.state(), 2);
            buffer.record(i);

            placed = true;
        }

        if (config.updatePostPaste()) {
            // once all blocks placed, iterate them and update neighbours if required
            buffer.reset();
            updatePostPlacement(world, setter, buffer, blocks, origin, pos1, pos2);
        }
        return placed;
    }

    private <T extends TemplateContext> boolean pasteChecked(LevelAccessor world, T ctx, BlockPos origin, BlockInfo[] blocks, Dimensions dimensions, TemplatePlacement<T> placement, PasteConfig config) {
        TemplateBuffer buffer = TEMPLATE_BUFFER.get().init(world, origin, dimensions.min(), dimensions.max());
        try {
            return pasteChecked(world, ctx, origin, blocks, buffer, placement, config);
        } finally {
            buffer.release();
        }
    }

    private <T extends TemplateContext> boolean pasteChecked(LevelAccessor world, T ctx, BlockPos origin, BlockInfo[] blocks, TemplateBuffer buffer, TemplatePlacement<T> placement, PasteConfig config) {
        TemplateRegion region = TEMPLATE_REGION.get().init(origin);

        BlockPos.MutableBlockPos pos1 = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos pos2 = new BlockPos.MutableBlockPos();

        BlockSetter setter = setter(world, ctx);
        
        // record valid BlockInfos into the buffer
        for (int i = 0; i < blocks.length; i++) {
            BlockInfo block = blocks[i];
            addPos(pos1, origin, block.pos());

            // make sure we don't leak outside the region
            if (!region.containsBlock(world, pos1)) {
                continue;
            }

            buffer.record(i, block, pos1, placement, config);
        }

        boolean placed = false;
        BlockReader reader = new BlockReader();
        while (buffer.next()) {
            int i = buffer.nextIndex();
            BlockInfo block = blocks[i];
            addPos(pos1, origin, block.pos());

            if (pos1.getY() <= origin.getY() && block.state().isCollisionShapeFullBlock(reader.setState(block.state()), BlockPos.ZERO)) {
            	this.placeBase(world, setter, placement, pos1, pos2, block.state(), config.baseDepth());
                setter.setBlock(pos1, block.state(), 2);
                placed = true;
            } else if (buffer.test(pos1)) {
                // test uses the placement mask to prevent blocks overriding existing
                // solid blocks
                placed = true;
                setter.setBlock(pos1, block.state(), 2);
            } else {
                // if failed to place mark the pos as invalid
                buffer.exclude(i);
            }
        }

        if (config.updatePostPaste()) {
            // once all blocks placed, iterate them and update neighbours if required
            buffer.reset();
            updatePostPlacement(world, setter, buffer, blocks, origin, pos1, pos2);
        }

        return placed;
    }

    // the north-west log of the 2 x 2 trunk around the template's origin, in its lowest layers, or null: a tree grown
    // from four saplings goes there, on the saplings, whatever way it is turned (the origin is one of the four logs)
    public BlockPos trunkCorner(Mirror mirror, Rotation rotation) {
        Set<BlockPos> logs = new HashSet<>();
        for (BlockInfo block : this.template.get(mirror, rotation)) {
            if (block.pos().getY() >= 0 && block.pos().getY() <= 3 && block.state().is(BlockTags.LOGS)) {
                logs.add(block.pos());
            }
        }
        for (int y = 0; y <= 3; y++) {
            for (int x = -1; x <= 0; x++) {
                for (int z = -1; z <= 0; z++) {
                    if (logs.contains(new BlockPos(x, y, z)) && logs.contains(new BlockPos(x + 1, y, z)) && logs.contains(new BlockPos(x, y, z + 1)) && logs.contains(new BlockPos(x + 1, y, z + 1))) {
                        return new BlockPos(x, 0, z);
                    }
                }
            }
        }
        return null;
    }

    public Dimensions getDimensions(Mirror mirror, Rotation rotation) {
        return dimensions.get(mirror, rotation);
    }

    private Paste getWorldGenPaste() {
        return new Paste() {

			@Override
			public <T extends TemplateContext> boolean apply(LevelAccessor world, T ctx, BlockPos origin, Mirror mirror, Rotation rotation, TemplatePlacement<T> placement, PasteConfig config) {
				return FeatureTemplate.this.pasteWorldGen(world, ctx, origin, mirror, rotation, placement, config);
			}
        };
    }

    private Paste getCheckedPaste() {
        return new Paste() {

			@Override
			public <T extends TemplateContext> boolean apply(LevelAccessor world, T ctx, BlockPos origin, Mirror mirror, Rotation rotation, TemplatePlacement<T> placement, PasteConfig config) {
				return FeatureTemplate.this.pasteChecked(world, ctx, origin, FeatureTemplate.this.template.get(mirror, rotation), FeatureTemplate.this.dimensions.get(mirror, rotation), placement, config);
			}
        };
    }

    private Paste getUnCheckedPaste() {
        return new Paste() {

			@Override
			public <T extends TemplateContext> boolean apply(LevelAccessor world, T ctx, BlockPos origin, Mirror mirror, Rotation rotation, TemplatePlacement<T> placement, PasteConfig config) {
				return FeatureTemplate.this.pasteUnChecked(world, ctx, origin, FeatureTemplate.this.template.get(mirror, rotation), placement, config);
			}
        };
    }

    private static void updatePostPlacement(LevelAccessor world, BlockSetter setter, BufferIterator iterator, BlockInfo[] blocks, BlockPos origin, BlockPos.MutableBlockPos pos1, BlockPos.MutableBlockPos pos2) {
        if (!iterator.isEmpty()) {
            while (iterator.next()) {
                int index = iterator.nextIndex();
                if (index < 0 || index >= blocks.length) {
                    continue;
                }

                BlockInfo block = blocks[index];
                addPos(pos1, origin, block.pos());

                for (Direction direction : directions) {
                    updatePostPlacement(world, setter, pos1, pos2, direction);
                }
            }
        }
    }

    private static void updatePostPlacement(LevelAccessor world, BlockSetter setter, BlockPos.MutableBlockPos pos1, BlockPos.MutableBlockPos pos2, Direction direction) {
        pos2.set(pos1).move(direction, 1);

        BlockState state1 = world.getBlockState(pos1);
        BlockState state2 = world.getBlockState(pos2);

        // update state at pos1 - the input position
        BlockState result1 = state1.updateShape(world, world, pos1, direction, pos2, state2, world.getRandom());
        if (result1 != state1) {
        	setter.setBlock(pos1, result1, PASTE_FLAG);
        }

        // update state at pos2 - the neighbour
        BlockState result2 = state2.updateShape(world, world, pos2, direction.getOpposite(), pos1, result1, world.getRandom());
        if (result2 != state2) {
        	setter.setBlock(pos2, result2, PASTE_FLAG);
        }
    }

    // the placement decides how far down: generation fills all that does not occlude, a sapling's tree keeps the
    // player's blocks (glass, water, flowers) below its roots
    private void placeBase(LevelAccessor world, BlockSetter setter, TemplatePlacement<?> placement, BlockPos pos, BlockPos.MutableBlockPos pos2, BlockState state, int depth) {
        for (int dy = 0; dy < depth; dy++) {
            pos2.set(pos).move(Direction.DOWN, dy);
            if (!placement.canExtendBase(world, pos2)) {
                return;
            }
            setter.setBlock(pos2, state, 2);
        }
    }

    public static BlockPos transform(BlockPos pos, Mirror mirror, Rotation rotation) {
        return net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(pos, mirror, rotation, BlockPos.ZERO);
    }

    public static void addPos(BlockPos.MutableBlockPos pos, BlockPos a, BlockPos b) {
        pos.setX(a.getX() + b.getX());
        pos.setY(a.getY() + b.getY());
        pos.setZ(a.getZ() + b.getZ());
    }

    public static Optional<FeatureTemplate> load(InputStream data) {
        try {
            CompoundTag root = NbtIo.readCompressed(data, NbtAccounter.unlimitedHeap());
            if (!root.contains("palette") || !root.contains("blocks")) {
                return Optional.empty();
            }
            BlockState[] palette = readPalette(root.getListOrEmpty("palette"));
            BlockInfo[] blockInfos = readBlocks(root.getListOrEmpty("blocks"), palette);
            List<BlockInfo> blocks = relativize(blockInfos);
            return Optional.of(new FeatureTemplate(blocks));
        } catch (IOException e) {
            RTFCommon.LOGGER.error("Could not read a feature template", e);
            return Optional.empty();
        }
    }

    // the templates keep a block's name and properties as "Name" and "Properties"; since 26.3 Minecraft reads "id" and
    // "properties" and makes every block it finds no name for air: the mod's trees were pasted as nothing
    private static CompoundTag renamedKeys(CompoundTag tag) {
        if (tag.contains("id") || !tag.contains("Name")) {
            return tag;
        }
        CompoundTag renamed = new CompoundTag();
        renamed.put("id", tag.get("Name"));
        if (tag.contains("Properties")) {
            renamed.put("properties", tag.get("Properties"));
        }
        return renamed;
    }

    private static BlockState[] readPalette(ListTag list) {
        BlockState[] palette = new BlockState[list.size()];
        for (int i = 0; i < list.size(); i++) {
            try {
                palette[i] = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, renamedKeys(list.getCompoundOrEmpty(i)));
            } catch (Throwable t) {
                palette[i] = Blocks.AIR.defaultBlockState();
            }
        }
        return palette;
    }

    private static BlockInfo[] readBlocks(ListTag list, BlockState[] palette) {
        BlockInfo[] blocks = new BlockInfo[list.size()];
        for (int i = 0; i < list.size(); i++) {
            CompoundTag compound = list.getCompoundOrEmpty(i);
            BlockState state = palette[compound.getIntOr("state", 0)];
            BlockPos pos = readPos(compound.getListOrEmpty("pos"));
            blocks[i] = new BlockInfo(pos, state);
        }
        return blocks;
    }

    private static List<BlockInfo> relativize(BlockInfo[] blocks) {
        // find the lowest, most-central block (the origin)
        BlockPos origin = null;
        int lowestSolid = Integer.MAX_VALUE;

        for (BlockInfo block : blocks) {
            if (!block.state().canOcclude()) {
                continue;
            }

            if (origin == null) {
                origin = block.pos();
                lowestSolid = block.pos().getY();
            } else if (block.pos().getY() < lowestSolid) {
                origin = block.pos();
                lowestSolid = block.pos().getY();
            } else if (block.pos().getY() == lowestSolid) {
                if (block.pos().getX() < origin.getX() && block.pos().getZ() <= origin.getZ()) {
                    origin = block.pos();
                    lowestSolid = block.pos().getY();
                } else if (block.pos().getZ() < origin.getZ() && block.pos().getX() <= origin.getX()) {
                    origin = block.pos();
                    lowestSolid = block.pos().getY();
                }
            }
        }

        if (origin == null) {
            return Arrays.asList(blocks);
        }

        // relativize all blocks to the origin
        List<BlockInfo> list = new ArrayList<>(blocks.length);
        for (BlockInfo in : blocks) {
            BlockPos pos = in.pos().subtract(origin);
            list.add(new BlockInfo(pos, in.state()));
        }

        return list;
    }

    private static BlockPos readPos(ListTag list) {
        int x = list.getIntOr(0, 0);
        int y = list.getIntOr(1, 0);
        int z = list.getIntOr(2, 0);
        return new BlockPos(x, y, z);
    }

    
    public interface BlockSetter {
    	void setBlock(BlockPos pos, BlockState state, int flags);
    }
}
