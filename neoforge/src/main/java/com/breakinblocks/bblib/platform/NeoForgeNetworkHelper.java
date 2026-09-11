package com.breakinblocks.bblib.platform;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.net.PayloadContext;
import com.breakinblocks.bblib.platform.services.INetworkHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import java.util.function.BiConsumer;

public final class NeoForgeNetworkHelper implements INetworkHelper {
    private final java.util.List<java.util.function.Consumer<PayloadRegistrar>> pending = new java.util.ArrayList<>();
    private boolean registered;

    public synchronized void flush(RegisterPayloadHandlersEvent event) {
        if (registered) throw new IllegalStateException("Payload registration already completed");
        registered = true;
        PayloadRegistrar registrar = event.registrar(BBLib.MOD_ID).versioned("2").optional();
        pending.forEach(registration -> registration.accept(registrar));
        pending.clear();
    }
    public synchronized <T extends CustomPacketPayload> void registerC2S(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, PayloadContext> handler) {
        if (registered) throw new IllegalStateException("Register BBLib payloads during mod construction, before RegisterPayloadHandlersEvent");
        pending.add(registrar -> registrar.playToServer(type, codec, (payload, context) -> handler.accept(payload,
                new PayloadContext(context.player(), work -> context.enqueueWork(work)))));
    }
    public synchronized <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, PayloadContext> handler) {
        if (registered) throw new IllegalStateException("Register BBLib payloads during mod construction, before RegisterPayloadHandlersEvent");
        pending.add(registrar -> registrar.playToClient(type, codec, (payload, context) -> {
            if (Services.PLATFORM.isClient()) handler.accept(payload,
                    new PayloadContext(context.player(), work -> context.enqueueWork(work)));
        }));
    }
    public boolean hasChannel(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return player.connection != null && player.connection.hasChannel(type);
    }
    public void sendTo(ServerPlayer player, CustomPacketPayload payload) { PacketDistributor.sendToPlayer(player, payload); }
    public void sendToServer(CustomPacketPayload payload) { ClientPacketDistributor.sendToServer(payload); }
}
