package com.zet.modernindustry.client.render;

import com.zet.modernindustry.ModernIndustry;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

/**
 * Client-only partial models for overhead Create contraption actors and
 * shaft stubs matching Create's rotating shafts.
 */
public final class ModPartialModels {

    public static final PartialModel SHAFT_STUB =
            PartialModel.of(ModernIndustry.asResource("block/shaft_stub"));

    public static final PartialModel VERTICAL_PISTON_SHAFT =
            PartialModel.of(ModernIndustry.asResource("block/vertical_piston_shaft"));
    public static final PartialModel HOIST_CHAIN =
            PartialModel.of(ModernIndustry.asResource("block/hoist_chain"));

    public static final PartialModel HYDRAULIC_PRESS_HEAD =
            PartialModel.of(ModernIndustry.asResource("block/hydraulic_press_head"));
    public static final PartialModel ELECTROLYZER_ELECTRODES =
            PartialModel.of(ModernIndustry.asResource("block/electrolyzer_electrodes"));
    public static final PartialModel ELECTROLYZER_BUBBLES =
            PartialModel.of(ModernIndustry.asResource("block/electrolyzer_bubbles"));
    public static final PartialModel ELECTROREFINING_CELL_ELECTRODES =
            PartialModel.of(ModernIndustry.asResource("block/electrorefining_cell_electrodes"));
    public static final PartialModel CENTRIFUGE_DRUM =
            PartialModel.of(ModernIndustry.asResource("block/centrifuge_drum"));
    public static final PartialModel PRECISION_ASSEMBLER_ARM =
            PartialModel.of(ModernIndustry.asResource("block/precision_assembler_arm"));

    public static final PartialModel PRECISION_ASSEMBLER_SCREW =
            PartialModel.of(ModernIndustry.asResource("block/precision_assembler_screw"));
    public static final PartialModel PRECISION_ASSEMBLER_SPINDLE =
            PartialModel.of(ModernIndustry.asResource("block/precision_assembler_spindle"));
    public static final PartialModel PRECISION_ASSEMBLER_JAW =
            PartialModel.of(ModernIndustry.asResource("block/precision_assembler_jaw"));
    public static final PartialModel PRECISION_ASSEMBLER_JIG =
            PartialModel.of(ModernIndustry.asResource("block/precision_assembler_jig"));
    public static final PartialModel ENGINE_MOUNT =
            PartialModel.of(ModernIndustry.asResource("block/engine_mount"));
    public static final PartialModel ENGINE_PISTON =
            PartialModel.of(ModernIndustry.asResource("block/engine_piston"));

    public static final PartialModel TURBINE_ROTOR =
            PartialModel.of(ModernIndustry.asResource("block/turbine_rotor"));
    public static final PartialModel FUEL_ENGINE_FLYWHEEL =
            PartialModel.of(ModernIndustry.asResource("block/fuel_engine_flywheel"));

    public static final PartialModel DROP_BREECH_HATCH =
            PartialModel.of(ModernIndustry.asResource("block/drop_breech_hatch"));
    public static final PartialModel BLAST_VALVE_GATE =
            PartialModel.of(ModernIndustry.asResource("block/blast_valve_gate"));
    public static final PartialModel PACER_CHARGE_STANDARD =
            PartialModel.of(ModernIndustry.asResource("block/pacer_charge_standard"));
    public static final PartialModel PACER_CHARGE_HIGH_YIELD =
            PartialModel.of(ModernIndustry.asResource("block/pacer_charge_high_yield"));
    public static final PartialModel PACER_CHARGE_CATALYTIC =
            PartialModel.of(ModernIndustry.asResource("block/pacer_charge_catalytic"));
    public static final PartialModel SCRUBBER_FAN =
            PartialModel.of(ModernIndustry.asResource("block/scrubber_fan"));
    public static final PartialModel MEGA_MANIFOLD =
            PartialModel.of(ModernIndustry.asResource("block/mega_manifold"));
    public static final PartialModel MEGA_TURBINE_SHROUD =
            PartialModel.of(ModernIndustry.asResource("block/mega_turbine_shroud"));
    public static final PartialModel MEGA_TURBINE_ROTOR =
            PartialModel.of(ModernIndustry.asResource("block/mega_turbine_rotor"));
    public static final PartialModel MEGA_TURBINE_SHAFT =
            PartialModel.of(ModernIndustry.asResource("block/mega_turbine_shaft"));
    public static final PartialModel PRESSURE_RELIEF_POPPET =
            PartialModel.of(ModernIndustry.asResource("block/pressure_relief_poppet"));
    public static final PartialModel CAVITY_DISSOLVER_DRILL =
            PartialModel.of(ModernIndustry.asResource("block/cavity_dissolver_drill"));

    // Solid brass-framed status bezel partials (zero translucent z-fighting).
    public static final PartialModel STATUS_BEZEL_OFF =
            PartialModel.of(ModernIndustry.asResource("block/status_bezel_off"));
    public static final PartialModel STATUS_BEZEL_GREEN =
            PartialModel.of(ModernIndustry.asResource("block/status_bezel_green"));
    public static final PartialModel STATUS_BEZEL_AMBER =
            PartialModel.of(ModernIndustry.asResource("block/status_bezel_amber"));
    public static final PartialModel STATUS_BEZEL_BLUE =
            PartialModel.of(ModernIndustry.asResource("block/status_bezel_blue"));

    private ModPartialModels() {
    }

    public static void init() {
    }
}
