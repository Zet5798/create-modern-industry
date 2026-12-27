package com.zet.modernindustry.machine.recipe;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe.ChanceFluidOutput;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe.ChanceOutput;
import com.zet.modernindustry.machine.recipe.AbstractIndustrialRecipe.HeatRequirement;
import com.zet.modernindustry.registry.ModRecipeTypes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Serializer for {@link AbstractIndustrialRecipe} subtypes.
 *
 * <p>Supports optional {@code chance} (0..1, default 1.0) on item and fluid
 * results, optional {@code heat_requirement} ({@code none}, {@code heated},
 * {@code superheated}), and optional {@code min_cooling_tier} ({@code none},
 * {@code air}, {@code chilled}, {@code frost}) for {@code vat_cooling}.</p>
 */
public class IndustrialRecipeSerializer<T extends AbstractIndustrialRecipe> implements RecipeSerializer<T> {

    @FunctionalInterface
    public interface Factory<T extends AbstractIndustrialRecipe> {
        T create(ModRecipeTypes type,
                List<Ingredient> ingredients,
                List<SizedFluidIngredient> fluidIngredients,
                List<ItemStack> results,
                List<FluidStack> fluidResults,
                int processingTime);
    }

    private static final Codec<ChanceOutput> CHANCE_ITEM_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("id").forGetter(o -> o.stack().getItem()),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(o -> o.stack().getCount()),
            Codec.floatRange(0.0f, 1.0f).optionalFieldOf("chance", 1.0f).forGetter(ChanceOutput::chance)
    ).apply(instance, (item, count, chance) -> new ChanceOutput(new ItemStack(item, count), chance)));

    private static final Codec<ChanceFluidOutput> CHANCE_FLUID_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("id").forGetter(o -> o.stack().getFluid()),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("amount", 1000).forGetter(o -> o.stack().getAmount()),
            Codec.floatRange(0.0f, 1.0f).optionalFieldOf("chance", 1.0f).forGetter(ChanceFluidOutput::chance)
    ).apply(instance, (fluid, amount, chance) -> new ChanceFluidOutput(new FluidStack(fluid, amount), chance)));

    private final MapCodec<T> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, T> streamCodec;

    public IndustrialRecipeSerializer(ModRecipeTypes type, Factory<T> factory) {
        this.codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.listOf()
                        .optionalFieldOf("ingredients", List.of())
                        .forGetter(AbstractIndustrialRecipe::getItemIngredients),
                SizedFluidIngredient.FLAT_CODEC.listOf()
                        .optionalFieldOf("fluid_ingredients", List.of())
                        .forGetter(AbstractIndustrialRecipe::getFluidIngredients),
                CHANCE_ITEM_CODEC.listOf()
                        .optionalFieldOf("results", List.of())
                        .forGetter(AbstractIndustrialRecipe::getChanceItemOutputs),
                CHANCE_FLUID_CODEC.listOf()
                        .optionalFieldOf("fluid_results", List.of())
                        .forGetter(AbstractIndustrialRecipe::getChanceFluidOutputs),
                ExtraCodecs.POSITIVE_INT
                        .optionalFieldOf("processing_time", 100)
                        .forGetter(AbstractIndustrialRecipe::getProcessingTime),
                Codec.STRING
                        .optionalFieldOf("heat_requirement", "none")
                        .forGetter(r -> r.getHeatRequirement().serializedName),
                Codec.STRING
                        .optionalFieldOf("min_cooling_tier", "none")
                        .forGetter(AbstractIndustrialRecipe::getMinCoolingTier)
        ).apply(instance, (ingredients, fluidIngredients, chanceItems, chanceFluids, processingTime, heat, minCool) -> {
            List<ItemStack> items = new ArrayList<>(chanceItems.size());
            List<Float> itemChances = new ArrayList<>(chanceItems.size());
            for (ChanceOutput o : chanceItems) {
                items.add(o.stack());
                itemChances.add(o.chance());
            }
            List<FluidStack> fluids = new ArrayList<>(chanceFluids.size());
            List<Float> fluidChances = new ArrayList<>(chanceFluids.size());
            for (ChanceFluidOutput o : chanceFluids) {
                fluids.add(o.stack());
                fluidChances.add(o.chance());
            }
            T recipe = factory.create(type, ingredients, fluidIngredients, items, fluids, processingTime);
            recipe.configureExtras(itemChances, fluidChances, HeatRequirement.parse(heat), minCool);
            return recipe;
        }));

        this.streamCodec = StreamCodec.of(
                (buf, recipe) -> {
                    Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, recipe.getItemIngredients());
                    SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, recipe.getFluidIngredients());
                    ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, recipe.getItemResults());
                    ByteBufCodecs.FLOAT.apply(ByteBufCodecs.list()).encode(buf, recipe.getItemChances());
                    FluidStack.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, recipe.getFluidResults());
                    ByteBufCodecs.FLOAT.apply(ByteBufCodecs.list()).encode(buf, recipe.getFluidChances());
                    ByteBufCodecs.VAR_INT.encode(buf, recipe.getProcessingTime());
                    ByteBufCodecs.STRING_UTF8.encode(buf, recipe.getHeatRequirement().serializedName);
                    ByteBufCodecs.STRING_UTF8.encode(buf, recipe.getMinCoolingTier());
                },
                buf -> {
                    List<Ingredient> ingredients = Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf);
                    List<SizedFluidIngredient> fluidIngredients = SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf);
                    List<ItemStack> items = ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf);
                    List<Float> itemChances = ByteBufCodecs.FLOAT.apply(ByteBufCodecs.list()).decode(buf);
                    List<FluidStack> fluids = FluidStack.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf);
                    List<Float> fluidChances = ByteBufCodecs.FLOAT.apply(ByteBufCodecs.list()).decode(buf);
                    int time = ByteBufCodecs.VAR_INT.decode(buf);
                    String heat = ByteBufCodecs.STRING_UTF8.decode(buf);
                    String minCool = ByteBufCodecs.STRING_UTF8.decode(buf);
                    T recipe = factory.create(type, ingredients, fluidIngredients, items, fluids, time);
                    recipe.configureExtras(itemChances, fluidChances, HeatRequirement.parse(heat), minCool);
                    return recipe;
                });
    }

    @Override
    public MapCodec<T> codec() {
        return codec;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
        return streamCodec;
    }
}
