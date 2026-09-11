package com.breakinblocks.bblib.item;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import com.breakinblocks.bblib.platform.Services;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class ModNames {
    private static Map<String, String> names;

    private ModNames() {
    }

    private static Map<String, String> names() {
        if (names == null) {
            Map<String, String> map = new HashMap<>();
            map.putAll(Services.PLATFORM.modNames());
            names = map;
        }
        return names;
    }

    public static Optional<String> getModName(String modId) {
        return Optional.ofNullable(names().get(modId));
    }

    public static Optional<String> getModName(Item item) {
        return getModName(BuiltInRegistries.ITEM.getKey(item).getNamespace());
    }

    public static Optional<String> getModName(Fluid fluid) {
        return getModName(BuiltInRegistries.FLUID.getKey(fluid).getNamespace());
    }
}
