package com.zet.modernindustry.power.pacer;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.registry.PacerBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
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
import net.minecraft.world.phys.BlockHitResult;

public final class GasScrubberBlock extends KineticBlock implements IBE<GasScrubberBlockEntity> {
    /** Direction of the sealed inlet, pointing into the console. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public GasScrubberBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction toward = context.getClickedFace().getOpposite();
        return defaultBlockState().setValue(FACING,
                toward.getAxis().isHorizontal() ? toward : context.getHorizontalDirection());
    }
    @Override public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }
    @Override public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getClockWise().getAxis();
    }
    @Override public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction side) {
        return side.getAxis() == getRotationAxis(state);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        var scrubber = getBlockEntity(context.getLevel(), context.getClickedPos());
        var console = scrubber == null ? null : scrubber.console();
        if (console != null && context.getClickedFace() == state.getValue(FACING).getOpposite())
            return console.wrench(context);
        if (console != null && !console.safeToEdit()) return PacerWrenchable.locked(context);
        return super.onWrenched(state, context);
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        var scrubber = getBlockEntity(context.getLevel(), context.getClickedPos());
        if (scrubber == null || scrubber.getGasAmount() != 0
                || !context.getLevel().isLoaded(context.getClickedPos().relative(state.getValue(FACING)))
                || scrubber.console() != null && !scrubber.console().safeToEdit())
            return PacerWrenchable.locked(context);
        return super.onSneakWrenched(state, context);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        var scrubber = getBlockEntity(level, pos);
        var console = scrubber == null ? null : scrubber.console();
        return console == null || !player.getMainHandItem().isEmpty() ? InteractionResult.PASS : console.interact(player);
    }

    @Override protected boolean isSignalSource(BlockState state) { return true; }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction towardSource) {
        if (towardSource != state.getValue(FACING)) return 0;
        var scrubber = getBlockEntity(level, pos);
        var console = scrubber == null ? null : scrubber.console();
        return console != null && console.shouldCloseValve() ? 15 : 0;
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        var be = getBlockEntity(level, pos);
        return be == null ? 0 : be.comparator();
    }
    @Override public Class<GasScrubberBlockEntity> getBlockEntityClass() { return GasScrubberBlockEntity.class; }
    @Override public BlockEntityType<? extends GasScrubberBlockEntity> getBlockEntityType() {
        return PacerBlockEntities.GAS_SCRUBBER.get();
    }
}
