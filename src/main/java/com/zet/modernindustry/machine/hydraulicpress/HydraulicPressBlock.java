package com.zet.modernindustry.machine.hydraulicpress;

import com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * Overhead Hydraulic Press: sits 2 blocks above a Create {@code Belt},
 * {@code Depot} or {@code Basin}. Right-click with a fluid container to fill
 * its pressurized buffer tank (inherited).
 */
public class HydraulicPressBlock extends IndustrialMachineBlock<HydraulicPressBlockEntity> {

    public HydraulicPressBlock(Properties properties) {
        super(properties);
    }

    /** Allow a player to correct a full cylinder without making it drainable by neighbouring presses. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Items.BUCKET) && !(player instanceof DeployerFakePlayer)) {
            HydraulicPressBlockEntity press = getBlockEntity(level, pos);
            if (press != null) {
                var tank = press.getInputTank(0);
                if (tank != null && tank.getFluidAmount() == tank.getCapacity()
                        && (level.isClientSide || FluidUtil.interactWithFluidHandler(player, hand, tank)))
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public Class<HydraulicPressBlockEntity> getBlockEntityClass() {
        return HydraulicPressBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends HydraulicPressBlockEntity> getBlockEntityType() {
        return ModBlockEntities.HYDRAULIC_PRESS.get();
    }
}
