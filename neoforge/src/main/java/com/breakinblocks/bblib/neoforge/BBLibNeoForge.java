package com.breakinblocks.bblib.neoforge;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.client.BBLibClient;
import com.breakinblocks.bblib.command.BBCommands;
import com.breakinblocks.bblib.nbtedit.NbtEditSessions;
import com.breakinblocks.bblib.nbtedit.NbtResponseHandlers;
import com.breakinblocks.bblib.net.BBNetworking;
import com.breakinblocks.bblib.platform.NeoForgeNetworkHelper;
import com.breakinblocks.bblib.platform.Services;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
@Mod(BBLib.MOD_ID)
public final class BBLibNeoForge {
    public BBLibNeoForge(IEventBus bus, ModContainer container, Dist dist) {
        BBNetworking.registerPayloads();
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(BBLib::init));
        bus.addListener((RegisterPayloadHandlersEvent event) -> {
            ((NeoForgeNetworkHelper) Services.NETWORK).flush(event);
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> BBCommands.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> NbtResponseHandlers.registerBuiltIn());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> NbtEditSessions.clearAll());
        if (dist.isClient()) BBLibClient.init(bus, container);
    }
}
