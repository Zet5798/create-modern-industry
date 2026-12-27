package com.zet.modernindustry.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Apply recipe switches at data reload, including Create-owned recipe serializers. */
public record PacerRecipeCondition(String group) implements ICondition {
    private static final MapCodec<PacerRecipeCondition> CODEC = Codec.STRING.fieldOf("group")
            .xmap(PacerRecipeCondition::new, PacerRecipeCondition::group);

    public static void register(IEventBus bus) {
        var codecs = DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, ModernIndustry.MODID);
        codecs.register("pacer_enabled", () -> CODEC);
        codecs.register(bus);
    }

    @Override
    public boolean test(IContext context) {
        return switch (group) {
            case "salt" -> ModConfig.RECIPE_PACER_SALT.get();
            case "standard" -> ModConfig.RECIPE_PACER_STANDARD.get();
            case "capsule" -> ModConfig.RECIPE_PACER_CAPSULE.get();
            case "cooling" -> ModConfig.RECIPE_PACER_COOLING.get();
            default -> false;
        };
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
