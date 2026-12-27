package com.zet.modernindustry.gametest;

import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.IndustrialTurbineBlockEntity;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public class SealedTurbineGameTests {
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void stalledExhaustReloadAndResume(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState());
        IndustrialTurbineBlockEntity turbine = h.getBlockEntity(pos);
        var port = turbine.getFluidHandler(Direction.UP);
        var registry = h.getLevel().registryAccess();
        var nbt = turbine.saveWithFullMetadata(registry);
        var spent = new FluidStack((Fluid) ModFluids.SPENT_STEAM.getSource(), 998);
        var exhaust = new CompoundTag();
        exhaust.put("Fluid", spent.save(registry));
        nbt.put("ExhaustTank", exhaust);
        turbine.loadWithComponents(nbt, registry);
        port.fill(new FluidStack((Fluid) ModFluids.STEAM.getSource(), 20), FluidAction.EXECUTE);
        h.assertTrue(turbine.getAllocatedSu() > 0 && turbine.getExhaustAmount() == 998,
                "Turbine should run while the final two mB of exhaust space are available");
        h.runAfterDelay(25, () -> {
            h.assertTrue(turbine.getGeneratedSpeed() == 0 && turbine.getAllocatedSu() == 0
                            && turbine.getSteamAmount() == 18 && turbine.getExhaustAmount() == 1000,
                    "Backpressure must stop generation without venting either tank");
            turbine.loadWithComponents(turbine.saveWithFullMetadata(registry), registry);
            h.assertTrue(port.drain(2, FluidAction.SIMULATE).getAmount() == 2, "Exhaust not drainable");
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(turbine.getAllocatedSu() == 0 && turbine.getSteamAmount() == 18,
                    "Reload or simulated drain started a blocked turbine");
            h.assertTrue(port.drain(2, FluidAction.EXECUTE).getAmount() == 2 && turbine.getAllocatedSu() > 0,
                    "Turbine did not restart after clearing its outlet");
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(turbine.getSteamAmount() == 16 && turbine.getExhaustAmount() == 1000
                            && turbine.getAllocatedSu() == 0,
                    "Restart must consume only the two mB actually drained");
            h.succeed();
        });
    }
}
