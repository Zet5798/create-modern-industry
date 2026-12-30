package com.zet.modernindustry.power.pacer;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.registry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** The console remains the sole owner of unprocessed gas. */
public final class GasScrubberBlockEntity extends KineticBlockEntity {
    public static final int CAPACITY = 4000;
    private final PowerPort recovered = new PowerPort(CAPACITY, false,
            stack -> stack.getFluid() == ModFluids.VENT_GAS.getSource(), () -> !isRemoved(), this::changed);
    // Dedicated DOWN-only port for Helium-3 discovery yield so single-fluid VENT_GAS pipes never mix.
    private final PowerPort helium3 = new PowerPort(CAPACITY, false,
            stack -> stack.getFluid() == ModFluids.HELIUM_3.getSource(), () -> !isRemoved(), this::changed);
    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
    private double fraction;
    private int recoveredThisSecond;
    private int measuredRate;
    private boolean dirty;

    public GasScrubberBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getGasAmount() { return recovered.amount(); }
    public int getHelium3Amount() { return helium3.amount(); }
    public int getRecoveryRate() { return measuredRate; }
    public int comparator() { return recovered.comparator(); }

    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (side == Direction.UP) return recovered;
        if (side == Direction.DOWN) return helium3;
        return null;
    }

    @Nullable
    public PacerConsoleBlockEntity console() {
        if (level == null)
            return null;
        Direction inlet = getBlockState().getValue(GasScrubberBlock.FACING);
        probe.setWithOffset(worldPosition, inlet);
        if (!level.isLoaded(probe) || !(level.getBlockEntity(probe) instanceof PacerConsoleBlockEntity console)
                || console.getBlockState().getValue(PacerConsoleBlock.FACING) != inlet.getOpposite())
            return null;
        return console;
    }

    private void changed() {
        dirty = true;
        setChanged();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;
        float speed = Math.min(256, Math.abs(getSpeed()));
        if (speed > 0 && (recovered.space() > 0 || helium3.space() > 0)) {
            var console = console();
            if (console != null) {
                // Fractional throughput carries at low RPM. Unused whole units
                // never accumulate into a burst after restarting the plant.
                double allowance = fraction + speed * ModConfig.pacerGasScrubberRate() / 32.0;
                int whole = (int) allowance;
                if (allowance - whole != fraction) {
                    fraction = allowance - whole;
                    level.blockEntityChanged(worldPosition);
                }
                if (whole > 0) {
                    int budget = whole;
                    if (recovered.space() > 0) {
                        int moved = console.recoverGas(worldPosition, Math.min(budget, recovered.space()));
                        if (moved > 0) {
                            recovered.credit(ModFluids.VENT_GAS.getSource(), moved);
                            recoveredThisSecond += moved;
                            budget -= moved;
                            changed();
                        }
                    }
                    if (budget > 0 && helium3.space() > 0) {
                        int heMoved = console.recoverHelium3(worldPosition, Math.min(budget, helium3.space()));
                        if (heMoved > 0) {
                            helium3.credit(ModFluids.HELIUM_3.getSource(), heMoved);
                            changed();
                        }
                    }
                }
            }
        }
        if (level.getGameTime() % 20 == 0) {
            if (measuredRate != recoveredThisSecond) {
                measuredRate = recoveredThisSecond;
                dirty = true;
            }
            recoveredThisSecond = 0;
        }
        if (dirty && level.getGameTime() % 5 == 0) {
            dirty = false;
            sendData();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        tooltip.add(Component.translatable("modernindustry.pacer.scrubber.gas", getGasAmount(), CAPACITY, getRecoveryRate()));
        if (getHelium3Amount() > 0)
            tooltip.add(Component.translatable("modernindustry.pacer.scrubber.helium3", getHelium3Amount(), CAPACITY));
        var console = console();
        if (console == null)
            tooltip.add(Component.translatable("modernindustry.pacer.scrubber.mount"));
        else
            console.addToGoggleTooltip(tooltip, sneaking);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.write(tag, registry, clientPacket);
        recovered.write(tag, "Recovered", registry);
        helium3.write(tag, "Helium3", registry);
        tag.putDouble("Fraction", fraction);
        if (clientPacket)
            tag.putInt("Rate", measuredRate);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.read(tag, registry, clientPacket);
        recovered.read(tag, "Recovered", registry);
        helium3.read(tag, "Helium3", registry);
        double value = tag.getDouble("Fraction");
        fraction = value >= 0 && value < 1 ? value : 0;
        measuredRate = clientPacket ? Math.max(0, tag.getInt("Rate")) : 0;
        recoveredThisSecond = 0;
    }
}
