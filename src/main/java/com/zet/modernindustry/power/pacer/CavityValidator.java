package com.zet.modernindustry.power.pacer;

import java.util.ArrayList;
import java.util.List;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.registry.ModTags;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A single scan from the inside of a console. No global searches or chunk tickets. */
public final class CavityValidator {
    private CavityValidator() {}

    public enum Backing {
        NONE, CONCRETE, ROCK_SALT;

        double multiplier() {
            return switch (this) {
                case NONE -> 1;
                case CONCRETE -> ModConfig.pacerConcreteBackingMultiplier();
                case ROCK_SALT -> ModConfig.pacerSaltDomeBonusMultiplier();
            };
        }
    }

    public record Bounds(BlockPos min, BlockPos max) {
        public int width() { return max.getX() - min.getX() + 1; }
        public int height() { return max.getY() - min.getY() + 1; }
        public int depth() { return max.getZ() - min.getZ() + 1; }

        boolean supported() {
            return width() >= 7 && width() <= 15 && (width() & 1) == 1
                    && height() >= 7 && height() <= 15
                    && depth() >= 7 && depth() <= 15 && (depth() & 1) == 1;
        }

        public BlockPos center() {
            return min.offset(width() / 2, (height() - 1) / 2, depth() / 2);
        }

        public BlockPos sump() { return center().atY(min.getY()); }
        public BlockPos valve() { return sump().below(); }
        public BlockPos breech() { return center().atY(max.getY()); }

        int batch(Backing backing, boolean high) {
            int volume = (width() - 2) * (depth() - 2) * (height() - 2);
            double scale = 1 + (volume - 125) / (2197.0 - 125);
            return (int) Math.round(ModConfig.pacerStandardPulseEnergyUnits() * scale
                    * backing.multiplier() * (high ? ModConfig.pacerHighYieldPulseMultiplier() : 1));
        }

        // Include exterior backing. A 15-wide shell plus both neighbors can touch three chunks.
        boolean loaded(Level level) {
            for (int x = (min.getX() - 1) >> 4; x <= (max.getX() + 1) >> 4; x++)
                for (int z = (min.getZ() - 1) >> 4; z <= (max.getZ() + 1) >> 4; z++)
                    if (!level.hasChunk(x, z))
                        return false;
            return true;
        }

        boolean contains(BlockPos p) {
            return p.getX() >= min.getX() && p.getX() <= max.getX()
                    && p.getY() >= min.getY() && p.getY() <= max.getY()
                    && p.getZ() >= min.getZ() && p.getZ() <= max.getZ();
        }

        int faces(BlockPos p) {
            return ((p.getX() == min.getX() || p.getX() == max.getX()) ? 1 : 0)
                    + ((p.getZ() == min.getZ() || p.getZ() == max.getZ()) ? 1 : 0)
                    + ((p.getY() == min.getY() || p.getY() == max.getY()) ? 1 : 0);
        }

        Direction outside(BlockPos p) {
            if (p.getX() == min.getX()) return Direction.WEST;
            if (p.getX() == max.getX()) return Direction.EAST;
            if (p.getZ() == min.getZ()) return Direction.NORTH;
            if (p.getZ() == max.getZ()) return Direction.SOUTH;
            return p.getY() == min.getY() ? Direction.DOWN : Direction.UP;
        }

        void assemble(ServerLevel level, boolean locked) {
            PacerPanelCleanup deferred = null;
            for (BlockPos p : BlockPos.betweenClosed(min, max)) {
                if (faces(p) == 0) continue;
                if (!level.isLoaded(p)) {
                    if (!locked) {
                        if (deferred == null) deferred = PacerPanelCleanup.writable(level);
                        deferred.defer(p);
                    }
                    continue;
                }
                BlockState state = level.getBlockState(p);
                if (state.hasProperty(PacerPartBlock.ASSEMBLED)
                        && state.getValue(PacerPartBlock.ASSEMBLED) != locked)
                    level.setBlock(p.immutable(), state.setValue(PacerPartBlock.ASSEMBLED, locked),
                            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    public record Scan(Bounds bounds, Backing backing, List<BlockPos> nozzles, String issue, BlockPos position,
            boolean needsAssembly) {
        boolean sealed() { return bounds != null; }
        boolean valid() { return issue.isEmpty(); }
        boolean unloaded() { return issue.equals("unloaded"); }
    }

    private static Scan problem(String issue, BlockPos pos) {
        return new Scan(null, Backing.NONE, List.of(), issue, pos.immutable(), false);
    }

    public static Scan scan(Level level, BlockPos console, Direction front, Bounds known) {
        if (known == null) {
            BlockPos start = console.relative(front.getOpposite());
            int[] distances = new int[6];
            for (Direction side : Direction.values()) {
                for (int step = 1; step <= 13; step++) {
                    BlockPos p = start.relative(side, step);
                    if (!level.isLoaded(p)) return problem("unloaded", p);
                    if (!level.getBlockState(p).isAir()) {
                        distances[side.ordinal()] = step;
                        break;
                    }
                }
                if (distances[side.ordinal()] == 0) return problem("dimensions", start.relative(side, 13));
            }
            known = new Bounds(start.offset(-distances[Direction.WEST.ordinal()], -distances[Direction.DOWN.ordinal()],
                            -distances[Direction.NORTH.ordinal()]),
                    start.offset(distances[Direction.EAST.ordinal()], distances[Direction.UP.ordinal()],
                            distances[Direction.SOUTH.ordinal()]));
        }
        if (!known.supported() || !known.contains(console) || known.faces(console) != 1 || known.outside(console) != front)
            return problem("dimensions", console);
        if (!known.loaded(level)) return problem("unloaded", console);

        boolean needsAssembly = false;
        int salt = 0, concrete = 0, eligible = 0;
        List<BlockPos> nozzles = new ArrayList<>();
        BlockPos breech = known.breech(), sump = known.sump();
        for (BlockPos p : BlockPos.betweenClosed(known.min(), known.max())) {
            int faces = known.faces(p);
            BlockState s = level.getBlockState(p);
            if (faces == 0) {
                if (!s.isAir()) return problem("obstruction", p);
                continue;
            }
            if (!s.is(ModTags.PACER_CAVITY_SHELL)) return problem("liner", p);
            if (p.equals(console)) {
                if (!s.is(PacerBlocks.PACER_CONSOLE.get())) return problem("console", p);
                continue;
            }
            if (s.is(PacerBlocks.PACER_CONSOLE.get())) return problem("owner", p);
            if (p.equals(breech)) {
                if (!s.is(PacerBlocks.DROP_BREECH.get())) return problem("breech", p);
            } else if (p.equals(sump)) {
                if (!s.is(PacerBlocks.SUMP_DRAIN.get())) return problem("sump", p);
            } else if (s.is(PacerBlocks.SPRAY_NOZZLE.get())) {
                if (faces != 1 || p.getY() < known.max().getY() - 2
                        || s.getValue(PacerNozzleBlock.FACING) != known.outside(p).getOpposite())
                    return problem("orientation", p);
                nozzles.add(p.immutable());
            } else {
                if (s.getBlock() instanceof PacerPortBlock) return problem("misplaced", p);
                if (s.hasProperty(PacerPartBlock.ASSEMBLED) && !s.getValue(PacerPartBlock.ASSEMBLED))
                    needsAssembly = true;
                if (faces == 1) {
                    eligible++;
                    BlockState backing = level.getBlockState(p.relative(known.outside(p)));
                    if (backing.is(ModTags.PACER_SALT_BACKING)) salt++;
                    else if (backing.is(ModTags.PACER_CONCRETE_BACKING)) concrete++;
                }
                continue;
            }
            if (!(level.getBlockEntity(p) instanceof PacerPortBlockEntity port) || !port.availableTo(console))
                return problem("owner", p);
        }
        if (nozzles.size() < 2) return problem("nozzles", breech.below());
        Backing tier = salt * 5 >= eligible * 3 ? Backing.ROCK_SALT
                : concrete * 5 >= eligible * 3 ? Backing.CONCRETE : Backing.NONE;
        BlockPos outlet = known.valve();
        if (!level.getBlockState(outlet).is(PacerBlocks.BLAST_VALVE.get())
                || !(level.getBlockEntity(outlet) instanceof PacerPortBlockEntity valve))
            return new Scan(known, tier, List.copyOf(nozzles), "valve", outlet, false);
        if (!valve.availableTo(console)) return problem("owner", outlet);
        return new Scan(known, tier, List.copyOf(nozzles), "", console, needsAssembly);
    }
}
