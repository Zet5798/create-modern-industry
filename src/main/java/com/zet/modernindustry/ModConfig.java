package com.zet.modernindustry;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Mod configuration, saved as TOML to {@code config/modernindustry-common.toml}.
 */
public final class ModConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue STRESS_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SPEED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SOUND_VOLUME;

    public static final ModConfigSpec.DoubleValue HYDRAULIC_PRESS_STRESS_IMPACT;
    public static final ModConfigSpec.DoubleValue HYDRAULIC_PRESS_SPEED_MULTIPLIER;

    public static final ModConfigSpec.DoubleValue ELECTROLYZER_STRESS_IMPACT;
    public static final ModConfigSpec.DoubleValue ELECTROLYZER_SPEED_MULTIPLIER;

    public static final ModConfigSpec.DoubleValue ELECTROREFINING_STRESS_IMPACT;
    public static final ModConfigSpec.DoubleValue ELECTROREFINING_SPEED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue ELECTROREFINING_IRON_BONUS_CHANCE;
    public static final ModConfigSpec.DoubleValue ELECTROREFINING_COPPER_BONUS_CHANCE;
    public static final ModConfigSpec.IntValue ELECTROREFINING_COPPER_SULFATE_AMOUNT;

    public static final ModConfigSpec.DoubleValue CENTRIFUGE_STRESS_IMPACT;
    public static final ModConfigSpec.DoubleValue CENTRIFUGE_SPEED_MULTIPLIER;

    public static final ModConfigSpec.DoubleValue PRECISION_ASSEMBLER_STRESS_IMPACT;
    public static final ModConfigSpec.DoubleValue PRECISION_ASSEMBLER_SPEED_MULTIPLIER;

    public static final ModConfigSpec.DoubleValue REACTION_VAT_BASE_BLOCK_SU;
    public static final ModConfigSpec.DoubleValue REACTION_VAT_BASE_CONDENSE_RATE;
    public static final ModConfigSpec.IntValue REACTION_VAT_FUEL_BURN_INTERVAL;
    public static final ModConfigSpec.IntValue REACTION_VAT_MAX_POOL_BLOCKS;

    public static final ModConfigSpec.DoubleValue INDUSTRIAL_TURBINE_MAX_SU;
    public static final ModConfigSpec.IntValue TURBINE_STEAM_BURN_INTERVAL;

    public static final ModConfigSpec.IntValue FUEL_BURNER_BURN_INTERVAL;
    public static final ModConfigSpec.IntValue FUEL_BURNER_HYDROGEN_DRAIN_PER_TICK;
    // At 256 SU, 5 mB/tick breaks even with water electrolysis. Reserve a margin for the oxygen coproduct.
    private static final int MIN_ENGINE_GAS_DRAIN = 7;

    public static final ModConfigSpec.DoubleValue FUEL_ENGINE_SYNTHETIC_SU;
    public static final ModConfigSpec.IntValue FUEL_ENGINE_SYNTHETIC_RPM;
    public static final ModConfigSpec.IntValue FUEL_ENGINE_SYNTHETIC_BURN_INTERVAL;
    public static final ModConfigSpec.DoubleValue ENGINE_PAIR_BONUS;
    public static final ModConfigSpec.DoubleValue ENGINE_INTAKE_BONUS;
    public static final ModConfigSpec.IntValue ENGINE_INTAKE_RPM;
    public static final ModConfigSpec.DoubleValue FUEL_ENGINE_HYDROGEN_SU;
    public static final ModConfigSpec.IntValue FUEL_ENGINE_HYDROGEN_RPM;
    public static final ModConfigSpec.IntValue FUEL_ENGINE_HYDROGEN_DRAIN_PER_TICK;

    // Recipe toggles (true = enabled in machines and JEI).
    public static final ModConfigSpec.BooleanValue RECIPE_WATER_IRON_SHEET;
    public static final ModConfigSpec.BooleanValue RECIPE_WATER_COPPER_SHEET;
    public static final ModConfigSpec.BooleanValue RECIPE_HYDRAULIC_PRESS_GEAR_BLANK;
    public static final ModConfigSpec.BooleanValue RECIPE_HYDRAULIC_PRESS_OXYGEN_ROAST_IRON;
    public static final ModConfigSpec.BooleanValue RECIPE_HYDRAULIC_PRESS_OXYGEN_ROAST_COPPER;

    public static final ModConfigSpec.BooleanValue RECIPE_ELECTROLYZER_WATER_ELECTROLYSIS;
    public static final ModConfigSpec.BooleanValue RECIPE_ELECTROLYZER_BRINE_ELECTROLYSIS;

    public static final ModConfigSpec.BooleanValue RECIPE_ELECTROREFINING_IRON_INGOT;
    public static final ModConfigSpec.BooleanValue RECIPE_ELECTROREFINING_COPPER_INGOT;
    public static final ModConfigSpec.BooleanValue RECIPE_ELECTROREFINING_CAUSTIC_IRON;
    public static final ModConfigSpec.BooleanValue RECIPE_ELECTROREFINING_CAUSTIC_COPPER;

    public static final ModConfigSpec.BooleanValue RECIPE_CENTRIFUGE_COPPER_SULFATE_SEPARATION;
    public static final ModConfigSpec.BooleanValue RECIPE_CENTRIFUGE_CAUSTIC_RECOVERY;

    public static final ModConfigSpec.BooleanValue RECIPE_PRECISION_ASSEMBLER_INDUSTRIAL_COMPONENT;
    public static final ModConfigSpec.BooleanValue RECIPE_REACTION_VAT_SYNTHETIC_FUEL_COOLING;

    public static final ModConfigSpec.BooleanValue PACER_DESTRUCTIVE_FAILURES;
    public static final ModConfigSpec.DoubleValue PACER_BREACH_EXPLOSION_POWER;
    public static final ModConfigSpec.DoubleValue PACER_DRY_FIRE_EXPLOSION_POWER;
    public static final ModConfigSpec.DoubleValue PACER_VALVE_FAILURE_EXPLOSION_POWER;
    public static final ModConfigSpec.IntValue PACER_STANDARD_PULSE_ENERGY_UNITS;
    public static final ModConfigSpec.DoubleValue PACER_HIGH_YIELD_PULSE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue PACER_SALT_DOME_BONUS_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue PACER_CONCRETE_BACKING_MULTIPLIER;
    public static final ModConfigSpec.IntValue PACER_PULSE_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue PACER_BLAST_VALVE_CLOSE_TICKS;
    public static final ModConfigSpec.DoubleValue PACER_MEGA_TURBINE_MAX_SU;
    public static final ModConfigSpec.IntValue PACER_MEGA_TURBINE_STEAM_DRAIN_PER_TICK;
    public static final ModConfigSpec.DoubleValue PACER_GAS_SCRUBBER_STRESS_IMPACT;
    public static final ModConfigSpec.IntValue PACER_GAS_SCRUBBER_RATE;
    public static final ModConfigSpec.BooleanValue PACER_SHAKE;
    public static final ModConfigSpec.BooleanValue PACER_FLASHES;
    public static final ModConfigSpec.BooleanValue PACER_GENERATE_DOMES;
    public static final ModConfigSpec.IntValue PACER_BOREHOLE_MIN_DEPTH;
    public static final ModConfigSpec.IntValue PACER_BOREHOLE_MAX_DEPTH;
    public static final ModConfigSpec.DoubleValue PACER_DEPTH_EFFICIENCY_CAP;
    public static final ModConfigSpec.IntValue PACER_DOME_MAX_VOLUME;
    public static final ModConfigSpec.DoubleValue PACER_DISSOLVER_STRESS_IMPACT;
    public static final ModConfigSpec.IntValue PACER_DISSOLVER_WATER_PER_BLOCK;
    public static final ModConfigSpec.IntValue PACER_DISSOLVER_SALT_YIELD;
    // PACER 2.1 versioned keys (keeps existing 2.0 TOML files predictable while delivering 1-day bomb energy).
    public static final ModConfigSpec.IntValue PACER_CAVITY_HEAT_PER_STANDARD_CHARGE;
    public static final ModConfigSpec.DoubleValue PACER_CAVITY_HEAT_MAX_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue PACER_CAVITY_HEAT_AMBIENT_LOSS_PER_DAY;
    public static final ModConfigSpec.DoubleValue PACER_NATURAL_DOME_BONUS_MULTIPLIER;
    public static final ModConfigSpec.IntValue PACER_EXCHANGER_MAX_SALT_PER_SEC;
    public static final ModConfigSpec.IntValue PACER_EXCHANGER_BASE_STEAM_PER_HUNDRED;
    public static final ModConfigSpec.IntValue PACER_GAS_CAPACITY_MB;
    public static final ModConfigSpec.DoubleValue PACER_MEGA_TURBINE_TIER1_SU;
    public static final ModConfigSpec.IntValue PACER_MEGA_TURBINE_TIER1_DRAIN_PER_TICK;
    // PACER 2.1 Phase 2 keys: Flash Exchanger, Thermal Accumulator, compound Mega Turbine & multi-stage bonus.
    public static final ModConfigSpec.IntValue PACER_FLASH_EXCHANGER_SALT_PER_BLOCK_PER_SEC;
    public static final ModConfigSpec.IntValue PACER_THERMAL_ACCUMULATOR_CAPACITY_PER_BLOCK;
    public static final ModConfigSpec.DoubleValue PACER_THERMAL_ACCUMULATOR_LOSS_PER_DAY;
    public static final ModConfigSpec.DoubleValue PACER_MEGA_TURBINE_TIER2_SU;
    public static final ModConfigSpec.DoubleValue PACER_MEGA_TURBINE_STAGE_BONUS;
    public static final ModConfigSpec.BooleanValue PACER_DIAGNOSTIC_SNAPSHOTS;
    public static final ModConfigSpec.BooleanValue RECIPE_PACER_SALT;
    public static final ModConfigSpec.BooleanValue RECIPE_PACER_STANDARD;
    public static final ModConfigSpec.BooleanValue RECIPE_PACER_CAPSULE;
    public static final ModConfigSpec.BooleanValue RECIPE_PACER_COOLING;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("machine");
        STRESS_MULTIPLIER = builder
                .comment("Global multiplier for all machine stress impacts.")
                .defineInRange("stressMultiplier", 1.0, 0.0, 64.0);
        SPEED_MULTIPLIER = builder
                .comment("Global multiplier for all machine processing speeds.")
                .defineInRange("speedMultiplier", 1.0, 0.0, 64.0);
        SOUND_VOLUME = builder
                .comment("Volume multiplier for machine processing sounds (0 = silent, 1 = full, max 2).")
                .defineInRange("soundVolume", 0.5, 0.0, 2.0);
        builder.pop();

        builder.push("hydraulic_press");
        HYDRAULIC_PRESS_STRESS_IMPACT = builder
                .comment("Stress impact (SU) of one Hydraulic Press before global stressMultiplier.")
                .defineInRange("stressImpact", 12.0, 0.0, 1024.0);
        HYDRAULIC_PRESS_SPEED_MULTIPLIER = builder
                .comment("Speed multiplier of the Hydraulic Press.")
                .defineInRange("speedMultiplier", 1.0, 0.0, 64.0);
        builder.pop();

        builder.push("electrolyzer");
        ELECTROLYZER_STRESS_IMPACT = builder
                .comment("Stress impact (SU) of one Electrolyzer before global stressMultiplier.")
                .defineInRange("stressImpact", 32.0, 0.0, 2048.0);
        ELECTROLYZER_SPEED_MULTIPLIER = builder
                .comment("Speed multiplier of the Electrolyzer.")
                .defineInRange("speedMultiplier", 1.0, 0.0, 64.0);
        builder.pop();

        builder.push("electrorefining");
        ELECTROREFINING_STRESS_IMPACT = builder
                .comment("Stress impact (SU) of one Electrorefining Cell before global stressMultiplier.")
                .defineInRange("stressImpact", 24.0, 0.0, 2048.0);
        ELECTROREFINING_SPEED_MULTIPLIER = builder
                .comment("Speed multiplier of the Electrorefining Cell.")
                .defineInRange("speedMultiplier", 1.0, 0.0, 64.0);
        ELECTROREFINING_IRON_BONUS_CHANCE = builder
                .comment("Chance (0.0-1.0) for a bonus iron ingot from caustic-enriched electrorefining (1 is guaranteed).")
                .defineInRange("ironBonusChance", 0.5, 0.0, 1.0);
        ELECTROREFINING_COPPER_BONUS_CHANCE = builder
                .comment("Chance (0.0-1.0) for a bonus copper ingot from caustic-enriched electrorefining (1 is guaranteed).")
                .defineInRange("copperBonusChance", 0.5, 0.0, 1.0);
        ELECTROREFINING_COPPER_SULFATE_AMOUNT = builder
                .comment("Copper sulfate solution (mB) byproduct of caustic-enriched copper refining.")
                .defineInRange("copperSulfateAmount", 500, 1, 8000);
        builder.pop();

        builder.push("centrifuge");
        CENTRIFUGE_STRESS_IMPACT = builder
                .comment("Stress impact (SU) of one Centrifuge before global stressMultiplier.")
                .defineInRange("stressImpact", 16.0, 0.0, 2048.0);
        CENTRIFUGE_SPEED_MULTIPLIER = builder
                .comment("Speed multiplier of the Centrifuge.")
                .defineInRange("speedMultiplier", 1.0, 0.0, 64.0);
        builder.pop();

        builder.push("precision_assembler");
        PRECISION_ASSEMBLER_STRESS_IMPACT = builder
                .comment("Stress impact (SU) of one Precision Assembler before global stressMultiplier.")
                .defineInRange("stressImpact", 24.0, 0.0, 2048.0);
        PRECISION_ASSEMBLER_SPEED_MULTIPLIER = builder
                .comment("Speed multiplier of the Precision Assembler.")
                .defineInRange("speedMultiplier", 1.0, 0.0, 64.0);
        builder.pop();

        builder.push("reaction_vat");
        REACTION_VAT_BASE_BLOCK_SU = builder
                .comment("Base SU budget contributed by each Reaction Vat block holding Synthetic Fuel before heat and cooling multipliers.")
                .defineInRange("baseBlockSu", 1024.0, 0.0, 16384.0);
        REACTION_VAT_BASE_CONDENSE_RATE = builder
                .comment("Base mB/s converted from Volatile Electrolyte to Synthetic Fuel by one plain 16 RPM Encased Fan.")
                .defineInRange("baseCondenseRate", 25.0, 0.0, 1000.0);
        REACTION_VAT_FUEL_BURN_INTERVAL = builder
                .comment("Ticks between consuming 1 mB Synthetic Fuel per active effective vat block.")
                .defineInRange("fuelBurnIntervalTicks", 10, 1, 1200);
        REACTION_VAT_MAX_POOL_BLOCKS = builder
                .comment("Maximum number of connected Reaction Vat blocks in a single open pool.")
                .defineInRange("maxPoolBlocks", 64, 1, 64);
        builder.pop();

        builder.push("industrial_turbine");
        INDUSTRIAL_TURBINE_MAX_SU = builder
                .comment("Maximum SU output of a single Industrial Turbine.")
                .defineInRange("maxSu", 16384.0, 0.0, 65536.0);
        TURBINE_STEAM_BURN_INTERVAL = builder
                .comment("Ticks between consuming 1 mB Steam when pipe-fed into an Industrial Turbine.")
                .defineInRange("steamBurnIntervalTicks", 4, 1, 1200);
        builder.pop();

        builder.push("fuel_burner");
        FUEL_BURNER_BURN_INTERVAL = builder
                .comment("Ticks between consuming 1 mB liquid fuel in a Fuel Burner.")
                .defineInRange("burnIntervalTicks", 8, 1, 1200);
        FUEL_BURNER_HYDROGEN_DRAIN_PER_TICK = builder
                .comment("mB of gas consumed per tick for passive heat. Independent of the Fuel Engine.")
                .defineInRange("hydrogenDrainPerTick", 2, 1, 100);
        builder.pop();

        builder.push("fuel_engine");
        FUEL_ENGINE_SYNTHETIC_SU = builder
                .comment("SU generated by the compact Fuel Engine while burning Synthetic Fuel.")
                .defineInRange("syntheticSu", 1024.0, 0.0, 16384.0);
        FUEL_ENGINE_SYNTHETIC_RPM = builder
                .comment("Output RPM of the compact Fuel Engine while burning Synthetic Fuel.")
                .defineInRange("syntheticRpm", 32, 1, 256);
        FUEL_ENGINE_SYNTHETIC_BURN_INTERVAL = builder
                .comment("Ticks between consuming 1 mB Synthetic Fuel in the compact Fuel Engine.")
                .defineInRange("syntheticBurnIntervalTicks", 4, 1, 1200);
        ENGINE_PAIR_BONUS = builder
                .comment("Fraction of base liquid SU added per opposed cylinder pair.")
                .defineInRange("opposedPairBonus", 0.5, 0.0, 1.0);
        ENGINE_INTAKE_BONUS = builder
                .comment("Fraction of base liquid SU added per fan-fed cylinder.")
                .defineInRange("forcedIntakeBonus", 0.5, 0.0, 1.0);
        ENGINE_INTAKE_RPM = builder
                .comment("Minimum RPM for a fan blowing directly into an outer cylinder vent.")
                .defineInRange("forcedIntakeRpm", 32, 1, 256);
        FUEL_ENGINE_HYDROGEN_SU = builder
                .comment("SU generated by the compact Fuel Engine while burning Hydrogen gas (emergency buffer).")
                .defineInRange("hydrogenSu", 256.0, 0.0, 4096.0);
        FUEL_ENGINE_HYDROGEN_RPM = builder
                .comment("Output RPM of the compact Fuel Engine while burning Hydrogen gas.")
                .defineInRange("hydrogenRpm", 16, 1, 256);
        FUEL_ENGINE_HYDROGEN_DRAIN_PER_TICK = builder
                .comment("mB of gas per full tick of engine output. Smaller amounts wait for a refill.")
                .defineInRange("hydrogenDrainPerTick", MIN_ENGINE_GAS_DRAIN, MIN_ENGINE_GAS_DRAIN, 100);
        builder.pop();

        builder.comment("PACER containment, power and local visual effects. Salt quantities use mB.")
                .push("pacer");
        PACER_DESTRUCTIVE_FAILURES = builder.define("destructiveFailures", true);
        PACER_BREACH_EXPLOSION_POWER = builder.defineInRange("breachExplosionPower", 8.0, 0.0, 20.0);
        PACER_DRY_FIRE_EXPLOSION_POWER = builder.defineInRange("dryFireExplosionPower", 6.0, 0.0, 20.0);
        PACER_VALVE_FAILURE_EXPLOSION_POWER = builder.defineInRange("valveFailureExplosionPower", 4.0, 0.0, 16.0);
        PACER_STANDARD_PULSE_ENERGY_UNITS = builder.defineInRange("standardPulseEnergyUnits", 4000, 100, 100000);
        PACER_HIGH_YIELD_PULSE_MULTIPLIER = builder.defineInRange("highYieldPulseMultiplier", 2.5, 1.0, 10.0);
        PACER_SALT_DOME_BONUS_MULTIPLIER = builder.defineInRange("saltDomeBonusMultiplier", 1.35, 1.0, 3.0);
        PACER_CONCRETE_BACKING_MULTIPLIER = builder.defineInRange("concreteBackingMultiplier", 1.15, 1.0, 2.0);
        PACER_PULSE_COOLDOWN_TICKS = builder.defineInRange("pulseCooldownTicks", 200, 40, 1200);
        PACER_BLAST_VALVE_CLOSE_TICKS = builder.defineInRange("blastValveCloseTicks", 45, 10, 200);
        // DEPRECATED v2.0 keys retained for existing TOML compatibility; accessors now read megaTurbineTier1*.
        PACER_MEGA_TURBINE_MAX_SU = builder.comment("DEPRECATED (v2.0): unused; see megaTurbineTier1Su.")
                .defineInRange("megaTurbineMaxSu", 65536.0, 1024.0, 262144.0);
        PACER_MEGA_TURBINE_STEAM_DRAIN_PER_TICK = builder.comment("DEPRECATED (v2.0): unused; see megaTurbineTier1DrainPerTick.")
                .defineInRange("megaTurbineSteamDrainPerTick", 8, 1, 200);
        PACER_GAS_SCRUBBER_STRESS_IMPACT = builder.defineInRange("gasScrubberStressImpact", 8.0, 0.0, 256.0);
        PACER_GAS_SCRUBBER_RATE = builder.defineInRange("gasScrubberRate", 10, 1, 1000);
        PACER_SHAKE = builder.define("shake", true);
        PACER_FLASHES = builder.define("flashes", true);
        PACER_GENERATE_DOMES = builder.define("generateDomes", true);
        PACER_BOREHOLE_MIN_DEPTH = builder
                .comment("Minimum Borehole Casing depth between Wellhead Flange and underground salt cavity.")
                .defineInRange("boreholeMinDepth", 8, 4, 64);
        PACER_BOREHOLE_MAX_DEPTH = builder
                .comment("Maximum Borehole Casing depth between Wellhead Flange and underground salt cavity.")
                .defineInRange("boreholeMaxDepth", 96, 12, 128);
        PACER_DEPTH_EFFICIENCY_CAP = builder
                .comment("Maximum Steam efficiency multiplier per mB of Molten Salt at deep overburden.")
                .defineInRange("depthEfficiencyCap", 1.65, 1.0, 2.0);
        PACER_DOME_MAX_VOLUME = builder
                .comment("Maximum interior air blocks allowed inside a sealed Surface Containment Dome.")
                .defineInRange("domeMaxVolume", 2048, 256, 8192);
        PACER_DISSOLVER_STRESS_IMPACT = builder
                .comment("Stress impact (SU/RPM) of the Cavity Dissolver solution-mining rig.")
                .defineInRange("dissolverStressImpact", 8.0, 0.0, 256.0);
        PACER_DISSOLVER_WATER_PER_BLOCK = builder
                .comment("mB of Water consumed per Rock Salt block dissolved by the Cavity Dissolver.")
                .defineInRange("dissolverWaterPerBlock", 250, 50, 2000);
        PACER_DISSOLVER_SALT_YIELD = builder
                .comment("Salt items yielded per Rock Salt block dissolved by the Cavity Dissolver.")
                .defineInRange("dissolverSaltYield", 4, 1, 4);
        PACER_CAVITY_HEAT_PER_STANDARD_CHARGE = builder
                .comment("PACER 2.1: cavity thermal charge (heat-eq units) injected by one unbacked 7x7x7 Standard charge.")
                .defineInRange("cavityHeatPerStandardCharge", 30000, 1000, 500000);
        PACER_CAVITY_HEAT_MAX_MULTIPLIER = builder
                .comment("PACER 2.1: maximum cavity heat capacity as a multiple of one High-Yield pulse.")
                .defineInRange("cavityHeatMaxMultiplier", 4.0, 1.0, 16.0);
        PACER_CAVITY_HEAT_AMBIENT_LOSS_PER_DAY = builder
                .comment("PACER 2.1: fraction of cavity heat lost per Minecraft day (24,000 ticks) while loaded. 0 disables loss.")
                .defineInRange("cavityHeatAmbientLossPerDay", 0.10, 0.0, 0.50);
        PACER_NATURAL_DOME_BONUS_MULTIPLIER = builder
                .comment("PACER 2.1: thermal multiplier for unlined natural Rock Salt cavities.")
                .defineInRange("naturalDomeBonusMultiplier", 1.35, 1.0, 3.0);
        PACER_EXCHANGER_MAX_SALT_PER_SEC = builder
                .comment("PACER 2.1: Heat Exchanger salt throughput (mB/s) at full supply.")
                .defineInRange("exchangerMaxSaltPerSec", 200, 100, 800);
        PACER_EXCHANGER_BASE_STEAM_PER_HUNDRED = builder
                .comment("PACER 2.1: ordinary steam equivalent (mB) per 100 salt-eq before depth bonus (supercritical = 1/20th).")
                .defineInRange("exchangerBaseSteamPerHundred", 400, 100, 1000);
        PACER_GAS_CAPACITY_MB = builder
                .comment("PACER 2.1: primary Vent Gas and dome pressure capacity (mB).")
                .defineInRange("gasCapacityMb", 16000, 4000, 64000);
        PACER_MEGA_TURBINE_TIER1_SU = builder
                .comment("PACER 2.1: rated Mega Steam Turbine output (SU at 64 RPM).")
                .defineInRange("megaTurbineTier1Su", 131072.0, 1024.0, 262144.0);
        PACER_MEGA_TURBINE_TIER1_DRAIN_PER_TICK = builder
                .comment("PACER 2.1: ordinary steam drain per tick at rated Mega output (capped at 128 = 1x 256 RPM Create pump).")
                .defineInRange("megaTurbineTier1DrainPerTick", 16, 1, 128);
        PACER_FLASH_EXCHANGER_SALT_PER_BLOCK_PER_SEC = builder
                .comment("PACER 2.1 Phase 2: salt throughput (mB/s) per block in a Flash Exchanger multiblock.")
                .defineInRange("flashExchangerSaltPerBlockPerSec", 400, 100, 1600);
        PACER_THERMAL_ACCUMULATOR_CAPACITY_PER_BLOCK = builder
                .comment("PACER 2.1 Phase 2: cavity heat-eq capacity per block in a Thermal Accumulator multiblock.")
                .defineInRange("thermalAccumulatorCapacityPerBlock", 60000, 10000, 500000);
        PACER_THERMAL_ACCUMULATOR_LOSS_PER_DAY = builder
                .comment("PACER 2.1 Phase 2: fraction of stored heat lost per Minecraft day (24,000 ticks) in a Thermal Accumulator.")
                .defineInRange("thermalAccumulatorLossPerDay", 0.02, 0.0, 0.25);
        PACER_MEGA_TURBINE_TIER2_SU = builder
                .comment("PACER 2.1 Phase 2: rated single-ring Mega Steam Turbine output (SU at 64 RPM) on supercritical steam (8 mB / 5t).")
                .defineInRange("megaTurbineTier2Su", 262144.0, 1024.0, 524288.0);
        PACER_MEGA_TURBINE_STAGE_BONUS = builder
                .comment("PACER 2.1 Phase 2: fractional SU bonus per extra stacked rear turbine ring (up to 2 extra rings).")
                .defineInRange("megaTurbineStageBonus", 0.50, 0.0, 1.0);
        PACER_DIAGNOSTIC_SNAPSHOTS = builder
                .comment("Opt-in structured log snapshot at each PACER pulse, phase transition, and waiting-reason change. Quiet during routine ticks.")
                .define("diagnosticSnapshots", false);
        builder.pop();

        builder.push("recipes");
        builder.comment("Reload server data after changing these groups.").push("pacer");
        RECIPE_PACER_SALT = builder.define("salt", true);
        RECIPE_PACER_STANDARD = builder.define("standardCharge", true);
        RECIPE_PACER_CAPSULE = builder.define("highYieldCapsule", true);
        RECIPE_PACER_COOLING = builder.define("emergencyCooling", true);
        builder.pop();

        builder.push("hydraulic_press");
        RECIPE_WATER_IRON_SHEET = builder.define("waterIronSheet", true);
        RECIPE_WATER_COPPER_SHEET = builder.define("waterCopperSheet", true);
        RECIPE_HYDRAULIC_PRESS_GEAR_BLANK = builder
                .comment("Enable Hydraulic Press 2 iron/copper sheets + water -> gear blank.")
                .define("gearBlank", true);
        RECIPE_HYDRAULIC_PRESS_OXYGEN_ROAST_IRON = builder
                .comment("Enable Hydraulic Press raw iron + oxygen -> iron ingot (+50% bonus ingot).")
                .define("oxygenRoastIron", true);
        RECIPE_HYDRAULIC_PRESS_OXYGEN_ROAST_COPPER = builder
                .comment("Enable Hydraulic Press raw copper + oxygen -> copper ingot (+50% bonus ingot).")
                .define("oxygenRoastCopper", true);
        builder.pop();

        builder.push("electrolyzer");
        RECIPE_ELECTROLYZER_WATER_ELECTROLYSIS = builder
                .comment("Enable Electrolyzer water -> hydrogen + oxygen.")
                .define("waterElectrolysis", true);
        RECIPE_ELECTROLYZER_BRINE_ELECTROLYSIS = builder
                .comment("Enable Electrolyzer water + salt -> chlorine + hydrogen + caustic solution.")
                .define("brineElectrolysis", true);
        builder.pop();

        builder.push("electrorefining");
        RECIPE_ELECTROREFINING_IRON_INGOT = builder
                .comment("Enable Electrorefining Cell crushed raw iron + water -> iron ingot.")
                .define("ironIngot", true);
        RECIPE_ELECTROREFINING_COPPER_INGOT = builder
                .comment("Enable Electrorefining Cell crushed raw copper + water -> copper ingot + copper sulfate.")
                .define("copperIngot", true);
        RECIPE_ELECTROREFINING_CAUSTIC_IRON = builder
                .comment("Enable Electrorefining Cell crushed raw iron + caustic solution -> iron ingot + bonus chance.")
                .define("causticIron", true);
        RECIPE_ELECTROREFINING_CAUSTIC_COPPER = builder
                .comment("Enable Electrorefining Cell crushed raw copper + caustic solution -> copper ingot + bonus chance.")
                .define("causticCopper", true);
        builder.pop();

        builder.push("centrifuge");
        RECIPE_CENTRIFUGE_COPPER_SULFATE_SEPARATION = builder
                .comment("Enable Centrifuge copper sulfate solution -> copper nugget + water.")
                .define("copperSulfateSeparation", true);
        RECIPE_CENTRIFUGE_CAUSTIC_RECOVERY = builder
                .comment("Enable Centrifuge caustic solution -> salt + water.")
                .define("causticRecovery", true);
        builder.pop();

        builder.push("precision_assembler");
        RECIPE_PRECISION_ASSEMBLER_INDUSTRIAL_COMPONENT = builder
                .comment("Enable Precision Assembler iron/copper sheet + gear + electron tube + hydrogen -> industrial component.")
                .define("industrialComponent", true);
        builder.pop();

        builder.push("reaction_vat");
        RECIPE_REACTION_VAT_SYNTHETIC_FUEL_COOLING = builder
                .comment("Enable Reaction Vat fan cooling: volatile electrolyte -> synthetic fuel.")
                .define("syntheticFuelCooling", true);
        builder.pop();

        builder.pop();

        SPEC = builder.build();
    }

    private static final double MAX_MULTIPLIER = 64.0;

    public static double clampSpeed(double value) {
        if (!Double.isFinite(value))
            return 1.0;
        return Math.max(0.0, Math.min(MAX_MULTIPLIER, value));
    }

    public static double clampStressMultiplier(double value) {
        if (!Double.isFinite(value))
            return 0.0;
        return Math.max(0.0, Math.min(MAX_MULTIPLIER, value));
    }

    public static double clampStressImpact(double value, double max) {
        if (!Double.isFinite(value))
            return 0.0;
        return Math.max(0.0, Math.min(max, value));
    }

    public static double effectiveSpeedMultiplier(double machineMultiplier) {
        return clampSpeed(SPEED_MULTIPLIER.get()) * clampSpeed(machineMultiplier);
    }

    public static double effectiveStressImpact(ModConfigSpec.DoubleValue impact, double max) {
        return clampStressImpact(impact.get(), max) * clampStressMultiplier(STRESS_MULTIPLIER.get());
    }

    public static int clampIngotYield(int value) {
        return Math.max(1, Math.min(64, value));
    }

    public static float clampChance(double value) {
        if (!Double.isFinite(value))
            return 0.0f;
        return (float) Math.max(0.0, Math.min(1.0, value));
    }

    public static int clampCopperSulfateAmount(int value) {
        return Math.max(1, Math.min(8000, value));
    }

    public static double clampSoundVolume(double value) {
        if (!Double.isFinite(value))
            return 0.0;
        return Math.max(0.0, Math.min(2.0, value));
    }

    public static double clampGeneratorSu(double value, double max) {
        if (!Double.isFinite(value))
            return 0.0;
        return Math.max(0.0, Math.min(max, value));
    }

    public static double clampCondenseRate(double value) {
        if (!Double.isFinite(value))
            return 0.0;
        return Math.max(0.0, Math.min(1000.0, value));
    }

    public static int clampRpm(int value) {
        return Math.max(1, Math.min(256, value));
    }

    public static int clampTicks(int value, int max) {
        return Math.max(1, Math.min(max, value));
    }

    public static int clampMaxPoolBlocks(int value) {
        return Math.max(1, Math.min(64, value));
    }

    public static int clampHydrogenDrain(int value) {
        return Math.max(1, Math.min(100, value));
    }

    public static int engineHydrogenDrain() {
        return Math.max(MIN_ENGINE_GAS_DRAIN, clampHydrogenDrain(FUEL_ENGINE_HYDROGEN_DRAIN_PER_TICK.get()));
    }

    public static double effectiveTurbineBaseSu() {
        return clampGeneratorSu(REACTION_VAT_BASE_BLOCK_SU.get(), 16384.0);
    }

    public static double effectiveTurbineMaxSu() {
        return clampGeneratorSu(INDUSTRIAL_TURBINE_MAX_SU.get(), 65536.0);
    }

    public static double effectiveFuelEngineSyntheticSu() {
        return clampGeneratorSu(FUEL_ENGINE_SYNTHETIC_SU.get(), 16384.0);
    }

    public static int effectiveFuelEngineSyntheticRpm() {
        return clampRpm(FUEL_ENGINE_SYNTHETIC_RPM.get());
    }

    public static double effectiveFuelEngineHydrogenSu() {
        return clampGeneratorSu(FUEL_ENGINE_HYDROGEN_SU.get(), 4096.0);
    }

    public static int effectiveFuelEngineHydrogenRpm() {
        return clampRpm(FUEL_ENGINE_HYDROGEN_RPM.get());
    }

    public static boolean pacerDestructiveFailures() { return PACER_DESTRUCTIVE_FAILURES.get(); }
    public static double pacerBreachExplosionPower() { return Math.clamp(PACER_BREACH_EXPLOSION_POWER.get(), 0.0, 20.0); }
    public static double pacerDryFireExplosionPower() { return Math.clamp(PACER_DRY_FIRE_EXPLOSION_POWER.get(), 0.0, 20.0); }
    public static double pacerValveFailureExplosionPower() { return Math.clamp(PACER_VALVE_FAILURE_EXPLOSION_POWER.get(), 0.0, 16.0); }
    public static int pacerStandardPulseEnergyUnits() { return Math.clamp(PACER_STANDARD_PULSE_ENERGY_UNITS.get(), 100, 100000); }
    public static double pacerHighYieldPulseMultiplier() { return Math.clamp(PACER_HIGH_YIELD_PULSE_MULTIPLIER.get(), 1.0, 10.0); }
    public static double pacerSaltDomeBonusMultiplier() { return Math.clamp(PACER_SALT_DOME_BONUS_MULTIPLIER.get(), 1.0, 3.0); }
    public static double pacerConcreteBackingMultiplier() { return Math.clamp(PACER_CONCRETE_BACKING_MULTIPLIER.get(), 1.0, 2.0); }
    public static int pacerPulseCooldownTicks() { return Math.clamp(PACER_PULSE_COOLDOWN_TICKS.get(), 40, 1200); }
    public static int pacerBlastValveCloseTicks() { return Math.clamp(PACER_BLAST_VALVE_CLOSE_TICKS.get(), 10, 200); }
    public static double megaTurbineMaxSu() { return Math.clamp(PACER_MEGA_TURBINE_TIER1_SU.get(), 1024.0, 262144.0); }
    public static int megaTurbineSteamDrainPerTick() { return Math.clamp(PACER_MEGA_TURBINE_TIER1_DRAIN_PER_TICK.get(), 1, 128); }
    public static int pacerFlashExchangerSaltPerBlockPerSec() { return Math.clamp(PACER_FLASH_EXCHANGER_SALT_PER_BLOCK_PER_SEC.get(), 100, 1600); }
    public static int pacerThermalAccumulatorCapacityPerBlock() { return Math.clamp(PACER_THERMAL_ACCUMULATOR_CAPACITY_PER_BLOCK.get(), 10000, 500000); }
    public static double pacerThermalAccumulatorLossPerDay() { return Math.clamp(PACER_THERMAL_ACCUMULATOR_LOSS_PER_DAY.get(), 0.0, 0.25); }
    public static double megaTurbineTier2Su() { return Math.clamp(PACER_MEGA_TURBINE_TIER2_SU.get(), 1024.0, 524288.0); }
    public static double megaTurbineStageBonus() { return Math.clamp(PACER_MEGA_TURBINE_STAGE_BONUS.get(), 0.0, 1.0); }
    public static boolean pacerDiagnosticSnapshots() { return PACER_DIAGNOSTIC_SNAPSHOTS.get(); }
    public static int pacerCavityHeatPerStandardCharge() { return Math.clamp(PACER_CAVITY_HEAT_PER_STANDARD_CHARGE.get(), 1000, 500000); }
    public static double pacerCavityHeatMaxMultiplier() { return Math.clamp(PACER_CAVITY_HEAT_MAX_MULTIPLIER.get(), 1.0, 16.0); }
    public static double pacerCavityAmbientLossPerDay() { return Math.clamp(PACER_CAVITY_HEAT_AMBIENT_LOSS_PER_DAY.get(), 0.0, 0.50); }
    public static double pacerNaturalDomeBonusMultiplier() { return Math.clamp(PACER_NATURAL_DOME_BONUS_MULTIPLIER.get(), 1.0, 3.0); }
    public static int pacerExchangerMaxSaltPerSec() { return Math.clamp(PACER_EXCHANGER_MAX_SALT_PER_SEC.get(), 100, 800); }
    public static int pacerExchangerBaseSteamPerHundred() { return Math.clamp(PACER_EXCHANGER_BASE_STEAM_PER_HUNDRED.get(), 100, 1000); }
    public static int pacerGasCapacityMb() { return Math.clamp(PACER_GAS_CAPACITY_MB.get(), 4000, 64000); }
    public static double pacerGasScrubberStressImpact() { return Math.clamp(PACER_GAS_SCRUBBER_STRESS_IMPACT.get(), 0.0, 256.0); }
    public static int pacerGasScrubberRate() { return Math.clamp(PACER_GAS_SCRUBBER_RATE.get(), 1, 1000); }
    public static boolean pacerShake() { return PACER_SHAKE.get(); }
    public static boolean pacerFlashes() { return PACER_FLASHES.get(); }
    public static boolean pacerGenerateDomes() { return PACER_GENERATE_DOMES.get(); }
    public static int pacerBoreholeMinDepth() { return Math.clamp(PACER_BOREHOLE_MIN_DEPTH.get(), 4, 64); }
    public static int pacerBoreholeMaxDepth() {
        return Math.max(pacerBoreholeMinDepth(), Math.clamp(PACER_BOREHOLE_MAX_DEPTH.get(), 12, 128));
    }
    public static double pacerDepthEfficiencyCap() { return Math.clamp(PACER_DEPTH_EFFICIENCY_CAP.get(), 1.0, 2.0); }
    public static int pacerDomeMaxVolume() { return Math.clamp(PACER_DOME_MAX_VOLUME.get(), 256, 8192); }
    public static double pacerDissolverStressImpact() { return Math.clamp(PACER_DISSOLVER_STRESS_IMPACT.get(), 0.0, 256.0); }
    public static int pacerDissolverWaterPerBlock() { return Math.clamp(PACER_DISSOLVER_WATER_PER_BLOCK.get(), 50, 2000); }
    public static int pacerDissolverSaltYield() { return Math.clamp(PACER_DISSOLVER_SALT_YIELD.get(), 1, 4); }

    public static boolean isRecipeEnabled(ResourceLocation id) {
        if (id == null || !ModernIndustry.MODID.equals(id.getNamespace()))
            return true;
        return switch (id.getPath()) {
            case "hydraulic_press/water_iron_sheet" -> RECIPE_WATER_IRON_SHEET.get();
            case "hydraulic_press/water_copper_sheet" -> RECIPE_WATER_COPPER_SHEET.get();
            case "hydraulic_press/gear_blank" -> RECIPE_HYDRAULIC_PRESS_GEAR_BLANK.get();
            case "hydraulic_press/oxygen_roast_iron" -> RECIPE_HYDRAULIC_PRESS_OXYGEN_ROAST_IRON.get();
            case "hydraulic_press/oxygen_roast_copper" -> RECIPE_HYDRAULIC_PRESS_OXYGEN_ROAST_COPPER.get();
            case "electrolyzer/water_electrolysis" -> RECIPE_ELECTROLYZER_WATER_ELECTROLYSIS.get();
            case "electrolyzer/brine_electrolysis" -> RECIPE_ELECTROLYZER_BRINE_ELECTROLYSIS.get();
            case "electrorefining/iron_ingot" -> RECIPE_ELECTROREFINING_IRON_INGOT.get();
            case "electrorefining/copper_ingot" -> RECIPE_ELECTROREFINING_COPPER_INGOT.get();
            case "electrorefining/caustic_iron_ingot" -> RECIPE_ELECTROREFINING_CAUSTIC_IRON.get();
            case "electrorefining/caustic_copper_ingot" -> RECIPE_ELECTROREFINING_CAUSTIC_COPPER.get();
            case "centrifuge/copper_sulfate_separation" -> RECIPE_CENTRIFUGE_COPPER_SULFATE_SEPARATION.get();
            case "centrifuge/caustic_recovery" -> RECIPE_CENTRIFUGE_CAUSTIC_RECOVERY.get();
            case "precision_assembler/industrial_component" -> RECIPE_PRECISION_ASSEMBLER_INDUSTRIAL_COMPONENT.get();
            case "vat_cooling/synthetic_fuel", "reaction_vat/synthetic_fuel_cooling" -> RECIPE_REACTION_VAT_SYNTHETIC_FUEL_COOLING.get();
            default -> true;
        };
    }

    private ModConfig() {
    }
}
