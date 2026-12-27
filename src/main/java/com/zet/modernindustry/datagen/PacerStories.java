package com.zet.modernindustry.datagen;

import java.util.function.BiConsumer;

/** Shared caption sources for Ponder's editing mode and the language provider. */
public enum PacerStories {
    CAVITY("pacer_cavity", "Building a sealed PACER chamber",
            "Start with a Sump Drain in the middle of the floor. Fit a Blast Valve directly beneath it.",
            "Build a hollow 7 × 7 × 7 shell of Cavity Liners. Keep the inside empty.",
            "Face at least two Spray Nozzles inward in the top two wall rows. Pump Molten Salt into their backs.",
            "Close the roof around a central Drop Breech. Feed charges from above.",
            "Fit one outward-facing Console. Armored Viewports can replace liners. Gold seams show a sealed shell.",
            "Back 60 percent of the flat panels with Rock Salt or Poured Concrete. Goggles show the new salt requirement.",
            "Set a Depot as the Mechanical Arm's input. Drop charges into the Chute on the breech. Drive the arm with a cogwheel.",
            "Wrench the Console to cycle modes. Green means Assisted, blue means Manual and amber means Standby on a sealed chamber.",
            "Right-click with an empty hand to start Assisted operation. The Console waits for room in the hot tank.",
            "Inside the sealed chamber, the nozzles spray first. The valve closes before the charge drops.",
            "After the pulse, pump Superheated Molten Salt from the bottom of the reopened valve.",
            "Force-Fire can rupture the chamber. Keep redstone away from the top of the Drop Breech while the override is armed."),
    POWER("pacer_power", "Circulating salt, recovering gas and timing a pulse",
            "Pump Superheated Molten Salt into the rear of a Primary Heat Exchanger. The cooled salt leaves below.",
            "Return that salt to the Spray Nozzles. Feed clean Water to either blue side port.",
            "Each batch cools 100 mB of salt and boils 200 mB of Water. Take Steam from the top or front.",
            "Split the Steam between Industrial Turbines. A full exhaust stops a pipe-fed turbine.",
            "Pump Spent Steam into fan-cooled Reaction Vats. Send the condensed Water back to the side ports.",
            "Face the Gas Scrubber into the Console and drive its side shaft. Full gas storage can stop further pulses.",
            "Take Vent Gas from the top. Use a Spout to fill High-Yield Fusion Capsules.",
            "Place a Display Link on a free face of the Scrubber to monitor the chamber from your control room.",
            "Optionally fit a vertical Fluid Valve and Gearshift below the Blast Valve. See Operating PACER in Manual mode for full two-pulse wiring."),
    MANUAL("pacer_manual", "Operating PACER in Manual mode",
            "Manual mode requires a vertical Create Fluid Valve directly below the Blast Valve, driven through a Gearshift. Positive RPM opens it.",
            "Power the Gas Scrubber side shaft so it can relay console interactions and scrub Vent Gas.",
            "Wrench the front of the Console or Scrubber to cycle Amber (Standby), Green (Assisted) and Blue (Manual). Deployers cannot pick Manual.",
            "Mount a transmitting Redstone Link on the Scrubber front and a matching receiver on the Gearshift. Wrench the Gearshift Link into receiver mode.",
            "Place a button directly below the Scrubber (or in front and below a bare Console). This input accepts rising edges only.",
            "Wait for Goggles to show Ready · Pulse below the scrubber to spray, then press once to start Spraying (20 ticks). The charge stays unspent.",
            "After spraying, the Console outputs redstone 15 to reverse the Gearshift. Early pulses before a full seal are ignored.",
            "Once reversed to closed (320+ RPM-ticks negative, e.g. 5 ticks at -64 RPM), Goggles show Sealed · Pulse again to release.",
            "Let the input go off, then pulse again to consume, drop and fire. After the hold (45 ticks default), the signal clears to reopen the valve.",
            "Held, early or post-reload pulses are ignored. Empty-hand right-click enters Standby and keeps the charge if stopped before Pulse 2."),
    MEGA("pacer_mega", "Assembling the Mega Steam Turbine",
            "Face the Mega Steam Turbine forward. Craft the turbine (5 × 5), shaft (3 × 5) and casings (3 × 3) in Mechanical Crafters.",
            "Keep the inner 3 × 3 ring empty and frame it with 16 outer casings to complete the 5 × 5 × 1 turbine.",
            "Pipe Steam down into the top-center casing and drain Spent Steam from the bottom-center casing.",
            "Attach a heavy Mega Turbine Shaft to the front bearing. Use a 2:1 gear ratio to link a 32 RPM bank.",
            "Keep exhaust below three quarters for full power. A full tank stops the rotor until the condensers catch up.",
            "Fit a Threshold Switch to the exhaust buffer. Use its signal to start extra cooling fans before the tank fills.");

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
