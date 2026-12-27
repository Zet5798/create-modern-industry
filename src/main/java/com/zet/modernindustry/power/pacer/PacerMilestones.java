package com.zet.modernindustry.power.pacer;

import com.zet.modernindustry.ModernIndustry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Only grant operating milestones to players present at the event. */
public final class PacerMilestones {
    public static void award(ServerLevel level, BlockPos pos, String id) {
        var advancement = level.getServer().getAdvancements().get(ModernIndustry.asResource(id));
        if (advancement == null) return;
        for (var player : level.players()) {
            if (!player.isSpectator() && pos.closerToCenterThan(player.position(), 48))
                player.getAdvancements().award(advancement, "complete");
        }
    }

    private PacerMilestones() {}
}
