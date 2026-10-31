package com.breakinblocks.bblib.platform.services;

import net.minecraft.network.chat.Component;
import java.nio.file.Path;
import java.util.Map;

public interface IPlatformHelper {
    boolean isClient();

    boolean isDevelopmentEnvironment();
    boolean isModLoaded(String modId);
    Path configDirectory();
    Map<String, String> modNames();
    Component fluidName(com.breakinblocks.bblib.fluid.FluidStack stack);
    Component chatWithLinks(String text);
}
