package com.zet.modernindustry.power.pacer;

import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.registry.ModTags;
import com.zet.modernindustry.registry.PacerBlockEntities;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.fluids.FluidUtil;

public class PacerPortBlock extends Block implements IBE<PacerPortBlockEntity>, PacerWrenchable {
    public PacerPortBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canDisconnect(BlockState state, UseOnContext context) {
        var port = getBlockEntity(context.getLevel(), context.getClickedPos());
        return port != null && port.canDisconnect();
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (!context.getLevel().isClientSide && !canDisconnect(state, context)) return PacerWrenchable.locked(context);
        return PacerWrenchable.super.onWrenched(state, context);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        PacerPortBlockEntity port = getBlockEntity(level, pos);
        if (port != null && !stack.isEmpty()) {
            if (state.is(PacerBlocks.DROP_BREECH.get()) && stack.is(ModTags.PACER_CHARGES)) {
                if (!level.isClientSide) {
                    ItemStack remaining = port.insertItem(0, stack, false);
                    if (!player.isCreative() || player instanceof FakePlayer) player.setItemInHand(hand, remaining);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (port.fluidSide(hit.getDirection()) && FluidUtil.interactWithFluidHandler(player, hand, port))
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (player instanceof FakePlayer || !state.is(PacerBlocks.DROP_BREECH.get()) || !player.getMainHandItem().isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PacerPortBlockEntity port) {
            ItemStack removed = port.extractItem(0, 64, false);
            if (!removed.isEmpty()) player.getInventory().placeItemBackInInventory(removed);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if ((state.is(PacerBlocks.DROP_BREECH.get()) || state.is(PacerBlocks.SUMP_DRAIN.get()))
                && !newState.is(state.getBlock())
                && level.getBlockEntity(pos) instanceof PacerPortBlockEntity port) {
            port.dropLocalContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override public Class<PacerPortBlockEntity> getBlockEntityClass() { return PacerPortBlockEntity.class; }
    @Override public BlockEntityType<? extends PacerPortBlockEntity> getBlockEntityType() {
        return PacerBlockEntities.PACER_PORT.get();
    }
}
