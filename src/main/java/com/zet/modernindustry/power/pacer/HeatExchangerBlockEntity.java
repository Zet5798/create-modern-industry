package com.zet.modernindustry.power.pacer;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.zet.modernindustry.registry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** One independently plumbed tube bank. Parallel banks scale without shared tanks. */
public final class HeatExchangerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    public static final int CAPACITY = 8000;
    public static final int SALT_BATCH = 100;
    public static final int WATER_BATCH = 200;
    public static final int PERIOD = 20;
    private final PowerPort hot = new PowerPort(CAPACITY, true,
            s -> s.getFluid() == ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), this::connected, this::changed);
    private final PowerPort water = new PowerPort(CAPACITY, true,
            s -> s.getFluid() == Fluids.WATER, this::connected, this::changed);
    private final PowerPort cold = new PowerPort(CAPACITY, false,
            s -> s.getFluid() == ModFluids.MOLTEN_SALT.getSource(), this::connected, this::changed);
    private final PowerPort steam = new PowerPort(CAPACITY, false,
            s -> s.getFluid() == ModFluids.STEAM.getSource(), this::connected, this::changed);
    private BlockPos owner;
    private int steamRate;
    private int ticks;
    private boolean operating;
    private boolean dirty;

    void link(BlockPos controller) {
        if (controller.equals(owner)) return;
        owner = controller;
        setChanged();
    }

    private PacerConsoleBlockEntity controller() {
        return owner != null && level.isLoaded(owner)
                && level.getBlockEntity(owner) instanceof PacerConsoleBlockEntity c ? c : null;
    }

    public HeatExchangerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    private boolean connected() { return !isRemoved(); }
    public int getHotAmount() { return hot.amount(); }
    public int getWaterAmount() { return water.amount(); }
    public int getColdAmount() { return cold.amount(); }
    public int getSteamAmount() { return steam.amount(); }
    public int getSteamRate() { return operating ? steamRate : 0; }
    public int comparator() { return steam.comparator(); }

    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (side == null)
            return null;
        Direction front = getBlockState().getValue(HeatExchangerBlock.FACING);
        if (side == front || side == Direction.UP)
            return steam;
        if (side == front.getOpposite())
            return hot;
        return side == Direction.DOWN ? cold : water;
    }

    private void changed() {
        dirty = true;
        setChanged();
    }

    private boolean canExchange(int amount) {
        return hot.amount() >= SALT_BATCH && water.amount() >= amount
                && cold.space() >= SALT_BATCH && steam.space() >= amount;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;
        // A blocked bank consumes neither input. Its local tanks are the only
        // participants in this commit, so no pipe can change a reservation.
        var console = hot.amount() >= SALT_BATCH ? controller() : null;
        int batch = WATER_BATCH + (console == null ? 0 : console.extraSteam(worldPosition, false));
        if (canExchange(batch) || operating) {
            level.blockEntityChanged(worldPosition);
            if (++ticks >= PERIOD) {
                ticks = 0;
                operating = canExchange(batch);
                steamRate = operating ? batch : 0;
                if (operating) {
                    if (console != null) console.extraSteam(worldPosition, true);
                    hot.consume(SALT_BATCH);
                    water.consume(batch);
                    cold.credit(ModFluids.MOLTEN_SALT.getSource(), SALT_BATCH);
                    steam.credit(ModFluids.STEAM.getSource(), batch);
                }
                changed();
            }
        }
        if (dirty && level.getGameTime() % 5 == 0) {
            dirty = false;
            sendData();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.translatable("modernindustry.pacer.hx.salt", getHotAmount(), getColdAmount()));
        tooltip.add(Component.translatable("modernindustry.pacer.hx.water", getWaterAmount(), getSteamAmount()));
        tooltip.add(Component.translatable("modernindustry.pacer.hx.rate", getSteamRate()));
        if (getHotAmount() < SALT_BATCH || getWaterAmount() < WATER_BATCH)
            tooltip.add(Component.translatable("modernindustry.pacer.hx.ports"));
        if (cold.space() < SALT_BATCH || steam.space() < WATER_BATCH)
            tooltip.add(Component.translatable("modernindustry.pacer.hx.blocked"));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.write(tag, registry, clientPacket);
        hot.write(tag, "Hot", registry);
        water.write(tag, "Water", registry);
        cold.write(tag, "Cold", registry);
        steam.write(tag, "Steam", registry);
        if (owner != null) tag.putLong("Owner", owner.asLong());
        tag.putInt("SteamRate", steamRate);
        tag.putInt("Ticks", ticks);
        tag.putBoolean("Operating", operating);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registry, boolean clientPacket) {
        super.read(tag, registry, clientPacket);
        hot.read(tag, "Hot", registry);
        water.read(tag, "Water", registry);
        cold.read(tag, "Cold", registry);
        steam.read(tag, "Steam", registry);
        owner = tag.contains("Owner") ? BlockPos.of(tag.getLong("Owner")) : null;
        steamRate = Math.clamp(tag.getInt("SteamRate"), 0, 2 * WATER_BATCH);
        ticks = Math.clamp(tag.getInt("Ticks"), 0, PERIOD - 1);
        operating = tag.getBoolean("Operating");
    }
}
