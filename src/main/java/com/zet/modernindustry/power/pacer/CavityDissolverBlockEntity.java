package com.zet.modernindustry.power.pacer;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.zet.modernindustry.ModConfig;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Throttled solution-mining controller: consumes {@code Water} and kinetic rotation to
 * dissolve a spherical/hollow {@code Rock Salt} cavern centered below a vertical
 * {@link BoreholeCasingBlock} column, outputting {@code Salt} items. Stops cleanly at any
 * non-{@code Rock Salt} obstruction.
 */
public class CavityDissolverBlockEntity extends KineticBlockEntity {
    public static final int WATER_CAPACITY = 8000;
    public static final int MIN_RADIUS = 3; // 7x7x7 hollow
    public static final int MAX_RADIUS = 7; // 15x15x15 hollow

    private final FluidTank water = new FluidTank(WATER_CAPACITY, s -> s.getFluid() == Fluids.WATER) {
        @Override protected void onContentsChanged() { markDirty(); }
        @Override public int fill(FluidStack stack, FluidAction action) {
            return isRemoved() ? 0 : super.fill(stack, action);
        }
        @Override public FluidStack drain(int amount, FluidAction action) {
            return isRemoved() ? FluidStack.EMPTY : super.drain(amount, action);
        }
    };
    private final ItemStackHandler output = new ItemStackHandler(1) {
        @Override protected void onContentsChanged(int slot) { markDirty(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return isRemoved() ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
        }
    };

    private int targetRadius = 3;
    private int cooldown;
    private int dissolvedCount;
    private int targetTotal;
    private BlockPos obstruction;
    private BlockPos cavityCenter;
    private String statusKey = "idle";
    private boolean dirty;

    public CavityDissolverBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getTargetRadius() { return targetRadius; }
    public int getDissolvedCount() { return dissolvedCount; }
    public int getWaterAmount() { return water.getFluidAmount(); }
    public ItemStack getOutputStack() { return output.getStackInSlot(0).copy(); }

    @Override
    public void destroy() {
        if (level != null && !level.isClientSide && !output.getStackInSlot(0).isEmpty())
            Block.popResource(level, worldPosition, output.extractItem(0, 64, false));
        super.destroy();
    }

    @Nullable public IFluidHandler getFluidHandler(@Nullable Direction side) {
        return side != Direction.DOWN ? water : null;
    }
    @Nullable public IItemHandler getItemHandler(@Nullable Direction side) {
        return side != Direction.DOWN ? output : null;
    }

    private void markDirty() {
        dirty = true;
        setChanged();
    }

    void cycleTargetRadius(Player player) {
        targetRadius = targetRadius >= MAX_RADIUS ? MIN_RADIUS : targetRadius + 1;
        dissolvedCount = targetTotal = 0;
        obstruction = null;
        cavityCenter = null;
        markDirty();
        int size = targetRadius * 2 + 1;
        player.displayClientMessage(Component.translatable("modernindustry.pacer.dissolver.radius", size, size, size), true);
        sendData();
    }

    @Nullable
    private BlockPos findBoreholeCenter(ServerLevel level) {
        int maxDepth = ModConfig.pacerBoreholeMaxDepth();
        int y = worldPosition.getY() - 1;
        int casings = 0;
        while (y >= Math.max(level.getMinBuildHeight(), worldPosition.getY() - maxDepth)) {
            BlockPos p = new BlockPos(worldPosition.getX(), y, worldPosition.getZ());
            if (!level.isLoaded(p)) return null;
            if (level.getBlockState(p).is(PacerBlocks.BOREHOLE_CASING.get())) {
                casings++;
                y--;
            } else {
                break;
            }
        }
        if (casings < ModConfig.pacerBoreholeMinDepth() || y - 2 * targetRadius + 1 < level.getMinBuildHeight()
                || level.getBlockState(worldPosition.below(casings + 1)).is(PacerBlocks.BOREHOLE_CASING.get()))
            return null;
        // Center of cavity sits targetRadius blocks below the borehole mouth (so throat connects cleanly).
        return new BlockPos(worldPosition.getX(), y - (targetRadius - 1), worldPosition.getZ());
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server)) return;
        float speed = Math.min(256, Math.abs(getSpeed()));
        if (speed <= 0 || isOverStressed()) {
            setStatus("stopped");
            flushSync();
            return;
        }
        int cost = ModConfig.pacerDissolverWaterPerBlock();
        int yield = ModConfig.pacerDissolverSaltYield();
        if (water.getFluidAmount() < cost) {
            setStatus("water");
            flushSync();
            return;
        }
        ItemStack current = output.getStackInSlot(0);
        if (!current.isEmpty() && (!current.is(ModItems.SALT.get())
                || current.getCount() + yield > current.getMaxStackSize())) {
            setStatus("full");
            flushSync();
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            flushSync();
            return;
        }
        // The current tick counts as the first tick of this work interval.
        cooldown = Math.clamp(Math.round(32f * 32f / Math.max(8f, speed)), 20, 40) - 1;

        BlockPos center = findBoreholeCenter(server);
        if (center == null) {
            setStatus("borehole");
            flushSync();
            return;
        }
        cavityCenter = center;
        int inner = targetRadius - 1;
        int total = 0;
        BlockPos next = null;
        BlockPos blocked = null;
        int empty = 0;

        for (int dy = inner; dy >= -inner; dy--) {
            for (int dx = -inner; dx <= inner; dx++) {
                for (int dz = -inner; dz <= inner; dz++) {
                    if (!CavityValidator.minedCell(dx, dy, dz, targetRadius)) continue;
                    total++;
                    BlockPos p = center.offset(dx, dy, dz);
                    if (!server.isLoaded(p)) {
                        setStatus("unloaded");
                        flushSync();
                        return;
                    }
                    BlockState st = server.getBlockState(p);
                    if (st.isAir()) { empty++; continue; }
                    if (st.is(PacerBlocks.ROCK_SALT.get())) {
                        if (next == null) next = p.immutable();
                    } else if (blocked == null) {
                        blocked = p.immutable();
                    }
                }
            }
        }
        if (targetTotal != total || dissolvedCount != empty || !java.util.Objects.equals(obstruction, blocked))
            markDirty();
        dissolvedCount = empty;
        targetTotal = total;
        obstruction = blocked;
        if (blocked != null || next == null) {
            setStatus(blocked != null ? "blocked" : "done");
            flushSync();
            return;
        }
        if (!server.setBlockAndUpdate(next, Blocks.AIR.defaultBlockState())) return;
        water.drain(new FluidStack(Fluids.WATER, cost), IFluidHandler.FluidAction.EXECUTE);
        output.setStackInSlot(0, new ItemStack(ModItems.SALT.get(), current.getCount() + yield));
        dissolvedCount++;
        server.playSound(null, next, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.45F, 0.9F);
        server.sendParticles(ParticleTypes.SPLASH, next.getX() + 0.5, next.getY() + 0.5, next.getZ() + 0.5,
                4, 0.25, 0.25, 0.25, 0.04);
        setStatus("mining");
        markDirty();
        flushSync();
    }

    private void setStatus(String next) {
        if (!statusKey.equals(next)) {
            statusKey = next;
            dirty = true;
        }
    }

    private void flushSync() {
        if (dirty && level != null && level.getGameTime() % 10 == 0) {
            dirty = false;
            sendData();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        int size = targetRadius * 2 + 1;
        tooltip.add(Component.translatable("modernindustry.pacer.dissolver.size", size, size, size));
        tooltip.add(Component.translatable("modernindustry.pacer.dissolver.status." + statusKey,
                obstruction == null ? "" : obstruction.toShortString()));
        tooltip.add(Component.translatable("modernindustry.pacer.dissolver.progress",
                dissolvedCount, Math.max(1, targetTotal), water.getFluidAmount()));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.write(tag, reg, clientPacket);
        tag.put("Water", water.writeToNBT(reg, new CompoundTag()));
        tag.put("Output", output.serializeNBT(reg));
        tag.putInt("TargetRadius", targetRadius);
        tag.putInt("Cooldown", cooldown);
        tag.putInt("Dissolved", dissolvedCount);
        tag.putInt("TargetTotal", targetTotal);
        tag.putString("Status", statusKey);
        if (obstruction != null) tag.putLong("Obstruction", obstruction.asLong());
        if (cavityCenter != null) tag.putLong("Center", cavityCenter.asLong());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.read(tag, reg, clientPacket);
        water.readFromNBT(reg, tag.getCompound("Water"));
        output.deserializeNBT(reg, tag.getCompound("Output"));
        targetRadius = Math.clamp(tag.getInt("TargetRadius"), MIN_RADIUS, MAX_RADIUS);
        cooldown = Math.clamp(tag.getInt("Cooldown"), 0, 200);
        dissolvedCount = Math.max(0, tag.getInt("Dissolved"));
        targetTotal = Math.max(0, tag.getInt("TargetTotal"));
        statusKey = tag.contains("Status") ? tag.getString("Status") : "idle";
        obstruction = tag.contains("Obstruction") ? BlockPos.of(tag.getLong("Obstruction")) : null;
        cavityCenter = tag.contains("Center") ? BlockPos.of(tag.getLong("Center")) : null;
    }
}
