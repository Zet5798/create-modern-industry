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

/** Read-only geometry checks from the wellhead down to the sump. No global searches or chunk tickets. */
public final class CavityValidator {
    private CavityValidator() {}

    public enum Backing {
        NONE, CONCRETE, ROCK_SALT, NATURAL;

        double multiplier() {
            return switch (this) {
                case NONE -> 1;
                case NATURAL -> ModConfig.pacerNaturalDomeBonusMultiplier();
                case CONCRETE -> ModConfig.pacerConcreteBackingMultiplier();
                case ROCK_SALT -> ModConfig.pacerSaltDomeBonusMultiplier();
            };
        }

        double ambientLossFactor() {
            return switch (this) {
                case ROCK_SALT -> 0.8;
                case NONE -> 1.5;
                default -> 1.0;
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
        public BlockPos throat() { return center().atY(max.getY()); }

        int batch(Backing backing, boolean high) {
            int volume = (width() - 2) * (depth() - 2) * (height() - 2);
            double scale = 1 + (volume - 125) / (2197.0 - 125);
            return (int) Math.round(ModConfig.pacerStandardPulseEnergyUnits() * scale
                    * backing.multiplier() * (high ? ModConfig.pacerHighYieldPulseMultiplier() : 1));
        }

        /** PACER 2.1 cavity heat units injected by one pulse (decoupled from salt carrier mB). */
        public long pulseHeat(Backing backing, boolean high) {
            return pulseHeat(backing, high ? PacerConsoleBlockEntity.ChargeTier.HIGH_YIELD
                    : PacerConsoleBlockEntity.ChargeTier.STANDARD);
        }

        public long pulseHeat(Backing backing, PacerConsoleBlockEntity.ChargeTier tier) {
            int volume = (width() - 2) * (depth() - 2) * (height() - 2);
            double scale = 1 + (volume - 125) / (2197.0 - 125);
            double tierMult = switch (tier) {
                case STANDARD -> 1.0;
                case HIGH_YIELD -> ModConfig.pacerHighYieldPulseMultiplier();
                case CATALYTIC -> ModConfig.pacerHighYieldPulseMultiplier() * 1.5;
            };
            return Math.round(ModConfig.pacerCavityHeatPerStandardCharge() * scale
                    * backing.multiplier() * tierMult);
        }

        public long maxHeatStore(Backing backing) {
            return Math.max(pulseHeat(backing, PacerConsoleBlockEntity.ChargeTier.CATALYTIC),
                    Math.round(pulseHeat(backing, true) * ModConfig.pacerCavityHeatMaxMultiplier()));
        }

        /** Minimum conserved molten salt carrier loop required to prevent dry-fire rupture. */
        public int loopMinSalt(Backing backing) {
            return Math.min(PacerConsoleBlockEntity.SALT_CAPACITY, batch(backing, false));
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
                BlockState next = state;
                if (next.hasProperty(PacerPartBlock.ASSEMBLED) && next.getValue(PacerPartBlock.ASSEMBLED) != locked)
                    next = next.setValue(PacerPartBlock.ASSEMBLED, locked);
                if (!locked && next.hasProperty(ArmoredViewportBlock.HEAT_LEVEL)
                        && next.getValue(ArmoredViewportBlock.HEAT_LEVEL) != 0)
                    next = next.setValue(ArmoredViewportBlock.HEAT_LEVEL, 0);
                if (next != state)
                    level.setBlock(p.immutable(), next, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }

        void applyHeatLevel(ServerLevel level, int heatLevel) {
            int clamped = Math.clamp(heatLevel, 0, 4);
            for (BlockPos p : BlockPos.betweenClosed(min, max)) {
                if (faces(p) == 0 || !level.isLoaded(p)) continue;
                BlockState state = level.getBlockState(p);
                if (state.hasProperty(ArmoredViewportBlock.HEAT_LEVEL)
                        && state.getValue(ArmoredViewportBlock.HEAT_LEVEL) != clamped)
                    level.setBlock(p.immutable(), state.setValue(ArmoredViewportBlock.HEAT_LEVEL, clamped),
                            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    public record Borehole(BlockPos throat, int depth, String issue, BlockPos position) {
        public boolean valid() { return issue.isEmpty(); }
        public double efficiency() {
            int min = ModConfig.pacerBoreholeMinDepth();
            double fraction = (depth - min) / (double) Math.max(1, ModConfig.pacerBoreholeMaxDepth() - min);
            return 1 + Math.clamp(fraction, 0, 1) * (ModConfig.pacerDepthEfficiencyCap() - 1);
        }
    }

    /** The last ring is flush with the ceiling, just as it is during solution mining. */
    public static Borehole scanBorehole(Level level, BlockPos head) {
        int max = ModConfig.pacerBoreholeMaxDepth();
        for (int i = 1; i <= max + 1; i++) {
            BlockPos p = head.below(i);
            if (!level.isLoaded(p)) return new Borehole(null, 0, "unloaded", p);
            if (level.getBlockState(p).is(PacerBlocks.BOREHOLE_CASING.get())) continue;
            // An air gap in a deep shaft is not a new cavity entrance.
            for (int j = i + 1; j <= Math.min(i + 14, max); j++) {
                var next = level.getBlockState(head.below(j));
                if (next.is(PacerBlocks.BOREHOLE_CASING.get())) return new Borehole(null, 0, "borehole_broken", p);
                if (!next.isAir()) break;
            }
            if (i <= ModConfig.pacerBoreholeMinDepth()) return new Borehole(null, 0, "borehole_depth", p);
            if (!level.getBlockState(p).isAir())
                return new Borehole(null, 0, "borehole_broken", p);
            return new Borehole(p.above(), i - 1, "", head);
        }
        return new Borehole(null, 0, "borehole_depth", head.below(max + 1));
    }

    public record Scan(Bounds bounds, Backing backing, List<BlockPos> nozzles, String issue,
            BlockPos position, boolean needsAssembly) {
        public boolean valid() { return issue.isEmpty(); }
        boolean unloaded() { return issue.equals("unloaded"); }
    }

    private static Scan problem(String issue, BlockPos pos) {
        return new Scan(null, Backing.NONE, List.of(), issue, pos.immutable(), false);
    }

    /** Shared rounded cut used by solution mining and the Ponder cutaway. */
    public static boolean minedCell(int x, int y, int z, int radius) {
        return x * x + y * y + z * z <= (radius - 1) * (radius - 1) + 1;
    }

    private static boolean minedWall(int x, int y, int z, int radius) {
        for (Direction side : Direction.values())
            if (minedCell(x + side.getStepX(), y + side.getStepY(), z + side.getStepZ(), radius)) return true;
        return false;
    }

    public static Scan scanCavity(Level level, BlockPos throat) {
        int height = 1;
        while (height < 15) {
            BlockPos p = throat.below(height++);
            if (!level.isLoaded(p)) return problem("unloaded", p);
            var state = level.getBlockState(p);
            if (state.is(PacerBlocks.BOREHOLE_CASING.get())) return problem("borehole_broken", throat.below());
            if (state.is(PacerBlocks.SUMP_DRAIN.get())) break;
            if (!state.isAir()) return problem(height < 7 ? "cavity_obstruction" : "sump", p);
        }
        if (height < 7 || !level.getBlockState(throat.below(height - 1)).is(PacerBlocks.SUMP_DRAIN.get()))
            return problem("sump", throat.below(height - 1));
        BlockPos center = throat.below(height / 2);
        int rx = 0, rz = 0;
        for (int r = 1; r <= 7 && (rx == 0 || rz == 0); r++) {
            if (!level.isLoaded(center.east(r)) || !level.isLoaded(center.south(r)))
                return problem("unloaded", center);
            if (rx == 0 && !level.getBlockState(center.east(r)).isAir()) rx = r;
            if (rz == 0 && !level.getBlockState(center.south(r)).isAir()) rz = r;
        }
        if (rx < 3 || rz < 3) return problem("dimensions", center);
        return inspect(level, new Bounds(throat.offset(-rx, 1 - height, -rz), throat.offset(rx, 0, rz)));
    }

    private static Scan inspect(Level level, Bounds bounds) {
        if (!bounds.loaded(level)) return problem("unloaded", bounds.throat());
        BlockPos center = bounds.center();
        int r = bounds.width() / 2;
        boolean round = bounds.height() == 2 * r + 1 && bounds.depth() == bounds.height()
                && level.getBlockState(bounds.throat().offset(1 - r, -1, 1 - r)).is(ModTags.PACER_SALT_BACKING);
        boolean natural = level.getBlockState(center.west(r)).is(ModTags.PACER_SALT_BACKING);
        boolean assemble = false;
        int salt = 0, concrete = 0, eligible = 0;
        List<BlockPos> nozzles = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(bounds.min(), bounds.max())) {
            int faces = bounds.faces(p);
            int x = p.getX() - center.getX(), y = p.getY() - center.getY(), z = p.getZ() - center.getZ();
            boolean inside = round ? minedCell(x, y, z, r) : faces == 0;
            if (round && !inside && !minedWall(x, y, z, r)) continue;
            BlockState s = level.getBlockState(p);
            if (inside) {
                if (!s.isAir()) return problem("cavity_obstruction", p);
                continue;
            }
            if (p.equals(bounds.throat())) {
                if (!s.is(PacerBlocks.BOREHOLE_CASING.get())) return problem("borehole_broken", p);
            } else if (p.equals(bounds.sump())) {
                if (!s.is(PacerBlocks.SUMP_DRAIN.get())) return problem("sump", p);
            } else if (s.is(PacerBlocks.SPRAY_NOZZLE.get())) {
                Direction jet = s.getValue(PacerNozzleBlock.FACING);
                if (p.getY() < bounds.max().getY() - 2 || (round
                        ? !minedCell(x + jet.getStepX(), y, z + jet.getStepZ(), r)
                        : faces != 1 || jet != bounds.outside(p).getOpposite()))
                    return problem("orientation", p);
                nozzles.add(p.immutable());
            } else if (natural) {
                if (!s.is(ModTags.PACER_SALT_BACKING)) return problem("cavity_wall", p);
            } else {
                if (!s.is(ModTags.PACER_CAVITY_SHELL) || s.getBlock() instanceof PacerPortBlock
                        || s.is(PacerBlocks.PACER_CONSOLE.get())) return problem("cavity_wall", p);
                if (s.hasProperty(PacerPartBlock.ASSEMBLED) && !s.getValue(PacerPartBlock.ASSEMBLED))
                    assemble = true;
                if (faces == 1) {
                    eligible++;
                    var backing = level.getBlockState(p.relative(bounds.outside(p)));
                    if (backing.is(ModTags.PACER_SALT_BACKING)) salt++;
                    else if (backing.is(ModTags.PACER_CONCRETE_BACKING)) concrete++;
                }
            }
        }
        if (nozzles.size() < (natural ? 1 : 2)) return problem("nozzles", suggestNozzlePos(bounds, round, nozzles));
        Backing tier = natural ? Backing.NATURAL : salt * 5 >= eligible * 3 ? Backing.ROCK_SALT
                : concrete * 5 >= eligible * 3 ? Backing.CONCRETE : Backing.NONE;
        return new Scan(bounds, tier, List.copyOf(nozzles), "", center, assemble);
    }

    private static BlockPos suggestNozzlePos(Bounds bounds, boolean round, List<BlockPos> existing) {
        BlockPos row = bounds.throat().below();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int offset = round ? 2 : side.getAxis() == Direction.Axis.X ? bounds.width() / 2 : bounds.depth() / 2;
            BlockPos candidate = row.relative(side, offset);
            if (!existing.contains(candidate)) return candidate;
        }
        return row.east(round ? 2 : bounds.width() / 2);
    }

    public static ContainmentDome scanContainmentDome(Level level, BlockPos head) {
        return ContainmentDome.scan(level, head, java.util.Set.of());
    }

    static Scan scan(Level level, BlockPos console, Direction front, Bounds known, Borehole shaft) {
        BlockPos head = console.relative(front.getOpposite());
        if (!level.isLoaded(head)) return problem("unloaded", head);
        if (!(level.getBlockEntity(head) instanceof WellheadFlangeBlockEntity flange))
            return problem("legacy_requires_borehole", head);
        if (!flange.availableTo(console)) return problem("owner", head);
        if (!shaft.valid()) return problem(shaft.issue(), shaft.position());
        BlockPos hatch = head.above(), outlet = head.relative(front.getOpposite());
        if (!level.isLoaded(outlet)) return problem("unloaded", outlet);
        if (!level.getBlockState(hatch).is(PacerBlocks.DROP_BREECH.get())) return problem("breech", hatch);
        if (!level.getBlockState(outlet).is(PacerBlocks.BLAST_VALVE.get())) return problem("valve", outlet);
        Scan result = scanCavity(level, shaft.throat());
        if (!result.valid() && known != null && known.throat().equals(shaft.throat())) {
            var previous = inspect(level, known);
            if (!previous.valid()) return previous;
        }
        if (!result.valid()) return result;
        List<BlockPos> ports = new ArrayList<>(result.nozzles());
        ports.add(hatch);
        ports.add(outlet);
        ports.add(result.bounds().sump());
        for (BlockPos p : ports)
            if (!(level.getBlockEntity(p) instanceof PacerPortBlockEntity port) || !port.availableTo(console))
                return problem("owner", p);
        return result;
    }

    static void assembleShaft(ServerLevel level, BlockPos head, Bounds bounds, boolean locked) {
        for (int y = head.getY(); y >= bounds.max().getY(); y--) {
            BlockPos p = head.atY(y);
            if (!level.isLoaded(p)) {
                if (!locked) PacerPanelCleanup.writable(level).defer(p);
                continue;
            }
            var state = level.getBlockState(p);
            if (state.getBlock() instanceof BoreholeCasingBlock || state.getBlock() instanceof WellheadFlangeBlock) {
                var next = state;
                if (next.getValue(PacerPartBlock.ASSEMBLED) != locked)
                    next = next.setValue(PacerPartBlock.ASSEMBLED, locked);
                if (!locked && next.hasProperty(ArmoredViewportBlock.HEAT_LEVEL)
                        && next.getValue(ArmoredViewportBlock.HEAT_LEVEL) != 0)
                    next = next.setValue(ArmoredViewportBlock.HEAT_LEVEL, 0);
                if (next != state)
                    level.setBlock(p, next, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    static void applyShaftHeatLevel(ServerLevel level, BlockPos head, Bounds bounds, int heatLevel) {
        int clamped = Math.clamp(heatLevel, 0, 4);
        for (int y = head.getY(); y >= bounds.max().getY(); y--) {
            BlockPos p = head.atY(y);
            if (!level.isLoaded(p)) continue;
            var state = level.getBlockState(p);
            if (state.hasProperty(ArmoredViewportBlock.HEAT_LEVEL)
                    && state.getValue(ArmoredViewportBlock.HEAT_LEVEL) != clamped)
                level.setBlock(p, state.setValue(ArmoredViewportBlock.HEAT_LEVEL, clamped),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}
