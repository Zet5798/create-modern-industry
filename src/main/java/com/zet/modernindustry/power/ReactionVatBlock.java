package com.zet.modernindustry.power;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import com.zet.modernindustry.machine.DeployerFluidTransfer;
import com.zet.modernindustry.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * Open-topped multiblock pool block that connects horizontally into 1x1, 2x1,
 * 2x2, 3x3 (or arbitrary connected) vats. Exterior walls stay solid; shared
 * interior faces open up to reveal one continuous pool of glowing liquid.
 */
public class ReactionVatBlock extends Block implements IBE<ReactionVatBlockEntity>, IWrenchable {

    public static final BooleanProperty NORTH = BooleanProperty.create("north");
    public static final BooleanProperty SOUTH = BooleanProperty.create("south");
    public static final BooleanProperty EAST = BooleanProperty.create("east");
    public static final BooleanProperty WEST = BooleanProperty.create("west");

    private static final VoxelShape FLOOR = Block.box(0, 0, 0, 16, 2, 16);
    private static final VoxelShape WALL_NORTH = Block.box(0, 2, 0, 16, 16, 2);
    private static final VoxelShape WALL_SOUTH = Block.box(0, 2, 14, 16, 16, 16);
    private static final VoxelShape WALL_WEST = Block.box(0, 2, 0, 2, 16, 16);
    private static final VoxelShape WALL_EAST = Block.box(14, 2, 0, 16, 16, 16);

    private static final VoxelShape[] SHAPE_CACHE = buildShapeCache();

    public ReactionVatBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(NORTH, true)
                .setValue(SOUTH, true)
                .setValue(EAST, true)
                .setValue(WEST, true));
    }

    private static VoxelShape[] buildShapeCache() {
        VoxelShape[] cache = new VoxelShape[16];
        for (int mask = 0; mask < 16; mask++) {
            VoxelShape shape = FLOOR;
            if ((mask & 1) != 0)
                shape = Shapes.or(shape, WALL_NORTH);
            if ((mask & 2) != 0)
                shape = Shapes.or(shape, WALL_SOUTH);
            if ((mask & 4) != 0)
                shape = Shapes.or(shape, WALL_EAST);
            if ((mask & 8) != 0)
                shape = Shapes.or(shape, WALL_WEST);
            cache[mask] = shape;
        }
        return cache;
    }

    public static BooleanProperty wallProperty(Direction dir) {
        return switch (dir) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> throw new IllegalArgumentException("Reaction Vat has no wall on " + dir);
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int mask = (state.getValue(NORTH) ? 1 : 0)
                | (state.getValue(SOUTH) ? 2 : 0)
                | (state.getValue(EAST) ? 4 : 0)
                | (state.getValue(WEST) ? 8 : 0);
        return SHAPE_CACHE[mask];
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            ReactionVatBlockEntity.rebuildAroundPlace(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            ReactionVatBlockEntity.handleRemove(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (DeployerFluidTransfer.handle(player, hand, hit))
            return ItemInteractionResult.SUCCESS;
        if (stack.isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        ReactionVatBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        ReactionVatBlockEntity controller = be.getControllerBE();
        if (controller == null)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (FluidUtil.interactWithFluidHandler(player, hand, controller.getFluidHandler())) {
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
        ReactionVatBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return 0;
        ReactionVatBlockEntity c = be.getControllerBE();
        int amt = c.getOutputAmount();
        if (amt <= 0)
            return 0;
        return Math.max(1, Math.min(15, (int) Math.ceil(15.0 * amt / Math.max(1, c.getPoolCapacityPerTank()))));
    }

    @Override
    public Class<ReactionVatBlockEntity> getBlockEntityClass() {
        return ReactionVatBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ReactionVatBlockEntity> getBlockEntityType() {
        return ModBlockEntities.REACTION_VAT.get();
    }
}
