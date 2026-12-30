package com.zet.modernindustry.datagen;

import java.util.function.BiConsumer;

/**
 * Create-style Hold [Shift] for Summary hover tooltips for all 27 blocks and 7
 * key functional items. Keys match Create's {@code ItemDescription.fillBuilder}
 * format ({@code .tooltip.summary}, {@code .conditionN}, {@code .behaviourN},
 * {@code .controlN}, {@code .actionN}).
 */
final class ModTooltips {
    private ModTooltips() {}

    static void add(BiConsumer<String, String> add) {
        // --- PACER v2.0 Blocks (17) ---
        item(add, "block.modernindustry.rock_salt",
                "Dense crystalline salt found in Overworld domes or packed from _4 Salt_.",
                "Used as a pure Cavity Shell",
                "Forms a valid self-sealing chamber (_1.35×_ thermal bonus) with at least _1 Spray Nozzle_.",
                "Placed behind Cavity Liners",
                "Grants the _1.35×_ salt backing bonus and lower ambient heat loss when covering at least _60 percent_ of wall faces.");

        item(add, "block.modernindustry.cavity_liner",
                "Blast-resistant panel for building lined _7³–15³_ PACER cavities.",
                "When Assembled",
                "Locks to resist pulse blasts and requires _2+ Spray Nozzles_. Do not mix with bare _Rock Salt_ shells.",
                "When Backed",
                "Cover _60 percent+_ of flat outer faces with vanilla _Concrete_ (_1.15×_) or _Rock Salt_ (_1.35×_).");

        item(add, "block.modernindustry.armored_viewport",
                "Reinforced glazed panel for inspecting sealed _PACER_ cavities.",
                "When Placed in a Lined Cavity",
                "Acts identically to a _Cavity Liner_ and locks automatically when the plant forms.");

        item(add, "block.modernindustry.drop_breech",
                "Releases _Pulse Charges_ straight down into a cavity or target below.",
                "Unlinked (Standalone)",
                "Powering with a _redstone pulse_ drops a live bomb (_6.0_ / _12.0_ blast) that breaks even _PACER panels_!",
                "Mounted on a Wellhead Flange",
                "Connects to the console magazine. In _Manual_ mode, power here for _Pulse 2_ only after _Sealed_ shows.");

        item(add, "block.modernindustry.spray_nozzle",
                "Injects cooled _Molten Salt_ into a sealed PACER cavity before detonation.",
                "Placement",
                "Mount in the _top two side wall rows_ facing inward. Use _1+_ for _Rock Salt_ or _2+_ for lined boxes.");

        item(add, "block.modernindustry.sump_drain",
                "Floor collector beneath the cavity that accumulates detonation byproducts after each pulse.",
                "Extraction",
                "Place a _Hopper_, _Chute_, or _Brass Funnel_ underneath or on a side to collect _Irradiated Salt_, _Irradiated Ash_, and _Fused Salt Crystals_.");

        item(add, "block.modernindustry.blast_valve",
                "Surface isolation port sitting opposite the _Console_ across the _Wellhead Flange_.",
                "Hot Salt Outlet",
                "Pipe _Superheated Molten Salt_ out from the _bottom face_. In _Manual_ mode, fit a vertical _Fluid Valve_ and _Gearshift_ below.");

        item(add, "block.modernindustry.pacer_console",
                "Brain of a _Project PACER_ station, managing fluid loops, dome seal, and pulse safety.",
                "Wrench the Front",
                "Cycles _Standby_, _Assisted_, and _Manual_ mode (also works on the _Scrubber_ front).",
                "Right-Click (Empty Hand)",
                "Starts or stops operation. Requires local salt and heat headroom to pulse. Legacy _1.x_ boxes stay in _Standby_ for recovery.");

        item(add, "block.modernindustry.heat_exchanger",
                "Transfers pulse heat from _Superheated Molten Salt_ into _Supercritical Steam_ or ordinary _Steam_.",
                "Port Layout & Mode",
                "_Rear_: hot salt in. _Bottom_: cold salt out. _Blue sides_: Water in. _Top/Front_: output. Empty-hand click toggles mode when empty.",
                "Output Density",
                "_100 salt-eq_ makes _20–33 mB Supercritical Steam_ (_20×_ dense) or _400–660 mB_ ordinary _Steam_ across _8–96 rings_.");

        item(add, "block.modernindustry.gas_scrubber",
                "Kinetic extractor that recovers _Vent Gas_ and trace _Helium-3_ from the console and sealed dome.",
                "Placement & Signal",
                "Face into the _PACER Console_ and power a side shaft. Pumps _Vent Gas_ out the _top_ and _Helium-3_ drops out the _bottom_.",
                "Manual Control",
                "Emits _redstone 15_ after spraying to reverse the _Gearshift_. Place _Pulse 1_ button below.");

        item(add, "block.modernindustry.mega_turbine",
                "Center hub of the massive _5×5×1_ _Mega Steam Turbine_.",
                "Multiblock Frame",
                "Surround an empty _3×3_ interior with _16 Mega Turbine Casings_. At _64 RPM_, one stage delivers _262,144 SU_ on _Supercritical Steam_ or _131,072 SU_ on _Pressurized Steam_ or _Steam_ by default.",
                "Exhaust Rule",
                "Keep the _exhaust tank_ below _three quarters_ full to maintain rated output.");

        item(add, "block.modernindustry.mega_turbine_casing",
                "Structural frame block for the _5×5×1_ _Mega Steam Turbine_.",
                "Pipe Manifolds",
                "Connect _Steam_ to the _top-center_ casing and drain _Spent Steam_ from the _bottom-center_ casing.");

        item(add, "block.modernindustry.mega_turbine_shaft",
                "Heavy front output relay for the _Mega Steam Turbine_.",
                "Transmission",
                "Extends the _64 RPM_ output shaft with _0 SU_ stress impact. Gear down _2:1_ for _32 RPM_ lines.");

        item(add, "block.modernindustry.borehole_casing",
                "Vertical shaft segment linking the surface _Wellhead Flange_ to the underground cavity.",
                "Integrated Riser",
                "Stack _8–96 rings_ straight down (count the ceiling ring). Moves salt and gas with _no underground pumps_.",
                "Right-Click with Wrench",
                "Toggles a clear _inspection window_ to watch falling charges pass through.");

        item(add, "block.modernindustry.wellhead_flange",
                "Surface manifold anchoring the _Containment Dome_ directly above a _Borehole Casing_ shaft.",
                "Horizontal Ports",
                "Takes cooled _Molten Salt_, drains _Superheated Salt_, or supplies _filtered Vent Gas_ on the surface.",
                "Display Link",
                "Reports dome seal, gas pressure, ring count, and depth efficiency multiplier.");

        item(add, "block.modernindustry.cavity_dissolver",
                "Kinetic solution-mining rig that carves rounded _Rock Salt_ caverns using _Water_.",
                "Setup & Mining",
                "Mount over _8–96 Borehole Casings_. Supply rotation and _Water_. Extract _4 Salt_ per _250 mB_ with a Funnel.",
                "Right-Click (Empty Hand)",
                "Cycles target outer size (_7³–15³_). Stops at non-salt obstructions. Drain and swap for a _Wellhead Flange_ when done.");

        item(add, "block.modernindustry.pressure_relief_valve",
                "Safety stack that bleeds excess _Vent Gas_ inside a sealed _Containment Dome_.",
                "Automatic Bleed",
                "Opens at _90 percent_ primary gas (_14,400 mB_ default) and vents down to _75 percent_ (_12,000 mB_) while the _Scrubber_ clears it.",
                "If Unsealed or Overpressured",
                "Venting into an open dome or exceeding the dome gas cap (_16,000 mB_ default) can break the valve and nearby glass.");

        // --- Machines & Power Blocks (10) ---
        item(add, "block.modernindustry.hydraulic_press",
                "Overhead pressurized forge operating _2 blocks_ above a _Depot_, _Belt_, or _Basin_.",
                "Pressure Fluids",
                "_Water_: 1 sheet per ingot (or _Gear Blank_ in a Basin). _Oxygen_: _2 sheets_ per ingot or ore roasting.");

        item(add, "block.modernindustry.electrolyzer",
                "Overhead electrochemical cell mounted _2 blocks_ above a _Create Basin_.",
                "Fluid Ports",
                "_Rear_: Water in. _Left/Rear/Top_: Hydrogen out. _Right/Front/Top_: Oxygen/Chlorine. _Bottom_: Caustic.");

        item(add, "block.modernindustry.electrorefining_cell",
                "Overhead dipping hoist mounted _2 blocks_ above a _Create Basin_.",
                "Baths",
                "Refines crushed raw ore _1:1_ in _Water_, or with a _bonus ingot chance_ and _Copper Sulfate_ in _Caustic Solution_.");

        item(add, "block.modernindustry.centrifuge",
                "Overhead fluid separator mounted _2 blocks_ above a _Create Basin_.",
                "Recovery",
                "Spins _Copper Sulfate_ into Copper Nuggets + Water, _Caustic_ into Salt + Water, and Rotten Flesh into Leather.");

        item(add, "block.modernindustry.precision_assembler",
                "Automated overhead gantry mounted _2 blocks_ above a _Create Basin_.",
                "Recipe",
                "Combines a Sheet, _Gear Blank_, _Electron Tube_, and _250 mB Hydrogen_ into an _Industrial Component_.");

        item(add, "block.modernindustry.reaction_vat",
                "Open-topped cooling pool merging horizontally up to _64 connected vats_.",
                "Fan Cooling",
                "_Air_: 1×. _Snow/Ice_: 2×. _Packed/Blue Ice_: 3×. Condenses _Spent Steam → Water_ or _Electrolyte → Fuel_.",
                "Display Link",
                "Reports actual pool output over the past second (_0 mB/s_ when blocked).");

        item(add, "block.modernindustry.fuel_burner",
                "Liquid-fueled burner that heats a _Basin_ or _Create Fluid Tank_ boiler.",
                "Heat Tiers",
                "_Hydrogen_: Passive gas buffer. _Synthetic Fuel_: Kindled heat. Add _Oxygen_ for _Seething_ heat.");

        item(add, "block.modernindustry.industrial_turbine",
                "Compact rotary turbine driven by a _Create boiler tank_ or piped _Steam_.",
                "Performance",
                "Produces _2,560 SU @ 32 RPM_. Keep the _exhaust tank_ below _three quarters_ full for _25 percent more SU_.");

        item(add, "block.modernindustry.fuel_engine",
                "Standalone kinetic generator for outposts and radial expansions.",
                "Fuels & Ports",
                "_Rear_: fuel in. _Front_: shaft out. _Synthetic Fuel_: _1,024 SU @ 32 RPM_. _Hydrogen_ bypasses cylinders (_256 SU @ 16 RPM_).");

        item(add, "block.modernindustry.engine_cylinder",
                "Radial power expansion mounted around the sides of a _Fuel Engine_.",
                "Balancing & Cooling",
                "Point vent outward (_+1,024 SU_). Opposite pairs add _+512 SU_. Blow a _32+ RPM Encased Fan_ into vents for _+512 SU_ each.");

        item(add, "block.modernindustry.flash_exchanger",
                "Multi-port tube-bundle exchanger (_up to 6 blocks_, _3×2×1_) scaling salt throughput in parallel.",
                "Modes & Thresholds",
                "Outputs _Supercritical Steam_ (min three quarters core heat), _Pressurized Steam_, or _Steam_. Pauses if the linked console is unloaded. _Critical Molten Salt_ boosts yield by half.",
                "Right-Click Empty Hand",
                "Cycles output fluid mode when the output buffer is empty.");

        item(add, "block.modernindustry.thermal_accumulator",
                "Insulated molten-salt battery (_up to 3×3×5_) losing only _2 parts in 100_ per Minecraft day.",
                "Ports & Automation",
                "_Top_: hot salt in. _Bottom_: cold salt out. _East/West_: cold loop in. _North/South_: reheated salt out. Attach a _Threshold Switch_ to read core heat.");

        // --- Key Functional Items (7) ---
        item(add, "item.modernindustry.salt_dome_probe",
                "Handheld seismic finder that locates nearby _Rock Salt_ deposits.",
                "When Used",
                "Scans already-loaded chunks (_6 chunks_, _Y -48 to 56_) for the nearest _Rock Salt_ block and reports bearing, distance, and Y.");

        item(add, "item.modernindustry.standard_pulse_charge",
                "Primary fuel charge for _Project PACER_ chambers.",
                "Warning",
                "Safe inside a formed plant. If dropped from an unlinked or early _Drop Breech_, triggers a _6.0_ destructive blast.");

        item(add, "item.modernindustry.high_yield_fusion_capsule",
                "Upgraded _2.5×_ batch charge crafted with recovered _Vent Gas_.",
                "Warning",
                "Safe inside a formed plant. If dropped from an unlinked or early _Drop Breech_, triggers a _12.0_ destructive blast.");

        item(add, "item.modernindustry.catalytic_fusion_capsule",
                "Prestige aneutronic capsule delivering _1.5× High-Yield heat_ and _half the Vent Gas_.",
                "Thermal Peak",
                "Adds _37.5 percent_ of capacity by default. _Tier 4_ starts at _80 percent_ when heating. Check the Console with _Goggles_.");

        item(add, "item.modernindustry.pacer_manual",
                "Illustrated _12-page_ lectern-ready guide to _Project PACER 2.1_.",
                "When Used",
                "Read in hand or place on a _Lectern_ for step-by-step borehole, dome, and Manual wiring reference.");

        item(add, "item.modernindustry.fuel_canister",
                "Portable _4,000 mB_ pressurized canister for fuels and gases.",
                "Right-Click Tank or Engine",
                "Transfers fluid into the target block.",
                "Shift + Right-Click",
                "Siphons fluid back into the canister.");

        item(add, "item.modernindustry.industry_core",
                "Precision centerpiece used to craft _PACER Consoles_ and _Fusion Capsules_.",
                "Production",
                "Completed via _Sequenced Assembly_ using an _Industrial Component_, _Chlorine_, and _Copper Sheet_.");

        item(add, "item.modernindustry.industrial_component",
                "Multi-part mechanical module used in high-tier machines and _Industry Cores_.",
                "Production",
                "Assembled in the _Precision Assembler_ with _Hydrogen_.");
    }

    private static void item(BiConsumer<String, String> add, String base, String summary, String... pairs) {
        add.accept(base + ".tooltip.summary", summary);
        // Create stops reading each group at the first missing index.
        int controls = 0, conditions = 0;
        for (int i = 0; i < pairs.length; i += 2) {
            String kind = pairs[i];
            if (kind.startsWith("Right-Click") || kind.startsWith("Shift +") || kind.startsWith("Wrench")) {
                int n = ++controls;
                add.accept(base + ".tooltip.control" + n, kind);
                add.accept(base + ".tooltip.action" + n, pairs[i + 1]);
            } else {
                int n = ++conditions;
                add.accept(base + ".tooltip.condition" + n, kind);
                add.accept(base + ".tooltip.behaviour" + n, pairs[i + 1]);
            }
        }
    }
}
