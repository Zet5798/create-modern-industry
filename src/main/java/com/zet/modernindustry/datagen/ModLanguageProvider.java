package com.zet.modernindustry.datagen;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

/** Single source of truth for en_us translations. */
public class ModLanguageProvider extends LanguageProvider {

    public ModLanguageProvider(PackOutput output) {
        super(output, ModernIndustry.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("modernindustry.tooltip.turbine.status.exhaust_full", "Drain Spent Steam to restart the turbine.");
        add("modernindustry.jei.pacer", "PACER Thermal Loop");
        add("modernindustry.display_source.pacer", "PACER Telemetry");
        add("advancements.modernindustry.rock_salt_dome.title", "Buried Treasure");
        add("advancements.modernindustry.rock_salt_dome.description", "Mine Rock Salt or compress four Salt into a block.");
        add("advancements.modernindustry.molten_salt.title", "Liquid Blanket");
        add("advancements.modernindustry.molten_salt.description", "Collect Molten Salt from a heated mixing basin.");
        add("advancements.modernindustry.pacer_pulse.title", "First Light");
        add("advancements.modernindustry.pacer_pulse.description", "Witness a sealed PACER pulse.");
        add("advancements.modernindustry.high_yield_capsule.title", "Second Wind");
        add("advancements.modernindustry.high_yield_capsule.description", "Recover Vent Gas and obtain a High-Yield Fusion Capsule.");
        add("advancements.modernindustry.mega_turbine.title", "Full Steam Ahead");
        add("advancements.modernindustry.mega_turbine.description", "Run an assembled Mega Steam Turbine at full capacity.");
        add("modernindustry.jei.pacer.standard", "7×7×7 · Standard pulse");
        add("modernindustry.jei.pacer.high", "7×7×7 · High yield");
        add("modernindustry.jei.pacer.catalytic", "7×7×7 · Catalytic fusion");
        add("modernindustry.jei.pacer.exchange", "Exchanger · Supercritical");
        add("modernindustry.jei.pacer.ratio", "100 salt-eq · 20 SC steam (400 std eq)");
        add("modernindustry.jei.pacer.yield", "%1$s heat-eq · %2$s mB gas");
        add("modernindustry.jei.pacer.scrub", "Collect gas via the scrubber");
        PacerStories.add(this::add);
        ModTooltips.add(this::add);
        add("modernindustry.tooltip.fuel_burner.drain_first", "Drain the fuel and oxygen before picking up this burner.");
        add("modernindustry.pacer.locked", "Stop the plant and drain stored fluids. Remove the console before assembled panels.");
        add("modernindustry.pacer.unlinked", "Check the cavity at the PACER console");
        add("modernindustry.pacer.unloaded", "Waiting for all chamber chunks to load");
        add("modernindustry.pacer.dimensions", "Check the shell near %s. Use 7–15 blocks per side and odd widths and depths");
        add("modernindustry.pacer.obstruction", "Clear the interior at %s");
        add("modernindustry.pacer.liner", "Fit a liner or viewport at %s");
        add("modernindustry.pacer.console", "Face the console outward at %s");
        add("modernindustry.pacer.owner", "Only one console may own this chamber. Check %s");
        add("modernindustry.pacer.breech", "Place the Drop Breech above the Wellhead at %s");
        add("modernindustry.pacer.sump", "Center a Residue Sump Drain in the floor at %s");
        add("modernindustry.pacer.valve", "Fit a Blast Valve opposite the console at %s");
        add("modernindustry.pacer.orientation", "Aim the nozzle at %s inward from either of the top two wall rows");
        add("modernindustry.pacer.nozzles", "Place inward Spray Nozzle at %s (1 salt, 2 liner)");
        add("modernindustry.pacer.misplaced", "Move the misplaced port at %s");
        add("modernindustry.pacer.armed", "Override armed for 10 s. A new signal above the breech can rupture the chamber!");
        add("modernindustry.pacer.permission", "Only operators can arm the override");
        add("modernindustry.pacer.arm_requirements", "Load a charge in standby. Wait for the cycle to finish");
        add("modernindustry.pacer.auto", "PACER · Assisted");
        add("modernindustry.pacer.manual", "PACER · Manual");
        add("modernindustry.pacer.spray_request", "Ready · Pulse below the scrubber to spray");
        add("modernindustry.pacer.release", "Sealed · Power Drop Breech to release");
        add("modernindustry.pacer.breech.empty", "Unlinked Drop Breech · Load a pulse charge (redstone drops live)");
        add("modernindustry.pacer.breech.standalone", "Unlinked Drop Breech · %s charges · Redstone drops live!");
        add("modernindustry.pacer.reverse", "Reverse the Fluid Valve with a Gearshift");
        add("modernindustry.pacer.reopen", "Drive the vertical Fluid Valve forward to open");
        add("modernindustry.pacer.internal", "Internal Blast Valve");
        add("modernindustry.pacer.drive.absent", "Fit a Create Fluid Valve below the Blast Valve");
        add("modernindustry.pacer.drive.align", "Align the Fluid Valve pipe vertically");
        add("modernindustry.pacer.drive.stopped", "Fluid Valve stalled · Check power and stress");
        add("modernindustry.pacer.drive.opening", "Fluid Valve opening · %s RPM");
        add("modernindustry.pacer.drive.open", "Fluid Valve open · %s RPM");
        add("modernindustry.pacer.drive.closing", "Fluid Valve closing · %s RPM");
        add("modernindustry.pacer.drive.closed", "Fluid Valve closed · %s RPM");
        add("modernindustry.pacer.standby", "PACER · Standby");
        add("modernindustry.pacer.ready", "Ready to pulse");
        add("modernindustry.pacer.charge", "Load a charge into the Drop Breech");
        add("modernindustry.pacer.oversize", "Batch needs %s mB. Maximum is %s mB");
        add("modernindustry.pacer.cold", "Supply another %s mB of Molten Salt");
        add("modernindustry.pacer.pressure", "Scrub at least %s mB of Vent Gas");
        add("modernindustry.pacer.hot", "Make room for another %s mB of hot salt");
        add("modernindustry.pacer.heat_full", "Thermal bank full (%s%%) · Waiting for heat draw");
        add("modernindustry.pacer.thermal", "Core %s K · %s%% · ~%sm %ss");
        add("modernindustry.pacer.demand", "Pump %s mB hot salt from under Blast Valve to Heat Exchanger");
        add("modernindustry.pacer.size", "%s × %s × %s · %s");
        add("modernindustry.pacer.legacy_requires_borehole", "Fit a Wellhead behind the console at %s and case a borehole");
        add("modernindustry.pacer.borehole_broken", "Repair the borehole at %s");
        add("modernindustry.pacer.borehole_depth", "Check the casing depth at %s");
        add("modernindustry.pacer.cavity_wall", "Use a continuous Rock Salt or lined wall at %s");
        add("modernindustry.pacer.cavity_obstruction", "Clear the cavity at %s");
        add("modernindustry.pacer.dome_leak", "Seal the dome at %s");
        add("modernindustry.pacer.dome_too_large", "Dome exceeded %s air blocks (%s×%s×%s) — seal openings or shrink (~%s³ max)");
        add("modernindustry.pacer.dome_scrubber", "Face a Gas Scrubber into the console at %s");
        add("modernindustry.pacer.dome_exchanger", "Fit a Primary Heat Exchanger inside the dome near %s");
        add("modernindustry.pacer.recovery", "Take %s charges by hand · Drain below · %s cold / %s hot / %s gas");
        add("modernindustry.pacer.riser_unknown", "Borehole offline");
        add("modernindustry.pacer.riser", "%s rings · %s× efficiency");
        add("modernindustry.pacer.dome_sealed", "Dome sealed · %s/%s mB · %s/%s air");
        add("modernindustry.pacer.dome_open", "Dome leaking · %s / %s mB");
        add("modernindustry.pacer.dome_unknown", "Dome unverified · %s / %s mB");
        add("modernindustry.pacer.natural", "Natural Rock Salt");
        add("modernindustry.pacer.none", "No backing bonus");
        add("modernindustry.pacer.concrete", "Concrete backing");
        add("modernindustry.pacer.rock_salt", "Rock Salt backing");
        add("modernindustry.pacer.salt", "Cold %s · Hot %s · %s mB per tank");
        add("modernindustry.pacer.buffer", "Vent Gas %s / %s mB · %s charges");
        add("modernindustry.pacer.batch", "Batch %s mB salt · %s mB gas · Restart in ≥ %s ticks");
        add("modernindustry.pacer.controls", "Wrench the front for modes · Empty hand to start or stop");
        add("modernindustry.pacer.spraying", "Spraying · %s ticks");
        add("modernindustry.pacer.valves_closing", "Sealing · %s ticks");
        add("modernindustry.pacer.dropping", "Charge falling · %s ticks");
        add("modernindustry.pacer.detonating", "Pulse");
        add("modernindustry.pacer.holding_valves", "Valve sealed · %s ticks");
        add("modernindustry.pacer.venting", "Reopening · %s ticks");
        add("modernindustry.pacer.cooldown", "Cooling down");
        add("modernindustry.pacer.dry", "Dry pulse. Inspect the chamber");
        add("modernindustry.pacer.breach", "Containment lost. Repair the chamber");
        add("modernindustry.pacer.invalid", "Check the cavity");
        add("modernindustry.pacer.hx.salt", "Hot salt %s mB  /  Cooled salt %s mB");
        add("modernindustry.pacer.hx.water", "Water %s mB  /  Output %s mB");
        add("modernindustry.pacer.hx.rate", "Output rate %s mB/s");
        add("modernindustry.pacer.hx.mode.supercritical", "Mode: Supercritical Steam (20× density)");
        add("modernindustry.pacer.hx.mode.steam", "Mode: Ordinary Steam (1× legacy)");
        add("modernindustry.pacer.hx.drain_first", "Drain output buffer before switching steam mode");
        add("modernindustry.pacer.hx.ports", "Back: hot salt · Side: water · Bottom: cold · Top/front: output · Empty hand: mode");
        add("modernindustry.pacer.hx.blocked", "Clear both steam and cooled salt outlets");
        add("modernindustry.pacer.scrubber.gas", "Vent Gas %s / %s mB · Recovered %s mB/s");
        add("modernindustry.pacer.scrubber.mount", "Mount the inlet against the front of a PACER console");
        add("modernindustry.pacer.mega.incomplete", "Frame an open 3 × 3 interior with 16 Mega Turbine Casings (5 × 5 × 1)");
        add("modernindustry.pacer.mega.dry", "Supply Steam through the top-center casing (2 blocks above the bearing)");
        add("modernindustry.pacer.mega.steam", "Steam %s mB  /  Spent Steam %s mB");
        add("modernindustry.pacer.mega.output", "Output %s SU at %s RPM");
        add("block.modernindustry.rock_salt", "Rock Salt");
        add("block.modernindustry.cavity_liner", "Cavity Liner");
        add("block.modernindustry.armored_viewport", "Armored Viewport");
        add("block.modernindustry.drop_breech", "Drop Breech");
        add("block.modernindustry.spray_nozzle", "Spray Nozzle");
        add("block.modernindustry.sump_drain", "Residue Sump Drain");
        add("modernindustry.pacer.sump.residue", "Residue stored: %s items (extract from bottom or sides)");
        add("modernindustry.pacer.scrubber.helium3", "Helium-3: %s / %s mB (bottom port)");
        add("block.modernindustry.blast_valve", "Blast Valve");
        add("block.modernindustry.pacer_console", "PACER Control Console");
        add("block.modernindustry.heat_exchanger", "Primary Heat Exchanger");
        add("block.modernindustry.gas_scrubber", "Gas Scrubber");
        add("block.modernindustry.mega_turbine", "Mega Steam Turbine");
        add("block.modernindustry.mega_turbine_casing", "Mega Turbine Casing");
        add("block.modernindustry.mega_turbine_shaft", "Mega Turbine Shaft");
        add("block.modernindustry.borehole_casing", "Borehole Casing");
        add("block.modernindustry.wellhead_flange", "Wellhead Flange");
        add("block.modernindustry.cavity_dissolver", "Cavity Dissolver");
        add("block.modernindustry.pressure_relief_valve", "Pressure Relief Valve");
        add("item.modernindustry.salt_dome_probe", "Salt Dome Probe");
        add("item.modernindustry.salt_dome_probe.found", "Rock Salt detected: %sm %s (Y=%s)");
        add("item.modernindustry.salt_dome_probe.none", "No Rock Salt Dome in loaded chunks (~96m) — keep exploring or pack 4 Salt");
        add("modernindustry.pacer.wellhead.unlinked", "Wellhead Flange · Place PACER Console beside it");
        add("modernindustry.pacer.dissolver.radius", "Target cavern size: %s × %s × %s");
        add("modernindustry.pacer.dissolver.size", "Solution Mining · %s × %s × %s");
        add("modernindustry.pacer.dissolver.progress", "Dissolved %s / %s · Water %s mB");
        add("modernindustry.pacer.dissolver.status.idle", "Ready below Borehole Casing");
        add("modernindustry.pacer.dissolver.status.stopped", "Needs rotational power");
        add("modernindustry.pacer.dissolver.status.water", "Supply Water to dissolve Rock Salt");
        add("modernindustry.pacer.dissolver.status.full", "Extract Salt from output");
        add("modernindustry.pacer.dissolver.status.borehole", "Place directly above a Borehole Casing column");
        add("modernindustry.pacer.dissolver.status.unloaded", "Target chunk unloaded");
        add("modernindustry.pacer.dissolver.status.mining", "Dissolving Rock Salt cavern...");
        add("modernindustry.pacer.dissolver.status.done", "Cavern dissolved · Fit Wellhead Flange");
        add("modernindustry.pacer.dissolver.status.blocked", "Non-salt obstruction at %s");
        add("modernindustry.pacer.relief.sealed", "Relief Valve · Sealed Containment Dome");
        add("modernindustry.pacer.relief.open", "Relief Valve · Dome unsealed!");
        add("modernindustry.pacer.relief.pressure", "Dome pressure: %s mB");
        add("item.modernindustry.standard_pulse_charge", "Standard Pulse Charge");
        add("item.modernindustry.incomplete_pulse_charge", "Incomplete Pulse Charge");
        add("item.modernindustry.high_yield_fusion_capsule", "High-Yield Fusion Capsule");
        add("item.modernindustry.incomplete_fusion_capsule", "Incomplete Fusion Capsule");
        add("item.modernindustry.pacer_manual", "PACER Operator's Manual");
        add("book.modernindustry.pacer_manual.page_1",
                "§lPACER v2§r\n\nStart at the surface. Probe for Rock Salt in loaded chunks. Check the depth and the edges of the deposit before drilling. Four Salt also make a block of Rock Salt.");
        add("book.modernindustry.pacer_manual.page_2",
                "§lBorehole§r\n\nStack 8 to 96 Borehole Casings straight down. The final ring sits in the cavity ceiling. Use a Create wrench on a casing to add a window.");
        add("book.modernindustry.pacer_manual.page_3",
                "§lSolution mining§r\n\nFit a Cavity Dissolver above the shaft. Set its size with an empty hand. Supply rotation and water. Each block costs 250 mB and yields four Salt. Clear the output.");
        add("book.modernindustry.pacer_manual.page_4",
                "§lCavity§r\n\nUse Rock Salt or a lined box. Keep the shell to one material. Outside sizes run from 7 to 15 blocks per side. Place a Residue Sump Drain in the floor under the shaft with a Hopper or Funnel below for residue.");
        add("book.modernindustry.pacer_manual.page_5",
                "§lSpray nozzles§r\n\nAim inward in the top two wall rows below the roof. Use one or more for salt, two or more for liners. Drain and remove the Dissolver. Fit a Wellhead Flange in its place.");
        add("book.modernindustry.pacer_manual.page_6",
                "§lSurface row§r\n\nFrom north to south, place the Scrubber, Console, Flange and Blast Valve in a row. Face the Console north and Scrubber south. Put the Drop Breech on the Flange.");
        add("book.modernindustry.pacer_manual.page_7",
                "§lContainment§r\n\nSeal the surface room around a Heat Exchanger and controls. Fit a Relief Valve inside. Drive the Scrubber and drain gas from its top. Goggles locate leaks.");
        add("book.modernindustry.pacer_manual.page_8",
                "§lThermal loop§r\n\nEach pulse banks heat (10 parts in 100 loss per day while loaded; rock salt loses 8). Cycle cold salt back to reheat and unlock the next pulse. Salt left in tanks does not count locally.");
        add("book.modernindustry.pacer_manual.page_9",
                "§lSupercritical steam§r\n\nEmpty-hand click the exchanger to choose Supercritical Steam (20× dense) or ordinary Steam. Store SC Steam in tanks, run Mega Turbines, and condense spent steam.");
        add("book.modernindustry.pacer_manual.page_10",
                "§lOperating modes§r\n\nLoad the Breech from above. Wrench the Console or Scrubber front for Standby, Assisted or Manual. Empty-hand clicks start or stop. Check salt, gas space and heat room in Goggles.");
        add("book.modernindustry.pacer_manual.page_11",
                "§lManual setup§r\n\nPlace a vertical Fluid Valve under the Blast Valve driven via a Gearshift. Pair a Link on the Scrubber front with a receiver on the Gearshift. Start with the valve open.");
        add("book.modernindustry.pacer_manual.page_12",
                "§lTwo pulses§r\n\nIn Manual, pulse below the Scrubber to spray. Wait for Sealed in Goggles, then pulse the Drop Breech once. Early power drops a live bomb! Empty-hand click Console or Scrubber to cancel first.");
        add("fluid_type.modernindustry.molten_salt", "Molten Salt");
        add("fluid_type.modernindustry.superheated_molten_salt", "Superheated Molten Salt");
        add("fluid_type.modernindustry.vent_gas", "Vent Gas");
        add("fluid_type.modernindustry.supercritical_steam", "Supercritical Steam");
        add("fluid.modernindustry.molten_salt", "Molten Salt");
        add("fluid.modernindustry.superheated_molten_salt", "Superheated Molten Salt");
        add("fluid.modernindustry.vent_gas", "Vent Gas");
        add("fluid.modernindustry.supercritical_steam", "Supercritical Steam");
        add("block.modernindustry.molten_salt", "Molten Salt");
        add("block.modernindustry.superheated_molten_salt", "Superheated Molten Salt");
        add("item.modernindustry.molten_salt_bucket", "Molten Salt Bucket");
        add("item.modernindustry.superheated_molten_salt_bucket", "Superheated Molten Salt Bucket");
        add("item.modernindustry.vent_gas_bucket", "Vent Gas Bucket");
        add("item.modernindustry.supercritical_steam_bucket", "Supercritical Steam Bucket");
        add("fluid_type.modernindustry.pressurized_steam", "Pressurized Steam");
        add("fluid.modernindustry.pressurized_steam", "Pressurized Steam");
        add("item.modernindustry.pressurized_steam_bucket", "Pressurized Steam Bucket");
        add("fluid_type.modernindustry.critical_molten_salt", "Critical Molten Salt");
        add("fluid.modernindustry.critical_molten_salt", "Critical Molten Salt");
        add("block.modernindustry.critical_molten_salt", "Critical Molten Salt");
        add("item.modernindustry.critical_molten_salt_bucket", "Critical Molten Salt Bucket");
        add("fluid_type.modernindustry.heavy_water", "Heavy Water");
        add("fluid.modernindustry.heavy_water", "Heavy Water");
        add("block.modernindustry.heavy_water", "Heavy Water");
        add("item.modernindustry.heavy_water_bucket", "Heavy Water Bucket");
        add("fluid_type.modernindustry.helium_3", "Helium-3");
        add("fluid.modernindustry.helium_3", "Helium-3");
        add("item.modernindustry.helium_3_bucket", "Helium-3 Bucket");
        addItem(ModItems.IRRADIATED_SALT::get, "Irradiated Salt");
        addItem(ModItems.IRRADIATED_ASH::get, "Irradiated Ash");
        addItem(ModItems.FUSED_SALT_CRYSTAL::get, "Fused Salt Crystal");
        addItem(ModItems.CATALYTIC_FUSION_CAPSULE::get, "Catalytic Fusion Capsule");
        addItem(ModItems.INCOMPLETE_CATALYTIC_CAPSULE::get, "Incomplete Catalytic Capsule");
        addBlock(PacerBlocks.FLASH_EXCHANGER::get, "Flash Heat Exchanger");
        addBlock(PacerBlocks.THERMAL_ACCUMULATOR::get, "Thermal Accumulator");
        add("modernindustry.pacer.flash.mode.supercritical", "Mode: Supercritical Steam (20×, min 75% core heat)");
        add("modernindustry.pacer.flash.mode.pressurized", "Mode: Pressurized Steam (4×, min 35% core heat)");
        add("modernindustry.pacer.flash.mode.steam", "Mode: Steam (1×)");
        add("modernindustry.pacer.flash.pool", "Tube bundle: %s blocks · %s mB/s");
        add("modernindustry.pacer.projected_tier", "Next pulse · Tier %s before heat draw");
        add("modernindustry.pacer.flash.unavailable", "Paused · Linked console unavailable");
        add("modernindustry.pacer.flash.threshold", "Paused · Requires %s%% core heat or Critical Salt");
        add("modernindustry.pacer.accumulator.header", "Thermal Accumulator (%s blocks · %s%%)");
        add("modernindustry.pacer.accumulator.heat", "Core %s K · %s / %s heat-eq");
        add("modernindustry.pacer.accumulator.salt", "Cold %s · Hot %s / %s mB");

        add("itemGroup." + ModernIndustry.MODID, "Create: Modern Industry");
        add("itemGroup." + ModernIndustry.MODID + ".debug", "Create: Modern Industry (Debug)");

        addItem(ModItems.INDUSTRY_CORE::get, "Industry Core");
        addItem(ModItems.INCOMPLETE_INDUSTRY_CORE::get, "Incomplete Industry Core");
        addItem(ModItems.SALT::get, "Salt");
        addItem(ModItems.GEAR_BLANK::get, "Gear Blank");
        addItem(ModItems.INDUSTRIAL_COMPONENT::get, "Industrial Component");
        addItem(ModItems.FUEL_CANISTER::get, "Fuel Canister");

        addBlock(ModBlocks.HYDRAULIC_PRESS::get, "Hydraulic Press");
        addBlock(ModBlocks.ELECTROLYZER::get, "Electrolyzer");
        addBlock(ModBlocks.ELECTROREFINING_CELL::get, "Electrorefining Cell");
        addBlock(ModBlocks.CENTRIFUGE::get, "Centrifuge");
        addBlock(ModBlocks.PRECISION_ASSEMBLER::get, "Precision Assembler");
        addBlock(ModBlocks.REACTION_VAT::get, "Reaction Vat");
        addBlock(ModBlocks.FUEL_BURNER::get, "Fuel Burner");
        addBlock(ModBlocks.INDUSTRIAL_TURBINE::get, "Industrial Turbine");
        addBlock(ModBlocks.FUEL_ENGINE::get, "Fuel Engine");
        addBlock(ModBlocks.ENGINE_CYLINDER::get, "Engine Cylinder");

        add("fluid_type.modernindustry.hydrogen", "Hydrogen");
        add("fluid_type.modernindustry.oxygen", "Oxygen");
        add("fluid_type.modernindustry.chlorine", "Chlorine");
        add("fluid_type.modernindustry.steam", "Steam");
        add("fluid_type.modernindustry.spent_steam", "Spent Steam");
        add("fluid_type.modernindustry.caustic_solution", "Caustic Solution");
        add("fluid_type.modernindustry.copper_sulfate_solution", "Copper Sulfate Solution");
        add("fluid_type.modernindustry.volatile_electrolyte", "Volatile Electrolyte");
        add("fluid_type.modernindustry.synthetic_fuel", "Synthetic Fuel");
        add("fluid.modernindustry.hydrogen", "Hydrogen");
        add("fluid.modernindustry.oxygen", "Oxygen");
        add("fluid.modernindustry.chlorine", "Chlorine");
        add("fluid.modernindustry.steam", "Steam");
        add("fluid.modernindustry.spent_steam", "Spent Steam");
        add("fluid.modernindustry.caustic_solution", "Caustic Solution");
        add("fluid.modernindustry.copper_sulfate_solution", "Copper Sulfate Solution");
        add("fluid.modernindustry.volatile_electrolyte", "Volatile Electrolyte");
        add("fluid.modernindustry.synthetic_fuel", "Synthetic Fuel");
        add("item.modernindustry.hydrogen_bucket", "Hydrogen Bucket");
        add("item.modernindustry.oxygen_bucket", "Oxygen Bucket");
        add("item.modernindustry.chlorine_bucket", "Chlorine Bucket");
        add("item.modernindustry.steam_bucket", "Steam Bucket");
        add("item.modernindustry.spent_steam_bucket", "Spent Steam Bucket");
        add("item.modernindustry.caustic_solution_bucket", "Caustic Solution Bucket");
        add("item.modernindustry.copper_sulfate_solution_bucket", "Copper Sulfate Solution Bucket");
        add("item.modernindustry.volatile_electrolyte_bucket", "Volatile Electrolyte Bucket");
        add("item.modernindustry.synthetic_fuel_bucket", "Synthetic Fuel Bucket");

        // Rich goggle tooltips
        add("modernindustry.tooltip.machine.speed", "Speed");
        add("modernindustry.tooltip.machine.status", "Status:");
        add("modernindustry.tooltip.machine.status.no_workspace", "No Workspace Below");
        add("modernindustry.tooltip.machine.status.idle", "Idle");
        add("modernindustry.tooltip.machine.status.running", "Running");
        add("modernindustry.tooltip.machine.status.no_power", "No Power (0 RPM)");
        add("modernindustry.tooltip.machine.status.overstressed", "Overstressed");
        add("modernindustry.tooltip.machine.status.output_full", "Output Full");
        add("modernindustry.tooltip.machine.status.speed_disabled", "Paused (Speed = 0)");
        add("modernindustry.tooltip.actor.no_basin", "Place a Basin 2 blocks below");
        add("modernindustry.tooltip.actor.no_press_workspace", "Place a Belt, Depot or Basin 2 blocks below");
        add("modernindustry.tooltip.machine.progress", "Progress");
        add("modernindustry.tooltip.machine.empty", "Empty");
        add("modernindustry.tooltip.machine.input_item", "Input");
        add("modernindustry.tooltip.machine.output_item", "Output");
        add("modernindustry.tooltip.machine.slot.salt", "Salt");
        add("modernindustry.tooltip.machine.slot.gear", "Gear");
        add("modernindustry.tooltip.machine.slot.electron_tube", "Electron Tube");
        add("modernindustry.tooltip.machine.tank", "Tank (%s)");
        add("modernindustry.tooltip.machine.tank_empty", "Tank (%s): empty");
        add("modernindustry.tooltip.machine.tank_role.fluid_in", "Fluid In");
        add("modernindustry.tooltip.machine.tank_role.fluid_out", "Fluid Out");
        add("modernindustry.tooltip.machine.tank_role.pressure_in", "Pressure Fluid In");
        add("modernindustry.tooltip.machine.tank_role.electrolyte_in", "Electrolyte In");
        add("modernindustry.tooltip.machine.tank_role.byproduct_out", "Byproduct Out");
        add("modernindustry.tooltip.machine.tank_role.gas_out_1", "Hydrogen Out (Left/Rear/Top)");
        add("modernindustry.tooltip.machine.tank_role.gas_out_2", "Oxygen/Chlorine Out (Right/Front/Top)");
        add("modernindustry.tooltip.machine.tank_role.liquid_out", "Liquid Out (Bottom)");
        add("modernindustry.tooltip.machine.tank_role.hydrogen_in", "Hydrogen In");
        add("modernindustry.tooltip.electrolyzer.no_tank", "No fluid tank on the rear water port");
        add("modernindustry.tooltip.electrolyzer.no_water", "No water in the tank on the rear port");
        add("modernindustry.tooltip.press.no_fluid", "Supply Water or Oxygen (press tank or adjacent tank)");
        add("modernindustry.tooltip.press.wrong_fluid", "Wrong pressure fluid for this item");
        add("modernindustry.tooltip.press.blocked", "Clear the block between the press and the Depot or Belt");
        add("modernindustry.tooltip.press.basin_only", "Use a Basin for this recipe");
        add("modernindustry.tooltip.press.insufficient", "Not enough extractable fluid. Fill the press or connect a tank.");
        add("modernindustry.tooltip.press.finished", "Collect the finished item or put it back for another pass");
        add("modernindustry.tooltip.press.no_recipe", "No pressing recipe for this item");

        // Power system tooltips
        add("modernindustry.tooltip.vat.header", "Cooling Vat (%sx%s, %s blocks)");
        add("modernindustry.tooltip.vat.input_fluid", "Hot Input: %s (%s / %s mB)");
        add("modernindustry.tooltip.vat.output_fluid", "Cooled Output: %s (%s / %s mB)");
        add("modernindustry.tooltip.vat.volatile", "Volatile Electrolyte: %s / %s mB");
        add("modernindustry.tooltip.vat.synthetic", "Synthetic Fuel: %s / %s mB");
        add("modernindustry.tooltip.vat.mode.condensing", "Condensing Steam → Water · Closed-loop Reservoir");
        add("modernindustry.tooltip.vat.mode.synthetic", "Cooling Electrolyte → Synthetic Fuel");
        add("modernindustry.tooltip.vat.mode.cooling", "Cooling process fluid");
        add("modernindustry.tooltip.vat.mode.idle", "Idle");
        add("modernindustry.tooltip.vat.rate", "Pool output · %s mB/s");
        add("modernindustry.tooltip.vat.pool", "%s×%s pool · %s");
        add("modernindustry.tooltip.vat.tanks", "In %s mB · Out %s mB");
        add("modernindustry.tooltip.vat.heat", "Heat:");
        add("modernindustry.tooltip.vat.cooling", "Cooling:");
        add("modernindustry.tooltip.vat.turbines", "Turbines: %s (%s SU total)");
        add("modernindustry.tooltip.fuel_burner.heat", "Burner:");
        add("modernindustry.tooltip.fuel_burner.state.none", "Idle (No Fuel)");
        add("modernindustry.tooltip.fuel_burner.state.passive", "Passive (Gas Buffer)");
        add("modernindustry.tooltip.fuel_burner.state.kindled", "Kindled (Liquid Fuel)");
        add("modernindustry.tooltip.fuel_burner.state.seething", "Seething (Oxygen Boost!)");
        add("modernindustry.tooltip.fuel_burner.fuel", "Fuel: %s / %s mB");
        add("modernindustry.tooltip.fuel_burner.oxygen", "Oxygen Boost: %s / %s mB");
        add("modernindustry.tooltip.power.heat.none", "Ambient (1x)");
        add("modernindustry.tooltip.power.heat.passive", "Passive (1.5x)");
        add("modernindustry.tooltip.power.heat.kindled", "Kindled (2x)");
        add("modernindustry.tooltip.power.heat.seething", "Seething (3.5x)");
        add("modernindustry.tooltip.power.cooling.none", "None");
        add("modernindustry.tooltip.power.cooling.air", "Air Fan (1×)");
        add("modernindustry.tooltip.power.cooling.chilled", "Snow/Ice Fan (2×)");
        add("modernindustry.tooltip.power.cooling.frost", "Packed/Blue Ice Fan (3×)");
        add("modernindustry.tooltip.turbine.status.no_steam", "Needs steam or a hot, water-fed boiler with spare capacity");
        add("modernindustry.tooltip.turbine.status.no_vat", "Mount on a Boiler Tank or pipe Steam");
        add("modernindustry.tooltip.turbine.status.no_fuel", "No Steam supplied");
        add("modernindustry.tooltip.turbine.status.running", "Generating");
        add("modernindustry.tooltip.turbine.steam", "Steam Buffer: %s / %s mB");
        add("modernindustry.tooltip.turbine.boiler_linked", "Linked to Active Create Boiler");
        add("modernindustry.tooltip.turbine.closed_loop", "Low exhaust pressure (+25% SU)");
        add("modernindustry.tooltip.fuel_engine.mode.empty", "Engine idle");
        add("modernindustry.tooltip.fuel_engine.cylinders", "%s/4 cylinders • %s pairs • %s fan-fed");
        add("modernindustry.tooltip.fuel_engine.output", "%s SU at %s RPM");
        add("modernindustry.tooltip.fuel_engine.rate", "Fuel use: %s mB per %s ticks");
        add("modernindustry.tooltip.fuel_engine.mount", "Fit cylinders around the shaft axis");
        add("modernindustry.tooltip.fuel_engine.air", "Blow a fan into an outer vent at %s+ RPM");
        add("modernindustry.tooltip.fuel_engine.bypass", "Hydrogen bypasses the cylinders");
        add("modernindustry.tooltip.fuel_engine.liquid_low", "Top up Synthetic Fuel to run the cylinders");
        add("modernindustry.tooltip.fuel_engine.refill", "Needs at least %s mB of gas");
        add("modernindustry.tooltip.fuel_engine.mode.synthetic", "Fuel: Synthetic Fuel");
        add("modernindustry.tooltip.fuel_engine.mode.hydrogen", "Fuel: Hydrogen (Buffer)");
        add("modernindustry.tooltip.fuel_engine.tank", "Tank: %s / %s mB");
        add("modernindustry.tooltip.fuel_canister.empty", "Empty (0 / %s mB)");
        add("modernindustry.tooltip.fuel_canister.filled", "%s: %s / %s mB");
        add("modernindustry.tooltip.fuel_canister.hint", "Right-click tank/engine to fill, Shift+right-click to siphon");

        // JEI
        add("modernindustry.jei.hydraulic_press", "Hydraulic Press");
        add("modernindustry.jei.electrolyzer", "Electrolyzer");
        add("modernindustry.jei.electrorefining", "Electrorefining");
        add("modernindustry.jei.centrifuge", "Centrifuge");
        add("modernindustry.jei.precision_assembler", "Precision Assembler");
        add("modernindustry.jei.vat_cooling", "Reaction Vat Cooling");
        add("modernindustry.jei.vat_cooling_rate", "%s mB/s per 16 RPM fan");
        add("modernindustry.jei.generator_fuels", "Generator Fuels");
        add("modernindustry.jei.generator_fuels.turbine", "Industrial Turbine");
        add("modernindustry.jei.generator_fuels.engine", "Fuel Engine / Fuel Burner");
        add("modernindustry.jei.generator_fuels.turbine_note", "Steam pipe or heated tank");
        add("modernindustry.jei.generator_fuels.gas_note", "Bypasses engine cylinders");
        add("modernindustry.jei.generator_fuels.engine_note", "Add cylinders for more SU");
        add("modernindustry.display_source.reaction_vat", "Cooling Vat Pool");
        add("modernindustry.display_source.fuel_burner", "Fuel Burner Heat");
        add("modernindustry.display_source.industrial_turbine", "Industrial Turbine Output");
        add("modernindustry.display_source.fuel_engine", "Fuel Engine Reserve");
        add("modernindustry.display_source.industrial_machine", "Industrial Machine Status");
        add("modernindustry.jei.chance", "%s%% chance");
        add("modernindustry.jei.heat.heated", "Heated");
        add("modernindustry.jei.heat.superheated", "Superheated");
        add("modernindustry.jei.processing_time", "%s ticks @ 16 RPM");
        add("modernindustry.jei.stress_impact", "%s SU / RPM");

        // Contraption Ponder scenes (overhead actors 2 blocks above real Create Basins / Depots / Belts)
        add("modernindustry.ponder.electrolyzer.header", "Electrolysis with the Electrolyzer");
        add("modernindustry.ponder.electrolyzer.text_1",
                "Place the Electrolyzer 2 blocks above a Create Basin filled with water");
        add("modernindustry.ponder.electrolyzer.text_2",
                "Twin electrodes reach right down into the Basin; pipe gases out the top brass nipples");
        add("modernindustry.ponder.electrolyzer.text_3",
                "Plain water splits into Hydrogen and Oxygen gas rising out the top manifold");
        add("modernindustry.ponder.electrolyzer.text_4",
                "Drop Salt into the Basin to run brine electrolysis, pooling dense Caustic Solution below");

        add("modernindustry.ponder.electrorefining_cell.header", "Dipping Ore with the Electrorefining Hoist");
        add("modernindustry.ponder.electrorefining_cell.text_1",
                "Mount the Electrorefining Cell 2 blocks above a Create Basin holding Water or Caustic Solution");
        add("modernindustry.ponder.electrorefining_cell.text_2",
                "Crushed raw ore rides the unspooling chain right down into the liquid bath");
        add("modernindustry.ponder.electrorefining_cell.text_3",
                "Water refines 1:1 into pure ingots; Caustic Solution adds a bonus ingot chance and copper sulfate");
        add("modernindustry.ponder.electrorefining_cell.text_4",
                "Pure ingots hoist back out and leave Copper Sulfate Solution in the Basin to pipe away");

        add("modernindustry.ponder.hydraulic_press.header", "Overhead High-Pressure Forging");
        add("modernindustry.ponder.hydraulic_press.text_1",
                "Leave one clear block between the press and a Depot, Belt or Basin. Power the side shaft.");
        add("modernindustry.ponder.hydraulic_press.text_2",
                "Use 100 mB Water per Iron or Copper Ingot to forge a Sheet.");
        add("modernindustry.ponder.hydraulic_press.text_3",
                "Use 100 mB Oxygen per ingot for two Sheets, or 150 mB Oxygen to roast raw ore for a bonus ingot chance.");
        add("modernindustry.ponder.hydraulic_press.text_4",
                "Over a Basin, two Iron or Copper Sheets + Water forge together into a Gear Blank");

        add("modernindustry.ponder.centrifuge.header", "Spinning Fluids in a Basin");
        add("modernindustry.ponder.centrifuge.text_1",
                "Mount the Centrifuge 2 blocks above a Create Basin; its rotor basket drops straight inside");
        add("modernindustry.ponder.centrifuge.text_2",
                "Spinning Copper Sulfate Solution separates Copper Nuggets and clean Water inside the Basin");
        add("modernindustry.ponder.centrifuge.text_3",
                "Caustic Solution recovers Salt crystals and Water so brine lines can recycle salt");
        add("modernindustry.ponder.centrifuge.text_4",
                "Use Funnels, Belts and Pipes on the Basin to automate every output");

        add("modernindustry.ponder.precision_assembler.header", "Overhead Gantry Assembly");
        add("modernindustry.ponder.precision_assembler.text_1",
                "Leave one clear block between the Precision Assembler and the Basin. Drive a side shaft.");
        add("modernindustry.ponder.precision_assembler.text_2",
                "Add an Iron or Copper Sheet, a Gear Blank and an Electron Tube to the Basin.");
        add("modernindustry.ponder.precision_assembler.text_3",
                "Supply Hydrogen to the assembler or the Basin. Each Industrial Component takes 250 mB.");
        add("modernindustry.ponder.precision_assembler.text_4",
                "The gripper seats each part on the copper table. If rotation stops, the gripper holds its position.");
        add("modernindustry.ponder.precision_assembler.text_5",
                "Collect the finished Industrial Component from the Basin. Use it in Sequenced Assembly to make an Industry Core.");

        add("modernindustry.ponder.reaction_vat.header", "Open-Topped Reaction Vat Pool");
        add("modernindustry.ponder.reaction_vat.text_1",
                "Reaction Vats merge horizontally into open pools up to 64 blocks — 1x1, 2x2, 3x3 and larger.");
        add("modernindustry.ponder.reaction_vat.text_2",
                "Pipe Volatile Electrolyte (from Caustic, Hydrogen and Coal) into the pool to make Synthetic Fuel.");
        add("modernindustry.ponder.reaction_vat.text_3",
                "Blow an Encased Fan across the pool: Air 1x, Snow/Ice 2x, or Packed/Blue Ice 3x faster.");
        add("modernindustry.ponder.reaction_vat.text_4",
                "Mode 1: Volatile Electrolyte cools into Synthetic Fuel for Burners and Fuel Engines.");
        add("modernindustry.ponder.reaction_vat.text_5",
                "Mode 2: Spent Steam condenses back into Water. A Display Link reads real output (0 mB/s when blocked).");

        add("modernindustry.ponder.fuel_burner.header", "Making Steam with a Fuel Burner");
        add("modernindustry.ponder.fuel_burner.text_1",
                "Feed Synthetic Fuel to the burner for heat. Add Oxygen for superheating.");
        add("modernindustry.ponder.fuel_burner.text_2",
                "Run a Mixer two blocks above the Basin. One bucket of Water keeps two 500 mB batches circulating.");
        add("modernindustry.ponder.fuel_burner.text_3",
                "Set the Smart Fluid Pipe to Steam so the pump leaves the Water in the Basin.");
        add("modernindustry.ponder.fuel_burner.text_4",
                "Pump Spent Steam to a fan-cooled Reaction Vat. Filter the return pipe for Water and send it back to this Basin.");

        add("modernindustry.ponder.industrial_turbine.header", "Realistic Steam Power Plant");
        add("modernindustry.ponder.industrial_turbine.text_1",
                "Heat four connected Fluid Tanks with a Fuel Burner running on Synthetic Fuel.");
        add("modernindustry.ponder.industrial_turbine.text_2",
                "Fit a Steam Whistle and pump Water continuously. Each boiler level needs 10 mB per tick.");
        add("modernindustry.ponder.industrial_turbine.text_3",
                "Mount the turbine facing out. Turbines share spare heat after Steam Engines. You can also pipe Steam directly into a non-shaft face.");
        add("modernindustry.ponder.industrial_turbine.text_4",
                "A fan-cooled vat turns Spent Steam into Water. Keep exhaust below three quarters full for 25 percent more SU.");
        add("modernindustry.ponder.industrial_turbine.text_5",
                "Return condensed Water to the boiler tank to close the loop. Use Display Links and comparators to monitor.");

        add("modernindustry.ponder.engine_cylinder.header", "Building a Radial Fuel Engine");
        add("modernindustry.ponder.engine_cylinder.text_1",
                "Start with a Fuel Engine. Pipe Synthetic Fuel into the back and take rotation from the front.");
        add("modernindustry.ponder.engine_cylinder.text_2",
                "Place a Cylinder against the crankcase with its vent facing out. Each adds 1024 SU and burns 1 mB per 4 ticks.");
        add("modernindustry.ponder.engine_cylinder.text_3",
                "Match it on the opposite side for a 512 SU balance bonus. This pair delivers 3584 SU at 32 RPM.");
        add("modernindustry.ponder.engine_cylinder.text_4",
                "Two balanced pairs give 6144 SU. A full bucket lasts 40 seconds. Hydrogen bypasses the cylinders.");
        add("modernindustry.ponder.engine_cylinder.text_5",
                "Blow an Encased Fan straight into a vent at 32 RPM or faster. Each adds 512 SU. Feed all four for 8192 SU.");

        add("modernindustry.ponder.fuel_engine.header", "Compact Fuel Engine");
        add("modernindustry.ponder.fuel_engine.text_1",
                "The Fuel Engine is a simple, standalone kinetic generator for machines and outposts");
        add("modernindustry.ponder.fuel_engine.text_2",
                "Right-click with a Synthetic Fuel Bucket or Fuel Canister (or pipe it in) for 1024 SU at 32 RPM — 200s per bucket");
        add("modernindustry.ponder.fuel_engine.text_3",
                "Hydrogen gas also works as an emergency buffer fuel (256 SU at 16 RPM), draining rapidly");
        add("modernindustry.ponder.fuel_engine.text_4",
                "Use the front shaft and rear fuel pipe. Ponder an Engine Cylinder to expand the four free sides.");

        // Advancements
        add("advancements.modernindustry.root.title", "Create: Modern Industry");
        add("advancements.modernindustry.root.description", "Rotation, chemistry and modern factories");
        add("advancements.modernindustry.first_gas.title", "First Gas");
        add("advancements.modernindustry.first_gas.description",
                "Build an Electrolyzer to split water into hydrogen and oxygen");
        add("advancements.modernindustry.electrorefining.title", "Electrorefining");
        add("advancements.modernindustry.electrorefining.description",
                "Build an Electrorefining Cell to process crushed raw ore in Water or Caustic baths");
        add("advancements.modernindustry.first_component.title", "Industrial Component");
        add("advancements.modernindustry.first_component.description",
                "Assemble an Industrial Component from a sheet, gear, electron tube and hydrogen");
        add("advancements.modernindustry.first_salt.title", "Salty Beginnings");
        add("advancements.modernindustry.first_salt.description",
                "Evaporate heated water in a Basin to obtain Salt for brine electrolysis");
        add("advancements.modernindustry.industry_core.title", "Heart of the Factory");
        add("advancements.modernindustry.industry_core.description",
                "Complete an Industry Core using Chlorine, a Copper Sheet and pressing");
        add("advancements.modernindustry.reaction_vat.title", "Open-Air Alchemy");
        add("advancements.modernindustry.reaction_vat.description",
                "Build a Reaction Vat pool to condense fuels and drive Industrial Turbines");
        add("advancements.modernindustry.volatile_electrolyte.title", "Volatile Chemistry");
        add("advancements.modernindustry.volatile_electrolyte.description",
                "Mix Caustic Solution, Hydrogen and Coal in a heated Basin for Volatile Electrolyte");
        add("advancements.modernindustry.synthetic_fuel.title", "Chilled Fuel");
        add("advancements.modernindustry.synthetic_fuel.description",
                "Cool Volatile Electrolyte with an Encased Fan (and Snow/Ice) into Synthetic Fuel");
        add("advancements.modernindustry.fuel_burner.title", "Liquid Boiler Heat");
        add("advancements.modernindustry.fuel_burner.description",
                "Craft a Fuel Burner to heat a Create Fluid Tank boiler (add Oxygen for Seething heat)");
        add("advancements.modernindustry.steam_bucket.title", "Under Pressure");
        add("advancements.modernindustry.steam_bucket.description",
                "Collect pressurized Steam in a bucket to filter Smart Fluid Pipes or feed Industrial Turbines");
        add("advancements.modernindustry.industrial_turbine.title", "Factory-Scale Rotation");
        add("advancements.modernindustry.industrial_turbine.description",
                "Build an Industrial Turbine driven by Steam or an active Create boiler tank");
        add("advancements.modernindustry.fuel_engine.title", "Pocket Power");
        add("advancements.modernindustry.fuel_engine.description",
                "Craft a compact Fuel Engine for outposts and standalone contraptions");
        add("advancements.modernindustry.fuel_canister.title", "Refuel on the Go");
        add("advancements.modernindustry.fuel_canister.description",
                "Craft a portable 4000 mB Fuel Canister");
    }
}
