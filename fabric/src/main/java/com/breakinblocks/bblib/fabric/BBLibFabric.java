package com.breakinblocks.bblib.fabric;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.command.BBCommands;
import com.breakinblocks.bblib.net.BBNetworking;
import com.breakinblocks.bblib.nbtedit.NbtEditSessions;
import com.breakinblocks.bblib.nbtedit.NbtResponseHandlers;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public final class BBLibFabric implements ModInitializer {
    @Override public void onInitialize() {
        BBLib.init();
        BBNetworking.registerPayloads();
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> BBCommands.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> NbtResponseHandlers.registerBuiltIn());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> NbtEditSessions.clearAll());
    }
}
