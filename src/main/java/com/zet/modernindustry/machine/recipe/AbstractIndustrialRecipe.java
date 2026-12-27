package com.zet.modernindustry.machine.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.zet.modernindustry.registry.ModRecipeTypes;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Base class for all Modern Industry machine recipes.
 *
 * <p>This is a plain {@link Recipe} on purpose. It does <b>not</b> extend
 * Create's {@code ProcessingRecipe}: that class dispatches through Create's
 * private {@code AllRecipeTypes} enum and cannot be used by addons (see
 * {@code docs/API-NOTES.md}). Each machine type owns its own
 * {@link ModRecipeTypes} constant, serializer ({@code MapCodec} +
 * {@code StreamCodec}) and {@link RecipeType}.</p>
 *
 * <p>Recipe JSON shape (all numeric fields except {@code processing_time}
 * are optional):</p>
 * <pre>{@code
 * {
 *   "type": "modernindustry:hydraulic_press",
 *   "ingredients": [ { "item": "minecraft:iron_ingot" } ],
 *   "fluid_ingredients": [ { "fluid": "minecraft:water", "amount": 100 } ],
 *   "results": [ { "id": "create:iron_sheet", "count": 1 } ],
 *   "fluid_results": [],
 *   "processing_time": 40
 * }
 * }</pre>
 *
 * <p>{@code processing_time} is measured in work units: at 16 RPM (times the
 * configured speed multipliers) a machine accumulates one work unit per tick.</p>
 */
public abstract class AbstractIndustrialRecipe implements Recipe<RecipeInput> {

    public enum HeatRequirement {
        NONE("none"),
        HEATED("heated"),
        SUPERHEATED("superheated");

        public final String serializedName;

        HeatRequirement(String serializedName) {
            this.serializedName = serializedName;
        }

        public static HeatRequirement parse(String raw) {
            if (raw == null || raw.isEmpty())
                return NONE;
            return switch (raw.toLowerCase(Locale.ROOT)) {
                case "heated" -> HEATED;
                case "superheated" -> SUPERHEATED;
                default -> NONE;
            };
        }
    }

    public record ChanceOutput(ItemStack stack, float chance) {
        public ChanceOutput {
            stack = stack.copy();
            chance = Math.max(0.0f, Math.min(1.0f, chance));
        }
    }

    public record ChanceFluidOutput(FluidStack stack, float chance) {
        public ChanceFluidOutput {
            stack = stack.copy();
            chance = Math.max(0.0f, Math.min(1.0f, chance));
        }
    }

    private final ModRecipeTypes typeInfo;
    private final List<Ingredient> itemIngredients;
    private final List<SizedFluidIngredient> fluidIngredients;
    private final List<ItemStack> itemResults;
    private final List<FluidStack> fluidResults;
    private List<Float> itemChances;
    private List<Float> fluidChances;
    private HeatRequirement heatRequirement = HeatRequirement.NONE;
    private String minCoolingTier = "none";
    private final int processingTime;

    protected AbstractIndustrialRecipe(ModRecipeTypes typeInfo,
            List<Ingredient> itemIngredients,
            List<SizedFluidIngredient> fluidIngredients,
            List<ItemStack> itemResults,
            List<FluidStack> fluidResults,
            int processingTime) {
        this.typeInfo = typeInfo;
        this.itemIngredients = List.copyOf(itemIngredients);
        this.fluidIngredients = List.copyOf(fluidIngredients);
        this.itemResults = itemResults.stream().map(ItemStack::copy).toList();
        this.fluidResults = fluidResults.stream().map(FluidStack::copy).toList();
        this.itemChances = this.itemResults.stream().map(ignored -> 1.0f).toList();
        this.fluidChances = this.fluidResults.stream().map(ignored -> 1.0f).toList();
        this.processingTime = Math.max(1, processingTime);
    }

    /** Called by {@link IndustrialRecipeSerializer} immediately after construction. */
    void configureExtras(List<Float> itemChances, List<Float> fluidChances,
            HeatRequirement heatRequirement, String minCoolingTier) {
        if (itemChances != null && !itemChances.isEmpty())
            this.itemChances = List.copyOf(itemChances);
        if (fluidChances != null && !fluidChances.isEmpty())
            this.fluidChances = List.copyOf(fluidChances);
        this.heatRequirement = heatRequirement != null ? heatRequirement : HeatRequirement.NONE;
        this.minCoolingTier = minCoolingTier != null && !minCoolingTier.isEmpty()
                ? minCoolingTier.toLowerCase(Locale.ROOT)
                : "none";
    }

    public float getItemChance(int index) {
        return index >= 0 && index < itemChances.size() ? itemChances.get(index) : 1.0f;
    }

    public float getFluidChance(int index) {
        return index >= 0 && index < fluidChances.size() ? fluidChances.get(index) : 1.0f;
    }

    public List<Float> getItemChances() {
        return itemChances;
    }

    public List<Float> getFluidChances() {
        return fluidChances;
    }

    public List<ChanceOutput> getChanceItemOutputs() {
        List<ChanceOutput> out = new ArrayList<>(itemResults.size());
        for (int i = 0; i < itemResults.size(); i++)
            out.add(new ChanceOutput(itemResults.get(i), getItemChance(i)));
        return out;
    }

    public List<ChanceFluidOutput> getChanceFluidOutputs() {
        List<ChanceFluidOutput> out = new ArrayList<>(fluidResults.size());
        for (int i = 0; i < fluidResults.size(); i++)
            out.add(new ChanceFluidOutput(fluidResults.get(i), getFluidChance(i)));
        return out;
    }

    public HeatRequirement getHeatRequirement() {
        return heatRequirement;
    }

    public String getMinCoolingTier() {
        return minCoolingTier;
    }

    /** Rolls weighted item outputs against {@code random}; guaranteed (1.0) outputs always drop. */
    public static List<ItemStack> rollItemOutputs(List<ItemStack> baseStacks, List<Float> chances,
            RandomSource random) {
        List<ItemStack> out = new ArrayList<>(baseStacks.size());
        for (int i = 0; i < baseStacks.size(); i++) {
            float chance = i < chances.size() ? chances.get(i) : 1.0f;
            if (chance >= 1.0f || (random != null && random.nextFloat() < chance))
                out.add(baseStacks.get(i).copy());
        }
        return out;
    }

    /** Rolls weighted fluid outputs against {@code random}; guaranteed (1.0) outputs always drop. */
    public static List<FluidStack> rollFluidOutputs(List<FluidStack> baseStacks, List<Float> chances,
            RandomSource random) {
        List<FluidStack> out = new ArrayList<>(baseStacks.size());
        for (int i = 0; i < baseStacks.size(); i++) {
            float chance = i < chances.size() ? chances.get(i) : 1.0f;
            if (chance >= 1.0f || (random != null && random.nextFloat() < chance))
                out.add(baseStacks.get(i).copy());
        }
        return out;
    }

    public ModRecipeTypes getTypeInfo() {
        return typeInfo;
    }

    public List<Ingredient> getItemIngredients() {
        return itemIngredients;
    }

    public List<SizedFluidIngredient> getFluidIngredients() {
        return fluidIngredients;
    }

    public List<ItemStack> getItemResults() {
        return itemResults;
    }

    public List<FluidStack> getFluidResults() {
        return fluidResults;
    }

    public int getProcessingTime() {
        return processingTime;
    }

    /**
     * Work units this recipe requires while the machine is rotating. Same as
     * {@link #getProcessingTime()} for all current machines.
     */
    public int getWorkRequired() {
        return processingTime;
    }

    /**
     * Item-side match used by the recipe manager. Every item ingredient must
     * be matched by a distinct non-empty input slot. Fluid ingredients are
     * checked separately by the machine block entity (a
     * {@link RecipeInput} carries items only).
     */
    @Override
    public boolean matches(RecipeInput input, Level level) {
        if (itemIngredients.isEmpty())
            return true;
        // Track remaining stack counts per slot so duplicate ingredients can
        // consume several items from one stack or one item each from distinct
        // slots (e.g. Hydraulic Press: 2 plates -> gear blank).
        int[] remaining = new int[input.size()];
        for (int slot = 0; slot < input.size(); slot++)
            remaining[slot] = input.getItem(slot).getCount();
        for (Ingredient ingredient : itemIngredients) {
            boolean matched = false;
            for (int slot = 0; slot < input.size(); slot++) {
                if (remaining[slot] <= 0)
                    continue;
                ItemStack stack = input.getItem(slot);
                if (!stack.isEmpty() && ingredient.test(stack)) {
                    remaining[slot]--;
                    matched = true;
                    break;
                }
            }
            if (!matched)
                return false;
        }
        return true;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return getResultItem(registries);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return itemResults.isEmpty() ? ItemStack.EMPTY : itemResults.get(0).copy();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.addAll(itemIngredients);
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return typeInfo.getSerializer();
    }

    @Override
    public RecipeType<?> getType() {
        return typeInfo.getType();
    }
}
