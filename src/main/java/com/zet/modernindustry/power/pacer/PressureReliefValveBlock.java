package com.zet.modernindustry.power.pacer;

import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.registry.PacerBlockEntities;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Safety relief stack mounted inside the Surface Containment Dome. Opens automatically when
 * cavity Vent Gas exceeds 90%, bleeding excess pressure into the sealed dome atmosphere
 * instead of stalling or wrecking the neighboring Mega Turbine Hall.
 */
public class PressureReliefValveBlock extends Block implements IBE<PressureReliefValveBlockEntity>, PacerWrenchable {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty VENTING = BooleanProperty.create("venting");

    public PressureReliefValveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(VENTING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, VENTING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public boolean canDisconnect(BlockState state, UseOnContext context) {
        return true;
    }

    @Override public Class<PressureReliefValveBlockEntity> getBlockEntityClass() { return PressureReliefValveBlockEntity.class; }
    @Override public BlockEntityType<? extends PressureReliefValveBlockEntity> getBlockEntityType() {
        return PacerBlockEntities.PRESSURE_RELIEF_VALVE.get();
    }
}
