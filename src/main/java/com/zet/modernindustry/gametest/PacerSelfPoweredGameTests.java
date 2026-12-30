package com.zet.modernindustry.gametest;

import static net.minecraft.core.Direction.Axis.X;
import static net.minecraft.core.Direction.Axis.Y;
import static net.minecraft.core.Direction.Axis.Z;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.UP;
import static net.minecraft.core.Direction.WEST;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import com.zet.modernindustry.ModernIndustry;
import net.neoforged.neoforge.capabilities.Capabilities;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity.Phase;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class PacerSelfPoweredGameTests {
    public static final class Plant extends PacerPlantGameTests {
        private static final BlockPos CRANK = new BlockPos(13, 7, 1);
        private static final BlockPos SPRAY = CONSOLE.north().below();
        private static final BlockPos RELEASE = HEAD.above(2);
        private static final BlockPos SMALL_DRILL = new BlockPos(16, 7, 5);
        private static final BlockPos MEGA_DRILL = BEARING.north(2);
        private static final Component READY = Component.translatable("modernindustry.pacer.spray_request");
        private static final Component SEALED = Component.translatable("modernindustry.pacer.release");
        private final boolean manual;
        private int cutoff = -1, sprays, releases, reversals, full, shifting;
        private int resetSpray = -1, resetRelease = -1;
        private boolean reversed;

        public Plant(ServerLevel level, BlockPos origin, boolean manual) {
            super(level, origin);
            this.manual = manual;
        }

        @Override Block cavityWall() { return PacerBlocks.ROCK_SALT.get(); }

        // Omit every external drive in the common fixture, including those on pumps and the valve.
        @Override void motor(int x, int y, int z, Direction facing) {}

        // Distinct frequency pairs also keep concurrently running tests independent.
        @Override ItemStack linkFrequency() { return new ItemStack(manual ? Items.PAPER : Items.BRICK); }

        private void box(int x, int y, int z, Direction.Axis axis) {
            place(x, y, z, AllBlocks.GEARBOX.get().defaultBlockState().setValue(BlockStateProperties.AXIS, axis));
        }

        private void shaft(int x, int y, int z, Direction.Axis axis) {
            place(x, y, z, AllBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, axis));
        }

        private void cog(int x, int y, int z, Direction.Axis axis, boolean large) {
            place(x, y, z, (large ? AllBlocks.LARGE_COGWHEEL : AllBlocks.COGWHEEL).get().defaultBlockState()
                    .setValue(BlockStateProperties.AXIS, axis));
        }

        @Override public void build() {
            super.build();
            buildDrive();
            starterLine();
            coolingLine();
            processLine();
            for (var pos : new BlockPos[]{SMALL_DRILL, MEGA_DRILL}) {
                place(pos.getX(), pos.getY(), pos.getZ(), AllBlocks.MECHANICAL_DRILL.get().defaultBlockState()
                        .setValue(DirectionalKineticBlock.FACING, NORTH));
            }
        }

        // Two 128 SU pumps fit the crank exactly. The unloaded Gearshift and Fluid Valve
        // share the drive. The first turbine takes this line over at the same signed RPM.
        private void starterLine() {
            for (int z = 3; z <= 5; z++) shaft(13, 7, z, Z);
            box(13, 7, 2, Y);
            place(13, 7, 1, AllBlocks.HAND_CRANK.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, NORTH));
            for (int x = 3; x <= 12; x++) if (x != 10) shaft(x, 7, 2, X);
            box(10, 7, 2, Y);
            for (int z = 3; z <= 6; z++) shaft(10, 7, z, Z);
            box(10, 7, 7, X);
            shaft(10, 6, 7, Y);
            box(10, 4, 7, Z);
            shaft(9, 4, 7, X);
            box(2, 7, 2, Z);
            for (int y = 4; y <= 6; y++) shaft(2, y, 2, Y);
            box(2, 3, 2, X);
            for (int z = 3; z <= 6; z++) shaft(2, 3, z, Z);
            box(2, 3, 7, Y);
        }

        // Packed ice beneath the air paths lets the two fans condense the exhaust at 32 RPM.
        private void coolingLine() {
            shaft(14, 7, 5, Z);
            box(14, 7, 4, X);
            shaft(14, 6, 4, Y);
            box(14, 5, 4, X);
            shaft(14, 4, 4, Y);
            box(14, 3, 4, Z);
            box(15, 3, 4, Y);
            box(16, 3, 4, Y);
            shaft(17, 3, 4, X);
            box(18, 3, 4, Y);
            shaft(14, 5, 5, Z);
            box(14, 5, 6, Y);
            shaft(16, 5, 6, X);
            shaft(17, 5, 6, X);
            for (int x : new int[]{15, 18}) {
                box(x, 5, 6, Z);
                place(x, 2, 6, Blocks.PACKED_ICE);
            }
            for (int z = 7; z <= 9; z++) shaft(14, 5, z, Z);
            box(14, 5, 10, Y);
            // 2:1 Create gearup drives the condensate return pump at 64 RPM (32 mB/t)
            // so return flow exceeds Mega (16 mB/t) + 4 Industrial Turbines (1 mB/t).
            box(13, 5, 10, Y);
            box(13, 5, 11, Y);
            cog(14, 5, 11, X, true);
        }

        // Turbine 3 runs the scrubber, cold salt riser, water reserve and Mega feed.
        private void processLine() {
            for (int z = 4; z <= 5; z++) shaft(15, 7, z, Z);
            box(15, 7, 3, X);
            shaft(15, 8, 3, Y);
            shaft(15, 9, 3, Y);
            box(15, 10, 3, Z);
            for (int x = 6; x < 15; x++) if (x != 9 && x != 11) shaft(x, 10, 3, X);
            box(5, 10, 3, Y);
            box(5, 10, 4, X);
            for (int y = 5; y <= 9; y++) shaft(5, y, 4, Y);
            box(5, 4, 4, Z);
            box(9, 10, 3, Y);
            shaft(9, 10, 4, Z);
            box(9, 10, 5, X);
            for (int y = 7; y <= 9; y++) shaft(9, y, 5, Y);
            box(11, 10, 3, Y);
            box(11, 10, 4, X);
            for (int z = 5; z <= 8; z++) shaft(11, 10, z, Z);
            // 2:1 Create gearup drives the Mega Steam feed pump at 64 RPM (32 mB/t)
            // for headroom above the Mega Turbine's 16 mB/t burn rate.
            box(11, 10, 9, Y);
            box(10, 10, 9, Z);
            cog(10, 9, 9, Y, true);
            for (int y = 5; y <= 9; y++) shaft(11, y, 4, Y);
            box(11, 4, 4, X);
            shaft(11, 4, 5, Z);
            // A bare elbow connects to the water tank above and stalls the salt return.
            encasedPipe(11, 2, 5, SOUTH, WEST);
            place(11, 3, 5, AllBlocks.FLUID_TANK.get());
            pump(11, 3, 6, SOUTH, UP, NORTH);
        }

        private FluidTankBlockEntity reserve() {
            return (FluidTankBlockEntity) level.getBlockEntity(origin.offset(11, 3, 5));
        }

        @Override public int water() {
            return super.water() + reserve().getTankInventory().getFluidAmount();
        }

        /** Only water, salt and consumable charges. No preheated salt or stored steam. */
        public void commission(Player player) {
            var inlet = level.getCapability(Capabilities.FluidHandler.BLOCK, origin.offset(HEAD), Direction.EAST);
            var breech = (PacerPortBlockEntity) level.getBlockEntity(origin.offset(HEAD.above()));
            inlet.fill(new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), 22000), FluidAction.EXECUTE);
            breech.insertItem(0, new ItemStack(ModItems.STANDARD_PULSE_CHARGE.get(), 10), false);
            exchanger().getFluidHandler(SOUTH).fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE);
            reserve().getTankInventory().fill(new FluidStack(Fluids.WATER, 4000), FluidAction.EXECUTE);
            if (!manual) {
                console().interact(player);
                return;
            }
            var pos = origin.offset(CONSOLE.north());
            var wrench = AllItems.WRENCH.asStack();
            var old = player.getMainHandItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            for (int n = 0; n < 2; n++)
                wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos), NORTH, pos, false)));
            player.setItemInHand(InteractionHand.MAIN_HAND, old);
        }

        private void signal(BlockPos pos, boolean on) {
            level.setBlockAndUpdate(origin.offset(pos), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
        }

        public void step(int t) {
            if (cutoff < 0 && t >= 50) {
                if (turbine(13).getGeneratedSpeed() > 0
                        && (console().phase() == Phase.IDLE || console().phase() == Phase.COOLDOWN)) {
                    cutoff = t;
                    level.removeBlock(origin.offset(CRANK), false);
                } else if (t % 5 == 0) {
                    ((HandCrankBlockEntity) level.getBlockEntity(origin.offset(CRANK))).turn(false);
                }
            }
            var c = console();
            if (t == resetSpray) signal(SPRAY, false);
            if (t == resetRelease) signal(RELEASE, false);
            if (manual && t > resetSpray && c.status().equals(READY)) {
                signal(SPRAY, true);
                resetSpray = t + 3;
                sprays++;
            }
            if (manual && t > resetRelease && c.status().equals(SEALED)) {
                signal(RELEASE, true);
                resetRelease = t + 3;
                releases++;
            }
            if (valveSpeed() < 0 && !reversed) reversals++;
            reversed = valveSpeed() < 0;

            if (t == 3500) {
                level.setBlockAndUpdate(origin.offset(SMALL_DRILL.north()), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(origin.offset(MEGA_DRILL.north()), Blocks.STONE.defaultBlockState());
            }
            if (t >= 4000 && bank() == 10240 && mega().getAllocatedSu() == 131072) full++;
        }

        private static final BlockPos VALVE = new BlockPos(4, 3, 7);
        private static final BlockPos[] PUMPS = {new BlockPos(8, 3, 7), new BlockPos(11, 5, 7)};
        private static final BlockPos[] STARTER = {VALVE, PUMPS[0], PUMPS[1]};
        private static final BlockPos[] COOLING = {
                new BlockPos(15, 4, 7), new BlockPos(18, 4, 7), new BlockPos(15, 3, 5),
                new BlockPos(18, 3, 5)};
        private static final BlockPos RETURN_PUMP = new BlockPos(14, 3, 10);
        private static final BlockPos[] PROCESS = {
                CONSOLE.north(), new BlockPos(8, 6, 5), new BlockPos(11, 3, 6)};
        private static final BlockPos MEGA_FEED_PUMP = new BlockPos(12, 9, 8);

        // An allocated SU reading alone does not prove that the shaft turns or powers its load.
        private boolean drives(KineticBlockEntity source, int capacity, int stress, BlockPos... loads) {
            return drives(source, capacity, stress, Math.abs(source.getGeneratedSpeed()), loads);
        }

        private boolean drives(KineticBlockEntity source, int capacity, int stress, float expectedSpeed, BlockPos... loads) {
            if (!source.hasNetwork()) return false;
            var network = source.getOrCreateNetwork();
            if (network.sources.size() != 1 || !network.sources.containsKey(source)
                    || network.calculateCapacity() != capacity || network.calculateStress() != stress) return false;
            for (BlockPos pos : loads) {
                if (!(level.getBlockEntity(origin.offset(pos)) instanceof KineticBlockEntity be)
                        || !network.members.containsKey(be) || be.isOverStressed()
                        || Math.abs(be.getSpeed()) != expectedSpeed) return false;
            }
            return true;
        }

        public String fault(int t) {
            var c = console();
            if (!c.isFormed() || !(manual ? c.manual() : c.automatic()))
                return "Chamber or mode lost " + c.status() + " at " + c.problemPosition().subtract(origin);
            if (c.depth() != 16 || c.batchSize() != 5400) return "Incorrect shaft or salt wall";
            if (exchanger().getSteamRate() != 0 && exchanger().getSteamRate() != 848) return "Depth yield";
            if (water() != 12000 || salt() != 22000) return "Inventory imbalance";
            if (c.phase() == Phase.DROPPING && !reversed) return "Valve open during release";
            if (t == 49) {
                for (BlockPos pos : BlockPos.betweenClosed(origin.below(18), origin.offset(20, 15, 11)))
                    if (AllBlocks.CREATIVE_MOTOR.has(level.getBlockState(pos))) return "Creative motor present";
                if (valveSpeed() != 0 || bank() != 0 || mega().getAllocatedSu() != 0 || c.chargeCount() != 10
                        || exchanger().getWaterAmount() != 8000 || reserve().getTankInventory().getFluidAmount() != 4000)
                    return "Expected cold idle";
            }
            if (t == 55 && !drives((KineticBlockEntity) level.getBlockEntity(origin.offset(CRANK)), 256, 256, STARTER))
                return "Hand crank did not start both pumps and valve";
            if (t >= 600) {
                if (cutoff < 50 || !level.isEmptyBlock(origin.offset(CRANK))) return "Starter still connected";
                // Create detaches only the output of a Gearshift while switching direction.
                // Keep checking both pumps and bound the stationary part of the valve stroke.
                boolean switching = valveSpeed() == 0
                        && (c.phase() == Phase.VALVES_CLOSING || c.phase() == Phase.VENTING);
                shifting = switching ? shifting + 1 : 0;
                if (shifting > 2 || !drives(turbine(13), 2560, 256, switching ? PUMPS : STARTER))
                    return "Starter line lost power";
                if (!drives(turbine(14), 2560, 640, COOLING)
                        || !drives(turbine(14), 2560, 640, 64, RETURN_PUMP)) return "Condenser line lost power";
                if (!drives(turbine(15), 2560, 768, PROCESS)
                        || !drives(turbine(15), 2560, 768, 64, MEGA_FEED_PUMP)) return "Process line lost power";
            }
            if (t >= 4000) {
                if (!drives(turbine(16), 2560, 128, SMALL_DRILL) || !drives(mega(), 131072, 256, MEGA_DRILL))
                    return "Factory loads lost power";
                if (!level.isEmptyBlock(origin.offset(SMALL_DRILL.north()))
                        || !level.isEmptyBlock(origin.offset(MEGA_DRILL.north()))) return "Drills did not break stone";
            }
            if (t >= 4000 && full != t - 4000 + 1) return "Rated power interrupted";
            if (t == END && !finished(t)) return "Tenth cycle never settled";
            return "";
        }

        // Completion depends on valve travel and the full 5,000 mB salt return, not a particular tick.
        public boolean finished(int t) {
            var c = console();
            return t >= 8000 && c.phase() == Phase.IDLE && reversals == 10 && valveSpeed() > 0
                    && c.chargeCount() == 0 && c.gas() == 0 && scrubber().getGasAmount() == 2500
                    && (!manual || sprays == 10 && releases == 10);
        }

        public String report() {
            return console().mode() + " starterRemoved=" + cutoff + " sends=" + sprays + "/" + releases
                    + " reversals=" + reversals + " fullTicks=" + full + " " + sample();
        }
    }

    // Ten 5,000 mB pulses through a single 100 mB/s bank, including crank startup and valve travel.
    public static final int END = 13000;

    @GameTest(template = "pacer_hall", timeoutTicks = END + 100)
    public static void selfPoweredAssisted(GameTestHelper h) { run(h, false); }

    @GameTest(template = "pacer_hall", timeoutTicks = END + 100)
    public static void selfPoweredManual(GameTestHelper h) { run(h, true); }

    private static void run(GameTestHelper h, boolean manual) {
        var plant = new Plant(h.getLevel(), h.absolutePos(PacerPlantGameTests.BASE), manual);
        plant.build();
        h.runAfterDelay(30, () -> plant.commission(h.makeMockPlayer(GameType.SURVIVAL)));
        h.onEachTick(() -> {
            int t = (int) h.getTick();
            if (t < 31 || t > END) return;
            plant.step(t);
            String error = plant.fault(t);
            if (!error.isEmpty()) h.fail(error + " at tick " + t + " " + plant.report());
            if (plant.finished(t)) {
                ModernIndustry.LOGGER.info("PACER self-powered tick={} {}", t, plant.report());
                h.succeed();
            }
        });
    }
}
