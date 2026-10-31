package com.green.lotmcraftfixes;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class RequiredOnClient {

    // An empty payload that is never actually sent. Its only job is to exist,
    // so the join handshake requires both sides to have this mod.
    public record Marker() implements CustomPacketPayload {
        public static final Type<Marker> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(LotmcraftFixes.MODID, "required_marker"));
        public static final StreamCodec<ByteBuf, Marker> CODEC = StreamCodec.unit(new Marker());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        // Change this version string if you ever want to force everyone to update
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Marker.TYPE, Marker.CODEC, (payload, context) -> { });
    }
}