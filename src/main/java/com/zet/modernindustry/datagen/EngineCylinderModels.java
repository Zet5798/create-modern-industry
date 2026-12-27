package com.zet.modernindustry.datagen;

import com.zet.modernindustry.power.EngineCylinderBlock;
import com.zet.modernindustry.registry.ModBlocks;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;

final class EngineCylinderModels {
    private EngineCylinderModels() {
    }

    static void generate(BlockStateProvider provider, ModelFile model) {
        var block = ModBlocks.ENGINE_CYLINDER.get();
        provider.getVariantBuilder(block).forAllStates(state -> {
            Direction facing = state.getValue(EngineCylinderBlock.FACING);
            int x = facing == Direction.UP ? 0 : facing == Direction.DOWN ? 180 : 90;
            int y = facing.getAxis().isVertical() ? 0 : ((int) facing.toYRot() + 180) % 360;
            return ConfiguredModel.builder().modelFile(model).rotationX(x).rotationY(y).build();
        });
        provider.simpleBlockItem(block, model);
    }
}
