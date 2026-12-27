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
        helper.forComponents(java.util.stream.Stream.of("rock_salt", "cavity_liner", "armored_viewport", "drop_breech",
                "spray_nozzle", "sump_drain", "blast_valve", "pacer_console", "standard_pulse_charge",
                "high_yield_fusion_capsule", "molten_salt_bucket").map(ModernIndustry::asResource).toList())
                .addStoryBoard(PacerStories.CAVITY.id, PacerCavityPonderScene::program, AllCreatePonderTags.FLUIDS);
        helper.forComponents(java.util.stream.Stream.of("heat_exchanger", "gas_scrubber", "pacer_console", "blast_valve",
                "superheated_molten_salt_bucket", "vent_gas_bucket").map(ModernIndustry::asResource).toList())
                .addStoryBoard(PacerStories.POWER.id, PacerPowerPonderScene::program, AllCreatePonderTags.FLUIDS);
        helper.forComponents(java.util.stream.Stream.of("pacer_console", "gas_scrubber", "blast_valve")
                .map(ModernIndustry::asResource).toList())
                .addStoryBoard(PacerStories.MANUAL.id, PacerManualPonderScene::program,
                        AllCreatePonderTags.REDSTONE, AllCreatePonderTags.FLUIDS);
        helper.forComponents(java.util.stream.Stream.of("mega_turbine", "mega_turbine_shaft", "mega_turbine_casing",
                "heat_exchanger").map(ModernIndustry::asResource).toList())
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
