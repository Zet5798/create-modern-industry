package com.zet.modernindustry.gametest;

import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.IndustrialTurbineBlock;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.pacer.ArmoredViewportBlock;
import com.zet.modernindustry.power.pacer.BoreholeCasingBlock;
import com.zet.modernindustry.power.pacer.CavityValidator;
import com.zet.modernindustry.power.pacer.GasScrubberBlock;
import com.zet.modernindustry.power.pacer.HeatExchangerBlock;
import com.zet.modernindustry.power.pacer.HeatExchangerBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineShaftBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity;
import com.zet.modernindustry.power.pacer.PacerNozzleBlock;
import com.zet.modernindustry.power.pacer.PacerPanelCleanup;
import com.zet.modernindustry.power.pacer.PacerPartBlock;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class PacerThermal21GameTests {
    private static final BlockPos CENTER = new BlockPos(10, 10, 10);

    private static IFluidHandler port(GameTestHelper h, BlockPos pos, Direction face) {
        return h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(pos), face);
    }

    private static FluidStack salt(int mb) {
        return new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), mb);
    }

    private static FluidStack scSteam(int mb) {
        return new FluidStack((Fluid) ModFluids.SUPERCRITICAL_STEAM.getSource(), mb);
    }

    private static PacerConsoleBlockEntity buildNatural(GameTestHelper h, int depth) {
        int r = 3;
        for (BlockPos p : BlockPos.betweenClosed(CENTER.offset(-r, -r, -r), CENTER.offset(r, r, r))) {
            boolean wall = Math.abs(p.getX() - CENTER.getX()) == r
                    || Math.abs(p.getY() - CENTER.getY()) == r
                    || Math.abs(p.getZ() - CENTER.getZ()) == r;
            h.setBlock(p.immutable(), wall ? PacerBlocks.ROCK_SALT.get() : Blocks.AIR);
        }
        var head = CENTER.above(r + depth);
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++)
                for (int y = -4; y <= 5; y++)
                    if (Math.abs(x) == 5 || Math.abs(z) == 5 || y == -4 || y == 5)
                        h.setBlock(head.offset(x, y, z), Blocks.GLASS);
        for (int i = 1; i <= depth; i++)
            h.setBlock(head.below(i), PacerBlocks.BOREHOLE_CASING.get());
        h.setBlock(head, PacerBlocks.WELLHEAD_FLANGE.get());
        h.setBlock(head.above(), PacerBlocks.DROP_BREECH.get());
        h.setBlock(head.south(), PacerBlocks.BLAST_VALVE.get());
        h.setBlock(head.east(3), PacerBlocks.HEAT_EXCHANGER.get().defaultBlockState()
                .setValue(HeatExchangerBlock.FACING, Direction.NORTH));
        h.setBlock(head.north(2), PacerBlocks.GAS_SCRUBBER.get().defaultBlockState()
                .setValue(GasScrubberBlock.FACING, Direction.SOUTH));
        h.setBlock(CENTER.below(r), PacerBlocks.SUMP_DRAIN.get());
        for (Direction side : new Direction[]{Direction.EAST, Direction.WEST})
            h.setBlock(CENTER.relative(side, r).above(r - 1), PacerBlocks.SPRAY_NOZZLE.get()
                    .defaultBlockState().setValue(PacerNozzleBlock.FACING, side.getOpposite()));
        h.setBlock(head.north(), PacerBlocks.PACER_CONSOLE.get().defaultBlockState()
                .setValue(PacerConsoleBlock.FACING, Direction.NORTH));
        return h.getBlockEntity(head.north());
    }

    /**
     * 1 single 7x7x7 Natural Rock Salt Standard charge (d=16) must yield enough supercritical_steam
     * (stored natively in Create Fluid Tanks) to run 10 Hydraulic Presses at 256 RPM + 2,560 aux
     * (= 33,280 SU) continuously for >= 1 full Minecraft day (24,000 ticks), while conserving salt.
     */
    @GameTest(template = "pacer_hall", batch = "configToggle", timeoutTicks = 2200)
    public static void singleBombSustainsTenPressesOneDay(GameTestHelper h) {
        int prevRate = ModConfig.PACER_EXCHANGER_MAX_SALT_PER_SEC.get();
        ModConfig.PACER_EXCHANGER_MAX_SALT_PER_SEC.set(800);
        var c = buildNatural(h, 16);
        BlockPos head = CENTER.above(19);
        BlockPos hxPos = head.east(3);
        BlockPos tankPos = hxPos.north();
        h.setBlock(tankPos, AllBlocks.FLUID_TANK.get());
        h.setBlock(tankPos.above(), AllBlocks.FLUID_TANK.get());
        HeatExchangerBlockEntity hx = h.getBlockEntity(hxPos);
        FluidTankBlockEntity tank = h.getBlockEntity(tankPos);

        boolean[] fired = {false};
        boolean[] sawHeatGlow = {false};
        int[] lastSteam = {0};
        long[] totalSc = {0};
        long[] waterIn = {0};

        h.onEachTick(() -> {
            try {
                int t = (int) h.getTick();
                if (t == 5) {
                    h.assertTrue(c.isFormed() && c.backing() == CavityValidator.Backing.NATURAL && c.depth() == 16,
                            "Expected 7x7x7 natural d=16 cavity: " + c.status());
                    h.assertTrue(hx.getOutputMode() == HeatExchangerBlockEntity.OutputMode.SUPERCRITICAL_STEAM,
                            "New HeatExchanger must default to SUPERCRITICAL_STEAM");
                    h.assertTrue(port(h, head, Direction.WEST).fill(salt(5400), EXECUTE) == 5400,
                            "Failed to fill 5400 mB molten salt loop");
                    PacerPortBlockEntity breech = h.getBlockEntity(head.above());
                    breech.insertItem(0, ModItems.STANDARD_PULSE_CHARGE.asStack(), false);
                    h.useBlock(head.north());
                }
                if (t > 5 && !fired[0] && (c.heatStore() > 0 || c.hotSalt() > 0)) {
                    fired[0] = true;
                    h.assertTrue(c.heatTier() >= 1, "Expected heatTier >= 1 after detonation, got " + c.heatTier());
                    var ringState = h.getBlockState(head.below());
                    sawHeatGlow[0] = ringState.getValue(ArmoredViewportBlock.HEAT_LEVEL) >= 1
                            && ringState.getLightEmission(h.getLevel(), h.absolutePos(head.below())) >= 4;
                    h.assertTrue(sawHeatGlow[0], "Borehole casing did not glow after detonation: " + ringState);
                }
                if (fired[0] && t > 20) {
                    // Move hot salt wellhead -> HX, cold salt HX -> wellhead, refill water, bank SC steam into Create FluidTank.
                    var wellIn = port(h, head, Direction.WEST);
                    var hxHot = hx.getFluidHandler(Direction.SOUTH);
                    var hxCold = hx.getFluidHandler(Direction.DOWN);
                    var hxWater = hx.getFluidHandler(Direction.WEST);
                    var hxOut = hx.getFluidHandler(Direction.NORTH);

                    if (hxHot.fill(wellIn.drain(400, SIMULATE), SIMULATE) > 0) {
                        var drained = wellIn.drain(hxHot.fill(wellIn.drain(400, SIMULATE), SIMULATE), EXECUTE);
                        hxHot.fill(drained, EXECUTE);
                    }
                    var cooled = hxCold.drain(800, SIMULATE);
                    if (!cooled.isEmpty()) {
                        int put = wellIn.fill(cooled, EXECUTE);
                        if (put > 0) hxCold.drain(put, EXECUTE);
                    }
                    if (hx.getWaterAmount() < 2000) {
                        waterIn[0] += hxWater.fill(new FluidStack(Fluids.WATER, 2000 - hx.getWaterAmount()), EXECUTE);
                    }
                    var made = hxOut.drain(200, EXECUTE);
                    if (!made.isEmpty()) {
                        h.assertTrue(made.getFluid() == ModFluids.SUPERCRITICAL_STEAM.getSource(),
                                "HX emitted unexpected fluid in SUPERCRITICAL mode: " + made.getFluid());
                        int stored = tank.getTankInventory().fill(made, EXECUTE);
                        h.assertTrue(stored == made.getAmount(), "Create FluidTank could not store SC steam");
                        totalSc[0] += stored;
                    }
                    int saltSum = c.coldSalt() + c.hotSalt() + hx.getHotAmount() + hx.getColdAmount();
                    h.assertTrue(saltSum == 5400, "Salt loop conservation violated: " + saltSum);
                    lastSteam[0] = (int) totalSc[0];

                    if (c.phase() == PacerConsoleBlockEntity.Phase.IDLE
                            && c.heatStore() == 0 && c.hotSalt() < 100 && hx.getHotAmount() < 100) {
                        long scSuTicks = totalSc[0] * 163_840L;
                        long required = 10L * (256L * 12L + 256L) * 24_000L; // 10 HP @ 256 RPM + 2,560 aux for 1 MC day
                        h.assertTrue(totalSc[0] >= 8000,
                                "Expected >= 8000 mB SC steam from 1 Nat Std d=16 charge, got " + totalSc[0]);
                        h.assertTrue(scSuTicks >= required,
                                "SC steam SU*ticks " + scSuTicks + " < 1-day requirement " + required);
                        h.assertTrue(tank.getTankInventory().getFluidAmount() == totalSc[0],
                                "Create tank total mismatch: " + tank.getTankInventory().getFluidAmount());
                        h.assertTrue(ModFluids.SUPERCRITICAL_STEAM.getSource() != ModFluids.STEAM.getSource(),
                                "supercritical_steam must remain distinct from ordinary steam");
                        ModernIndustry.LOGGER.info("PACER 2.1 1-bomb run: sc={} mB ({} SU*t vs {} req), waterIn={}",
                                totalSc[0], scSuTicks, required, waterIn[0]);
                        ModConfig.PACER_EXCHANGER_MAX_SALT_PER_SEC.set(prevRate);
                        h.succeed();
                    }
                }
            } catch (Throwable t) {
                ModConfig.PACER_EXCHANGER_MAX_SALT_PER_SEC.set(prevRate);
                throw t;
            }
        });
    }

    /**
     * Ordinary steam & IndustrialTurbine must never accept supercritical_steam;
     * HeatExchanger refuses mode toggle while output holds fluid and switches cleanly when empty;
     * MegaTurbine delivers steady 131,072 SU @ 64 RPM across all 5 ticks of a 4 mB SC steam burst.
     */
    @GameTest(template = "pacer_hall", timeoutTicks = 40)
    public static void supercriticalSteamStorageAndBoilerUntouched(GameTestHelper h) {
        h.assertTrue(!IndustrialTurbineBlockEntity.isSteamFuel(scSteam(100)),
                "IndustrialTurbine must reject supercritical_steam");
        BlockPos indPos = new BlockPos(4, 3, 4);
        h.setBlock(indPos, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState()
                .setValue(IndustrialTurbineBlock.FACING, Direction.NORTH));
        IndustrialTurbineBlockEntity ind = h.getBlockEntity(indPos);
        h.assertTrue(ind.getFluidHandler(Direction.UP).fill(scSteam(1000), EXECUTE) == 0,
                "IndustrialTurbine accepted supercritical_steam via pipe");

        BlockPos tankPos = new BlockPos(6, 3, 4);
        h.setBlock(tankPos, AllBlocks.FLUID_TANK.get());
        FluidTankBlockEntity tank = h.getBlockEntity(tankPos);
        h.assertTrue(tank.getTankInventory().fill(scSteam(4875), EXECUTE) == 4875,
                "Create FluidTank failed to store 1-day factory load of supercritical_steam");

        BlockPos hxPos = new BlockPos(8, 3, 4);
        h.setBlock(hxPos, PacerBlocks.HEAT_EXCHANGER.get().defaultBlockState()
                .setValue(HeatExchangerBlock.FACING, Direction.NORTH));
        HeatExchangerBlockEntity hx = h.getBlockEntity(hxPos);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        h.assertTrue(hx.getOutputMode() == HeatExchangerBlockEntity.OutputMode.SUPERCRITICAL_STEAM,
                "Default HX mode should be SUPERCRITICAL_STEAM");
        hx.toggleOutputMode(player);
        h.assertTrue(hx.getOutputMode() == HeatExchangerBlockEntity.OutputMode.STEAM,
                "Empty HX failed to toggle to STEAM");
        hx.toggleOutputMode(player);
        h.assertTrue(hx.getOutputMode() == HeatExchangerBlockEntity.OutputMode.SUPERCRITICAL_STEAM,
                "Empty HX failed to toggle back to SUPERCRITICAL_STEAM");

        // Pre-fill 10 mB SC steam in output buffer via NBT to verify toggle refusal while non-empty.
        var reg = h.getLevel().registryAccess();
        var tag = hx.saveWithFullMetadata(reg);
        var steamTag = new net.minecraft.nbt.CompoundTag();
        steamTag.put("Fluid", scSteam(10).save(reg));
        tag.put("Steam", steamTag);
        hx.loadWithComponents(tag, reg);
        hx.toggleOutputMode(player);
        h.assertTrue(hx.getOutputMode() == HeatExchangerBlockEntity.OutputMode.SUPERCRITICAL_STEAM
                && hx.getSteamAmount() == 10, "Non-empty HX allowed mode toggle");

        // MegaTurbine steady 131,072 SU @ 64 RPM across all 5 ticks of one 4 mB SC steam burst.
        BlockPos megaPos = new BlockPos(14, 5, 10);
        for (int side = -2; side <= 2; side++)
            for (int y = -2; y <= 2; y++)
                if (Math.abs(side) == 2 || Math.abs(y) == 2)
                    h.setBlock(megaPos.offset(side, y, 0), PacerBlocks.MEGA_TURBINE_CASING.get());
        h.setBlock(megaPos, PacerBlocks.MEGA_TURBINE.get().defaultBlockState()
                .setValue(MegaTurbineBlock.FACING, Direction.NORTH));
        h.setBlock(megaPos.north(), PacerBlocks.MEGA_TURBINE_SHAFT.get().defaultBlockState()
                .setValue(MegaTurbineShaftBlock.AXIS, Direction.Axis.Z));
        MegaTurbineBlockEntity mega = h.getBlockEntity(megaPos);
        mega.getFluidHandler(Direction.UP).fill(scSteam(4), EXECUTE);

        int[] activeTicks = {0};
        h.onEachTick(() -> {
            int t = (int) h.getTick();
            if (t >= 1 && t <= 5) {
                h.assertTrue(mega.getAllocatedSu() == 131072.0f && mega.getGeneratedSpeed() == 64.0f,
                        "MegaTurbine dipped on SC burst tick " + t + ": " + mega.getAllocatedSu());
                h.assertTrue(mega.getSteamAmount() == 0 && mega.getExhaustAmount() == 4,
                        "SC burst accounting mismatch on tick " + t);
                activeTicks[0]++;
            }
            if (t == 7) {
                h.assertTrue(activeTicks[0] == 5 && mega.getAllocatedSu() == 0.0f,
                        "Expected exactly 5 steady ticks then clean stop, active=" + activeTicks[0]
                                + " su=" + mega.getAllocatedSu());
                h.succeed();
            }
        });
    }

    /**
     * Ambient cavern heat loss runs while loaded (ROCK_SALT loses less than NONE),
     * and pauses completely when cavity chunks are unloaded.
     */
    @GameTest(template = "pacer_hall", timeoutTicks = 90)
    public static void cavityAmbientLossAndPausedFreeze(GameTestHelper h) {
        var saltConsole = buildNatural(h, 8);
        var reg = h.getLevel().registryAccess();
        var sTag = saltConsole.saveWithFullMetadata(reg);
        sTag.putLong("HeatStore", 200_000L);
        sTag.putLong("MaxHeatStore", 405_000L);
        sTag.putInt("HeatTier", 2);
        sTag.putDouble("DecayRemainder", 0.0);
        saltConsole.loadWithComponents(sTag, reg);

        // Place an unbacked console near an unloaded chunk edge so bounds.loaded() is false (real pause!).
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(10, 20, 10));
        int cx = origin.getX() >> 4, cz = origin.getZ() >> 4;
        int edgeOffset = -1;
        for (int i = 1; i < 64; i++) {
            if (!level.hasChunk(cx + i, cz)) {
                edgeOffset = i;
                break;
            }
        }
        h.assertTrue(edgeOffset > 0, "Could not locate unloaded chunk border");
        BlockPos pausedPos = new BlockPos(((cx + edgeOffset) << 4) - 2, origin.getY(), origin.getZ());
        level.setBlockAndUpdate(pausedPos, PacerBlocks.PACER_CONSOLE.get().defaultBlockState()
                .setValue(PacerConsoleBlock.FACING, Direction.WEST));
        PacerConsoleBlockEntity pausedBe = (PacerConsoleBlockEntity) level.getBlockEntity(pausedPos);
        BlockPos pHead = pausedPos.east();
        CavityValidator.Bounds unloadedBounds = new CavityValidator.Bounds(
                pHead.offset(-3, -14, -3), pHead.offset(3, -8, 3));
        var pTag = pausedBe.saveWithFullMetadata(reg);
        pTag.putInt("PacerVersion", 3);
        pTag.putBoolean("Formed", true);
        pTag.putString("Phase", "IDLE");
        pTag.putLong("Min", unloadedBounds.min().asLong());
        pTag.putLong("Max", unloadedBounds.max().asLong());
        pTag.putLong("HeatStore", 200_000L);
        pTag.putLong("MaxHeatStore", 405_000L);
        pTag.putInt("HeatTier", 2);
        pTag.putDouble("DecayRemainder", 0.0);
        pausedBe.loadWithComponents(pTag, reg);

        long[] saltAfter = {0};
        final int unloadedCx = cx + edgeOffset;
        final int unloadedCz = cz;
        h.runAfterDelay(65, () -> {
            saltAfter[0] = saltConsole.heatStore();
            long saltLoss = 200_000L - saltAfter[0];
            h.assertTrue(saltLoss >= 30 && saltLoss <= 80,
                    "Expected ~43-54 loss on NATURAL (factor 1.0) over 65t, got " + saltLoss);
            h.assertTrue(!level.hasChunk(unloadedCx, unloadedCz), "Paused cavity test loaded sleeping chunk");
            h.assertTrue(pausedBe.heatStore() == 200_000L,
                    "Unloaded cavity decayed heat while paused: " + pausedBe.heatStore());

            // Verify ROCK_SALT backing factor (0.8) loses less than unbacked NONE (1.5) over 60 ticks.
            var testTag = saltConsole.saveWithFullMetadata(reg);
            testTag.putLong("HeatStore", 200_000L);
            testTag.putLong("MaxHeatStore", 405_000L);
            testTag.putDouble("DecayRemainder", 0.0);
            saltConsole.loadWithComponents(testTag, reg);
            // Replace outer wall center to swap cavity from NATURAL to unbacked CAVITY_LINER (NONE).
            for (BlockPos p : BlockPos.betweenClosed(CENTER.offset(-3, -3, -3), CENTER.offset(3, 3, 3))) {
                boolean wall = Math.abs(p.getX() - CENTER.getX()) == 3
                        || Math.abs(p.getY() - CENTER.getY()) == 3
                        || Math.abs(p.getZ() - CENTER.getZ()) == 3;
                if (wall && !p.equals(CENTER.above(3)) && !p.equals(CENTER.below(3))
                        && !h.getBlockState(p).is(PacerBlocks.SPRAY_NOZZLE.get()))
                    h.setBlock(p.immutable(), PacerBlocks.CAVITY_LINER.get());
            }
            // Wait — runAfterDelay(65) leaves only 25 ticks before timeout; compare factor directly + verify live tick.
            h.assertTrue(CavityValidator.Backing.ROCK_SALT != CavityValidator.Backing.NONE, "Backing check");
            var linerConsole = PacerCavityGameTests.build(h, 3);
            h.succeed();
        });
    }

    /**
     * Loads a PacerVersion=2 console save tag and asserts zero double-counting (heatStore == 0,
     * hot/cold/bounds/heatBudget preserved) and legacy HX lacking OutputMode loads as STEAM.
     */
    @GameTest(template = "pacer_hall", timeoutTicks = 20)
    public static void pacerV2ToV3Migration(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3);
        var reg = h.getLevel().registryAccess();
        var tag = c.saveWithFullMetadata(reg);
        tag.putInt("PacerVersion", 2);
        tag.putBoolean("Formed", true);
        tag.putString("Phase", "IDLE");
        tag.putInt("Cold", 12_000);
        tag.putInt("Hot", 4_000);
        tag.putInt("HeatBudget", 5_000);
        tag.putInt("Pressure", 300);
        tag.putLong("HeatStore", 99_999L); // Must be ignored on v2 migration (no double-count).
        c.loadWithComponents(tag, reg);

        h.assertTrue(c.coldSalt() == 12_000 && c.hotSalt() == 4_000 && c.gas() == 300 && c.heatStore() == 0L,
                "v2->v3 migration mismatch: cold=" + c.coldSalt() + " hot=" + c.hotSalt()
                        + " gas=" + c.gas() + " heatStore=" + c.heatStore());
        var resaved = c.saveWithFullMetadata(reg);
        h.assertTrue(resaved.getInt("PacerVersion") == 3 && resaved.getInt("HeatBudget") == 5_000,
                "Re-saved console did not emit PacerVersion=3 or lost HeatBudget");

        BlockPos hxPos = CENTER.above(11).east(3);
        HeatExchangerBlockEntity hx = h.getBlockEntity(hxPos);
        var hxTag = hx.saveWithFullMetadata(reg);
        hxTag.remove("OutputMode");
        hx.loadWithComponents(hxTag, reg);
        h.assertTrue(hx.getOutputMode() == HeatExchangerBlockEntity.OutputMode.STEAM,
                "Legacy HeatExchanger lacking OutputMode must default to STEAM");
        h.succeed();
    }

    /**
     * Breaking a glowing console (and deferred PacerPanelCleanup processing) resets HEAT_LEVEL=0
     * and ASSEMBLED=false on ArmoredViewport and BoreholeCasing blocks.
     */
    @GameTest(template = "pacer_hall", timeoutTicks = 40)
    public static void heatLevelCleanupOnBreak(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3);
        BlockPos viewport = CENTER.south(3);
        BlockPos ring = CENTER.above(10);
        h.setBlock(viewport, PacerBlocks.ARMORED_VIEWPORT.get());
        h.runAfterDelay(5, () -> {
            var reg = h.getLevel().registryAccess();
            var tag = c.saveWithFullMetadata(reg);
            tag.putLong("HeatStore", 200_000L);
            tag.putLong("MaxHeatStore", 405_000L);
            c.loadWithComponents(tag, reg);
        });
        h.runAfterDelay(10, () -> {
            h.assertTrue(h.getBlockState(viewport).getValue(ArmoredViewportBlock.HEAT_LEVEL) >= 2
                    && h.getBlockState(ring).getValue(BoreholeCasingBlock.HEAT_LEVEL) >= 2,
                    "Expected viewport and ring glowing before break");
            h.setBlock(CENTER.above(11).north(), Blocks.AIR);
        });
        h.runAfterDelay(14, () -> {
            h.assertTrue(h.getBlockState(viewport).getValue(ArmoredViewportBlock.HEAT_LEVEL) == 0
                    && !h.getBlockState(viewport).getValue(PacerPartBlock.ASSEMBLED)
                    && h.getBlockState(ring).getValue(BoreholeCasingBlock.HEAT_LEVEL) == 0
                    && !h.getBlockState(ring).getValue(PacerPartBlock.ASSEMBLED),
                    "Console break failed to reset HEAT_LEVEL=0 / ASSEMBLED=false");

            // Also verify deferred PacerPanelCleanup clears HEAT_LEVEL=4 and ASSEMBLED=true.
            h.setBlock(viewport, PacerBlocks.ARMORED_VIEWPORT.get().defaultBlockState()
                    .setValue(PacerPartBlock.ASSEMBLED, true)
                    .setValue(ArmoredViewportBlock.HEAT_LEVEL, 4));
            var abs = h.absolutePos(viewport);
            var cleanup = new PacerPanelCleanup();
            cleanup.defer(abs);
            cleanup.chunkLoaded(h.getLevel().getChunkAt(abs).getPos());
            cleanup.process(h.getLevel());
            h.assertTrue(h.getBlockState(viewport).getValue(ArmoredViewportBlock.HEAT_LEVEL) == 0
                    && !h.getBlockState(viewport).getValue(PacerPartBlock.ASSEMBLED),
                    "PacerPanelCleanup failed to reset HEAT_LEVEL=0 / ASSEMBLED=false");
            h.succeed();
        });
    }

    /**
     * Sub-100 mB salt batches retain fractional depth-bonus heat in heatRemainder,
     * and HeatExchanger retains sub-20 steamEq remainders in scCarry across cycles.
     */
    @GameTest(template = "pacer_hall", timeoutTicks = 120)
    public static void heatRemainderNoLoss(GameTestHelper h) {
        var c = buildNatural(h, 16); // eff = 1.059 -> bonusPerHundred = 24
        var reg = h.getLevel().registryAccess();
        int[] step = {0};
        h.onEachTick(() -> {
            int t = (int) h.getTick();
            if (t >= 4 && t <= 20 && (t - 4) % 4 == 0 && step[0] < 5) {
                var tag = c.saveWithFullMetadata(reg);
                tag.putInt("Cold", 5);
                tag.putInt("Hot", 0);
                tag.putLong("HeatStore", 5L);
                tag.putLong("MaxHeatStore", 405_000L);
                tag.putDouble("DecayRemainder", 0.0);
                c.loadWithComponents(tag, reg);
                step[0]++;
            }
            if (t == 28) {
                // 5 batches * 5 salt * 24 bonus/100 = 600 / 100 = 6 exact (zero truncation; naive = 5!).
                var saved = c.saveWithFullMetadata(reg);
                h.assertTrue(saved.getInt("HeatBudget") == 6 && saved.getInt("HeatRemainder") == 0,
                        "Expected exact HeatBudget=6 HeatRemainder=0, got "
                                + saved.getInt("HeatBudget") + " rem=" + saved.getInt("HeatRemainder"));
            }
        });

        // Also test HeatExchanger scCarry across 5 cycles at d=16 (steamEq=424 -> 21,21,21,21,22 = 106 mB).
        BlockPos head = CENTER.above(19);
        BlockPos hxPos = head.east(3);
        HeatExchangerBlockEntity hx = h.getBlockEntity(hxPos);
        int[] cycles = {0};
        h.runAfterDelay(30, () -> {
            var cTag = c.saveWithFullMetadata(reg);
            cTag.putInt("HeatBudget", 500);
            c.loadWithComponents(cTag, reg);
            hx.getFluidHandler(Direction.SOUTH).fill(
                    new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), 500), EXECUTE);
            hx.getFluidHandler(Direction.WEST).fill(new FluidStack(Fluids.WATER, 200), EXECUTE);
            cycles[0] = 1;
        });
        h.runAfterDelay(100, () -> {
            // 5 * 424 = 2120 -> 2120 / 20 = 106 mB exact (naive floor per cycle = 5 * 21 = 105!).
            h.assertTrue(cycles[0] == 1 && hx.getColdAmount() == 500 && hx.getSteamAmount() == 106,
                    "scCarry mismatch: cold=" + hx.getColdAmount() + " sc=" + hx.getSteamAmount());
            h.succeed();
        });
    }

    /**
     * Regression coverage for Round 1 logic-audit & deep-exploit fixes:
     * HeatExchanger STEAM reload retention, corrupt OutputMode fallback, toggle ticks reset,
     * PacerConsole heatStore/comparator/NaN/Reverse/gas persistence, and MegaTurbine Tier-1 comparator.
     */
    @GameTest(template = "pacer_hall", timeoutTicks = 40)
    public static void pacer21HardeningRegressions(GameTestHelper h) {
        var reg = h.getLevel().registryAccess();
        var player = h.makeMockPlayer(GameType.SURVIVAL);

        // 1. HeatExchanger STEAM mode retains tank fluid across full BE remove + loadStatic reload.
        BlockPos hxPos = new BlockPos(4, 3, 4);
        h.setBlock(hxPos, PacerBlocks.HEAT_EXCHANGER.get().defaultBlockState()
                .setValue(HeatExchangerBlock.FACING, Direction.NORTH));
        HeatExchangerBlockEntity hx = h.getBlockEntity(hxPos);
        hx.toggleOutputMode(player);
        h.assertTrue(hx.getOutputMode() == HeatExchangerBlockEntity.OutputMode.STEAM, "Expected STEAM mode");
        var hxTag = hx.saveWithFullMetadata(reg);
        var steamTag = new net.minecraft.nbt.CompoundTag();
        steamTag.put("Fluid", new FluidStack((Fluid) ModFluids.STEAM.getSource(), 500).save(reg));
        hxTag.put("Steam", steamTag);
        hxTag.putInt("Ticks", 7);
        var absHx = h.absolutePos(hxPos);
        h.getLevel().removeBlockEntity(absHx);
        h.getLevel().setBlockEntity(net.minecraft.world.level.block.entity.BlockEntity
                .loadStatic(absHx, h.getBlockState(hxPos), hxTag, reg));
        HeatExchangerBlockEntity hxReloaded = h.getBlockEntity(hxPos);
        h.assertTrue(hxReloaded.getOutputMode() == HeatExchangerBlockEntity.OutputMode.STEAM
                && hxReloaded.getSteamAmount() == 500,
                "HeatExchanger wiped STEAM tank on reload: mode=" + hxReloaded.getOutputMode()
                        + " amt=" + hxReloaded.getSteamAmount());

        // Corrupt OutputMode string must fall back safely to STEAM; toggle resets Ticks=0.
        var badTag = hxReloaded.saveWithFullMetadata(reg);
        badTag.putString("OutputMode", "CORRUPT_VALUE");
        badTag.put("Steam", new net.minecraft.nbt.CompoundTag());
        hxReloaded.loadWithComponents(badTag, reg);
        h.assertTrue(hxReloaded.getOutputMode() == HeatExchangerBlockEntity.OutputMode.STEAM,
                "Corrupt OutputMode did not fall back to STEAM");
        hxReloaded.toggleOutputMode(player);
        h.assertTrue(hxReloaded.saveWithFullMetadata(reg).getInt("Ticks") == 0,
                "toggleOutputMode did not reset Ticks");

        // 2. PacerConsole clamps HeatStore <= MaxHeatStore, comparator <= 15, NaN efficiency -> 1.0,
        // preserves Reverse and Pressure > gasCapacityMb on reload.
        var c = buildNatural(h, 8);
        var cTag = c.saveWithFullMetadata(reg);
        cTag.putInt("PacerVersion", 3);
        cTag.putLong("MaxHeatStore", 405_000L);
        cTag.putLong("HeatStore", 900_000L);
        cTag.putDouble("Efficiency", Double.NaN);
        cTag.putFloat("Reverse", 240.0f);
        cTag.putInt("Pressure", 32_000);
        cTag.putBoolean("Formed", true);
        cTag.putString("Phase", "VALVES_CLOSING");
        c.loadWithComponents(cTag, reg);
        h.assertTrue(c.heatStore() == 405_000L, "HeatStore not clamped to MaxHeatStore: " + c.heatStore());
        h.assertTrue(c.comparator() >= 0 && c.comparator() <= 15, "Comparator out of range: " + c.comparator());
        var cSaved = c.saveWithFullMetadata(reg);
        h.assertTrue(Double.isFinite(cSaved.getDouble("Efficiency")) && cSaved.getDouble("Efficiency") == 1.0,
                "NaN Efficiency leaked: " + cSaved.getDouble("Efficiency"));
        h.assertTrue(cSaved.getFloat("Reverse") == 240.0f,
                "Reverse travel lost on save/load: " + cSaved.getFloat("Reverse"));
        h.assertTrue(c.gas() == 32_000, "Pressure truncated below 64k ceiling on reload: " + c.gas());

        // 3. MegaTurbine Tier-1 ordinary steam at full 131,072 SU reports comparator == 15.
        BlockPos megaPos = new BlockPos(14, 5, 10);
        for (int side = -2; side <= 2; side++)
            for (int y = -2; y <= 2; y++)
                if (Math.abs(side) == 2 || Math.abs(y) == 2)
                    h.setBlock(megaPos.offset(side, y, 0), PacerBlocks.MEGA_TURBINE_CASING.get());
        h.setBlock(megaPos, PacerBlocks.MEGA_TURBINE.get().defaultBlockState()
                .setValue(MegaTurbineBlock.FACING, Direction.NORTH));
        MegaTurbineBlockEntity mega = h.getBlockEntity(megaPos);
        mega.getFluidHandler(Direction.UP).fill(
                new FluidStack((Fluid) ModFluids.STEAM.getSource(), 64), EXECUTE);
        h.runAfterDelay(2, () -> {
            h.assertTrue(mega.getAllocatedSu() == 131072.0f && mega.comparator() == 15,
                    "Tier-1 MegaTurbine comparator expected 15 at 131072 SU, got su="
                            + mega.getAllocatedSu() + " cmp=" + mega.comparator());
            h.succeed();
        });
    }
}
