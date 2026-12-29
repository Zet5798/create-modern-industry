package com.zet.modernindustry.power.pacer;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.registry.PacerBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Kinetic solution-mining rig placed directly above a vertical {@link BoreholeCasingBlock}
 * column. Pumps Water down to dissolve a spherical {@code Rock Salt} cavern and outputs
 * extracted {@code Salt} items (throttled for TPS/mesh smoothness).
 */
public class CavityDissolverBlock extends HorizontalAxisKineticBlock
        implements IBE<CavityDissolverBlockEntity>, PacerWrenchable {
    public CavityDissolverBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof CavityDissolverBlockEntity be && player.getMainHandItem().isEmpty()) {
            be.cycleTargetRadius(player);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean canDisconnect(BlockState state, UseOnContext context) {
        var rig = getBlockEntity(context.getLevel(), context.getClickedPos());
        return rig != null && rig.getWaterAmount() == 0;
    }

    @Override public Class<CavityDissolverBlockEntity> getBlockEntityClass() { return CavityDissolverBlockEntity.class; }
    @Override public BlockEntityType<? extends CavityDissolverBlockEntity> getBlockEntityType() {
        return PacerBlockEntities.CAVITY_DISSOLVER.get();
    }
}
