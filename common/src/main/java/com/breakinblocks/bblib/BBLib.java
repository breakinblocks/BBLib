package com.breakinblocks.bblib;

import com.breakinblocks.bblib.platform.Services;
import com.breakinblocks.bblib.text.*;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import java.util.HashMap;
import java.util.Map;

public final class BBLib {
    public static final String MOD_ID = "bblib";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static boolean initialized;
    private BBLib() {}
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(MOD_ID, path); }
    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        Map<String, TextColor> colors = new HashMap<>();
        colors.put(RainbowTextColor.ID, RainbowTextColor.INSTANCE);
        new RegisterTextColorsEvent(colors).post();
        colors.forEach(TextColors::addCustomColor);
        FormatParser.SPECIAL_CODES.put('z', RainbowTextColor.INSTANCE);
    }
    public static boolean isModLoaded(String modId) { return Services.PLATFORM.isModLoaded(modId); }
}
