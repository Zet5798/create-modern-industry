package com.zet.modernindustry.registry;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.machine.centrifuge.CentrifugeRecipe;
import com.zet.modernindustry.machine.electrolyzer.ElectrolyzerRecipe;
import com.zet.modernindustry.machine.electrorefining.ElectrorefiningRecipe;
import com.zet.modernindustry.machine.hydraulicpress.HydraulicPressRecipe;
import com.zet.modernindustry.machine.precisionassembler.PrecisionAssemblerRecipe;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe;
import com.zet.modernindustry.machine.recipe.IndustrialRecipeSerializer;
import com.zet.modernindustry.power.VatCoolingRecipe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Modern Industry's recipe type registry. Each constant owns its own
 * {@link RecipeSerializer} (via {@link IndustrialRecipeSerializer}) and
 * {@link RecipeType}; recipes never touch Create's {@code AllRecipeTypes}.
 */
public enum ModRecipeTypes implements IRecipeTypeInfo {

    HYDRAULIC_PRESS(HydraulicPressRecipe::new),
    ELECTROLYZER(ElectrolyzerRecipe::new),
    ELECTROREFINING(ElectrorefiningRecipe::new),
    CENTRIFUGE(CentrifugeRecipe::new),
    PRECISION_ASSEMBLER(PrecisionAssemblerRecipe::new),
    VAT_COOLING(VatCoolingRecipe::new);

    public final ResourceLocation id;
    private final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> serializerObject;
    private final DeferredHolder<RecipeType<?>, RecipeType<?>> typeObject;

    ModRecipeTypes(IndustrialRecipeSerializer.Factory<AbstractIndustrialRecipe> factory) {
        String name = name().toLowerCase(Locale.ROOT);
        this.id = ModernIndustry.asResource(name);
        this.serializerObject = Registers.SERIALIZER_REGISTER.register(name,
                () -> new IndustrialRecipeSerializer<>(this, factory));
        this.typeObject = Registers.TYPE_REGISTER.register(name, () -> RecipeType.simple(id));
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends RecipeSerializer<?>> T getSerializer() {
        return (T) serializerObject.get();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <I extends RecipeInput, R extends net.minecraft.world.item.crafting.Recipe<I>> RecipeType<R> getType() {
        return (RecipeType<R>) typeObject.get();
    }

    /** Typed convenience accessor for code that knows the recipe class. */
    @SuppressWarnings("unchecked")
    public <T extends AbstractIndustrialRecipe> RecipeType<T> getTypeAs() {
        return (RecipeType<T>) typeObject.get();
    }

    /**
     * Finds the first recipe of this type matching the given input and
     * returns its holder (so the machine can remember which recipe is active
     * across save/load).
     */
    public Optional<RecipeHolder<AbstractIndustrialRecipe>> find(RecipeInput inv, Level world) {
        return find(inv, world, holder -> true);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public Optional<RecipeHolder<AbstractIndustrialRecipe>> find(RecipeInput inv, Level world,
            Predicate<RecipeHolder<AbstractIndustrialRecipe>> filter) {
        RecipeType type = (RecipeType) getType();
        Optional<RecipeHolder<AbstractIndustrialRecipe>> direct =
                (Optional) world.getRecipeManager().getRecipeFor(type, inv, world);
        if (direct.isPresent() && filter.test(direct.get()))
            return direct;
        // RecipeManager#getRecipeFor short-circuits when the item input is
        // empty; fluid-only recipes (e.g. Centrifuge) still need matching.
        // Also used when the first matching recipe is disabled by config.
        List<RecipeHolder<AbstractIndustrialRecipe>> recipes =
                world.getRecipeManager().getAllRecipesFor(getTypeAs());
        return recipes.stream()
                .filter(filter)
                .filter(holder -> holder.value().matches(inv, world))
                .findFirst();
    }

    /** Registers the serializer and recipe-type deferred registers. Call on the mod bus. */
    public static void register(IEventBus modEventBus) {
        Registers.SERIALIZER_REGISTER.register(modEventBus);
        Registers.TYPE_REGISTER.register(modEventBus);
    }

    private static class Registers {
        private static final DeferredRegister<RecipeSerializer<?>> SERIALIZER_REGISTER =
                DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, ModernIndustry.MODID);
        private static final DeferredRegister<RecipeType<?>> TYPE_REGISTER =
                DeferredRegister.create(Registries.RECIPE_TYPE, ModernIndustry.MODID);
    }
}
