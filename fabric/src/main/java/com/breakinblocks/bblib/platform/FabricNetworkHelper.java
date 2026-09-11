package com.breakinblocks.bblib.platform;

import com.breakinblocks.bblib.net.PayloadContext;
import com.breakinblocks.bblib.platform.services.INetworkHelper;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.BiConsumer;

public final class FabricNetworkHelper implements INetworkHelper {
    public <T extends CustomPacketPayload> void registerC2S(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, PayloadContext> handler) {
        PayloadTypeRegistry.serverboundPlay().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                handler.accept(payload, new PayloadContext(context.player(), context.server()::execute)));
    }
    public <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, PayloadContext> handler) {
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
        if (Services.PLATFORM.isClient()) Client.register(type, handler);
    }
    public boolean hasChannel(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return player.connection != null && ServerPlayNetworking.canSend(player, type);
    }
    public void sendTo(ServerPlayer player, CustomPacketPayload payload) { ServerPlayNetworking.send(player, payload); }
    public void sendToServer(CustomPacketPayload payload) { Client.send(payload); }
    private static final class Client {
        static <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, BiConsumer<T, PayloadContext> handler) {
            ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                    handler.accept(payload, new PayloadContext(context.player(), context.client()::execute)));
        }
        static void send(CustomPacketPayload payload) {
            if (ClientPlayNetworking.canSend(payload.type())) ClientPlayNetworking.send(payload);
        }
    }
}
