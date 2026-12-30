package com.zet.modernindustry.datagen;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.BoreholeCasingBlock;
import com.zet.modernindustry.power.pacer.CavityDissolverBlock;
import com.zet.modernindustry.power.pacer.FlashExchangerBlock;
import com.zet.modernindustry.power.pacer.GasScrubberBlock;
import com.zet.modernindustry.power.pacer.HeatExchangerBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlock;
import com.zet.modernindustry.power.pacer.PacerNozzleBlock;
import com.zet.modernindustry.power.pacer.PacerPartBlock;
import com.zet.modernindustry.power.pacer.PressureReliefValveBlock;
import com.zet.modernindustry.power.pacer.WellheadFlangeBlock;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/** The shell is tiled. Only the service ports and power equipment need geometry. */
final class PacerModels {
    private final ModBlockStateProvider provider;

    PacerModels(ModBlockStateProvider provider) {
        this.provider = provider;
    }

    void generate() {
        provider.simpleBlockWithItem(PacerBlocks.ROCK_SALT.get(), panel("rock_salt"));
        hull(PacerBlocks.CAVITY_LINER.get(), "cavity_liner", true);
        hull(PacerBlocks.ARMORED_VIEWPORT.get(), "armored_viewport", false);
        provider.simpleBlockWithItem(PacerBlocks.DROP_BREECH.get(), provider.foundry("drop_breech"));
        provider.simpleBlockWithItem(PacerBlocks.SUMP_DRAIN.get(), provider.foundry("sump_drain"));
        provider.simpleBlockWithItem(PacerBlocks.BLAST_VALVE.get(), provider.foundry("blast_valve"));
        directional(PacerBlocks.SPRAY_NOZZLE.get(), "spray_nozzle", PacerNozzleBlock.FACING);
        directional(PacerBlocks.PACER_CONSOLE.get(), "pacer_console", PacerConsoleBlock.FACING);
        directional(PacerBlocks.HEAT_EXCHANGER.get(), "heat_exchanger", HeatExchangerBlock.FACING);
        directional(PacerBlocks.GAS_SCRUBBER.get(), "gas_scrubber", GasScrubberBlock.FACING);
        directional(PacerBlocks.MEGA_TURBINE.get(), "mega_turbine", MegaTurbineBlock.FACING);
        provider.simpleBlockWithItem(PacerBlocks.MEGA_TURBINE_CASING.get(), panel("mega_turbine_casing"));
        var shaft = PacerBlocks.MEGA_TURBINE_SHAFT.get();
        var shaftModel = provider.foundry("mega_turbine_shaft");
        var shaftEmpty = provider.models().getBuilder("mega_turbine_shaft_empty");
        provider.getVariantBuilder(shaft).forAllStates(s -> ConfiguredModel.builder().modelFile(shaftEmpty).build());
        provider.simpleBlockItem(shaft, shaftModel);
        for (String part : new String[] { "drop_breech_hatch", "blast_valve_gate", "pacer_charge_standard",
                "pacer_charge_high_yield", "scrubber_fan", "mega_turbine_shroud", "mega_turbine_rotor",
                "mega_manifold" })
            provider.foundry(part);

        ThermalModels.catalyticCharge(provider);

        // v2.0 Real Salt-Dome hardware (standalone PacerV2Models atlas; preserves custom 5x5x1 Mega Turbine).
        provider.foundryV2("cavity_dissolver_drill");
        provider.foundryV2("pressure_relief_poppet");
        var bhSolid = provider.foundryV2("borehole_casing");
        var bhSolidAsm = provider.foundryV2("borehole_casing_assembled");
        var bhWin = provider.foundryV2("borehole_casing_windowed");
        var bhWinAsm = provider.foundryV2("borehole_casing_windowed_assembled");
        var casing = provider.getMultipartBuilder(PacerBlocks.BOREHOLE_CASING.get());
        for (boolean window : new boolean[]{false, true}) {
            for (boolean locked : new boolean[]{false, true}) {
                ModelFile base = window ? (locked ? bhWinAsm : bhWin) : (locked ? bhSolidAsm : bhSolid);
                casing.part().modelFile(base).addModel().condition(BoreholeCasingBlock.WINDOWED, window)
                        .condition(BoreholeCasingBlock.ASSEMBLED, locked).end();
            }
        }
        // The ring already synchronizes its heat tier. No per-frame scan or extra packets.
        for (int heat = 0; heat <= 4; heat++)
            casing.part().modelFile(ThermalModels.indicator(provider, heat)).addModel()
                    .condition(BoreholeCasingBlock.ASSEMBLED, true)
                    .condition(BoreholeCasingBlock.HEAT_LEVEL, heat).end();
        provider.simpleBlockItem(PacerBlocks.BOREHOLE_CASING.get(), bhSolid);

        var wh = provider.foundryV2("wellhead_flange");
        var whAsm = provider.foundryV2("wellhead_flange_assembled");
        provider.getVariantBuilder(PacerBlocks.WELLHEAD_FLANGE.get()).forAllStates(s -> ConfiguredModel.builder()
                .modelFile(s.getValue(WellheadFlangeBlock.ASSEMBLED) ? whAsm : wh).build());
        provider.simpleBlockItem(PacerBlocks.WELLHEAD_FLANGE.get(), wh);

        var dissolver = provider.foundryV2("cavity_dissolver");
        provider.getVariantBuilder(PacerBlocks.CAVITY_DISSOLVER.get()).forAllStates(s -> {
            int y = s.getValue(CavityDissolverBlock.HORIZONTAL_AXIS) == Direction.Axis.Z ? 90 : 0;
            return ConfiguredModel.builder().modelFile(dissolver).rotationY(y).build();
        });
        provider.simpleBlockItem(PacerBlocks.CAVITY_DISSOLVER.get(), dissolver);

        var rv = provider.foundryV2("pressure_relief_valve");
        var rvVent = provider.foundryV2("pressure_relief_valve_venting");
        provider.getVariantBuilder(PacerBlocks.PRESSURE_RELIEF_VALVE.get()).forAllStates(s -> ConfiguredModel.builder()
                .modelFile(s.getValue(PressureReliefValveBlock.VENTING) ? rvVent : rv)
                .rotationY(((int) s.getValue(PressureReliefValveBlock.FACING).toYRot() + 180) % 360).build());
        provider.simpleBlockItem(PacerBlocks.PRESSURE_RELIEF_VALVE.get(), rv);

        // PACER 2.1 Phase 2: Flash Heat Exchanger & Thermal Accumulator.
        var flash = ThermalModels.build(provider, "flash_exchanger", false);
        provider.getVariantBuilder(PacerBlocks.FLASH_EXCHANGER.get()).forAllStates(s -> ConfiguredModel.builder()
                .modelFile(flash).uvLock(true)
                .rotationY(((int) s.getValue(FlashExchangerBlock.FACING).toYRot() + 180) % 360).build());
        provider.simpleBlockItem(PacerBlocks.FLASH_EXCHANGER.get(), flash);

        var accum = ThermalModels.build(provider, "thermal_accumulator", true);
        provider.simpleBlockWithItem(PacerBlocks.THERMAL_ACCUMULATOR.get(), accum);
    }

    private ModelFile panel(String name) {
        return provider.models().cubeAll(name, ModernIndustry.asResource("block/" + name))
                .renderType("minecraft:cutout");
    }

    private ModelFile panelSolid(String name) {
        return provider.models().cubeAll(name, ModernIndustry.asResource("block/" + name))
                .renderType("minecraft:solid");
    }

    private void hull(Block block, String name, boolean solid) {
        var raw = solid ? panelSolid(name) : panel(name);
        var locked = solid ? panelSolid(name + "_assembled") : panel(name + "_assembled");
        provider.getVariantBuilder(block).forAllStates(s -> ConfiguredModel.builder()
                .modelFile(s.getValue(PacerPartBlock.ASSEMBLED) ? locked : raw).build());
        provider.simpleBlockItem(block, raw);
    }

    private void directional(Block block, String name, Property<Direction> facing) {
        var model = provider.foundry(name);
        provider.getVariantBuilder(block).forAllStates(s -> ConfiguredModel.builder()
                .modelFile(model).rotationY(((int) s.getValue(facing).toYRot() + 180) % 360).build());
        provider.simpleBlockItem(block, model);
    }
}
