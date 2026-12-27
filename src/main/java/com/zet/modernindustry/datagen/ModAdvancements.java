package com.zet.modernindustry.datagen;

import com.zet.modernindustry.registry.PacerBlocks;
import java.util.function.Consumer;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.data.AdvancementProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * 15-node guided progression tree covering refining, chemistry, cooling pools,
 * steam boilers, turbines, compact fuel engines, canisters, and industrial building.
 */
public class ModAdvancements implements AdvancementProvider.AdvancementGenerator {

    @Override
    public void generate(HolderLookup.Provider registries, Consumer<AdvancementHolder> saver,
            ExistingFileHelper existingFileHelper) {
        AdvancementHolder root = Advancement.Builder.advancement()
                .display(ModItems.INDUSTRY_CORE.get(),
                        Component.translatable("advancements.modernindustry.root.title"),
                        Component.translatable("advancements.modernindustry.root.description"),
                        ResourceLocation.withDefaultNamespace("textures/block/iron_block.png"),
                        AdvancementType.TASK, true, true, false)
                .addCriterion("tick", PlayerTrigger.TriggerInstance.tick())
                .save(saver, ModernIndustry.asResource("root"), existingFileHelper);

        // Refining / Chemistry branch
        AdvancementHolder firstSalt = Advancement.Builder.advancement()
                .parent(root)
                .display(ModItems.SALT.get(),
                        Component.translatable("advancements.modernindustry.first_salt.title"),
                        Component.translatable("advancements.modernindustry.first_salt.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_salt", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.SALT.get()))
                .save(saver, ModernIndustry.asResource("first_salt"), existingFileHelper);

        AdvancementHolder firstGas = Advancement.Builder.advancement()
                .parent(firstSalt)
                .display(ModBlocks.ELECTROLYZER.get(),
                        Component.translatable("advancements.modernindustry.first_gas.title"),
                        Component.translatable("advancements.modernindustry.first_gas.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_electrolyzer",
                        InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.ELECTROLYZER.get()))
                .save(saver, ModernIndustry.asResource("first_gas"), existingFileHelper);

        AdvancementHolder electrorefining = Advancement.Builder.advancement()
                .parent(firstGas)
                .display(ModBlocks.ELECTROREFINING_CELL.get(),
                        Component.translatable("advancements.modernindustry.electrorefining.title"),
                        Component.translatable("advancements.modernindustry.electrorefining.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_electrorefining_cell",
                        InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.ELECTROREFINING_CELL.get()))
                .save(saver, ModernIndustry.asResource("electrorefining"), existingFileHelper);

        AdvancementHolder component = Advancement.Builder.advancement()
                .parent(electrorefining)
                .display(ModItems.INDUSTRIAL_COMPONENT.get(),
                        Component.translatable("advancements.modernindustry.first_component.title"),
                        Component.translatable("advancements.modernindustry.first_component.description"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("has_component",
                        InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.INDUSTRIAL_COMPONENT.get()))
                .save(saver, ModernIndustry.asResource("first_component"), existingFileHelper);

        Advancement.Builder.advancement()
                .parent(component)
                .display(ModItems.INDUSTRY_CORE.get(),
                        Component.translatable("advancements.modernindustry.industry_core.title"),
                        Component.translatable("advancements.modernindustry.industry_core.description"),
                        null, AdvancementType.CHALLENGE, true, true, false)
                .addCriterion("has_core",
                        InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.INDUSTRY_CORE.get()))
                .save(saver, ModernIndustry.asResource("industry_core"), existingFileHelper);

        // Power branch
        AdvancementHolder reactionVat = Advancement.Builder.advancement()
                .parent(root)
                .display(ModBlocks.REACTION_VAT.get(),
                        Component.translatable("advancements.modernindustry.reaction_vat.title"),
                        Component.translatable("advancements.modernindustry.reaction_vat.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_vat",
                        InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.REACTION_VAT.get()))
                .save(saver, ModernIndustry.asResource("reaction_vat"), existingFileHelper);

        AdvancementHolder volatileBucket = Advancement.Builder.advancement()
                .parent(reactionVat)
                .display(ModFluids.VOLATILE_ELECTROLYTE.get().getBucket(),
                        Component.translatable("advancements.modernindustry.volatile_electrolyte.title"),
                        Component.translatable("advancements.modernindustry.volatile_electrolyte.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_volatile", InventoryChangeTrigger.TriggerInstance
                        .hasItems(ModFluids.VOLATILE_ELECTROLYTE.get().getBucket()))
                .save(saver, ModernIndustry.asResource("volatile_electrolyte"), existingFileHelper);

        AdvancementHolder synthBucket = Advancement.Builder.advancement()
                .parent(volatileBucket)
                .display(ModFluids.SYNTHETIC_FUEL.get().getBucket(),
                        Component.translatable("advancements.modernindustry.synthetic_fuel.title"),
                        Component.translatable("advancements.modernindustry.synthetic_fuel.description"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("has_synth", InventoryChangeTrigger.TriggerInstance
                        .hasItems(ModFluids.SYNTHETIC_FUEL.get().getBucket()))
                .save(saver, ModernIndustry.asResource("synthetic_fuel"), existingFileHelper);

        AdvancementHolder fuelBurner = Advancement.Builder.advancement()
                .parent(synthBucket)
                .display(ModBlocks.FUEL_BURNER.get(),
                        Component.translatable("advancements.modernindustry.fuel_burner.title"),
                        Component.translatable("advancements.modernindustry.fuel_burner.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_burner",
                        InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.FUEL_BURNER.get()))
                .save(saver, ModernIndustry.asResource("fuel_burner"), existingFileHelper);

        AdvancementHolder steamBucket = Advancement.Builder.advancement()
                .parent(fuelBurner)
                .display(ModFluids.STEAM_BUCKET.get(),
                        Component.translatable("advancements.modernindustry.steam_bucket.title"),
                        Component.translatable("advancements.modernindustry.steam_bucket.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_steam",
                        InventoryChangeTrigger.TriggerInstance.hasItems(ModFluids.STEAM_BUCKET.get()))
                .save(saver, ModernIndustry.asResource("steam_bucket"), existingFileHelper);

        Advancement.Builder.advancement()
                .parent(steamBucket)
                .display(ModBlocks.INDUSTRIAL_TURBINE.get(),
                        Component.translatable("advancements.modernindustry.industrial_turbine.title"),
                        Component.translatable("advancements.modernindustry.industrial_turbine.description"),
                        null, AdvancementType.CHALLENGE, true, true, false)
                .addCriterion("has_turbine",
                        InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.INDUSTRIAL_TURBINE.get()))
                .save(saver, ModernIndustry.asResource("industrial_turbine"), existingFileHelper);

        AdvancementHolder fuelEngine = Advancement.Builder.advancement()
                .parent(reactionVat)
                .display(ModBlocks.FUEL_ENGINE.get(),
                        Component.translatable("advancements.modernindustry.fuel_engine.title"),
                        Component.translatable("advancements.modernindustry.fuel_engine.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_engine",
                        InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.FUEL_ENGINE.get()))
                .save(saver, ModernIndustry.asResource("fuel_engine"), existingFileHelper);

        Advancement.Builder.advancement()
                .parent(fuelEngine)
                .display(ModItems.FUEL_CANISTER.get(),
                        Component.translatable("advancements.modernindustry.fuel_canister.title"),
                        Component.translatable("advancements.modernindustry.fuel_canister.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("has_canister",
                        InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.FUEL_CANISTER.get()))
                .save(saver, ModernIndustry.asResource("fuel_canister"), existingFileHelper);

        var rock_salt_dome = Advancement.Builder.advancement()
                .parent(root)
                .display(PacerBlocks.ROCK_SALT.get(),
                        Component.translatable("advancements.modernindustry.rock_salt_dome.title"),
                        Component.translatable("advancements.modernindustry.rock_salt_dome.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("complete", InventoryChangeTrigger.TriggerInstance.hasItems(PacerBlocks.ROCK_SALT.get()))
                .save(saver, ModernIndustry.asResource("rock_salt_dome"), existingFileHelper);

        var molten_salt = Advancement.Builder.advancement()
                .parent(rock_salt_dome)
                .display(ModFluids.MOLTEN_SALT.getSource().getBucket(),
                        Component.translatable("advancements.modernindustry.molten_salt.title"),
                        Component.translatable("advancements.modernindustry.molten_salt.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("complete", InventoryChangeTrigger.TriggerInstance.hasItems(ModFluids.MOLTEN_SALT.getSource().getBucket()))
                .save(saver, ModernIndustry.asResource("molten_salt"), existingFileHelper);

        var pacer_pulse = Advancement.Builder.advancement()
                .parent(molten_salt)
                .display(PacerBlocks.PACER_CONSOLE.get(),
                        Component.translatable("advancements.modernindustry.pacer_pulse.title"),
                        Component.translatable("advancements.modernindustry.pacer_pulse.description"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("complete", net.minecraft.advancements.CriteriaTriggers.IMPOSSIBLE.createCriterion(
                        new net.minecraft.advancements.critereon.ImpossibleTrigger.TriggerInstance()))
                .save(saver, ModernIndustry.asResource("pacer_pulse"), existingFileHelper);

        var high_yield_capsule = Advancement.Builder.advancement()
                .parent(pacer_pulse)
                .display(ModItems.HIGH_YIELD_FUSION_CAPSULE.get(),
                        Component.translatable("advancements.modernindustry.high_yield_capsule.title"),
                        Component.translatable("advancements.modernindustry.high_yield_capsule.description"),
                        null, AdvancementType.TASK, true, true, false)
                .addCriterion("complete", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.HIGH_YIELD_FUSION_CAPSULE.get()))
                .save(saver, ModernIndustry.asResource("high_yield_capsule"), existingFileHelper);

        Advancement.Builder.advancement()
                .parent(high_yield_capsule)
                .display(PacerBlocks.MEGA_TURBINE.get(),
                        Component.translatable("advancements.modernindustry.mega_turbine.title"),
                        Component.translatable("advancements.modernindustry.mega_turbine.description"),
                        null, AdvancementType.GOAL, true, true, false)
                .addCriterion("complete", net.minecraft.advancements.CriteriaTriggers.IMPOSSIBLE.createCriterion(
                        new net.minecraft.advancements.critereon.ImpossibleTrigger.TriggerInstance()))
                .save(saver, ModernIndustry.asResource("mega_turbine"), existingFileHelper);
    }
}
