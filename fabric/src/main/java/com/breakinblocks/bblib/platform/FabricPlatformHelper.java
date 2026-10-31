package com.breakinblocks.bblib.platform;

import com.breakinblocks.bblib.platform.services.IPlatformHelper;
import com.breakinblocks.bblib.text.LinkText;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class FabricPlatformHelper implements IPlatformHelper {
    public boolean isClient() { return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT; }
    public boolean isDevelopmentEnvironment() { return FabricLoader.getInstance().isDevelopmentEnvironment(); }
    public boolean isModLoaded(String id) { return FabricLoader.getInstance().isModLoaded(id); }
    public Path configDirectory() { return FabricLoader.getInstance().getConfigDir(); }
    public Map<String, String> modNames() {
        Map<String, String> names = new HashMap<>();
        FabricLoader.getInstance().getAllMods().forEach(mod -> names.put(mod.getMetadata().getId(), mod.getMetadata().getName()));
        return names;
    }
    public Component fluidName(com.breakinblocks.bblib.fluid.FluidStack stack) { return net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes.getName(com.breakinblocks.bblib.fluid.FabricFluids.toVariant(stack)); }
    public Component chatWithLinks(String text) { return LinkText.withLinks(text); }
}
