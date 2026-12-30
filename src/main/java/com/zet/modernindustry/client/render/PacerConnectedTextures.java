package com.zet.modernindustry.client.render;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.CTType;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.FlashExchangerBlock;
import com.zet.modernindustry.power.pacer.FlashExchangerBlockEntity;
import com.zet.modernindustry.power.pacer.PacerPartBlock;
import com.zet.modernindustry.power.pacer.ThermalAccumulatorBlockEntity;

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

    public static ConnectedTextureBehaviour exchanger() {
        return new BankBehaviour("flash_exchanger", true);
    }

    public static ConnectedTextureBehaviour accumulator() {
        return new BankBehaviour("thermal_accumulator", false);
    }

    private static final class BankBehaviour extends ConnectedTextureBehaviour.Base {
        private final CTSpriteShiftEntry front, back, side, top, bottom;
        private final boolean directional;

        BankBehaviour(String name, boolean directional) {
            this.directional = directional;
            front = shift(name + "_front");
            back = directional ? shift(name + "_back") : front;
            side = shift(name + "_side");
            top = shift(name + "_top");
            bottom = shift(name + "_bottom");
        }

        @Override
        public CTSpriteShiftEntry getShift(BlockState state, Direction face, @Nullable TextureAtlasSprite sprite) {
            if (face == Direction.UP) return top;
            if (face == Direction.DOWN) return bottom;
            Direction facing = directional ? state.getValue(FlashExchangerBlock.FACING) : Direction.NORTH;
            if (face == facing) return front;
            return face == facing.getOpposite() ? back : side;
        }

        @Override
        public CTType getDataType(BlockAndTintGetter reader, BlockPos pos, BlockState state, Direction face) {
            return AllCTTypes.OMNIDIRECTIONAL;
        }

        @Override
        public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader,
                BlockPos pos, BlockPos otherPos, Direction face) {
            if (state != other || !super.connectsTo(state, other, reader, pos, otherPos, face)) return false;
            // Ponder previews the assembled layout without ticking a server to elect a root.
            if (reader instanceof net.createmod.ponder.api.level.PonderLevel) return true;
            var here = reader.getBlockEntity(pos);
            var there = reader.getBlockEntity(otherPos);
            if (here instanceof FlashExchangerBlockEntity a && there instanceof FlashExchangerBlockEntity b)
                return (a.isVirtual() && b.isVirtual()) || a.bankPosition().equals(b.bankPosition());
            if (here instanceof ThermalAccumulatorBlockEntity a && there instanceof ThermalAccumulatorBlockEntity b)
                return (a.isVirtual() && b.isVirtual()) || a.bankPosition().equals(b.bankPosition());
            return false;
        }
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
