package com.zet.modernindustry.client.render;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.CTType;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.PacerPartBlock;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Client-only Create Connected Texture behaviours for PACER armor, viewports and turbine casings.
 * Invoked exclusively through
 * {@code CreateRegistrate.connectedTextures(...)}, which guards execution with
 * {@code CatnipServices.PLATFORM.executeOnClientOnly}.
 */
public final class PacerConnectedTextures {
    private PacerConnectedTextures() {}

    public static ConnectedTextureBehaviour liner() {
        return new DualStateBehaviour("cavity_liner");
    }

    public static ConnectedTextureBehaviour viewport() {
        return new DualStateBehaviour("armored_viewport");
    }

    public static ConnectedTextureBehaviour turbineCasing() {
        return new SimpleCTBehaviour(shift("mega_turbine_casing"));
    }

    private static CTSpriteShiftEntry shift(String name) {
        return CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                ModernIndustry.asResource("block/" + name),
                ModernIndustry.asResource("block/" + name + "_connected"));
    }

    private static final class DualStateBehaviour extends ConnectedTextureBehaviour.Base {
        private final CTSpriteShiftEntry raw;
        private final CTSpriteShiftEntry assembled;

        DualStateBehaviour(String name) {
            raw = shift(name);
            assembled = shift(name + "_assembled");
        }

        @Override
        public CTSpriteShiftEntry getShift(BlockState state, Direction direction, @Nullable TextureAtlasSprite sprite) {
            return state.getValue(PacerPartBlock.ASSEMBLED) ? assembled : raw;
        }

        @Override
        public CTType getDataType(BlockAndTintGetter reader, BlockPos pos, BlockState state, Direction direction) {
            return AllCTTypes.OMNIDIRECTIONAL;
        }

        @Override
        public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader,
                BlockPos pos, BlockPos otherPos, Direction face) {
            return super.connectsTo(state, other, reader, pos, otherPos, face)
                    && other.getValue(PacerPartBlock.ASSEMBLED) == state.getValue(PacerPartBlock.ASSEMBLED);
        }
    }
}
