package com.zet.modernindustry.datagen;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.GasScrubberBlock;
import com.zet.modernindustry.power.pacer.HeatExchangerBlock;
import com.zet.modernindustry.power.pacer.MegaTurbineBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlock;
import com.zet.modernindustry.power.pacer.PacerNozzleBlock;
import com.zet.modernindustry.power.pacer.PacerPartBlock;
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
        hull(PacerBlocks.CAVITY_LINER.get(), "cavity_liner");
        hull(PacerBlocks.ARMORED_VIEWPORT.get(), "armored_viewport");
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
                "pacer_charge_high_yield", "scrubber_fan", "mega_turbine_shroud", "mega_turbine_rotor", "mega_manifold" })
            provider.foundry(part);
    }

    private ModelFile panel(String name) {
        return provider.models().cubeAll(name, ModernIndustry.asResource("block/" + name))
                .renderType("minecraft:cutout");
    }

    private void hull(Block block, String name) {
        var raw = panel(name);
        var locked = panel(name + "_assembled");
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
