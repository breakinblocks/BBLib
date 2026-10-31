package com.breakinblocks.bblib.platform;

import com.breakinblocks.bblib.platform.services.IPlatformHelper;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.CommonHooks;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class NeoForgePlatformHelper implements IPlatformHelper {
    public boolean isClient() { return FMLEnvironment.getDist().isClient(); }
    public boolean isDevelopmentEnvironment() { return !FMLEnvironment.isProduction(); }
    public boolean isModLoaded(String id) { return ModList.get().isLoaded(id); }
    public Path configDirectory() { return FMLPaths.CONFIGDIR.get(); }
    public Map<String, String> modNames() {
        Map<String, String> names = new HashMap<>();
        ModList.get().forEachModContainer((id, mod) -> names.put(id, mod.getModInfo().getDisplayName()));
        return names;
    }
    public Component fluidName(com.breakinblocks.bblib.fluid.FluidStack stack) { return com.breakinblocks.bblib.fluid.NeoForgeFluids.toStack(stack).getHoverName(); }
    public Component chatWithLinks(String text) { return CommonHooks.newChatWithLinks(text); }
}
