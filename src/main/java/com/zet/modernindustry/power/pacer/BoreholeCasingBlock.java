package com.zet.modernindustry.power.pacer;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Vertical shaft segment linking the surface {@link WellheadFlangeBlock} down into an
 * underground {@code Rock Salt} cavity. Acts as an integrated multi-channel fluid riser
 * (cooled salt down, superheated salt up, Vent Gas up) and drops pulse charges straight down.
 * Wrench toggles {@link #WINDOWED} so players can watch falling charges pass through.
 */
public class BoreholeCasingBlock extends Block implements PacerWrenchable {
    public static final BooleanProperty WINDOWED = BooleanProperty.create("windowed");
    public static final BooleanProperty ASSEMBLED = PacerPartBlock.ASSEMBLED;
    public static final IntegerProperty HEAT_LEVEL = ArmoredViewportBlock.HEAT_LEVEL;

    private static final VoxelShape FULL_SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public BoreholeCasingBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WINDOWED, false).setValue(ASSEMBLED, false)
                .setValue(HEAT_LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WINDOWED, ASSEMBLED, HEAT_LEVEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FULL_SHAPE;
    }

    @Override
    public boolean canDisconnect(BlockState state, UseOnContext context) {
        return !state.getValue(ASSEMBLED);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (!context.getLevel().isClientSide) {
            if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
                return canDisconnect(state, context) ? PacerWrenchable.super.onWrenched(state, context)
                        : PacerWrenchable.locked(context);
            }
            context.getLevel().setBlockAndUpdate(context.getClickedPos(), state.cycle(WINDOWED));
            IWrenchable.playRotateSound(context.getLevel(), context.getClickedPos());
        }
        return InteractionResult.SUCCESS;
    }
}
