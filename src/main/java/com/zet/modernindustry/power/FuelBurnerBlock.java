package com.zet.modernindustry.power;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.machine.DeployerFluidTransfer;
import com.zet.modernindustry.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * Liquid-fueled industrial combustion heater that registers natively into
 * Create's {@code BoilerHeater.REGISTRY}.
 *
 * <p>Place beneath a Create {@code Fluid Tank} multiblock (or heated
 * {@code Basin}) and pipe in {@code Synthetic Fuel} (or any fluid in
 * {@code #modernindustry:engine_fuels}). Supply optional {@code Oxygen} gas to
 * boost combustion from {@code KINDLED} (1.0) to {@code SEETHING} (2.0).</p>
 */
public class FuelBurnerBlock extends Block implements IBE<FuelBurnerBlockEntity>, IWrenchable {

    public enum BurnerHeat implements StringRepresentable {
        NONE("none", -1.0f, 0),
        PASSIVE("passive", 0.0f, 7),
        KINDLED("kindled", 1.0f, 12),
        SEETHING("seething", 2.0f, 15);

        public final String serialized;
        public final float boilerHeat;
        public final int light;

        BurnerHeat(String serialized, float boilerHeat, int light) {
            this.serialized = serialized;
            this.boilerHeat = boilerHeat;
            this.light = light;
        }

        public HeatLevel createHeat() {
            return switch (this) {
                case NONE -> HeatLevel.NONE;
                case PASSIVE -> HeatLevel.SMOULDERING;
                case KINDLED -> HeatLevel.KINDLED;
                case SEETHING -> HeatLevel.SEETHING;
            };
        }

        public static BurnerHeat from(HeatLevel heat) {
            return switch (heat) {
                case NONE -> NONE;
                case SMOULDERING -> PASSIVE;
                case FADING, KINDLED -> KINDLED;
                case SEETHING -> SEETHING;
            };
        }

        @Override
        public String getSerializedName() {
            return serialized;
        }
    }

    // Basins query this property directly. BoilerHeater alone only heats tank boilers.
    public static final EnumProperty<HeatLevel> HEAT_LEVEL = BlazeBurnerBlock.HEAT_LEVEL;

    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    public FuelBurnerBlock(Properties properties) {
        super(properties.lightLevel(state -> BurnerHeat.from(state.getValue(HEAT_LEVEL)).light));
        registerDefaultState(defaultBlockState().setValue(HEAT_LEVEL, HeatLevel.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HEAT_LEVEL);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        FuelBurnerBlockEntity burner = getBlockEntity(context.getLevel(), context.getClickedPos());
        Player player = context.getPlayer();
        if (burner == null || player == null)
            return InteractionResult.FAIL;
        if (burner.getFuelAmount() > 0 || burner.getOxygenAmount() > 0) {
            if (!context.getLevel().isClientSide)
                player.displayClientMessage(Component.translatable("modernindustry.tooltip.fuel_burner.drain_first"), true);
            return InteractionResult.SUCCESS;
        }
        return IWrenchable.super.onSneakWrenched(state, context);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (DeployerFluidTransfer.handle(player, hand, hit))
            return ItemInteractionResult.SUCCESS;
        if (stack.isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        FuelBurnerBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (FluidUtil.interactWithFluidHandler(player, hand, be.getFluidHandler())) {
            be.refreshHeatState();
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        FuelBurnerBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return 0;
        int amt = be.getFuelAmount();
        if (amt <= 0)
            return 0;
        return Math.max(1, Math.min(15, (int) Math.ceil(15.0 * amt / FuelBurnerBlockEntity.FUEL_CAPACITY)));
    }

    @Override
    public Class<FuelBurnerBlockEntity> getBlockEntityClass() {
        return FuelBurnerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FuelBurnerBlockEntity> getBlockEntityType() {
        return ModBlockEntities.FUEL_BURNER.get();
    }
}
