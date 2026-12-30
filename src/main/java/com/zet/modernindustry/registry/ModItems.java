package com.zet.modernindustry.registry;

import java.util.Objects;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.FuelCanisterItem;

import net.minecraft.world.item.Item;

public final class ModItems {

    /**
     * Sequenced Assembly centerpiece (fill with chlorine, deploy copper
     * sheet, press). Used in high-tier PACER parts and fusion capsules.
     */
    public static final ItemEntry<Item> INDUSTRY_CORE =
            ModernIndustry.REGISTRATE.item("industry_core", Item::new)
                    .register();

    /** Transitional item for the Industry Core Sequenced Assembly recipe. */
    public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_INDUSTRY_CORE =
            ModernIndustry.REGISTRATE.item("incomplete_industry_core", SequencedAssemblyItem::new)
                    .register();

    /** Electrolyzer brine ingredient; produced by heating water in a basin or recovering caustic. */
    public static final ItemEntry<Item> SALT =
            ModernIndustry.REGISTRATE.item("salt", Item::new)
                    .register();

    /** Hydraulic Press output from 2 metal sheets + pressurized water. */
    public static final ItemEntry<Item> GEAR_BLANK =
            ModernIndustry.REGISTRATE.item("gear_blank", Item::new)
                    .register();

    /** Precision Assembler output; input for Industry Core assembly and lamps. */
    public static final ItemEntry<Item> INDUSTRIAL_COMPONENT =
            ModernIndustry.REGISTRATE.item("industrial_component", Item::new)
                    .register();

    /** Portable 4000 mB pressurized canister for refueling Fuel Engines and Reaction Vats. */
    public static final ItemEntry<FuelCanisterItem> FUEL_CANISTER =
            ModernIndustry.REGISTRATE.item("fuel_canister", FuelCanisterItem::new)
                    .register();

    public static final ItemEntry<Item> STANDARD_PULSE_CHARGE =
            ModernIndustry.REGISTRATE.item("standard_pulse_charge", Item::new).properties(p -> p.stacksTo(16)).register();

    public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_PULSE_CHARGE =
            ModernIndustry.REGISTRATE.item("incomplete_pulse_charge", SequencedAssemblyItem::new).register();

    public static final ItemEntry<Item> HIGH_YIELD_FUSION_CAPSULE =
            ModernIndustry.REGISTRATE.item("high_yield_fusion_capsule", Item::new).properties(p -> p.stacksTo(8)).register();

    public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_FUSION_CAPSULE =
            ModernIndustry.REGISTRATE.item("incomplete_fusion_capsule", SequencedAssemblyItem::new).register();

    // PACER 2.1 Phase 3 detonation residue & catalytic aneutronic capsule.
    public static final ItemEntry<Item> IRRADIATED_SALT =
            ModernIndustry.REGISTRATE.item("irradiated_salt", Item::new).register();

    public static final ItemEntry<Item> IRRADIATED_ASH =
            ModernIndustry.REGISTRATE.item("irradiated_ash", Item::new).register();

    public static final ItemEntry<Item> FUSED_SALT_CRYSTAL =
            ModernIndustry.REGISTRATE.item("fused_salt_crystal", Item::new).register();

    public static final ItemEntry<Item> CATALYTIC_FUSION_CAPSULE =
            ModernIndustry.REGISTRATE.item("catalytic_fusion_capsule", Item::new).properties(p -> p.stacksTo(8)).register();

    public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_CATALYTIC_CAPSULE =
            ModernIndustry.REGISTRATE.item("incomplete_catalytic_capsule", SequencedAssemblyItem::new).register();

    /** Prospects already-loaded chunks for subterranean Rock Salt domes without forcing chunk gen. */
    public static final ItemEntry<com.zet.modernindustry.power.pacer.SaltDomeProbeItem> SALT_DOME_PROBE =
            ModernIndustry.REGISTRATE.item("salt_dome_probe", com.zet.modernindustry.power.pacer.SaltDomeProbeItem::new)
                    .register();

    private ModItems() {
    }

    public static void register() {
        Objects.requireNonNull(INDUSTRY_CORE, "INDUSTRY_CORE failed to register");
        Objects.requireNonNull(INCOMPLETE_INDUSTRY_CORE, "INCOMPLETE_INDUSTRY_CORE failed to register");
        Objects.requireNonNull(SALT, "SALT failed to register");
        Objects.requireNonNull(GEAR_BLANK, "GEAR_BLANK failed to register");
        Objects.requireNonNull(INDUSTRIAL_COMPONENT, "INDUSTRIAL_COMPONENT failed to register");
        Objects.requireNonNull(FUEL_CANISTER, "FUEL_CANISTER failed to register");
    }
}
