package com.zet.modernindustry.power.pacer;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.zet.modernindustry.registry.PacerBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public final class MegaTurbineCasingBlock extends Block implements IWrenchable, EntityBlock {
    public MegaTurbineCasingBlock(Properties properties) {
        super(properties.isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false));
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
        return adjacent.is(this) || super.skipRendering(state, adjacent, side);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Fitting(PacerBlockEntities.MEGA_TURBINE_CASING.get(), pos, state);
    }

    /**
     * Create's FluidPropagator looks up a block entity before querying the fluid capability.
     * A casing may become a manifold after placement. No ticker, inventory or separate tank.
     */
    public static final class Fitting extends BlockEntity {
        public Fitting(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }
    }
}
