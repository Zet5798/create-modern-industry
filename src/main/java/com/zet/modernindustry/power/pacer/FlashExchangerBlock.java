package com.zet.modernindustry.power.pacer;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.registry.PacerBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Multi-port tube-bundle Flash Heat Exchanger (up to 6 blocks, {@code 3x2x1}).
 * Accepts {@code superheated_molten_salt} or {@code critical_molten_salt} and outputs a
 * fixed steam tier selected with an empty hand ({@code supercritical_steam}, {@code pressurized_steam}, or {@code steam}).
 */
public final class FlashExchangerBlock extends Block implements IBE<FlashExchangerBlockEntity>, IWrenchable {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public FlashExchangerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (old.is(this) && state.getValue(FACING) != old.getValue(FACING))
            level.invalidateCapabilities(pos);
        if (!level.isClientSide)
            withBlockEntityDo(level, pos, FlashExchangerBlockEntity::onPoolChanged);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            FlashExchangerBlockEntity be = getBlockEntity(level, pos);
            if (be != null) be.onRemovedFromPool();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        FlashExchangerBlockEntity be = getBlockEntity(level, pos);
        return be == null ? InteractionResult.PASS : be.toggleOutputMode(player);
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        FlashExchangerBlockEntity be = getBlockEntity(level, pos);
        return be == null ? 0 : be.comparator();
    }

    @Override public Class<FlashExchangerBlockEntity> getBlockEntityClass() { return FlashExchangerBlockEntity.class; }

    @Override public BlockEntityType<? extends FlashExchangerBlockEntity> getBlockEntityType() {
        return PacerBlockEntities.FLASH_EXCHANGER.get();
    }
}
