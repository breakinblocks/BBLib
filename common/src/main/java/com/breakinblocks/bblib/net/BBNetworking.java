package com.breakinblocks.bblib.net;

import net.minecraft.world.inventory.AbstractContainerMenu;
import com.breakinblocks.bblib.platform.Services;

public final class BBNetworking {
    private BBNetworking() {
    }

    public static void registerPayloads() {
        NetUtil.registerC2S(UiActionPayload.TYPE, UiActionPayload.STREAM_CODEC, UiActionPayload::handleOnServer);
        NetUtil.registerS2C(EditNbtPayload.TYPE, EditNbtPayload.STREAM_CODEC, EditNbtPayload::handle);
        NetUtil.registerC2S(EditNbtResponsePayload.TYPE, EditNbtResponsePayload.STREAM_CODEC, EditNbtResponsePayload::handle);
    }

    public static void sendAction(AbstractContainerMenu menu, int action) {
        sendAction(menu, action, 0, "");
    }

    public static void sendAction(AbstractContainerMenu menu, int action, int value) {
        sendAction(menu, action, value, "");
    }

    public static void sendAction(AbstractContainerMenu menu, int action, int value, String text) {
        String clipped = text.length() > UiActionPayload.MAX_TEXT ? text.substring(0, UiActionPayload.MAX_TEXT) : text;
        Services.NETWORK.sendToServer(new UiActionPayload(menu.containerId, action, value, clipped));
    }
}
