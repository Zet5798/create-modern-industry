package com.zet.modernindustry.power.pacer;

import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** Observe Create's hot-line valve. Only Create moves it and routes the fluid. */
record PacerValveDrive(State state, float speed) {
    enum State { ABSENT, ALIGN, STOPPED, OPENING, OPEN, CLOSING, CLOSED }
    static final PacerValveDrive NONE = new PacerValveDrive(State.ABSENT, 0);

    static PacerValveDrive inspect(Level level, BlockPos outlet) {
        if (level == null || outlet == null) return NONE;
        var pos = outlet.below();
        if (!level.isLoaded(pos)) return NONE;
        var block = level.getBlockState(pos);
        if (!(block.getBlock() instanceof FluidValveBlock)) return NONE;
        if (FluidValveBlock.getPipeAxis(block) != Direction.Axis.Y)
            return new PacerValveDrive(State.ALIGN, 0);
        float speed = level.getBlockEntity(pos) instanceof FluidValveBlockEntity valve ? valve.getSpeed() : 0;
        boolean enabled = block.getValue(FluidValveBlock.ENABLED);
        if (speed == 0) return new PacerValveDrive(State.STOPPED, 0);
        return new PacerValveDrive(speed > 0 ? (enabled ? State.OPEN : State.OPENING)
                : (enabled ? State.CLOSING : State.CLOSED), speed);
    }

    boolean present() { return state != State.ABSENT; }
    boolean open() { return state == State.OPEN; }
    boolean closed() { return state == State.CLOSED; }

    Component description() {
        return Component.translatable("modernindustry.pacer.drive." + state.name().toLowerCase(java.util.Locale.ROOT),
                Math.round(speed));
    }
}
