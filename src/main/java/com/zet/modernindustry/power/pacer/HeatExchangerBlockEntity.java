package com.zet.modernindustry.power.pacer;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.registry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * One independently plumbed tube bank. Parallel banks scale without shared tanks.
 *
 * <p>In PACER 2.1, each exchanger operates in a locked single-fluid output mode
 * ({@link OutputMode#SUPERCRITICAL_STEAM} default on newly placed blocks, or
 * {@link OutputMode#STEAM} for 2.0 compatibility) so Create's single-fluid pipe
 * networks never mix fluids mid-run.</p>
 */
public final class HeatExchangerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    public static final int CAPACITY = 16000;
    public static final int SALT_BATCH = 100;
    public static final int WATER_BATCH = 400;
    public static final int SUPERCRITICAL_RATIO = 20;
    public static final int PERIOD = 20;

    public enum OutputMode {
        SUPERCRITICAL_STEAM,
        STEAM
    }

    private final PowerPort hot = new PowerPort(CAPACITY, true,
            s -> s.getFluid() == ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), this::connected, this::changed);
    private final PowerPort water = new PowerPort(CAPACITY, true,
            s -> s.getFluid() == Fluids.WATER, this::connected, this::changed);
    private final PowerPort cold = new PowerPort(CAPACITY, false,
            s -> s.getFluid() == ModFluids.MOLTEN_SALT.getSource(), this::connected, this::changed);
    private final PowerPort steam = new PowerPort(CAPACITY, false, this::acceptsOutput, this::connected, this::changed);
    private OutputMode outputMode = OutputMode.SUPERCRITICAL_STEAM;
    private int scCarry;
    private BlockPos owner;
    private int steamRate;
    private int ticks;
    private boolean operating;
    private boolean dirty;

    private boolean acceptsOutput(net.neoforged.neoforge.fluids.FluidStack s) {
        return s.getFluid() == outputFluid();
    }

    private Fluid outputFluid() {
        return outputMode == OutputMode.SUPERCRITICAL_STEAM
                ? ModFluids.SUPERCRITICAL_STEAM.getSource()
                : ModFluids.STEAM.getSource();
    }

    public OutputMode getOutputMode() { return outputMode; }

    public InteractionResult toggleOutputMode(Player player) {
        if (!(level instanceof ServerLevel)) return InteractionResult.SUCCESS;
        if (!player.mayBuild() || player.isSpectator()) return InteractionResult.PASS;
        if (steam.amount() > 0) {
            player.displayClientMessage(Component.translatable("modernindustry.pacer.hx.drain_first"), true);
            return InteractionResult.CONSUME;
        }
        outputMode = outputMode == OutputMode.SUPERCRITICAL_STEAM ? OutputMode.STEAM : OutputMode.SUPERCRITICAL_STEAM;
        scCarry = 0;
        steamRate = 0;
        ticks = 0;
        operating = false;
        level.invalidateCapabilities(worldPosition);
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        changed();
        sendData();
        player.displayClientMessage(Component.translatable("modernindustry.pacer.hx.mode."
                + (outputMode == OutputMode.SUPERCRITICAL_STEAM ? "supercritical" : "steam")), true);
        return InteractionResult.CONSUME;
    }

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

    private int cyclePeriod() {
        int perSec = ModConfig.pacerExchangerMaxSaltPerSec();
        return Math.clamp((int) Math.round(20.0 * SALT_BATCH / perSec), 1, PERIOD);
    }

    private int previewOutput(int steamEq) {
        return outputMode == OutputMode.SUPERCRITICAL_STEAM
                ? (steamEq + scCarry) / SUPERCRITICAL_RATIO
                : steamEq;
    }

    private int previewWater(int steamEq) {
        return previewOutput(steamEq);
    }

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

    private boolean canExchange(int waterNeed, int outAmount) {
        boolean outputMatch = steam.amount() == 0 || steam.fluid() == outputFluid();
        return outputMatch && hot.amount() >= SALT_BATCH && water.amount() >= waterNeed
                && cold.space() >= SALT_BATCH && steam.space() >= outAmount;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;
        // A blocked bank consumes neither input. Its local tanks are the only
        // participants in this commit, so no pipe can change a reservation.
        var console = hot.amount() >= SALT_BATCH ? controller() : null;
        int baseEq = ModConfig.pacerExchangerBaseSteamPerHundred();
        int steamEq = baseEq + (console == null ? 0 : console.extraSteam(worldPosition, false));
        int outAmount = previewOutput(steamEq);
        int waterNeed = previewWater(steamEq);
        int period = cyclePeriod();
        if (canExchange(waterNeed, outAmount) || operating) {
            level.blockEntityChanged(worldPosition);
            if (++ticks >= period) {
                ticks = 0;
                operating = canExchange(waterNeed, outAmount);
                int ratePerSec = Math.round(outAmount * (20.0f / period));
                steamRate = operating ? ratePerSec : 0;
                if (operating) {
                    if (console != null) console.extraSteam(worldPosition, true);
                    hot.consume(SALT_BATCH);
                    water.consume(waterNeed);
                    cold.credit(ModFluids.MOLTEN_SALT.getSource(), SALT_BATCH);
                    steam.credit(outputFluid(), outAmount);
                    if (outputMode == OutputMode.SUPERCRITICAL_STEAM) {
                        scCarry = (steamEq + scCarry) % SUPERCRITICAL_RATIO;
                    }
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
        String modeKey = outputMode == OutputMode.SUPERCRITICAL_STEAM ? "supercritical" : "steam";
        int minOut = outputMode == OutputMode.SUPERCRITICAL_STEAM
                ? Math.max(1, ModConfig.pacerExchangerBaseSteamPerHundred() / SUPERCRITICAL_RATIO)
                : ModConfig.pacerExchangerBaseSteamPerHundred();
        tooltip.add(Component.translatable("modernindustry.pacer.hx.mode." + modeKey));
        tooltip.add(Component.translatable("modernindustry.pacer.hx.salt", getHotAmount(), getColdAmount()));
        tooltip.add(Component.translatable("modernindustry.pacer.hx.water", getWaterAmount(), getSteamAmount()));
        tooltip.add(Component.translatable("modernindustry.pacer.hx.rate", getSteamRate()));
        if (getHotAmount() < SALT_BATCH || getWaterAmount() < minOut)
            tooltip.add(Component.translatable("modernindustry.pacer.hx.ports"));
        if (cold.space() < SALT_BATCH || steam.space() < minOut)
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
        tag.putString("OutputMode", outputMode.name());
        tag.putInt("ScCarry", scCarry);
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
        // Existing 2.0 saves & schematics have no OutputMode; restore mode BEFORE steam.read so
        // PowerPort.read does not reject and wipe valid STEAM contents against the default mode.
        if (tag.contains("OutputMode")) {
            outputMode = "SUPERCRITICAL_STEAM".equals(tag.getString("OutputMode"))
                    ? OutputMode.SUPERCRITICAL_STEAM : OutputMode.STEAM;
        } else {
            outputMode = OutputMode.STEAM;
        }
        steam.read(tag, "Steam", registry);
        scCarry = Math.clamp(tag.getInt("ScCarry"), 0, SUPERCRITICAL_RATIO - 1);
        owner = tag.contains("Owner") ? BlockPos.of(tag.getLong("Owner")) : null;
        steamRate = Math.clamp(tag.getInt("SteamRate"), 0, 20000);
        ticks = Math.clamp(tag.getInt("Ticks"), 0, PERIOD - 1);
        operating = tag.getBoolean("Operating");
    }
}
