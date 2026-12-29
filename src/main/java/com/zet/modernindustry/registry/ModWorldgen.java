package com.zet.modernindustry.registry;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.ModernIndustry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModWorldgen {
    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, ModernIndustry.MODID);
    public static final Supplier<RockSaltDome> DOME = FEATURES.register("rock_salt_dome", RockSaltDome::new);

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
    }

    /** Solid geology only. Leave caves, fluids, ores, masonry and out-of-region chunks alone. */
    public static final class RockSaltDome extends Feature<NoneFeatureConfiguration> {
        RockSaltDome() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            if (!ModConfig.pacerGenerateDomes()) return false;
            WorldGenLevel level = context.level();
            BlockPos center = context.origin();
            int radius = 12 + context.random().nextInt(4); // 12–15 stays cleanly inside Minecraft's 3×3 chunk write window.
            int placed = 0;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            var rock = PacerBlocks.ROCK_SALT.get().defaultBlockState();
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    int square = radius * radius - x * x - z * z;
                    if (square < 0) continue;
                    int h = (int) Math.sqrt(square);
                    for (int y = -h; y <= h; y++) {
                        pos.setWithOffset(center, x, y, z);
                        if (level.isOutsideBuildHeight(pos) || !level.ensureCanWrite(pos)) continue;
                        var state = level.getBlockState(pos);
                        if ((state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE)) && level.setBlock(pos, rock, 2))
                            placed++;
                    }
                }
            }
            return placed > 0;
        }
    }

    private ModWorldgen() {}
}
