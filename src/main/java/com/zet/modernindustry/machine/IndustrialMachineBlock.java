package com.zet.modernindustry.machine;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Base block for overhead Create contraption actors.
 *
 * <p>All five machines sit <b>2 blocks above</b> their Create workspace
 * ({@code Basin}, and for the Hydraulic Press also {@code Belt} or
 * {@code Depot}), leaving 1 open block of air for pistons, dipping chains,
 * electrodes, centrifuge rotors and gantry arms to travel through visibly.</p>
 */
public abstract class IndustrialMachineBlock<T extends IndustrialMachineBlockEntity>
        extends HorizontalAxisKineticBlock implements IBE<T> {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape OVERHEAD_SHAPE = Block.box(0, 4, 0, 16, 16, 16);

    protected IndustrialMachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(HORIZONTAL_AXIS, Direction.Axis.X)
                .setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OVERHEAD_SHAPE;
    }

    protected Direction chooseInitialFacing(BlockPlaceContext context) {
        return context.getHorizontalDirection().getOpposite();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = chooseInitialFacing(context);
        if (facing.getAxis().isVertical())
            facing = Direction.NORTH;
        return defaultBlockState()
                .setValue(FACING, facing)
                .setValue(HORIZONTAL_AXIS, facing.getClockWise().getAxis());
    }

    @Override
    public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
        if (targetedFace.getAxis().isVertical()) {
            Direction nextFacing = originalState.getValue(FACING).getClockWise();
            return originalState
                    .setValue(FACING, nextFacing)
                    .setValue(HORIZONTAL_AXIS, nextFacing.getClockWise().getAxis());
        }
        Direction flipped = originalState.getValue(FACING).getOpposite();
        return originalState
                .setValue(FACING, flipped)
                .setValue(HORIZONTAL_AXIS, flipped.getClockWise().getAxis());
    }

    /** Right-click with a fluid container fills local buffer tanks (if this actor has one). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (DeployerFluidTransfer.handle(player, hand, hit))
            return ItemInteractionResult.SUCCESS;
        if (!level.isClientSide && !stack.isEmpty()) {
            T be = getBlockEntity(level, pos);
            if (be != null && be.hasLocalInputTanks()
                    && FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, be)) {
                return ItemInteractionResult.SUCCESS;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        T be = getBlockEntity(level, pos);
        if (be == null)
            return 0;
        if (be.isActivelyProcessing())
            return 15;
        float progress = be.getWorkProgress();
        return progress > 0.0f ? Math.max(1, Math.min(14, Math.round(progress * 14.0f))) : 0;
    }
}
