package com.zet.modernindustry.power.pacer;

import com.zet.modernindustry.ModernIndustry;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Visual shockwave cue (protocol v2). Carries center, intensity, and radius so
 * Standard (48), High-Yield (96), and Catalytic (112) shots scale cleanly.
 * No client class references are retained by common code.
 */
public record PacerShockwavePayload(BlockPos center, float intensity, int radius) implements CustomPacketPayload {
    public static final String PROTOCOL_VERSION = "2";
    public static final Type<PacerShockwavePayload> TYPE =
            new Type<>(ModernIndustry.asResource("pacer_shockwave"));

    public static final StreamCodec<ByteBuf, PacerShockwavePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PacerShockwavePayload::center,
            ByteBufCodecs.FLOAT, PacerShockwavePayload::intensity,
            ByteBufCodecs.VAR_INT, PacerShockwavePayload::radius,
            PacerShockwavePayload::new);

    @FunctionalInterface
    public interface Listener {
        void onPulse(BlockPos center, float intensity, int radius);
    }

    private static Listener receiver = (pos, intensity, radius) -> {};

    public static void onPulse(Listener client) {
        receiver = client;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION).playToClient(TYPE, STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> receiver.onPulse(payload.center(), payload.intensity(), payload.radius())));
    }

    @Override public Type<PacerShockwavePayload> type() { return TYPE; }
}
