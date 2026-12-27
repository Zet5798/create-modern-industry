package com.zet.modernindustry.power.pacer;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Leave drops, durability and inventory handling to Create after the server checks the owner. */
interface PacerWrenchable extends IWrenchable {
    boolean canDisconnect(BlockState state, UseOnContext context);

    static InteractionResult locked(UseOnContext context) {
        if (!context.getLevel().isClientSide && context.getPlayer() != null)
            context.getPlayer().displayClientMessage(Component.translatable("modernindustry.pacer.locked"), true);
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    default InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        var player = context.getPlayer();
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (player == null || player instanceof FakePlayer || !player.mayBuild() || player.isSpectator()
                || !canDisconnect(state, context)) return locked(context);
        return IWrenchable.super.onSneakWrenched(state, context);
    }
}
