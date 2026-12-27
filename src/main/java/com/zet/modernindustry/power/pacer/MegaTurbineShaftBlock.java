package com.zet.modernindustry.power.pacer;

import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.registry.PacerBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Heavy flanged kinetic shaft hub scaled to mate flush with the 5×5×1 Mega Steam Turbine. */
public final class MegaTurbineShaftBlock extends RotatedPillarKineticBlock implements IBE<MegaTurbineShaftBlockEntity> {
    private static final VoxelShape SHAPE_X = Block.box(0, 2, 2, 16, 14, 14);
    private static final VoxelShape SHAPE_Y = Block.box(2, 0, 2, 14, 16, 14);
    private static final VoxelShape SHAPE_Z = Block.box(2, 2, 0, 14, 14, 16);

    public MegaTurbineShaftBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction side) {
        return side.getAxis() == state.getValue(AXIS);
    }

    @Override
    public Class<MegaTurbineShaftBlockEntity> getBlockEntityClass() {
        return MegaTurbineShaftBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MegaTurbineShaftBlockEntity> getBlockEntityType() {
        return PacerBlockEntities.MEGA_TURBINE_SHAFT.get();
    }
}
