package com.zet.modernindustry.gametest;

import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.IndustrialTurbineBlock;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.power.pacer.FlashExchangerBlock;
import com.zet.modernindustry.power.pacer.FlashExchangerBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineBlockEntity;
import com.zet.modernindustry.power.pacer.MegaTurbineShaftBlock;
import com.zet.modernindustry.power.pacer.ThermalAccumulatorBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModTags;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class PacerPhase2GameTests {
    private static IFluidHandler port(GameTestHelper h, BlockPos pos, Direction face) {
        return h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(pos), face);
    }

    private static FluidStack sc(int mb) {
        return new FluidStack((Fluid) ModFluids.SUPERCRITICAL_STEAM.getSource(), mb);
    }

    private static FluidStack hp(int mb) {
        return new FluidStack((Fluid) ModFluids.PRESSURIZED_STEAM.getSource(), mb);
    }

    private static FluidStack steam(int mb) {
        return new FluidStack((Fluid) ModFluids.STEAM.getSource(), mb);
    }

    private static FluidStack critSalt(int mb) {
        return new FluidStack((Fluid) ModFluids.CRITICAL_MOLTEN_SALT.getSource(), mb);
    }

    private static FluidStack hotSalt(int mb) {
        return new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), mb);
    }

    private static FluidStack coldSalt(int mb) {
        return new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), mb);
    }

    private static MegaTurbineBlockEntity buildMega(GameTestHelper h, BlockPos center, Direction front, int stages) {
        Direction right = front.getClockWise();
        Direction rear = front.getOpposite();
        for (int s = 0; s < stages; s++) {
            BlockPos hub = center.relative(rear, s);
            for (int side = -2; side <= 2; side++)
                for (int y = -2; y <= 2; y++)
                    if (Math.abs(side) == 2 || Math.abs(y) == 2)
                        h.setBlock(hub.relative(right, side).above(y), PacerBlocks.MEGA_TURBINE_CASING.get());
            if (s == 0) {
                h.setBlock(hub, PacerBlocks.MEGA_TURBINE.get().defaultBlockState()
                        .setValue(MegaTurbineBlock.FACING, front));
            } else {
                h.setBlock(hub, PacerBlocks.MEGA_TURBINE_SHAFT.get().defaultBlockState()
                        .setValue(MegaTurbineShaftBlock.AXIS, front.getAxis()));
            }
        }
        h.setBlock(center.relative(front), PacerBlocks.MEGA_TURBINE_SHAFT.get().defaultBlockState()
                .setValue(MegaTurbineShaftBlock.AXIS, front.getAxis()));
        return h.getBlockEntity(center);
    }

    @GameTest(template = "empty")
    public static void phase2FluidsBucketsAndRecipes(GameTestHelper h) {
        Fluid crit = ModFluids.CRITICAL_MOLTEN_SALT.getSource();
        Fluid press = ModFluids.PRESSURIZED_STEAM.getSource();
        for (Fluid f : List.of(crit, press)) {
            var bucket = FluidUtil.getFilledBucket(new FluidStack(f, 1000));
            h.assertTrue(!bucket.isEmpty() && bucket.is(f.getBucket()), "Missing bucket for " + f);
            var contents = FluidUtil.getFluidContained(bucket).orElse(FluidStack.EMPTY);
            h.assertTrue(contents.getFluid() == f && contents.getAmount() == 1000, "Bad bucket cap for " + f);
        }
        h.assertTrue(!crit.defaultFluidState().is(ModTags.GASES)
                && !crit.defaultFluidState().is(ModTags.TURBINE_FUELS), "Critical salt tag mismatch");
        h.assertTrue(press.defaultFluidState().is(ModTags.GASES)
                && press.defaultFluidState().is(ModTags.HIGH_PRESSURE_STEAM)
                && press.defaultFluidState().is(ModTags.TURBINE_FUELS), "Pressurized steam tag mismatch");
        h.assertTrue(!ModFluids.SUPERCRITICAL_STEAM.getSource().defaultFluidState().is(ModTags.TURBINE_FUELS)
                && !ModFluids.SPENT_STEAM.getSource().defaultFluidState().is(ModTags.TURBINE_FUELS)
                && !ModFluids.VENT_GAS.getSource().defaultFluidState().is(ModTags.TURBINE_FUELS),
                "Forbidden fluid entered turbine_fuels");

        var rm = h.getLevel().getRecipeManager();
        for (String path : List.of("flash_exchanger", "thermal_accumulator",
                "vat_cooling/critical_salt_dump", "vat_cooling/supercritical_steam_vent",
                "vat_cooling/pressurized_steam_vent")) {
            h.assertTrue(rm.byKey(ModernIndustry.asResource(path)).isPresent(), "Missing recipe " + path);
        }
        h.succeed();
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 90)
    public static void compoundMegaTurbineCascadeAndStages(GameTestHelper h) {
        BlockPos m1Pos = new BlockPos(5, 5, 5);
        BlockPos m2Pos = new BlockPos(5, 5, 11);
        BlockPos m3Pos = new BlockPos(13, 5, 10);
        BlockPos indPos = new BlockPos(13, 10, 5);

        MegaTurbineBlockEntity m1 = buildMega(h, m1Pos, Direction.NORTH, 1);
        MegaTurbineBlockEntity m2 = buildMega(h, m2Pos, Direction.NORTH, 1);
        MegaTurbineBlockEntity m3 = buildMega(h, m3Pos, Direction.NORTH, 3);
        h.setBlock(indPos, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState()
                .setValue(IndustrialTurbineBlock.FACING, Direction.NORTH));
        IndustrialTurbineBlockEntity ind = h.getBlockEntity(indPos);

        h.runAfterDelay(5, () -> {
            h.assertTrue(m1.isAssembled() && m1.getStages() == 1, "m1 stage check");
            h.assertTrue(m3.isAssembled() && m3.getStages() == 3, "m3 stage check: " + m3.getStages());
            port(h, m1Pos.above(2), Direction.UP).fill(sc(8), EXECUTE);
            port(h, m2Pos.above(2), Direction.UP).fill(hp(16), EXECUTE);
            port(h, m3Pos.above(2), Direction.UP).fill(sc(8), EXECUTE);
        });
        // Save/remove/reload m1 mid-burst on tick 7 to prove scTicks/scReserved survive chunk reload.
        h.runAfterDelay(7, () -> {
            h.assertTrue(m1.getAllocatedSu() == 262144.0f, "m1 SC full SU expected 262144, got " + m1.getAllocatedSu());
            h.assertTrue(m3.getAllocatedSu() == 524288.0f, "m3 3-stage SC SU expected 524288, got " + m3.getAllocatedSu());
            var reg = h.getLevel().registryAccess();
            var abs = h.absolutePos(m1Pos);
            var tag = m1.saveWithFullMetadata(reg);
            h.getLevel().removeBlockEntity(abs);
            h.getLevel().setBlockEntity(BlockEntity.loadStatic(abs, h.getBlockState(m1Pos), tag, reg));
        });
        h.runAfterDelay(9, () -> {
            MegaTurbineBlockEntity reloaded = h.getBlockEntity(m1Pos);
            h.assertTrue(reloaded.getAllocatedSu() == 262144.0f,
                    "Reloaded m1 dipped mid-burst: " + reloaded.getAllocatedSu());
            // Verify stage-1 exhaust is pressurized_steam and stage-2 exhaust is ordinary steam.
            var exh1 = port(h, m1Pos.below(2), Direction.DOWN).drain(8, EXECUTE);
            var exh2 = port(h, m2Pos.below(2), Direction.DOWN).drain(4, EXECUTE);
            h.assertTrue(exh1.getFluid() == ModFluids.PRESSURIZED_STEAM.getSource() && exh1.getAmount() == 8,
                    "m1 SC must exhaust pressurized_steam, got " + exh1);
            h.assertTrue(exh2.getFluid() == ModFluids.STEAM.getSource() && exh2.getAmount() == 4,
                    "m2 pressurized_steam must exhaust ordinary steam, got " + exh2);
            h.assertTrue(ind.getFluidHandler(Direction.UP).fill(exh2, EXECUTE) == 4,
                    "IndustrialTurbine rejected cascaded steam");
            h.assertTrue(ind.getFluidHandler(Direction.UP).fill(steam(16), EXECUTE) == 16,
                    "IndustrialTurbine rejected steam top-up");

            // Break one casing on m3's 3rd ring -> must drop from 3 stages to 2.
            h.setBlock(m3Pos.south(2).above(2), Blocks.AIR);
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(m3.isAssembled() && m3.getStages() == 2,
                    "Breaking ring 3 should drop m3 to 2 stages, got " + m3.getStages());
            h.assertTrue(m2.getExhaustAmount() > 0, "m2 should hold ordinary steam exhaust");
            h.assertTrue(ind.getAllocatedSu() > 0 && ind.getGeneratedSpeed() == 32,
                    "IndustrialTurbine did not run on cascaded steam");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 90)
    public static void flashExchangerPoolingThresholdAndCriticalSalt(GameTestHelper h) {
        BlockPos root = new BlockPos(4, 3, 4);
        for (int x = 0; x < 3; x++)
            for (int y = 0; y < 2; y++)
                h.setBlock(root.offset(x, y, 0), PacerBlocks.FLASH_EXCHANGER.get().defaultBlockState()
                        .setValue(FlashExchangerBlock.FACING, Direction.NORTH));
        // 7th block outside 3x2x1 footprint must stay independent.
        BlockPos extra = root.offset(3, 0, 0);
        h.setBlock(extra, PacerBlocks.FLASH_EXCHANGER.get().defaultBlockState()
                .setValue(FlashExchangerBlock.FACING, Direction.NORTH));

        FlashExchangerBlockEntity fx = h.getBlockEntity(root);
        FlashExchangerBlockEntity sat = h.getBlockEntity(root.offset(2, 1, 0));
        FlashExchangerBlockEntity sep = h.getBlockEntity(extra);

        h.runAfterDelay(4, () -> {
            h.assertTrue(fx.getPoolSize() == 6 && sat.controller() == fx.controller(),
                    "Expected 6-block FlashExchanger pool, got " + fx.getPoolSize());
            h.assertTrue(sep.getPoolSize() == 1, "7th block merged beyond 3x2x1 bound");

            // Standalone Critical Molten Salt gives 1.5x thermal multiplier: 100 -> 600 eq -> 30 mB SC steam.
            port(h, root.offset(2, 1, 0), Direction.SOUTH).fill(critSalt(100), EXECUTE);
            port(h, root.offset(0, 0, 0), Direction.WEST).fill(new FluidStack(Fluids.WATER, 100), EXECUTE);
        });
        h.runAfterDelay(28, () -> {
            h.assertTrue(fx.getColdAmount() == 100 && fx.getSteamAmount() == 30 && fx.getWaterAmount() == 70,
                    "Critical salt 1.5x SC mismatch: cold=" + fx.getColdAmount() + " out=" + fx.getSteamAmount()
                            + " water=" + fx.getWaterAmount());
            // Mode toggle refuses while non-empty, succeeds once drained.
            var player = h.makeMockPlayer(GameType.SURVIVAL);
            fx.toggleOutputMode(player);
            h.assertTrue(fx.getOutputMode() == FlashExchangerBlockEntity.OutputMode.SUPERCRITICAL_STEAM,
                    "Non-empty FlashExchanger switched mode");
            port(h, root, Direction.UP).drain(30, EXECUTE);
            fx.toggleOutputMode(player);
            h.assertTrue(fx.getOutputMode() == FlashExchangerBlockEntity.OutputMode.PRESSURIZED_STEAM,
                    "Empty FlashExchanger failed to cycle to PRESSURIZED_STEAM");
            // Feed ordinary superheated salt in PRESSURIZED mode (100 -> 400 eq / 4 = 100 mB pressurized_steam).
            port(h, root, Direction.SOUTH).fill(hotSalt(100), EXECUTE);
            port(h, root, Direction.WEST).fill(new FluidStack(Fluids.WATER, 100), EXECUTE);
        });
        h.runAfterDelay(55, () -> {
            var out = port(h, root, Direction.UP).drain(200, EXECUTE);
            h.assertTrue(out.getFluid() == ModFluids.PRESSURIZED_STEAM.getSource() && out.getAmount() == 100,
                    "Pressurized mode output mismatch: " + out);
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 90)
    public static void thermalAccumulatorMultiblockAndThresholdSwitch(GameTestHelper h) {
        BlockPos root = new BlockPos(4, 3, 4);
        for (int x = 0; x < 2; x++)
            for (int y = 0; y < 2; y++)
                for (int z = 0; z < 2; z++)
                    h.setBlock(root.offset(x, y, z), PacerBlocks.THERMAL_ACCUMULATOR.get());

        BlockPos meterPos = root.offset(2, 0, 0);
        h.setBlock(meterPos, AllBlocks.THRESHOLD_SWITCH.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        ThresholdSwitchBlockEntity sensor = h.getBlockEntity(meterPos);
        sensor.onWhenAbove = 50;
        sensor.offWhenBelow = 20;

        ThermalAccumulatorBlockEntity acc = h.getBlockEntity(root);
        h.runAfterDelay(4, () -> {
            h.assertTrue(acc.getPoolSize() == 8 && acc.getMaxHeatStore() == 480_000L
                    && acc.getSaltCapacity() == 256_000,
                    "Accumulator pool mismatch: size=" + acc.getPoolSize() + " max=" + acc.getMaxHeatStore());
            // Charge with 100 Critical Molten Salt on UP -> +150 heatStore, +100 coldSalt.
            h.assertTrue(port(h, root.offset(1, 1, 1), Direction.UP).fill(critSalt(100), EXECUTE) == 100,
                    "UP rejected critical salt");
            h.assertTrue(acc.getHeatStore() == 150L && acc.getColdSalt() == 100,
                    "Expected 150 heatStore & 100 coldSalt, got " + acc.getHeatStore() + "/" + acc.getColdSalt());
            h.assertTrue(port(h, root, Direction.DOWN).drain(100, EXECUTE).getFluid() == ModFluids.MOLTEN_SALT.getSource(),
                    "DOWN did not return cold molten_salt");

            // Fill EAST with 1000 cold salt, seed 288,000 heat (60%) -> sensor ON, reheats NORTH/SOUTH!
            var reg = h.getLevel().registryAccess();
            var tag = acc.saveWithFullMetadata(reg);
            tag.putLong("HeatStore", 288_000L);
            tag.putDouble("DecayRemainder", 0.0);
            acc.loadWithComponents(tag, reg);
            h.assertTrue(port(h, root, Direction.EAST).fill(coldSalt(1000), EXECUTE) == 1000,
                    "EAST rejected cold salt");
        });
        h.runAfterDelay(15, () -> {
            h.assertTrue(sensor.getMaxLevel() == 100 && sensor.getStockLevel() >= 58 && sensor.isPowered(),
                    "ThresholdSwitch failed to read ~60% heat: " + sensor.getStockLevel() + "/" + sensor.getMaxLevel());
            var drawn = port(h, root, Direction.NORTH).drain(1000, EXECUTE);
            h.assertTrue(drawn.getFluid() == ModFluids.SUPERHEATED_MOLTEN_SALT.getSource() && drawn.getAmount() == 1000,
                    "NORTH did not discharge 1000 reheated superheated salt: " + drawn);
            // Drop heat to 10% (48,000) -> ThresholdSwitch must turn OFF for auto-fire hysteresis.
            var reg = h.getLevel().registryAccess();
            var tag = acc.saveWithFullMetadata(reg);
            tag.putLong("HeatStore", 48_000L);
            acc.loadWithComponents(tag, reg);
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(sensor.getStockLevel() == 10 && !sensor.isPowered(),
                    "ThresholdSwitch did not clear below 20%: stock=" + sensor.getStockLevel());
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 40)
    public static void wellheadCriticalSaltFilterOnly(GameTestHelper h) {
        var c = PacerCavityGameTests.build(h, 3);
        BlockPos head = new BlockPos(10, 21, 10);
        var reg = h.getLevel().registryAccess();
        h.runAfterDelay(5, () -> {
            var tag = c.saveWithFullMetadata(reg);
            tag.putInt("Cold", 500);
            tag.putInt("Hot", 500);
            tag.putLong("MaxHeatStore", 405_000L);
            tag.putLong("HeatStore", 380_000L);
            tag.putInt("HeatTier", 4);
            c.loadWithComponents(tag, reg);
        });
        h.runAfterDelay(10, () -> {
            var flange = port(h, head, Direction.WEST);
            h.assertTrue(c.heatTier() == 4, "Expected heatTier 4, got " + c.heatTier());
            var unfilt = flange.drain(100, SIMULATE);
            var crit = flange.drain(critSalt(100), SIMULATE);
            h.assertTrue(unfilt.getFluid() == ModFluids.SUPERHEATED_MOLTEN_SALT.getSource() && unfilt.getAmount() == 100,
                    "Unfiltered wellhead drain must stay superheated_molten_salt");
            h.assertTrue(crit.getFluid() == ModFluids.CRITICAL_MOLTEN_SALT.getSource() && crit.getAmount() == 100,
                    "Filtered critical_molten_salt drain failed at tier 4");
            // Drop below Tier 4 -> filtered critical drain must return empty.
            var tag = c.saveWithFullMetadata(reg);
            tag.putLong("HeatStore", 100_000L);
            tag.putInt("HeatTier", 2);
            c.loadWithComponents(tag, reg);
        });
        h.runAfterDelay(15, () -> {
            h.assertTrue(port(h, head, Direction.WEST).drain(critSalt(100), SIMULATE).isEmpty(),
                    "Wellhead leaked critical salt below tier 4");
            h.succeed();
        });
    }

    /**
     * Regression coverage for Round 1 Phase 2 findings:
     * FlashExchanger PRESSURIZED_STEAM reload retention, pool re-root/controller-break migration,
     * ThermalAccumulator re-root/controller-break migration + combined cold+hot salt cap,
     * and console linking of FlashExchanger inside a dome for threshold gating.
     */
    @GameTest(template = "pacer_hall", timeoutTicks = 40)
    public static void phase2PoolHardeningAndReload(GameTestHelper h) {
        var reg = h.getLevel().registryAccess();
        var player = h.makeMockPlayer(GameType.SURVIVAL);

        // 1. FlashExchanger retains PRESSURIZED_STEAM across full BE remove + loadStatic reload.
        BlockPos fxPos = new BlockPos(5, 3, 4);
        h.setBlock(fxPos, PacerBlocks.FLASH_EXCHANGER.get().defaultBlockState()
                .setValue(FlashExchangerBlock.FACING, Direction.NORTH));
        FlashExchangerBlockEntity fx = h.getBlockEntity(fxPos);
        fx.toggleOutputMode(player);
        var fxTag = fx.saveWithFullMetadata(reg);
        var fxSteamTag = new net.minecraft.nbt.CompoundTag();
        fxSteamTag.put("Fluid", hp(250).save(reg));
        fxTag.put("Steam", fxSteamTag);
        var absFx = h.absolutePos(fxPos);
        h.getLevel().removeBlockEntity(absFx);
        h.getLevel().setBlockEntity(BlockEntity.loadStatic(absFx, h.getBlockState(fxPos), fxTag, reg));
        FlashExchangerBlockEntity fxReloaded = h.getBlockEntity(fxPos);
        h.assertTrue(fxReloaded.getOutputMode() == FlashExchangerBlockEntity.OutputMode.PRESSURIZED_STEAM
                && fxReloaded.getSteamAmount() == 250,
                "FlashExchanger wiped PRESSURIZED_STEAM tank on reload");

        // 2. FlashExchanger re-root (place at lower X) and controller break migrate buffers with zero loss.
        port(h, fxPos, Direction.SOUTH).fill(hotSalt(400), EXECUTE);
        BlockPos fxLower = fxPos.west();
        h.setBlock(fxLower, PacerBlocks.FLASH_EXCHANGER.get().defaultBlockState()
                .setValue(FlashExchangerBlock.FACING, Direction.NORTH));
        FlashExchangerBlockEntity fxNew = h.getBlockEntity(fxLower);
        h.assertTrue(fxNew.getPoolSize() == 2 && fxNew.getHotAmount() == 400 && fxNew.getSteamAmount() == 250,
                "FlashExchanger re-root lost fluid: pool=" + fxNew.getPoolSize()
                        + " hot=" + fxNew.getHotAmount() + " steam=" + fxNew.getSteamAmount());
        h.setBlock(fxLower, Blocks.AIR); // Break new root -> buffers transfer back to fxPos!
        FlashExchangerBlockEntity fxSurv = h.getBlockEntity(fxPos);
        h.assertTrue(fxSurv.getPoolSize() == 1 && fxSurv.getHotAmount() == 400 && fxSurv.getSteamAmount() == 250,
                "FlashExchanger controller break lost fluid: hot=" + fxSurv.getHotAmount()
                        + " steam=" + fxSurv.getSteamAmount());

        // 3. ThermalAccumulator re-root, controller break, and combined cold+hot salt cap.
        BlockPos accPos = new BlockPos(5, 3, 9);
        h.setBlock(accPos, PacerBlocks.THERMAL_ACCUMULATOR.get());
        ThermalAccumulatorBlockEntity acc = h.getBlockEntity(accPos);
        var accTag = acc.saveWithFullMetadata(reg);
        accTag.putLong("HeatStore", 20_000L);
        accTag.putInt("ColdSalt", 10_000);
        accTag.putInt("HotSalt", 22_000); // Total == 32,000 == 1-block saltCap!
        acc.loadWithComponents(accTag, reg);
        h.assertTrue(port(h, accPos, Direction.EAST).fill(coldSalt(500), EXECUTE) == 0,
                "ThermalAccumulator allowed coldSalt+hotSalt above saltCapacity");
        BlockPos accLower = accPos.west();
        h.setBlock(accLower, PacerBlocks.THERMAL_ACCUMULATOR.get());
        ThermalAccumulatorBlockEntity accNew = h.getBlockEntity(accLower);
        h.assertTrue(accNew.getPoolSize() == 2 && accNew.getHeatStore() == 20_000L
                && accNew.getColdSalt() == 10_000 && accNew.getHotSalt() == 22_000,
                "ThermalAccumulator re-root lost heat/salt: heat=" + accNew.getHeatStore()
                        + " cold=" + accNew.getColdSalt() + " hot=" + accNew.getHotSalt());
        h.setBlock(accLower, Blocks.AIR); // Break root -> transfers back to accPos!
        ThermalAccumulatorBlockEntity accSurv = h.getBlockEntity(accPos);
        h.assertTrue(accSurv.getPoolSize() == 1 && accSurv.getHeatStore() == 20_000L
                && accSurv.getColdSalt() == 10_000 && accSurv.getHotSalt() == 22_000,
                "ThermalAccumulator controller break lost heat/salt");

        // 4. Console dome linking includes FlashExchanger and enforces minHeatPercent pause.
        PacerCavityGameTests.build(h, 3);
        BlockPos hxReplace = new BlockPos(10, 21, 10).east(3);
        h.setBlock(hxReplace, PacerBlocks.FLASH_EXCHANGER.get().defaultBlockState()
                .setValue(FlashExchangerBlock.FACING, Direction.NORTH));
        FlashExchangerBlockEntity linkedFx = h.getBlockEntity(hxReplace);
        port(h, hxReplace, Direction.SOUTH).fill(hotSalt(200), EXECUTE);
        port(h, hxReplace, Direction.WEST).fill(new FluidStack(Fluids.WATER, 200), EXECUTE);
        h.runAfterDelay(25, () -> {
            h.assertTrue(linkedFx.isPausedThreshold(),
                    "FlashExchanger inside cold dome (0% heat) was not linked/paused by console");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 40)
    public static void schematicPoolAutoFormsWithoutController(GameTestHelper h) {
        var reg = h.getLevel().registryAccess();
        BlockPos fxRoot = new BlockPos(4, 3, 4);
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 2; y++) {
                BlockPos p = fxRoot.offset(x, y, 0);
                h.setBlock(p, PacerBlocks.FLASH_EXCHANGER.get().defaultBlockState()
                        .setValue(FlashExchangerBlock.FACING, Direction.NORTH));
                FlashExchangerBlockEntity be = h.getBlockEntity(p);
                var tag = be.saveWithFullMetadata(reg);
                tag.remove("Controller");
                tag.putInt("PoolSize", 1);
                tag.putString("OutputMode", "PRESSURIZED_STEAM");
                be.loadWithComponents(tag, reg);
            }
        }
        BlockPos accRoot = new BlockPos(10, 3, 4);
        for (int x = 0; x < 2; x++) {
            for (int y = 0; y < 2; y++) {
                for (int z = 0; z < 2; z++) {
                    BlockPos p = accRoot.offset(x, y, z);
                    h.setBlock(p, PacerBlocks.THERMAL_ACCUMULATOR.get());
                    ThermalAccumulatorBlockEntity be = h.getBlockEntity(p);
                    var tag = be.saveWithFullMetadata(reg);
                    tag.remove("Controller");
                    tag.putInt("PoolSize", 1);
                    be.loadWithComponents(tag, reg);
                }
            }
        }
        h.runAfterDelay(10, () -> {
            FlashExchangerBlockEntity fx = h.getBlockEntity(fxRoot);
            ThermalAccumulatorBlockEntity acc = h.getBlockEntity(accRoot);
            h.assertTrue(fx.getPoolSize() == 6
                    && fx.getOutputMode() == FlashExchangerBlockEntity.OutputMode.PRESSURIZED_STEAM,
                    "Schematic FlashExchanger failed to auto-form: p=" + fx.getPoolSize() + " mode=" + fx.getOutputMode());
            h.assertTrue(acc.getPoolSize() == 8,
                    "Schematic ThermalAccumulator failed to auto-form: p=" + acc.getPoolSize());
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 80)
    public static void flashRateScalesWithEveryTube(GameTestHelper h) {
        BlockPos first = new BlockPos(4, 3, 4);
        for (int n = 1; n <= 6; n++) {
            BlockPos root = first.south((n - 1) * 3);
            for (int i = 0; i < n; i++)
                h.setBlock(root.offset(i % 3, i / 3, 0), PacerBlocks.FLASH_EXCHANGER.get());
        }
        h.runAfterDelay(5, () -> {
            for (int n = 1; n <= 6; n++) {
                BlockPos root = first.south((n - 1) * 3);
                var input = port(h, root, Direction.SOUTH);
                h.assertTrue(input.getTankCapacity(0) == 32_000 * n
                        && input.fill(critSalt(200_000), SIMULATE) == 32_000 * n, "Capacity for " + n);
                input.fill(critSalt(12_000), EXECUTE);
                port(h, root, Direction.WEST).fill(new FluidStack(Fluids.WATER, 10_000), EXECUTE);
            }
        });
        h.runAfterDelay(25, () -> {
            for (int n = 1; n <= 6; n++) {
                FlashExchangerBlockEntity be = h.getBlockEntity(first.south((n - 1) * 3));
                h.assertTrue(be.getColdAmount() == n * 400 && be.getSteamAmount() == n * 120
                        && be.getSteamRate() == n * 120,
                        n + " tubes after 20 ticks produced " + be.getColdAmount() + " cold salt");
            }
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 60)
    public static void flashDrainedRerootAndOfflineOwner(GameTestHelper h) {
        var pos = new BlockPos(6, 3, 6);
        var reg = h.getLevel().registryAccess();
        var owner = h.absolutePos(pos).east(100_000);
        h.setBlock(pos, PacerBlocks.FLASH_EXCHANGER.get());
        FlashExchangerBlockEntity be = h.getBlockEntity(pos);
        be.toggleOutputMode(h.makeMockPlayer(GameType.SURVIVAL));
        var tag = be.saveWithFullMetadata(reg);
        tag.putLong("Owner", owner.asLong());
        tag.putInt("Work", 650);
        tag.putInt("OutCarry", 2);
        be.loadWithComponents(tag, reg);
        h.setBlock(pos.west(), PacerBlocks.FLASH_EXCHANGER.get());
        var root = be.controller();
        var saved = root.saveWithFullMetadata(reg);
        h.assertTrue(root.getOutputMode() == FlashExchangerBlockEntity.OutputMode.PRESSURIZED_STEAM
                && saved.getInt("Work") == 650 && saved.getInt("OutCarry") == 2
                && saved.getLong("Owner") == owner.asLong(), "Drained re-root reset a lock or fractional credit");
        port(h, pos, Direction.SOUTH).fill(hotSalt(60_000), EXECUTE);
        port(h, pos, Direction.WEST).fill(new FluidStack(Fluids.WATER, 8000), EXECUTE);
        h.setBlock(pos.west(), Blocks.AIR);
        var input = port(h, pos, Direction.SOUTH);
        h.assertTrue(input.getTankCapacity(0) == 32_000 && input.fill(hotSalt(500), EXECUTE) == 0
                && be.getHotAmount() == 60_000, "Shrink must preserve excess with new fills blocked");
        be.loadWithComponents(be.saveWithFullMetadata(reg), reg);
        var other = pos.south(4);
        h.setBlock(other, PacerBlocks.FLASH_EXCHANGER.get());
        FlashExchangerBlockEntity exempt = h.getBlockEntity(other);
        var tag2 = exempt.saveWithFullMetadata(reg);
        tag2.putLong("Owner", owner.asLong());
        exempt.loadWithComponents(tag2, reg);
        port(h, other, Direction.SOUTH).fill(critSalt(100), EXECUTE);
        port(h, other, Direction.WEST).fill(new FluidStack(Fluids.WATER, 100), EXECUTE);
        h.runAfterDelay(15, () -> {
            h.assertTrue(be.getHotAmount() == 60_000 && be.isPausedThreshold() && !h.getLevel().isLoaded(owner),
                    "Unavailable console must not be bypassed or force loaded");
            h.assertTrue(exempt.getSteamAmount() == 30, "Critical salt exemption lost");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 80)
    public static void accumulatorSpendsOnlyOnDemand(GameTestHelper h) {
        var pos = new BlockPos(6, 3, 6);
        h.setBlock(pos, PacerBlocks.THERMAL_ACCUMULATOR.get());
        ThermalAccumulatorBlockEntity be = h.getBlockEntity(pos);
        var charge = port(h, pos, Direction.UP);
        charge.fill(critSalt(501), EXECUTE);
        var reg = h.getLevel().registryAccess();
        be.loadWithComponents(be.saveWithFullMetadata(reg), reg);
        charge.fill(critSalt(499), EXECUTE);
        h.runAfterDelay(20, () -> {
            var out = port(h, pos, Direction.NORTH);
            h.assertTrue(out.drain(500, SIMULATE).getAmount() == 200 && be.getHeatStore() == 1500
                    && be.getColdSalt() == 1000 && be.getHotSalt() == 0, "Passive or simulated conversion");
            h.assertTrue(out.drain(125, EXECUTE).getAmount() == 125
                    && port(h, pos, Direction.SOUTH).drain(200, EXECUTE).getAmount() == 75
                    && be.getHeatStore() == 1300 && be.getColdSalt() == 800, "Outlets must share a tick budget");
            h.assertTrue(port(h, pos, Direction.DOWN).drain(300, EXECUTE).getAmount() == 300, "Cold return blocked");
        });
        h.runAfterDelay(22, () -> {
            var tag = be.saveWithFullMetadata(reg);
            tag.putInt("HotSalt", 70);
            be.loadWithComponents(tag, reg);
            h.assertTrue(port(h, pos, Direction.NORTH).drain(270, EXECUTE).getAmount() == 270
                    && be.getHeatStore() == 1100 && be.getColdSalt() == 300, "Recharged legacy hot salt twice");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 40)
    public static void flashSplitAndConflictingModes(GameTestHelper h) {
        BlockPos a = new BlockPos(4, 3, 5);
        BlockPos b = a.east(2);
        var block = PacerBlocks.FLASH_EXCHANGER.get();
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        h.setBlock(a, block);
        h.setBlock(b, block);
        FlashExchangerBlockEntity left = h.getBlockEntity(a);
        FlashExchangerBlockEntity right = h.getBlockEntity(b);
        left.toggleOutputMode(player);
        right.toggleOutputMode(player);
        right.toggleOutputMode(player);
        port(h, a, Direction.SOUTH).fill(hotSalt(900), EXECUTE);
        port(h, b, Direction.SOUTH).fill(hotSalt(700), EXECUTE);
        h.setBlock(a.east(), block);
        h.assertTrue(left.controller() != right.controller() && left.getHotAmount() == 900
                && right.getHotAmount() == 700, "Conflicting modes merged");
        h.setBlock(a.east(), Blocks.AIR);
        left.toggleOutputMode(player);
        h.setBlock(a.east(), block);
        h.assertTrue(left.getPoolSize() == 3 && right.getHotAmount() == 1600, "Compatible merge lost inventory");
        h.setBlock(a.east(), Blocks.AIR);
        h.assertTrue(left.getPoolSize() == 1 && right.getPoolSize() == 1
                && left.getHotAmount() + right.getHotAmount() == 1600
                && left.getOutputMode() == right.getOutputMode(), "Split duplicated inventory or reset mode");
        h.succeed();
    }
}
