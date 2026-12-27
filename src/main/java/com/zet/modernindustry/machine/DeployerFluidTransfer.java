package com.zet.modernindustry.machine;

import com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.power.FuelCanisterItem;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;

/** A repeating USE Deployer supplies a machine. An empty return must never siphon it back. */
public final class DeployerFluidTransfer {
    private DeployerFluidTransfer() {}

    public static boolean handle(Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(player instanceof DeployerFakePlayer))
            return false;
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof BucketItem || held.getItem() instanceof FuelCanisterItem))
            return false;

        // Also consume a refused USE. Falling through to BucketItem.use would spill into the gap.
        if (held.getCount() != 1)
            return true;
        var level = player.level();
        var pos = hit.getBlockPos();
        var target = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, hit.getDirection());
        if (target == null)
            return true;

        // Raw buffer tanks accept arbitrary fluids for datapacks. Choose a valid recipe input
        // before filling one from a Deployer, without restricting pipes or manual access.
        if (level.getBlockEntity(pos) instanceof IndustrialMachineBlockEntity actor) {
            var type = actor.getRecipeType();
            FluidStack fluid = FluidUtil.getFluidContained(held).orElse(FluidStack.EMPTY);
            if (!actor.hasLocalInputTanks() || type == null || fluid.isEmpty()
                    || level.getRecipeManager().getAllRecipesFor(type.getTypeAs()).stream()
                            .filter(recipe -> ModConfig.isRecipeEnabled(recipe.id()))
                            .noneMatch(recipe -> recipe.value().getFluidIngredients().stream()
                                    .anyMatch(input -> input.ingredient().test(fluid))))
                return true;
        }
        var result = FluidUtil.tryEmptyContainer(held, target, Integer.MAX_VALUE, player, true);
        if (result.isSuccess())
            player.setItemInHand(hand, result.getResult());
        return true;
    }
}
