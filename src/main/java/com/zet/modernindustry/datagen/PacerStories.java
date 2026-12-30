package com.zet.modernindustry.datagen;

import java.util.function.BiConsumer;

/** Shared caption sources for Ponder's editing mode and the language provider. */
public enum PacerStories {
    CAVITY("pacer_cavity", "Mining a PACER cavity",
            "Probe the whole site in loaded chunks. The cavity must fit inside Rock Salt.",
            "Line a straight shaft with 8 to 96 Borehole Casings. Count the last ring in the ceiling.",
            "Mount the Cavity Dissolver on top. Set the size with an empty hand, then supply water and rotation.",
            "Each block takes 250 mB of water and yields four Salt. Extract Salt to keep the drill moving.",
            "Center the Residue Sump Drain below the clear shaft. Place a Hopper or Funnel beneath it to collect byproducts.",
            "Face a Spray Nozzle inward just below the ceiling (no pipe needed). For this rounded cut, place it two blocks from the shaft.",
            "Use two nozzles for a lined box. Never mix liner and salt walls.",
            "Drain and remove the Dissolver. Install a Wellhead Flange in its place, then build the surface plant."),
    DOME("pacer_dome", "Sealing the surface plant",
            "Bring the borehole through a solid floor. The Wellhead Flange sits directly on its top ring.",
            "Face the Console away from the Flange. Fit the Blast Valve across the Flange on the opposite side.",
            "Face the Gas Scrubber into the Console. Drive its side shaft and collect Vent Gas from the top.",
            "Mount the Drop Breech above the Flange. A Chute can feed charges from a Mechanical Arm or belt.",
            "Keep a Primary Heat Exchanger inside the dome. Hot salt leaves below the Blast Valve when it reopens.",
            "Fit a Pressure Relief Valve inside (no pipe needed). At 90 percent gas it vents into the dome. Keep the Scrubber turning.",
            "Close the room within 2,048 air blocks (about 12³ inside). A stepped arch works. Keep the turbine hall outside.",
            "A missing pane breaks the seal. Follow the red marker and the coordinates in your Goggles to repair it.",
            "Use a Display Link on the Flange to read seal, pressure and depth. Wrench a casing to see the drop.",
            "Load only a formed plant. Assisted mode sprays and seals before release. An unlinked Breech can drop a live charge."),
    POWER("pacer_power", "Closing the salt and steam loops",
            "Pump hot salt from beneath the surface Blast Valve into the rear of the Primary Heat Exchanger.",
            "Return cooled salt from the bottom to the Wellhead Flange. Feed water to either blue side port.",
            "At 16 rings, 100 salt-eq boils 21 mB Supercritical Steam (20x dense) or 424 mB ordinary Steam. Empty-hand click selects mode.",
            "Feed steam from the top or front to the turbine bank. Leave exhaust space or the rotors will stop.",
            "Route Spent Steam into a connected Reaction Vat. Blow air across it with Encased Fans.",
            "Pump water back to the blue inlet. A Display Link on any vat shows actual pool output over the last second.",
            "Drive the Gas Scrubber beside the Console. It clears the primary circuit first, then the dome.",
            "Collect Vent Gas from the top. Leave space for the next pulse or feed a Spout for high-yield capsules.",
            "Crank until turbines drive the pumps. Give fans and scrubber separate shafts."),
    MANUAL("pacer_manual", "Running the surface plant in Manual mode",
            "Manual mode requires a vertical Create Fluid Valve directly below the Blast Valve, driven through a Gearshift. Positive RPM opens it.",
            "Face the Scrubber into the Console beside the Wellhead Flange. Power the side shaft to recover Vent Gas.",
            "Wrench the Console or Scrubber front. Amber is Standby, green Assisted and blue Manual.",
            "Pair a Link on the Scrubber front with one on the Gearshift. Wrench the Gearshift Link into receiver mode.",
            "Place the spray button under the Scrubber. Use a fresh pulse.",
            "When Goggles show Ready, press once to spray for 20 ticks.",
            "The Console reverses the Gearshift at signal 15. Wait for the valve to seal.",
            "At −32 RPM, sealing takes at least 10 ticks. Wait for Goggles to show Sealed · Power Drop Breech to release.",
            "For Pulse 2, power the Drop Breech on top of the Flange once. The valve reopens after the hold.",
            "An early pulse or an unlinked breech drops a live charge. Right-click empty-handed to cancel before Pulse 2."),
    MEGA("pacer_mega", "Building the Mega Turbine Hall",
            "Build outside the dome. Set the Mega Steam Turbine at the center of the rotor, facing the output shaft.",
            "Keep the inner 3 × 3 ring empty and frame it with 16 outer casings to complete the 5 × 5 × 1 turbine.",
            "Pipe Steam down into the top-center casing and drain Spent Steam from the bottom-center casing.",
            "Fit the shaft on the front. One stage at 64 RPM delivers 131,072 SU on Steam or 262,144 on Supercritical Steam.",
            "At ¾ full, exhaust cuts power. A full tank stops the rotor.",
            "Start extra fans with a Threshold Switch."),
    DISSOLVER("cavity_dissolver", "Solution Mining with the Cavity Dissolver",
            "Place the Cavity Dissolver directly above a straight column of 8 to 96 Borehole Casings inside Rock Salt.",
            "Right-click empty-handed to cycle outer cavity size from 7 × 7 × 7 up to 15 × 15 × 15.",
            "Pump in water and drive the side shaft. An extracting Funnel sends four Salt per 250 mB to the Hopper.",
            "The auger cuts a rounded cavity below the last casing. Leave the walls intact.",
            "Any non-salt block inside stops excavation cleanly. Check outer walls too before assembling.",
            "Drain the water, clear the Salt slot, remove the rig and fit a Wellhead Flange in the same spot."),
    BREECH("drop_breech", "Drop Breech Safety and Charges",
            "Load Standard Pulse Charges or High-Yield Capsules through the top with a Chute, belt or Arm.",
            "A redstone pulse on an unlinked Breech drops a live charge. Keep this input off.",
            "A live charge can break blocks and PACER panels. Check the link before loading.",
            "Set the Breech on a Wellhead Flange. Check in Goggles that the full plant has formed.",
            "In Manual mode, wait for Sealed in Goggles before sending Pulse 2. Right-click empty-handed to unload."),
    RELIEF("pressure_relief_valve", "Managing Pressure with the Relief Valve",
            "Place at least one Pressure Relief Valve inside the sealed Containment Dome.",
            "At 90 percent primary Vent Gas (14,400 mB default), the brass cap lifts and bleeds excess gas down to 75 percent.",
            "Keep the Gas Scrubber turning: it clears primary gas first, then draws down dome gas out the top.",
            "Venting into an open dome or exceeding the dome gas cap (16,000 mB default) can break the valve and nearby glass.",
            "Repair the seal before restarting. Build the turbine hall outside the dome."),
    FLASH("flash_exchanger", "Reheat Cascade with the Flash Exchanger",
            "Connect up to 6 Flash Heat Exchangers (3 by 2 by 1) to scale salt throughput in parallel.",
            "Drain the output, then right-click empty-handed to select Supercritical, Pressurized, or ordinary Steam.",
            "Each mode pauses if core heat is too low or the console is unloaded, unless fed Critical Molten Salt.",
            "Cascade exhaust through Mega Turbines: Supercritical yields Pressurized, which yields Steam, then Spent Steam."),
    ACCUMULATOR("thermal_accumulator", "Storing Heat in the Thermal Accumulator",
            "Stack Thermal Accumulators up to 3 by 3 by 5 to bank bomb heat at low ambient loss.",
            "Feed hot salt into the top and drain cold salt from the bottom; East and West refill the cold loop.",
            "North and South discharge reheated Superheated Molten Salt on demand to your heat exchangers.",
            "Attach a Create Threshold Switch to read core heat percentage and auto-fire the next PACER pulse."),
    BYPRODUCTS("pacer_byproducts", "Harvesting Detonation Byproducts",
            "Each pulse deposits Irradiated Salt and Ash into the Residue Sump Drain. Extract from below or the sides.",
            "High-Yield shots also leave a trace Helium-3 discovery drop on the bottom port of the Gas Scrubber.",
            "Crack Vent Gas with water in a Centrifuge for Helium-3, Hydrogen, and Ash — or save it for High-Yield capsules.",
            "Wash Irradiated Salt for Salt, Heavy Water, and Fused Salt Crystals; refine Ash with Caustic for nuggets and Redstone.",
            "Combine a High-Yield Capsule, Helium-3, Fused Salt Crystal, and Sturdy Sheet for a Catalytic Fusion Capsule.");

    public final String id;
    public final String title;
    private final String[] captions;

    PacerStories(String id, String title, String... captions) {
        this.id = id;
        this.title = title;
        this.captions = captions;
    }

    public String caption(int number) {
        return captions[number - 1];
    }

    static void add(BiConsumer<String, String> translations) {
        for (PacerStories story : values()) {
            String prefix = "modernindustry.ponder." + story.id + ".";
            translations.accept(prefix + "header", story.title);
            for (int i = 1; i <= story.captions.length; i++)
                translations.accept(prefix + "text_" + i, story.caption(i));
        }
    }
}
