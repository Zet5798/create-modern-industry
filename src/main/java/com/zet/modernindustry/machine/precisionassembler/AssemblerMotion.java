package com.zet.modernindustry.machine.precisionassembler;

import net.minecraft.world.item.ItemStack;

/**
 * One mechanical cycle, sampled in model pixels. The pickup line is above the
 * front rim of the Basin and the rising work table is behind it. Each pass
 * returns through the same safe height before the next downstroke.
 */
public final class AssemblerMotion {
    public static final int MAX_PARTS = 3;

    /** Read-only view shared by the Basin, Ponder and the recipe viewer. */
    public interface Workpiece {
        ItemStack getAssemblyPart(int index);
        ItemStack getActiveDisplayOutput();

        default int displayedPartCount() {
            return !getAssemblyPart(2).isEmpty() ? 3 : !getAssemblyPart(1).isEmpty() ? 2
                    : !getAssemblyPart(0).isEmpty() ? 1 : 0;
        }
    }

    public static final float PLACE_END = .72f;
    public static final float JOIN = .80f;
    public static final float FRONT_Z = 3.55f;
    public static final float TABLE_Z = 9.45f;
    private static final float TRAVEL_Y = -3.2f;
    private static final float PICKUP_Y = -15.92f;
    private static final float WORK_Y = -10.6f;
    private int step;
    private float slideX, slideZ, toolY, tableY, opening, tilt, delivery;
    private boolean holding, seated, showOutput;

    private static float ease(float t, float start, float end) {
        float u = Math.clamp((t - start) / (end - start), 0f, 1f);
        return u * u * (3 - 2 * u);
    }

    private static float mix(float start, float end, float t) {
        return start + (end - start) * t;
    }

    public static float seatX(int index) {
        return index == 0 ? 0f : index == 1 ? -1f : 1f;
    }

    public static float seatHeight(int index) {
        return .78f + index * .57f;
    }

    public void sample(float progress, int parts) {
        float t = Math.clamp(progress, 0f, 1f);
        int count = Math.clamp(parts, 1, MAX_PARTS);
        float cycles = t * count / PLACE_END;
        step = Math.min((int) cycles, count - 1);
        float local = Math.min(1f, cycles - step);
        float grip = ease(local, .23f, .31f) - ease(local, .77f, .84f);
        holding = local >= .27f && local < .80f;
        seated = local >= .80f;
        showOutput = t >= JOIN && t < .985f;
        delivery = ease(t, .88f, .985f);
        tableY = mix(1f, WORK_Y, ease(t, 0, .10f) - ease(t, .95f, 1));
        int last = count - 1;
        float extended = ease(t, 0, .12f) - ease(t, .86f, 1f);
        float lift = ease(local, .06f, .23f) - ease(local, .31f, .48f);
        float across = ease(local, .44f, .62f);
        float lower = ease(local, .62f, .76f) - ease(local, .84f, .98f);
        float returnHome = step < last ? ease(local, .88f, 1f) : ease(t, PLACE_END, .76f);
        float pickupX = step == 0 ? -3.38f : step == 1 ? 3.38f : -2.35f;
        float reach = ease(local, 0f, .14f);
        slideX = mix(pickupX * reach, seatX(step), across) * (1 - returnHome);
        float retract = step < last ? returnHome : ease(t, .835f, .935f);
        slideZ = (TABLE_Z - FRONT_Z) * across * (1 - retract);
        toolY = mix(0, TRAVEL_Y, extended);
        toolY = mix(toolY, PICKUP_Y, lift);
        toolY = mix(toolY, tableY + seatHeight(step), lower);
        // Seat the final rivet only after the fingers have released the part.
        float rivet = ease(t, .75f, .786f) - ease(t, .804f, .846f);
        // The welding tip is recessed 0.58 px behind the jaw tips. Leave
        // 0.14 px for the top face of the nearly flat item on the jig.
        toolY = mix(toolY, WORK_Y + seatHeight(count - 1) - .44f, rivet);
        opening = 1 - grip;
        tilt = 74 * ease(local, .50f, .74f);
    }

    public int step() { return step; }
    public boolean holding() { return holding; }
    public int seatedParts() { return step + (seated ? 1 : 0); }
    public boolean showOutput() { return showOutput; }
    public float slideX() { return slideX; }
    public float slideZ() { return slideZ; }
    public float toolY() { return toolY; }
    public float tableY() { return tableY; }
    public float opening() { return opening; }
    public float tilt() { return tilt; }
    public float delivery() { return delivery; }
}
