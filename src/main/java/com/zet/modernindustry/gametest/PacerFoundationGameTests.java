package com.zet.modernindustry.gametest;

import java.util.List;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModTags;
import com.zet.modernindustry.registry.ModWorldgen;
import com.zet.modernindustry.registry.PacerBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class PacerFoundationGameTests {
    @GameTest(template = "empty")
    public static void bucketsAndRoles(GameTestHelper h) {
        for (Fluid fluid : List.<Fluid>of(ModFluids.MOLTEN_SALT.getSource(),
                ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), ModFluids.SUPERCRITICAL_STEAM.getSource(),
                ModFluids.VENT_GAS.getSource())) {
            var filled = FluidUtil.getFilledBucket(new FluidStack(fluid, 1000));
            h.assertTrue(!filled.isEmpty() && filled.is(fluid.getBucket()) && !filled.is(Items.BUCKET),
                    "Missing bucket " + fluid);
            var contents = FluidUtil.getFluidContained(filled).orElse(FluidStack.EMPTY);
            h.assertTrue(contents.getFluid() == fluid && contents.getAmount() == 1000, "Invalid filter " + fluid);
            boolean expectGas = ModFluids.VENT_GAS.is(fluid) || ModFluids.SUPERCRITICAL_STEAM.is(fluid);
            h.assertTrue(fluid.defaultFluidState().is(ModTags.GASES) == expectGas,
                    "Gas tag " + fluid);
            h.assertTrue(!fluid.defaultFluidState().is(ModTags.TURBINE_FUELS), "Bypass fuel " + fluid);
        }
        for (var b : PacerBlocks.allBlocks())
            h.assertTrue(b.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "Missing pickaxe tag " + b);
        h.assertTrue(ModItems.STANDARD_PULSE_CHARGE.asStack().is(ModTags.PACER_CHARGES)
                && ModItems.HIGH_YIELD_FUSION_CAPSULE.asStack().is(ModTags.PACER_CHARGES)
                && !ModItems.INCOMPLETE_PULSE_CHARGE.asStack().is(ModTags.PACER_CHARGES), "Charge tag");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void reloadConditionsAndRecipes(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        for (var block : PacerBlocks.allBlocks()) {
            var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
            boolean crafterOnly = block.equals(PacerBlocks.MEGA_TURBINE.get())
                    || block.equals(PacerBlocks.MEGA_TURBINE_SHAFT.get())
                    || block.equals(PacerBlocks.MEGA_TURBINE_CASING.get());
            var key = crafterOnly ? ModernIndustry.asResource("mechanical_crafting/" + id.getPath()) : id;
            h.assertTrue(recipes.byKey(key).isPresent() == (!block.equals(PacerBlocks.ROCK_SALT.get())
                    || ModConfig.RECIPE_PACER_SALT.get()), "Missing or unexpected block recipe " + key);
        }
        for (var path : List.of("crushing_rock_salt", "molten_salt_from_salt", "molten_salt_from_rock_salt",
                "sequenced_assembly/standard_pulse_charge", "sequenced_assembly/high_yield_fusion_capsule",
                "vat_cooling/salt_recovery")) {
            boolean enabled = switch (path) {
                case "sequenced_assembly/standard_pulse_charge" -> ModConfig.RECIPE_PACER_STANDARD.get();
                case "sequenced_assembly/high_yield_fusion_capsule" -> ModConfig.RECIPE_PACER_CAPSULE.get();
                case "vat_cooling/salt_recovery" -> ModConfig.RECIPE_PACER_COOLING.get();
                default -> ModConfig.RECIPE_PACER_SALT.get();
            };
            h.assertTrue(recipes.byKey(ModernIndustry.asResource(path)).isPresent() == enabled, "Recipe " + path);
        }
        h.succeed();
    }

    @GameTest(template = "pacer_geology")
    public static void domePreservesVoidsAndMasonry(GameTestHelper h) {
        var level = h.getLevel();
        var id = ModernIndustry.asResource("rock_salt_dome");
        h.assertTrue(level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(id),
                "Missing placed dome");
        var center = new BlockPos(13, 13, 13);
        h.setBlock(center, Blocks.DEEPSLATE);
        h.setBlock(center.west(7), Blocks.STONE);
        h.setBlock(center.east(), Blocks.STONE_BRICKS);
        h.setBlock(center.north(), Blocks.DIAMOND_ORE);
        boolean generated = ModWorldgen.DOME.get().place(NoneFeatureConfiguration.INSTANCE, level,
                level.getChunkSource().getGenerator(), RandomSource.create(123L), h.absolutePos(center));
        h.assertTrue(generated == ModConfig.pacerGenerateDomes(), "Dome generation toggle");
        h.assertTrue(h.getBlockState(center).is(PacerBlocks.ROCK_SALT.get()) == generated
                && h.getBlockState(center.west(7)).is(PacerBlocks.ROCK_SALT.get()) == generated,
                "Dome did not reach minimum radius");
        h.assertTrue(h.getBlockState(center.above()).isAir()
                && h.getBlockState(center.east()).is(Blocks.STONE_BRICKS)
                && h.getBlockState(center.north()).is(Blocks.DIAMOND_ORE), "Feature replaced protected material");
        h.succeed();
    }
}
