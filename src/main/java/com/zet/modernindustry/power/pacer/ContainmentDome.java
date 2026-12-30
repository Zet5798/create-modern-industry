package com.zet.modernindustry.power.pacer;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.registry.ModTags;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Flood only through the air space and non-sealing equipment. No rectangular roof assumption. */
public record ContainmentDome(String issue, BlockPos position, Set<BlockPos> wall,
        Set<BlockPos> exchangers, Set<BlockPos> reliefs, Set<ChunkPos> chunks,
        int airVolume, int spanX, int spanY, int spanZ) {
    private static final Direction[] FORWARD = {Direction.EAST, Direction.SOUTH, Direction.UP};
    private static final Direction[] SIDES = Direction.values();

    public boolean valid() { return issue.isEmpty(); }
    boolean loaded(Level level) {
        for (ChunkPos c : chunks) if (!level.hasChunk(c.x, c.z)) return false;
        return true;
    }

    private static boolean sealed(BlockState state) {
        if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.OPEN)) return false;
        return state.is(ModTags.PACER_DOME_SHELL) || state.is(ModTags.PACER_DOME_PASS_THROUGH)
                || state.is(PacerBlocks.WELLHEAD_FLANGE.get()) || state.is(PacerBlocks.BOREHOLE_CASING.get());
    }

    private static ContainmentDome failure(String issue, BlockPos pos) {
        return new ContainmentDome(issue, pos, Set.of(), Set.of(), Set.of(), Set.of(), 0, 0, 0, 0);
    }

    private static ContainmentDome failure(String issue, BlockPos pos, int air, int sx, int sy, int sz) {
        return new ContainmentDome(issue, pos, Set.of(), Set.of(), Set.of(), Set.of(), air, sx, sy, sz);
    }

    static ContainmentDome scan(Level level, BlockPos head, Set<BlockPos> previous) {
        var queue = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        var wall = new HashSet<BlockPos>();
        var chunks = new HashSet<ChunkPos>();
        var exchangers = new HashSet<BlockPos>();
        var reliefs = new HashSet<BlockPos>();
        BlockPos hatch = head.above();
        if (!level.isLoaded(head)) return failure("unloaded", head);
        if (!level.getBlockState(head).is(PacerBlocks.WELLHEAD_FLANGE.get()))
            return failure("legacy_requires_borehole", head);
        if (!level.getBlockState(hatch).is(PacerBlocks.DROP_BREECH.get())) return failure("breech", hatch);
        // The hatch itself occupies the air block immediately above the wellhead.
        seen.add(hatch);
        wall.add(hatch);
        for (Direction side : SIDES) {
            BlockPos neighbor = hatch.relative(side);
            seen.add(neighbor);
            queue.add(neighbor);
        }
        BlockPos console = null;
        int remaining = ModConfig.pacerDomeMaxVolume();
        int airVolume = 0;
        int minX = 0, maxX = 0, minY = 0, maxY = 0, minZ = 0, maxZ = 0;
        BlockPos hole = null;
        while (!queue.isEmpty()) {
            var p = queue.removeFirst();
            if (chunks.add(new ChunkPos(p)) && !level.isLoaded(p)) return failure("unloaded", p);
            var state = level.getBlockState(p);
            if (sealed(state)) {
                wall.add(p);
                if (state.is(PacerBlocks.PACER_CONSOLE.get())) {
                    if (console != null) return failure("owner", p);
                    console = p;
                }
                if (state.is(PacerBlocks.HEAT_EXCHANGER.get()) || state.is(PacerBlocks.FLASH_EXCHANGER.get()))
                    exchangers.add(p);
                if (state.is(PacerBlocks.PRESSURE_RELIEF_VALVE.get())) reliefs.add(p);
                continue;
            }
            if (airVolume == 0) {
                minX = maxX = p.getX();
                minY = maxY = p.getY();
                minZ = maxZ = p.getZ();
            } else {
                minX = Math.min(minX, p.getX());
                maxX = Math.max(maxX, p.getX());
                minY = Math.min(minY, p.getY());
                maxY = Math.max(maxY, p.getY());
                minZ = Math.min(minZ, p.getZ());
                maxZ = Math.max(maxZ, p.getZ());
            }
            airVolume++;
            if (previous.contains(p) && hole == null) hole = p;
            if (state.getBlock() instanceof DoorBlock) hole = p;
            if (--remaining < 0 || level.isOutsideBuildHeight(p)) {
                if (hole == null) hole = findGap(wall, seen);
                int sx = maxX - minX + 1, sy = maxY - minY + 1, sz = maxZ - minZ + 1;
                return hole != null
                        ? failure("dome_leak", hole, airVolume, sx, sy, sz)
                        : failure("dome_too_large", head, airVolume, sx, sy, sz);
            }
            for (Direction side : SIDES) {
                BlockPos neighbor = p.relative(side);
                if (seen.add(neighbor)) queue.add(neighbor);
            }
        }
        if (console == null || console.distSqr(head) != 1) return failure("console", head);
        Direction front = level.getBlockState(console).getValue(PacerConsoleBlock.FACING);
        if (!console.relative(front.getOpposite()).equals(head)) return failure("console", console);
        BlockPos scrubber = console.relative(front);
        if (!wall.contains(scrubber) || !level.getBlockState(scrubber).is(PacerBlocks.GAS_SCRUBBER.get())
                || level.getBlockState(scrubber).getValue(GasScrubberBlock.FACING) != front.getOpposite())
            return failure("dome_scrubber", scrubber);
        // A fully connected bank has six pipes and no exposed air face. Look for an
        // exchanger sandwiched between two penetrations reached from this same room.
        for (BlockPos p : wall) {
            if (!level.getBlockState(p).is(ModTags.PACER_DOME_PASS_THROUGH)) continue;
            for (Direction side : FORWARD) {
                if (!wall.contains(p.relative(side, 2))) continue;
                BlockPos middle = p.relative(side);
                if (!seen.contains(middle) && level.isLoaded(middle)
                        && (level.getBlockState(middle).is(PacerBlocks.HEAT_EXCHANGER.get())
                                || level.getBlockState(middle).is(PacerBlocks.FLASH_EXCHANGER.get())))
                    exchangers.add(middle);
            }
        }
        if (exchangers.isEmpty()) return failure("dome_exchanger", head);
        // A flush valve hides the pane immediately behind it from the air flood.
        // Include only a sealed cell surrounded by the same planar wall, never
        // arbitrary glass or equipment in the adjacent turbine hall.
        for (BlockPos valve : reliefs) {
            for (Direction side : SIDES) {
                BlockPos pane = valve.relative(side);
                if (seen.contains(pane) || !inFace(wall, pane) || !level.isLoaded(pane)) continue;
                if (sealed(level.getBlockState(pane))) wall.add(pane);
            }
        }
        int sx = airVolume == 0 ? 0 : maxX - minX + 1;
        int sy = airVolume == 0 ? 0 : maxY - minY + 1;
        int sz = airVolume == 0 ? 0 : maxZ - minZ + 1;
        return new ContainmentDome("", head, Set.copyOf(wall), Set.copyOf(exchangers),
                Set.copyOf(reliefs), Set.copyOf(chunks), airVolume, sx, sy, sz);
    }

    // On first assembly there is no previous boundary. Find the missing cell in a planar face.
    private static BlockPos findGap(Set<BlockPos> wall, Set<BlockPos> seen) {
        for (BlockPos p : seen) {
            if (!wall.contains(p) && inFace(wall, p)) return p;
        }
        return null;
    }

    private static boolean inFace(Set<BlockPos> wall, BlockPos p) {
        int pairs = 0;
        if (wall.contains(p.above()) && wall.contains(p.below())) pairs++;
        if (wall.contains(p.east()) && wall.contains(p.west())) pairs++;
        if (wall.contains(p.north()) && wall.contains(p.south())) pairs++;
        return pairs >= 2;
    }
}
