package com.zet.modernindustry.machine.electrolyzer;

import java.util.List;

import javax.annotation.Nullable;

import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.gas.GasFluid;
import com.zet.modernindustry.machine.IndustrialMachineBlock;
import com.zet.modernindustry.machine.IndustrialMachineBlockEntity;
import com.zet.modernindustry.registry.ModBlockEntities;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModRecipeTypes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Overhead Electrolyzer Head: sits 2 blocks above a Create {@code Basin}
 * holding water (or water + salt).
 *
 * <p>Dedicated port isolation so simple pumps never mix gases:</p>
 * <ul>
 *   <li><b>Tank 0 (Hydrogen):</b> exposed on {@code BACK} and {@code LEFT}</li>
 *   <li><b>Tank 1 (Oxygen / Chlorine):</b> exposed on {@code FRONT} and {@code RIGHT}</li>
 *   <li><b>UP:</b> both tanks (for Create {@code Smart Fluid Pipe} + bucket filters)</li>
 *   <li><b>DOWN:</b> none (dense Caustic Solution stays in the Basin below)</li>
 * </ul>
 */
public class ElectrolyzerBlockEntity extends IndustrialMachineBlockEntity {

    public static final int GAS_TANK_CAPACITY = 4000;
    public static final int GAS_TANK_COUNT = 2;

    public ElectrolyzerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected int outputTankCount() {
        return GAS_TANK_COUNT;
    }

    @Override
    protected int outputTankCapacity() {
        return GAS_TANK_CAPACITY;
    }

    @Override
    protected boolean routesOutputFluidsLocally(FluidStack stack) {
        return GasFluid.isGas(stack);
    }

    private static boolean isHydrogen(FluidStack stack) {
        Fluid h2 = ModFluids.HYDROGEN.getSource();
        return !stack.isEmpty() && FluidStack.isSameFluid(stack, new FluidStack(h2, 1));
    }

    @Override
    protected boolean isOutputTankAllowed(int tankIndex, FluidStack stack) {
        if (!GasFluid.isGas(stack))
            return false;
        if (tankIndex == 0)
            return isHydrogen(stack);
        if (tankIndex == 1)
            return !isHydrogen(stack);
        return false;
    }

    @Override
    protected ModRecipeTypes getRecipeType() {
        return ModRecipeTypes.ELECTROLYZER;
    }

    @Override
    protected float machineSpeedMultiplier() {
        return (float) ModConfig.ELECTROLYZER_SPEED_MULTIPLIER.get().doubleValue();
    }

    @Override
    protected String getOutputTankLabelKey(int tank) {
        return tank == 0 ? "tooltip.machine.tank_role.gas_out_1" : "tooltip.machine.tank_role.gas_out_2";
    }

    @Override
    protected SoundEvent getMachineSound() {
        return SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT;
    }

    @Override
    protected void spawnProcessingParticles() {
        if (level == null || level.random.nextInt(2) != 0)
            return;
        double x = worldPosition.getX() + 0.5 + (level.random.nextBoolean() ? -0.2 : 0.2)
                + (level.random.nextDouble() - 0.5) * 0.12;
        double y = worldPosition.getY() - 1.3;
        double z = worldPosition.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.2;
        level.addParticle(ParticleTypes.BUBBLE, x, y, z, 0, 0.08, 0);
    }

    @Override
    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (side == Direction.DOWN)
            return null;
        if (side == null || side == Direction.UP)
            return new SubsetFluidHandler(outputTankHandlers, false, true);

        BlockState state = getBlockState();
        if (state.hasProperty(IndustrialMachineBlock.FACING)) {
            Direction facing = state.getValue(IndustrialMachineBlock.FACING);
            if (side == facing.getOpposite() || side == facing.getCounterClockWise()) {
                return new SubsetFluidHandler(List.of(outputTankHandlers.get(0)), false, true);
            }
            if (side == facing || side == facing.getClockWise()) {
                return new SubsetFluidHandler(List.of(outputTankHandlers.get(1)), false, true);
            }
        }
        return new SubsetFluidHandler(outputTankHandlers, false, true);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.ELECTROLYZER.get(),
                (be, context) -> be.getFluidHandler(context));
    }
}
