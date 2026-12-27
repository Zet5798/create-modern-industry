package com.zet.modernindustry.power;

import java.util.List;

import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModTags;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/**
 * Portable 4000 mB pressurized fuel canister compatible with Create Spouts,
 * Fluid Tanks, {@link FuelEngineBlock}, and {@link ReactionVatBlock}.
 * Right-click a fuel tank/engine to transfer fuel in; shift-right-click to siphon out.
 */
public class FuelCanisterItem extends Item {

    public static final int CAPACITY = 4000;
    private static final String KEY_FLUID = "FluidId";
    private static final String KEY_AMOUNT = "Amount";

    public FuelCanisterItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new CanisterHandler(stack),
                ModItems.FUEL_CANISTER.get());
    }

    public static FluidStack getStored(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null)
            return FluidStack.EMPTY;
        CompoundTag tag = data.copyTag();
        int amount = tag.getInt(KEY_AMOUNT);
        if (amount <= 0)
            return FluidStack.EMPTY;
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(KEY_FLUID));
        if (id == null)
            return FluidStack.EMPTY;
        Fluid fluid = BuiltInRegistries.FLUID.get(id);
        if (fluid == Fluids.EMPTY)
            return FluidStack.EMPTY;
        return new FluidStack(fluid, Math.min(CAPACITY, amount));
    }

    public static void setStored(ItemStack stack, FluidStack fluidStack) {
        if (fluidStack.isEmpty() || fluidStack.getAmount() <= 0) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.remove(KEY_FLUID);
                tag.remove(KEY_AMOUNT);
            });
            return;
        }
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluidStack.getFluid());
        int clamped = Math.min(CAPACITY, fluidStack.getAmount());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString(KEY_FLUID, id.toString());
            tag.putInt(KEY_AMOUNT, clamped);
        });
    }

    public static boolean isFuelAllowed(FluidStack stack) {
        if (stack.isEmpty() || ModFluids.VENT_GAS.is(stack.getFluid()))
            return false;
        Fluid syn = ModFluids.SYNTHETIC_FUEL.getSource();
        Fluid h2 = ModFluids.HYDROGEN.getSource();
        return FluidStack.isSameFluid(stack, new FluidStack(syn, 1))
                || FluidStack.isSameFluid(stack, new FluidStack(h2, 1))
                || stack.getFluid().defaultFluidState().is(ModTags.ENGINE_FUELS)
                || stack.getFluid().defaultFluidState().is(ModTags.TURBINE_FUELS);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack canister = context.getItemInHand();
        IFluidHandler target = level.getCapability(Capabilities.FluidHandler.BLOCK,
                context.getClickedPos(), context.getClickedFace());
        if (target == null)
            return InteractionResult.PASS;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;

        CanisterHandler handler = new CanisterHandler(canister);
        boolean siphoning = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        if (siphoning) {
            FluidStack sim = target.drain(CAPACITY - handler.getFluidInTank(0).getAmount(), FluidAction.SIMULATE);
            if (!sim.isEmpty() && isFuelAllowed(sim)) {
                int accepted = handler.fill(sim, FluidAction.SIMULATE);
                if (accepted > 0) {
                    FluidStack drained = target.drain(accepted, FluidAction.EXECUTE);
                    handler.fill(drained, FluidAction.EXECUTE);
                    return InteractionResult.SUCCESS;
                }
            }
        } else {
            FluidStack stored = handler.getFluidInTank(0);
            if (!stored.isEmpty()) {
                int filled = target.fill(stored, FluidAction.EXECUTE);
                if (filled > 0) {
                    handler.drain(filled, FluidAction.EXECUTE);
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !getStored(stack).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * getStored(stack).getAmount() / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        FluidStack stored = getStored(stack);
        if (stored.isEmpty())
            return 0x22B896;
        return stored.getFluid().defaultFluidState().is(ModTags.GASES) ? 0x7EC8FF : 0x22CFA4;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        FluidStack stored = getStored(stack);
        if (stored.isEmpty()) {
            tooltip.add(Component.translatable("modernindustry.tooltip.fuel_canister.empty", CAPACITY)
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("modernindustry.tooltip.fuel_canister.filled",
                    stored.getHoverName(), stored.getAmount(), CAPACITY)
                    .withStyle(stored.getFluid().defaultFluidState().is(ModTags.GASES)
                            ? ChatFormatting.BLUE : ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("modernindustry.tooltip.fuel_canister.hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    private record CanisterHandler(ItemStack container) implements IFluidHandlerItem {

        @Override
        public ItemStack getContainer() {
            return container;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return getStored(container);
        }

        @Override
        public int getTankCapacity(int tank) {
            return CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return isFuelAllowed(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isFuelAllowed(resource))
                return 0;
            FluidStack current = getStored(container);
            if (!current.isEmpty() && !FluidStack.isSameFluidSameComponents(current, resource))
                return 0;
            int space = CAPACITY - current.getAmount();
            int put = Math.min(space, resource.getAmount());
            if (put > 0 && action.execute()) {
                FluidStack next = resource.copyWithAmount(current.getAmount() + put);
                setStored(container, next);
            }
            return put;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty())
                return FluidStack.EMPTY;
            FluidStack current = getStored(container);
            if (current.isEmpty() || !FluidStack.isSameFluidSameComponents(current, resource))
                return FluidStack.EMPTY;
            return drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0)
                return FluidStack.EMPTY;
            FluidStack current = getStored(container);
            if (current.isEmpty())
                return FluidStack.EMPTY;
            int take = Math.min(maxDrain, current.getAmount());
            FluidStack drained = current.copyWithAmount(take);
            if (action.execute()) {
                int left = current.getAmount() - take;
                setStored(container, left > 0 ? current.copyWithAmount(left) : FluidStack.EMPTY);
            }
            return drained;
        }
    }
}
