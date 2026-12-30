package com.zet.modernindustry.power.pacer;

import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.registry.PacerBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

public class PacerConsoleBlock extends Block implements IBE<PacerConsoleBlockEntity>, PacerWrenchable {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public PacerConsoleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public boolean canDisconnect(BlockState state, UseOnContext context) {
        var console = getBlockEntity(context.getLevel(), context.getClickedPos());
        return console != null && console.safeToEdit() && console.coldSalt() == 0
                && console.hotSalt() == 0 && console.gas() == 0 && console.helium3() == 0;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        var console = getBlockEntity(context.getLevel(), context.getClickedPos());
        return console == null ? InteractionResult.PASS : console.wrench(context);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        var console = getBlockEntity(level, pos);
        if (console != null && console.recovering() && player.mayBuild() && !player.isSpectator()
                && FluidUtil.interactWithFluidHandler(player, hand, console.recovery()))
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block changed, BlockPos from,
            boolean moving) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PacerConsoleBlockEntity console)
            console.invalidateStructure();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        PacerConsoleBlockEntity console = getBlockEntity(level, pos);
        return console == null || !player.getMainHandItem().isEmpty() ? InteractionResult.PASS : console.interact(player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !state.is(next.getBlock())
                && level.getBlockEntity(pos) instanceof PacerConsoleBlockEntity console)
            console.dismantle();
        super.onRemove(state, level, pos, next, moving);
    }

    @Override protected boolean isSignalSource(BlockState state) { return true; }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction towardSource) {
        if (towardSource != state.getValue(FACING).getOpposite()) return 0;
        var console = getBlockEntity(level, pos);
        return console != null && console.shouldCloseValve() ? 15 : 0;
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        PacerConsoleBlockEntity console = getBlockEntity(level, pos);
        return console == null ? 0 : console.comparator();
    }

    @Override public Class<PacerConsoleBlockEntity> getBlockEntityClass() { return PacerConsoleBlockEntity.class; }
    @Override public BlockEntityType<? extends PacerConsoleBlockEntity> getBlockEntityType() {
        return PacerBlockEntities.PACER_CONSOLE.get();
    }
}
