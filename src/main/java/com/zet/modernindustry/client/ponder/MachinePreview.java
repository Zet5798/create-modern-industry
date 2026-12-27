package com.zet.modernindustry.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.zet.modernindustry.machine.IndustrialMachineBlockEntity;

import net.minecraft.core.BlockPos;

/** Drive the ordinary work curve from Ponder's timeline so pausing and replaying keep the pose. */
final class MachinePreview {
    private MachinePreview() {
    }

    static <T extends IndustrialMachineBlockEntity> void animate(CreateSceneBuilder scene, BlockPos pos,
            Class<T> type, float from, float to, int ticks) {
        for (int step = 1; step <= ticks; step++) {
            float progress = from + (to - from) * step / ticks;
            scene.world().modifyBlockEntity(pos, type, be -> be.setPonderPreview(true, progress));
            scene.idle(1);
        }
    }
}
