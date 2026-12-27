package com.zet.modernindustry.power.pacer;

import java.util.function.Consumer;

import com.zet.modernindustry.ModernIndustry;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Visual cue only. No level, renderer or player is retained by common code. */
public record PacerShockwavePayload(BlockPos center) implements CustomPacketPayload {
    private static final Type<PacerShockwavePayload> TYPE = new Type<>(ModernIndustry.asResource("pacer_shockwave"));
    private static Consumer<BlockPos> receiver = pos -> {};

    public static void onPulse(Consumer<BlockPos> client) {
        receiver = client;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, BlockPos.STREAM_CODEC.map(PacerShockwavePayload::new,
                PacerShockwavePayload::center), (payload, context) ->
                context.enqueueWork(() -> receiver.accept(payload.center())));
    }

    @Override public Type<PacerShockwavePayload> type() { return TYPE; }
}
