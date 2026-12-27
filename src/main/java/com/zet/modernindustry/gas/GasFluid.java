package com.zet.modernindustry.gas;

import com.zet.modernindustry.ModernIndustry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * Tagging helper that lets Phase 2+ tanks, pipes and machines distinguish
 * gases from regular fluids — <em>without</em> introducing new FluidTypes.
 *
 * <p>A fluid counts as a gas when it carries the
 * {@code modernindustry:gas} fluid tag. Phase 2 will register its gas
 * fluids and add them to that tag (either directly or via a data pack);
 * until then the tag is empty and {@link #isGas} returns false for
 * everything.</p>
 *
 * <p>Usage:</p>
 * <pre>{@code
 * if (GasFluid.isGas(stack)) { ... }              // FluidStack
 * if (GasFluid.isGas(fluid)) { ... }              // Fluid
 * if (GasFluid.isGasInContainer(heldStack)) {...} // bucket/cell contents
 * }</pre>
 */
public final class GasFluid {

    /** Fluid tag every gas fluid must carry. */
    public static final TagKey<Fluid> GAS_TAG =
            TagKey.create(Registries.FLUID, ModernIndustry.asResource("gas"));

    private GasFluid() {
    }

    /** True if the given fluid is tagged as a gas. */
    public static boolean isGas(Fluid fluid) {
        return fluid.is(GAS_TAG);
    }

    /** True if the given fluid stack's fluid is tagged as a gas. */
    public static boolean isGas(FluidStack stack) {
        return !stack.isEmpty() && isGas(stack.getFluid());
    }

    /**
     * True if the held stack is a container holding a gas (bucket, cell…).
     * Returns false for non-container items.
     */
    public static boolean isGasInContainer(ItemStack container) {
        return FluidUtil.getFluidContained(container)
                .map(GasFluid::isGas)
                .orElse(false);
    }
}