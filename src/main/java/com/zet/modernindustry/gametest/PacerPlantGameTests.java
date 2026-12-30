package com.zet.modernindustry.gametest;

import static net.minecraft.core.Direction.DOWN;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.UP;
import static net.minecraft.core.Direction.WEST;
import net.minecraft.core.Direction.Axis;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.zet.modernindustry.ModernIndustry;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.world.level.block.Blocks;
import com.zet.modernindustry.power.IndustrialTurbineBlock;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.ReactionVatBlockEntity;
import com.zet.modernindustry.power.pacer.GasScrubberBlock;
import com.zet.modernindustry.power.pacer.GasScrubberBlockEntity;
import com.zet.modernindustry.power.pacer.HeatExchangerBlock;
import com.zet.modernindustry.power.pacer.HeatExchangerBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineShaftBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity;
import com.zet.modernindustry.power.pacer.PacerNozzleBlock;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A single commissioning fill. All subsequent transfers use Create's real pump networks. */
@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class PacerPlantGameTests {
    public static final BlockPos CONSOLE = new BlockPos(4, 4, 5);
    public static final BlockPos HEAD = CONSOLE.south();
    public static final BlockPos BASE = BlockPos.ZERO.above(20);
    public static final BlockPos BEARING = new BlockPos(18, 12, 7);
    public static final BlockPos EXCHANGER = new BlockPos(11, 3, 7);

    // No inventories in the fixture. The test only reads the running machines after startup.
    private final java.util.List<BlockPos> motors = new java.util.ArrayList<>();
    final ServerLevel level;
    final BlockPos origin;

    public PacerPlantGameTests() {
        this(null, BlockPos.ZERO);
    }

    public PacerPlantGameTests(ServerLevel level, BlockPos origin) {
        this.level = level;
        this.origin = origin;
    }

    void place(int x, int y, int z, BlockState state) {
        level.setBlockAndUpdate(origin.offset(x, y, z), state);
    }

    void place(int x, int y, int z, Block block) {
        place(x, y, z, block.defaultBlockState());
    }

    void motor(int x, int y, int z, Direction facing) {
        place(x, y, z, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, facing));
        motors.add(origin.offset(x, y, z));
        var motor = (SmartBlockEntity) level.getBlockEntity(origin.offset(x, y, z));
        motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(64);
    }

    private void pipe(int x, int y, int z, Direction... outlets) {
        var state = AllBlocks.FLUID_PIPE.get().defaultBlockState();
        for (Direction side : Direction.values())
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), false);
        for (Direction side : outlets)
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), true);
        place(x, y, z, state);
    }

    void encasedPipe(int x, int y, int z, Direction... outlets) {
        var state = AllBlocks.ENCASED_FLUID_PIPE.get().defaultBlockState();
        for (Direction side : Direction.values())
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), false);
        for (Direction side : outlets)
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), true);
        place(x, y, z, state);
    }

    void pump(int x, int y, int z, Direction flow, Direction gear, Direction drive) {
        place(x, y, z, AllBlocks.MECHANICAL_PUMP.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, flow));
        var p = new BlockPos(x, y, z).relative(gear);
        place(p.getX(), p.getY(), p.getZ(), AllBlocks.COGWHEEL.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, flow.getAxis()));
        p = p.relative(drive);
        motor(p.getX(), p.getY(), p.getZ(), drive.getOpposite());
    }

    Block cavityWall() { return PacerBlocks.CAVITY_LINER.get(); }

    public void build() {
        // A stepped glass vault with a floor penetration for the integrated riser.
        for (int x = 0; x <= 12; x++) for (int z = 0; z <= 11; z++) {
            int roof = 14 - Math.max(0, Math.abs(x - 6) - 3);
            for (int y = 1; y <= roof; y++)
                if (y == 1 || y == roof || x == 0 || x == 12 || z == 0 || z == 11)
                    place(x, y, z, y == 1 ? Blocks.STONE_BRICKS : Blocks.GLASS);
        }
        // Sixteen rings, including the last one in the cavity ceiling.
        for (int x = 1; x <= 7; x++) for (int y = -18; y <= -12; y++) for (int z = 3; z <= 9; z++) {
            boolean wall = x == 1 || x == 7 || y == -18 || y == -12 || z == 3 || z == 9;
            place(x, y, z, wall ? cavityWall() : Blocks.AIR);
        }
        for (int y = -12; y < 4; y++) place(4, y, 6, PacerBlocks.BOREHOLE_CASING.get());
        place(4, -18, 6, PacerBlocks.SUMP_DRAIN.get());
        place(1, -13, 6, PacerBlocks.SPRAY_NOZZLE.get().defaultBlockState().setValue(PacerNozzleBlock.FACING, EAST));
        place(7, -13, 6, PacerBlocks.SPRAY_NOZZLE.get().defaultBlockState().setValue(PacerNozzleBlock.FACING, WEST));
        place(4, 4, 6, PacerBlocks.WELLHEAD_FLANGE.get());
        place(4, 5, 6, PacerBlocks.DROP_BREECH.get());
        place(4, 4, 7, PacerBlocks.BLAST_VALVE.get());
        place(4, 4, 5, PacerBlocks.PACER_CONSOLE.get().defaultBlockState().setValue(PacerConsoleBlock.FACING, NORTH));
        place(4, 4, 4, PacerBlocks.GAS_SCRUBBER.get().defaultBlockState().setValue(GasScrubberBlock.FACING, SOUTH));
        motor(3, 4, 4, EAST);
        place(11, 3, 7, PacerBlocks.HEAT_EXCHANGER.get().defaultBlockState().setValue(HeatExchangerBlock.FACING, EAST));
        var hxReg = level.registryAccess();
        var hxTag = exchanger().saveWithFullMetadata(hxReg);
        hxTag.putString("OutputMode", "STEAM");
        exchanger().loadWithComponents(hxTag, hxReg);
        pipe(4, 3, 7, UP, EAST);
        for (int x = 5; x <= 10; x++) if (x != 8) pipe(x, 3, 7, WEST, EAST);
        pump(8, 3, 7, EAST, UP, EAST);
        pipe(11, 2, 7, UP, NORTH);
        pipe(11, 2, 6, SOUTH, NORTH);
        pipe(11, 2, 5, SOUTH, WEST);
        for (int x = 9; x <= 10; x++) pipe(x, 2, 5, WEST, EAST);
        pipe(8, 2, 5, EAST, UP);
        for (int y = 3; y < 10; y++) if (y != 6) pipe(8, y, 5, DOWN, UP);
        pipe(8, 10, 5, DOWN, WEST);
        pipe(7, 10, 5, EAST, WEST);
        pipe(6, 10, 5, EAST, DOWN);
        for (int y = 5; y <= 9; y++) pipe(6, y, 5, UP, DOWN);
        pipe(6, 4, 5, UP, SOUTH);
        pipe(6, 4, 6, NORTH, WEST);
        encasedPipe(5, 4, 6, EAST, WEST);
        pump(8, 6, 5, UP, EAST, UP);

        // Separate 32 and 64 RPM shafts, supplied by a common live steam header.
        // 5×5×1 Mega Turbine ring: outer 16 casings at x=16..20, y=10..14, z=7; open 3×3 interior.
        // Kept clear above the 32 RPM turbine bank (x=13..16, y=7) and away from the x=11 steam riser.
        for (int x = 16; x <= 20; x++) for (int y = 10; y <= 14; y++) {
            if (x == 16 || x == 20 || y == 10 || y == 14)
                place(x, y, 7, PacerBlocks.MEGA_TURBINE_CASING.get());
        }
        place(18, 12, 7, PacerBlocks.MEGA_TURBINE.get().defaultBlockState().setValue(MegaTurbineBlock.FACING, NORTH));
        place(18, 12, 6, PacerBlocks.MEGA_TURBINE_SHAFT.get().defaultBlockState().setValue(MegaTurbineShaftBlock.AXIS, Axis.Z));
        for (int x = 13; x <= 16; x++) {
            place(x, 7, 7, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState()
                    .setValue(IndustrialTurbineBlock.FACING, NORTH));
            place(x, 7, 6, AllBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Axis.Z));
        }
        for (int y : new int[]{4, 6, 7}) pipe(11, y, 7, UP, DOWN);
        pipe(11, 8, 7, DOWN, EAST);
        encasedPipe(12, 8, 7, WEST, EAST);
        for (int x = 13; x <= 15; x++) pipe(x, 8, 7, WEST, EAST, DOWN);
        pipe(16, 8, 7, WEST, DOWN);
        pump(11, 5, 7, UP, WEST, UP);

        // Dedicated Mega Steam branch off the exchanger's EAST steam port (single pump, z=8 clear).
        // Encase pipes next to Reaction Vat (13,3,7), water return (11,3,8), and bank header (12,8,7).
        encasedPipe(12, 3, 7, WEST, SOUTH);
        encasedPipe(12, 3, 8, NORTH, UP);
        for (int y = 4; y <= 14; y++) if (y != 9) pipe(12, y, 8, DOWN, UP);
        pump(12, 9, 8, UP, WEST, UP);
        pipe(12, 15, 8, DOWN, EAST);
        for (int x = 13; x <= 17; x++) pipe(x, 15, 8, WEST, EAST);
        pipe(18, 15, 8, WEST, NORTH);
        pipe(18, 15, 7, SOUTH, DOWN);

        // Two separate exhaust pumps into a shared pool with two independent fans.
        for (int x = 13; x <= 18; x++) place(x, 3, 7, ModBlocks.REACTION_VAT.get());
        pipe(13, 6, 7, UP, EAST);
        pipe(14, 6, 7, UP, WEST, EAST);
        pipe(15, 6, 7, UP, WEST, EAST, DOWN);
        pipe(16, 6, 7, UP, WEST);
        pipe(15, 5, 7, UP, DOWN);
        for (int y = 5; y <= 9; y++) pipe(18, y, 7, UP, DOWN);
        for (int x : new int[]{15, 18}) {
            pump(x, 4, 7, DOWN, NORTH, UP);
            place(x, 3, 5, AllBlocks.ENCASED_FAN.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, SOUTH));
            motor(x, 3, 4, SOUTH);
        }
        pipe(16, 3, 8, NORTH, SOUTH);
        pipe(16, 3, 9, NORTH, SOUTH);
        pipe(16, 3, 10, NORTH, WEST);
        for (int x : new int[]{12, 13, 15}) pipe(x, 3, 10, EAST, WEST);
        pipe(11, 3, 10, EAST, NORTH);
        for (int z = 8; z <= 9; z++) pipe(11, 3, z, NORTH, SOUTH);
        pump(14, 3, 10, WEST, UP, WEST);
    }

    public PacerConsoleBlockEntity console() { return (PacerConsoleBlockEntity) level.getBlockEntity(origin.offset(CONSOLE)); }
    public MegaTurbineBlockEntity mega() { return (MegaTurbineBlockEntity) level.getBlockEntity(origin.offset(BEARING)); }
    public HeatExchangerBlockEntity exchanger() { return (HeatExchangerBlockEntity) level.getBlockEntity(origin.offset(EXCHANGER)); }
    public ReactionVatBlockEntity vat() { return (ReactionVatBlockEntity) level.getBlockEntity(origin.offset(15, 3, 7)); }
    public GasScrubberBlockEntity scrubber() { return (GasScrubberBlockEntity) level.getBlockEntity(origin.offset(CONSOLE.north())); }
    public IndustrialTurbineBlockEntity turbine(int x) {
        return (IndustrialTurbineBlockEntity) level.getBlockEntity(origin.offset(x, 7, 7));
    }

    /** Retrofit the ordinary pipe elbow. The console never writes speed, valve state or Link power. */
    public void buildDrive() {
        pipe(4, 2, 7, UP, EAST);
        pipe(5, 2, 7, WEST, UP);
        pipe(5, 3, 7, DOWN, EAST);
        place(4, 3, 7, AllBlocks.FLUID_VALVE.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, NORTH)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        place(3, 3, 7, AllBlocks.GEARSHIFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Axis.X));
        motor(2, 3, 7, EAST);
        installLink(4, 4, 3, false);
        installLink(3, 3, 6, true);
    }

    ItemStack linkFrequency() { return new ItemStack(Items.COPPER_INGOT); }

    private void installLink(int x, int y, int z, boolean receiver) {
        place(x, y, z, AllBlocks.REDSTONE_LINK.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, NORTH).setValue(RedstoneLinkBlock.RECEIVER, receiver));
        // Like a placed schematic, initialize both frequencies on first read. A raw
        // receiver blockstate alone never creates Create's deferred LinkBehaviour.
        var link = (RedstoneLinkBlockEntity) level.getBlockEntity(origin.offset(x, y, z));
        var tag = new CompoundTag();
        tag.putBoolean("Transmitter", !receiver);
        tag.put("FrequencyFirst", new ItemStack(PacerBlocks.ROCK_SALT.get()).save(level.registryAccess()));
        tag.put("FrequencyLast", linkFrequency().save(level.registryAccess()));
        link.loadWithComponents(tag, level.registryAccess());
    }

    public int auxiliaryStress() {
        return (int) motors.stream().map(level::getBlockEntity).filter(KineticBlockEntity.class::isInstance)
                .map(KineticBlockEntity.class::cast).filter(KineticBlockEntity::hasNetwork)
                .map(KineticBlockEntity::getOrCreateNetwork).distinct().mapToDouble(n -> n.calculateStress()).sum();
    }

    public float valveSpeed() {
        return level.getBlockEntity(origin.offset(4, 3, 7)) instanceof FluidValveBlockEntity valve ? valve.getSpeed() : 0;
    }

    public void prime() {
        prime(4000);
    }

    private void prime(int salt) {
        var inlet = level.getCapability(Capabilities.FluidHandler.BLOCK, origin.offset(HEAD), EAST);
        var breech = (PacerPortBlockEntity) level.getBlockEntity(origin.offset(HEAD.above()));
        inlet.fill(new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), salt), FluidAction.EXECUTE);
        breech.insertItem(0, new ItemStack(ModItems.STANDARD_PULSE_CHARGE.get(), 4), false);
        // Commission the four small receivers first. With only 4 B total the bank can
        // retain the entire water inventory before steam reaches the far bearing.
        for (int x = 13; x <= 16; x++)
            turbine(x).getFluidHandler(UP).fill(new FluidStack((Fluid) ModFluids.STEAM.getSource(),
                    IndustrialTurbineBlockEntity.STEAM_CAPACITY), FluidAction.EXECUTE);
        exchanger().getFluidHandler(SOUTH).fill(new FluidStack(Fluids.WATER, 4000), FluidAction.EXECUTE);
    }

    public int salt() {
        return console().coldSalt() + console().hotSalt() + exchanger().getColdAmount() + exchanger().getHotAmount();
    }

    public int water() {
        int total = exchanger().getWaterAmount() + exchanger().getSteamAmount() + mega().getSteamAmount()
                + mega().getExhaustAmount() + vat().getInputAmount() + vat().getOutputAmount();
        for (int x = 13; x <= 16; x++) total += turbine(x).getSteamAmount() + turbine(x).getExhaustAmount();
        return total;
    }

    public int bank() {
        int su = 0;
        for (int x = 13; x <= 16; x++) su += (int) turbine(x).getAllocatedSu();
        return su;
    }

    public String sample() {
        return String.format("%s charges=%d gas=%d+%d salt=%d [%d/%d/%d/%d] water=%d [%d/%d] vat=%d/%d " +
                "Mega=%d/%d SU=%d+%d", console().phase(), console().chargeCount(), console().gas(),
                scrubber().getGasAmount(), salt(), console().coldSalt(), console().hotSalt(),
                exchanger().getHotAmount(), exchanger().getColdAmount(), water(), exchanger().getWaterAmount(),
                exchanger().getSteamAmount(), vat().getInputAmount(), vat().getOutputAmount(),
                mega().getSteamAmount(), mega().getExhaustAmount(), (int) mega().getAllocatedSu(), bank());
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 1500)
    public static void plantReturnsSaltAndWater(GameTestHelper h) {
        var rig = new PacerPlantGameTests(h.getLevel(), h.absolutePos(BASE));
        rig.build();
        h.runAfterDelay(20, () -> {
            h.assertTrue(FluidPropagator.hasFluidCapability(h.getLevel(),
                    h.absolutePos(BASE.offset(BEARING).above(2)), UP)
                    && FluidPropagator.hasFluidCapability(h.getLevel(),
                    h.absolutePos(BASE.offset(BEARING).below(2)), DOWN), "Create could not find the bearing manifolds");
            rig.prime();
            h.useBlock(BASE.offset(CONSOLE));
        });
        int[] full = {0};
        for (int t = 100; t <= 1400; t += 20) {
            int age = t;
            h.runAfterDelay(t, () -> {
                String snapshot = rig.sample();
                if (age % 100 == 0) ModernIndustry.LOGGER.info("PACER commissioning {} {}", age, snapshot);
                h.assertTrue(rig.salt() == 4000 && rig.water() == 12000, "Inventory loss at " + age + " " + snapshot);
                if (rig.mega().getAllocatedSu() == 131072 && rig.bank() == 10240) full[0]++;
                if (age == 1400) {
                    h.assertTrue(full[0] >= 15, "No sustained full load " + snapshot);
                    h.assertTrue(rig.scrubber().getGasAmount() >= 250
                            && rig.console().heatStore() + rig.console().hotSalt() + rig.exchanger().getHotAmount() >= 1000,
                            "Single bomb did not sustain the plant past 1400 ticks " + snapshot);
                    h.succeed();
                }
            });
        }
    }

    /** Extra circulating salt covers the time between a batch returning and the next valve opening. */
    @GameTest(template = "pacer_hall", timeoutTicks = 3800)
    public static void sustainedFourPulseRun(GameTestHelper h) {
        var rig = new PacerPlantGameTests(h.getLevel(), h.absolutePos(BASE));
        rig.build();
        rig.buildDrive();
        int[] closures = {0};
        boolean[] last = {false};
        h.runAfterDelay(20, () -> {
            rig.prime(22000);
            h.assertTrue(rig.valveSpeed() > 0, "Valve did not open at startup " + rig.valveSpeed());
            h.useBlock(BASE.offset(CONSOLE));
        });
        for (int tick = 30; tick < 3500; tick += 4) {
            h.runAfterDelay(tick, () -> {
                boolean reverse = rig.valveSpeed() < 0;
                if (reverse && !last[0]) closures[0]++;
                last[0] = reverse;
                if (rig.console().phase() == PacerConsoleBlockEntity.Phase.DROPPING)
                    h.assertTrue(reverse, "Link or Gearshift dropped out during release");
            });
        }
        int[] full = {0};
        for (int t = 500; t <= 3500; t += 10) {
            int age = t;
            h.runAfterDelay(t, () -> {
                if (rig.salt() != 22000 || rig.water() != 12000)
                    h.fail("Inventory at " + age + " " + rig.sample());
                if (rig.mega().getAllocatedSu() == 131072 && rig.bank() == 10240) full[0]++;
                if (age == 3500) {
                    ModernIndustry.LOGGER.info("PACER steady state full load {}/301 {} reversals={} auxiliaries={} SU",
                            full[0], rig.sample(), closures[0], rig.auxiliaryStress());
                    h.assertTrue(closures[0] == 4 && rig.valveSpeed() > 0,
                            "Expected four real reversals and reopening, got " + closures[0] + " " + rig.sample());
                    h.assertTrue(rig.scrubber().getGasAmount() == 1000 && rig.console().chargeCount() == 0,
                            "Four complete pulses expected " + rig.sample());
                    h.assertTrue(full[0] >= 286, "Below 95 percent rated output " + rig.sample());
                    h.succeed();
                }
            });
        }
    }
}
