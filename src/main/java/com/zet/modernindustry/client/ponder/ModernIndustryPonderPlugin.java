package com.zet.modernindustry.client.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.datagen.PacerStories;

import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * Registers machine lessons and shared PACER assembly guides.
 */
public class ModernIndustryPonderPlugin implements PonderPlugin {

    @Override
    public String getModId() {
        return ModernIndustry.MODID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        // Dedicated component mini-scenes come FIRST on blocks with standalone mechanics.
        helper.addStoryBoard(
                ModernIndustry.asResource("cavity_dissolver"),
                PacerStories.DISSOLVER.id,
                CavityDissolverPonderScene::program,
                AllCreatePonderTags.KINETIC_APPLIANCES,
                AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("drop_breech"),
                PacerStories.BREECH.id,
                DropBreechPonderScene::program,
                AllCreatePonderTags.REDSTONE,
                AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("pressure_relief_valve"),
                PacerStories.RELIEF.id,
                PressureReliefValvePonderScene::program,
                AllCreatePonderTags.FLUIDS);
        helper.forComponents(java.util.stream.Stream.of("flash_exchanger", "critical_molten_salt_bucket",
                "pressurized_steam_bucket").map(ModernIndustry::asResource).toList())
                .addStoryBoard(PacerStories.FLASH.id, FlashExchangerPonderScene::program, AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("thermal_accumulator"),
                PacerStories.ACCUMULATOR.id,
                ThermalAccumulatorPonderScene::program,
                AllCreatePonderTags.FLUIDS,
                AllCreatePonderTags.REDSTONE);
        helper.forComponents(java.util.stream.Stream.of("sump_drain", "irradiated_salt", "irradiated_ash",
                "fused_salt_crystal", "helium_3_bucket", "heavy_water_bucket", "catalytic_fusion_capsule")
                .map(ModernIndustry::asResource).toList())
                .addStoryBoard(PacerStories.BYPRODUCTS.id, PacerByproductsPonderScene::program, AllCreatePonderTags.FLUIDS);

        helper.forComponents(java.util.stream.Stream.of("salt_dome_probe", "cavity_dissolver", "borehole_casing",
                "wellhead_flange", "rock_salt", "cavity_liner", "armored_viewport",
                "spray_nozzle", "sump_drain", "blast_valve", "pacer_console", "standard_pulse_charge",
                "high_yield_fusion_capsule", "molten_salt_bucket").map(ModernIndustry::asResource).toList())
                .addStoryBoard(PacerStories.CAVITY.id, PacerCavityPonderScene::program, AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("heat_exchanger"),
                PacerStories.POWER.id,
                PacerPowerPonderScene::program,
                AllCreatePonderTags.FLUIDS);
        helper.forComponents(java.util.stream.Stream.of("wellhead_flange", "borehole_casing", "pressure_relief_valve",
                "pacer_console", "gas_scrubber", "drop_breech", "blast_valve", "heat_exchanger",
                "cavity_liner", "armored_viewport", "standard_pulse_charge")
                .map(ModernIndustry::asResource).toList())
                .addStoryBoard(PacerStories.DOME.id, PacerDomePonderScene::program, AllCreatePonderTags.FLUIDS);
        helper.forComponents(java.util.stream.Stream.of("gas_scrubber", "pacer_console", "blast_valve",
                "wellhead_flange", "reaction_vat", "spent_steam_bucket", "industrial_turbine",
                "superheated_molten_salt_bucket", "supercritical_steam_bucket", "vent_gas_bucket").map(ModernIndustry::asResource).toList())
                .addStoryBoard(PacerStories.POWER.id, PacerPowerPonderScene::program, AllCreatePonderTags.FLUIDS);
        helper.forComponents(java.util.stream.Stream.of("pacer_console", "gas_scrubber", "blast_valve", "drop_breech")
                .map(ModernIndustry::asResource).toList())
                .addStoryBoard(PacerStories.MANUAL.id, PacerManualPonderScene::program,
                        AllCreatePonderTags.REDSTONE, AllCreatePonderTags.FLUIDS);
        helper.forComponents(java.util.stream.Stream.of("mega_turbine", "mega_turbine_shaft", "mega_turbine_casing",
                "heat_exchanger", "supercritical_steam_bucket").map(ModernIndustry::asResource).toList())
                .addStoryBoard(PacerStories.MEGA.id, PacerMegaPonderScene::program, AllCreatePonderTags.KINETIC_SOURCES);
        helper.addStoryBoard(
                ModernIndustry.asResource("electrolyzer"),
                "electrolyzer",
                ElectrolyzerPonderScene::program,
                AllCreatePonderTags.KINETIC_APPLIANCES,
                AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("electrorefining_cell"),
                "electrorefining_cell",
                ElectrorefiningCellPonderScene::program,
                AllCreatePonderTags.KINETIC_APPLIANCES,
                AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("hydraulic_press"),
                "hydraulic_press",
                HydraulicPressPonderScene::program,
                AllCreatePonderTags.KINETIC_APPLIANCES);
        helper.addStoryBoard(
                ModernIndustry.asResource("centrifuge"),
                "centrifuge",
                CentrifugePonderScene::program,
                AllCreatePonderTags.KINETIC_APPLIANCES,
                AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("precision_assembler"),
                "precision_assembler",
                PrecisionAssemblerPonderScene::program,
                AllCreatePonderTags.KINETIC_APPLIANCES,
                AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("reaction_vat"),
                "reaction_vat",
                ReactionVatPonderScene::program,
                AllCreatePonderTags.FLUIDS,
                AllCreatePonderTags.KINETIC_SOURCES);
        helper.addStoryBoard(
                ModernIndustry.asResource("fuel_burner"),
                "fuel_burner",
                FuelBurnerPonderScene::program,
                AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("industrial_turbine"),
                "industrial_turbine",
                IndustrialTurbinePonderScene::program,
                AllCreatePonderTags.KINETIC_SOURCES,
                AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("fuel_engine"),
                "fuel_engine",
                FuelEnginePonderScene::program,
                AllCreatePonderTags.KINETIC_SOURCES,
                AllCreatePonderTags.FLUIDS);
        helper.addStoryBoard(
                ModernIndustry.asResource("engine_cylinder"),
                "engine_cylinder",
                EngineCylinderPonderScene::program,
                AllCreatePonderTags.KINETIC_SOURCES);
    }
}
