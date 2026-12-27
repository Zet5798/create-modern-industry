package com.zet.modernindustry.power;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Big factory kinetic generator bolted horizontally onto the side wall of a
 * {@link ReactionVatBlock}. Its output shaft projects outward along
 * {@link #FACING} (away from the pool).
 */
public class IndustrialTurbineBlock extends KineticBlock implements IBE<IndustrialTurbineBlockEntity> {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 15, 15);

    public IndustrialTurbineBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        if (clickedFace.getAxis().isHorizontal()) {
            BlockPos behind = context.getClickedPos().relative(clickedFace.getOpposite());
            if (context.getLevel().getBlockEntity(behind) instanceof FluidTankBlockEntity) {
                return defaultBlockState().setValue(FACING, clickedFace);
            }
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(pos.relative(dir.getOpposite())) instanceof FluidTankBlockEntity) {
                return defaultBlockState().setValue(FACING, dir);
            }
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (!level.isClientSide)
            notifyAdjacentVat(level, pos, state);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        super.onRemove(state, level, pos, newState, isMoving);
        if (!level.isClientSide && !state.is(newState.getBlock()))
            notifyAdjacentVat(level, pos, state);
    }

    private static void notifyAdjacentVat(Level level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof IndustrialTurbineBlockEntity turb) {
            turb.refreshPower();
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        IndustrialTurbineBlockEntity be = getBlockEntity(level, pos);
        return be != null && be.getStatus() == IndustrialTurbineBlockEntity.Status.RUNNING ? 15 : 0;
    }

    @Override
    public Class<IndustrialTurbineBlockEntity> getBlockEntityClass() {
        return IndustrialTurbineBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends IndustrialTurbineBlockEntity> getBlockEntityType() {
        return ModBlockEntities.INDUSTRIAL_TURBINE.get();
    }
}
