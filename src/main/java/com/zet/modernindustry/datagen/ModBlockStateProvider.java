package com.zet.modernindustry.datagen;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.power.FuelBurnerBlock;
import com.zet.modernindustry.power.FuelEngineBlock;
import com.zet.modernindustry.power.IndustrialTurbineBlock;
import com.zet.modernindustry.power.ReactionVatBlock;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;

import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Blockstates, overhead Create actor silhouettes, building-set models and
 * partial models (all elements stay strictly inside valid [-16..32] bounds;
 * long extensions like chains/electrodes/spindles are tiled in the renderer).
 */
public class ModBlockStateProvider extends BlockStateProvider {

    public ModBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, ModernIndustry.MODID, existingFileHelper);
    }

    private ResourceLocation texture(String name) {
        return modLoc("block/" + name);
    }

    @Override
    protected void registerStatesAndModels() {
        registerMachines();
        registerMachinePartials();
        registerPowerSystem();
        EngineCylinderModels.generate(this, foundry("engine_cylinder"));
        foundry("engine_mount");
        foundry("engine_piston");
        new PacerModels(this).generate();
        registerFluidBlocksAndBuckets();
        registerExtraItems();
    }

    // --------------------------------------------------------------------
    // Overhead Create Contraption Actors (north = viewing front, X = shaft)
    // --------------------------------------------------------------------

    private void registerMachines() {
        registerMachineBlock(ModBlocks.HYDRAULIC_PRESS.get(), foundry("hydraulic_press"));
        registerMachineBlock(ModBlocks.ELECTROLYZER.get(), foundry("electrolyzer"));
        registerMachineBlock(ModBlocks.ELECTROREFINING_CELL.get(), foundry("electrorefining_cell"));
        registerMachineBlock(ModBlocks.CENTRIFUGE.get(), foundry("centrifuge"));
        registerMachineBlock(ModBlocks.PRECISION_ASSEMBLER.get(), foundry("precision_assembler"));
    }

    private void registerMachineBlock(Block block, ModelFile model) {
        getVariantBuilder(block).forAllStates(state -> {
            Direction facing = state.getValue(IndustrialMachineBlock.FACING);
            int y = switch (facing) {
                case NORTH -> 0;
                case EAST -> 90;
                case SOUTH -> 180;
                case WEST -> 270;
                default -> 0;
            };
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(y)
                    .build();
        });
        simpleBlockItem(block, model);
    }

    private static void box(ModelBuilder<?> b, float x1, float y1, float z1, float x2, float y2, float z2, String tex) {
        b.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((dir, face) -> face.texture("#" + tex))
                .end();
    }

    ModelBuilder<?> foundry(String name) {
        var model = models().withExistingParent(name, mcLoc("block/block"))
                .renderType("minecraft:cutout")
                .texture("particle", texture("machine_iron"));
        FoundryModels.build(name, model);
        return model;
    }

    ModelBuilder<?> foundryV2(String name) {
        var model = models().withExistingParent(name, mcLoc("block/block"))
                .renderType("minecraft:cutout")
                .texture("particle", texture("machine_iron"));
        PacerV2Models.build(name, model);
        return model;
    }

    private void registerMachinePartials() {
        foundry("hydraulic_press_head");
        foundry("vertical_piston_shaft");
        foundry("hoist_chain");
        foundry("electrorefining_cell_electrodes");
        foundry("electrolyzer_electrodes");
        foundry("centrifuge_drum");
        foundry("precision_assembler_arm");
        foundry("precision_assembler_screw");
        foundry("precision_assembler_spindle");
        foundry("precision_assembler_jaw");
        foundry("precision_assembler_jig");
        ModelBuilder<?> bubbles = partial("electrolyzer_bubbles", texture("electrolyzer_bubble"))
                .texture("bubble", texture("electrolyzer_bubble"));
        box(bubbles, 4.4f, 1.0f, 6.0f, 5.8f, 2.4f, 7.4f, "bubble");
        box(bubbles, 9.8f, 3.0f, 6.4f, 11.2f, 4.4f, 7.8f, "bubble");
        box(bubbles, 7.2f, 2.0f, 7.6f, 8.4f, 3.2f, 8.8f, "bubble");
    }

    private ModelBuilder<?> partial(String name, ResourceLocation particle) {
        return models().withExistingParent(name, mcLoc("block/block"))
                .texture("particle", particle);
    }

    // --------------------------------------------------------------------
    // Liquid-Fueled Power System: Reaction Vat, Industrial Turbine, Fuel Engine
    // --------------------------------------------------------------------

    private void registerPowerSystem() {
        // Reaction Vat: open-topped multiblock pool with riveted floor + conditional N/S/E/W walls.
        var vatFloor = foundry("reaction_vat_floor");
        var vatWallNorth = foundry("reaction_vat_wall_north");
        getMultipartBuilder(ModBlocks.REACTION_VAT.get())
                .part().modelFile(vatFloor).addModel().end()
                .part().modelFile(vatWallNorth).addModel().condition(ReactionVatBlock.NORTH, true).end()
                .part().modelFile(vatWallNorth).rotationY(90).addModel().condition(ReactionVatBlock.EAST, true).end()
                .part().modelFile(vatWallNorth).rotationY(180).addModel().condition(ReactionVatBlock.SOUTH, true).end()
                .part().modelFile(vatWallNorth).rotationY(270).addModel().condition(ReactionVatBlock.WEST, true).end();

        simpleBlockItem(ModBlocks.REACTION_VAT.get(), foundry("reaction_vat_item"));
        var turbine = foundry("industrial_turbine");
        getVariantBuilder(ModBlocks.INDUSTRIAL_TURBINE.get()).forAllStates(state -> {
            Direction facing = state.getValue(IndustrialTurbineBlock.FACING);
            int y = switch (facing) {
                case NORTH -> 0;
                case EAST -> 90;
                case SOUTH -> 180;
                case WEST -> 270;
                default -> 0;
            };
            return ConfiguredModel.builder().modelFile(turbine).rotationY(y).build();
        });
        simpleBlockItem(ModBlocks.INDUSTRIAL_TURBINE.get(), turbine);

        foundry("turbine_rotor");
        var engine = foundry("fuel_engine");
        getVariantBuilder(ModBlocks.FUEL_ENGINE.get()).forAllStates(state -> {
            Direction facing = state.getValue(FuelEngineBlock.FACING);
            int y = switch (facing) {
                case NORTH -> 0;
                case EAST -> 90;
                case SOUTH -> 180;
                case WEST -> 270;
                default -> 0;
            };
            return ConfiguredModel.builder().modelFile(engine).rotationY(y).build();
        });
        simpleBlockItem(ModBlocks.FUEL_ENGINE.get(), engine);

        foundry("fuel_engine_flywheel");
        for (String colour : new String[] {"off", "green", "amber", "blue"})
            foundry("status_bezel_" + colour);
        ModelFile burnerItem = null;
        for (FuelBurnerBlock.BurnerHeat tier : FuelBurnerBlock.BurnerHeat.values()) {
            var bm = foundry("fuel_burner_" + tier.getSerializedName());
            if (tier == FuelBurnerBlock.BurnerHeat.KINDLED)
                burnerItem = bm;
        }
        getVariantBuilder(ModBlocks.FUEL_BURNER.get()).forAllStates(state -> {
            String key = FuelBurnerBlock.BurnerHeat.from(state.getValue(FuelBurnerBlock.HEAT_LEVEL)).getSerializedName();
            return ConfiguredModel.builder()
                    .modelFile(models().getExistingFile(modLoc("block/fuel_burner_" + key)))
                    .build();
        });
        simpleBlockItem(ModBlocks.FUEL_BURNER.get(), burnerItem);
    }

    private void registerFluidBlocksAndBuckets() {
        fluidBlockAndBucket(ModFluids.CAUSTIC_SOLUTION.getSource().defaultFluidState().createLegacyBlock().getBlock(),
                "caustic_solution");
        fluidBlockAndBucket(ModFluids.COPPER_SULFATE_SOLUTION.getSource().defaultFluidState().createLegacyBlock().getBlock(),
                "copper_sulfate_solution");
        fluidBlockAndBucket(ModFluids.VOLATILE_ELECTROLYTE.getSource().defaultFluidState().createLegacyBlock().getBlock(),
                "volatile_electrolyte");
        fluidBlockAndBucket(ModFluids.SYNTHETIC_FUEL.getSource().defaultFluidState().createLegacyBlock().getBlock(),
                "synthetic_fuel");
        fluidBlockAndBucket(ModFluids.MOLTEN_SALT.getSource().defaultFluidState().createLegacyBlock().getBlock(),
                "molten_salt");
        fluidBlockAndBucket(ModFluids.SUPERHEATED_MOLTEN_SALT.getSource().defaultFluidState().createLegacyBlock().getBlock(),
                "superheated_molten_salt");
        fluidBlockAndBucket(ModFluids.CRITICAL_MOLTEN_SALT.getSource().defaultFluidState().createLegacyBlock().getBlock(),
                "critical_molten_salt");
        fluidBlockAndBucket(ModFluids.HEAVY_WATER.getSource().defaultFluidState().createLegacyBlock().getBlock(),
                "heavy_water");
        // Virtual gas buckets (no world block)
        for (String gas : new String[] { "hydrogen", "oxygen", "chlorine", "steam", "spent_steam",
                "pressurized_steam", "supercritical_steam", "helium_3", "vent_gas" }) {
            itemModels().basicItem(modLoc(gas + "_bucket"));
        }
    }

    private void fluidBlockAndBucket(Block fluidBlock, String name) {
        ModelFile fluidModel = models().getBuilder("block/" + name)
                .texture("particle", modLoc("fluid/" + name + "_still"));
        simpleBlock(fluidBlock, fluidModel);
        itemModels().basicItem(modLoc(name + "_bucket"));
    }

    private void registerExtraItems() {
        for (String item : new String[] { "fuel_canister", "standard_pulse_charge", "incomplete_pulse_charge",
                "high_yield_fusion_capsule", "incomplete_fusion_capsule",
                "catalytic_fusion_capsule", "incomplete_catalytic_capsule",
                "irradiated_salt", "irradiated_ash", "fused_salt_crystal", "salt_dome_probe" })
            itemModels().basicItem(modLoc(item));
    }
}
