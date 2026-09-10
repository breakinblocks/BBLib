package com.breakinblocks.bblib.ui.hud;

import com.breakinblocks.bblib.client.BBLibClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/** Optional HUD controls registered by consuming mods on their client mod event bus. */
public final class HudKeyBindings {
    private record Binding(KeyMapping key, Component displayName) {
    }

    private static final Map<String, Binding> BINDINGS = new LinkedHashMap<>();
    private static boolean globalRegistered;

    private HudKeyBindings() {
    }

    /**
     * Register one initially unbound editor key for a mod. The caller registers its category
     * with the event separately and supplies a unique translation key from its language file.
     */
    public static KeyMapping register(RegisterKeyMappingsEvent event, String modId, Component displayName,
                                      KeyMapping.Category category, String translationKey) {
        Objects.requireNonNull(event);
        Objects.requireNonNull(displayName);
        Objects.requireNonNull(category);
        Objects.requireNonNull(translationKey);
        Identifier.fromNamespaceAndPath(modId, "hud");
        if (BINDINGS.containsKey(modId)) throw new IllegalArgumentException("HUD key already registered for " + modId);
        if (translationKey.isBlank() || translationKey.equals(BBLibClient.EDIT_HUD.getName())
                || BINDINGS.values().stream().anyMatch(binding -> binding.key().getName().equals(translationKey))) {
            throw new IllegalArgumentException("HUD key translation must be unique: " + translationKey);
        }
        KeyMapping key = new KeyMapping(translationKey, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category);
        event.register(key);
        BINDINGS.put(modId, new Binding(key, displayName.copy()));
        return key;
    }

    /** Opt in to the shared editor key under HUD Customization. Call once, from a client mod event. */
    public static KeyMapping registerGlobal(RegisterKeyMappingsEvent event) {
        if (globalRegistered) return BBLibClient.EDIT_HUD;
        event.registerCategory(BBLibClient.CATEGORY);
        event.register(BBLibClient.EDIT_HUD);
        globalRegistered = true;
        return BBLibClient.EDIT_HUD;
    }

    public static void tick(Minecraft minecraft) {
        dispatchClicks(() -> minecraft.screen == null && minecraft.player != null, HudEditScreen::openFor);
    }

    static void dispatchClicks(BooleanSupplier canOpen, BiConsumer<String, Component> open) {
        for (Map.Entry<String, Binding> entry : BINDINGS.entrySet()) {
            while (entry.getValue().key().consumeClick()) {
                if (canOpen.getAsBoolean()) open.accept(entry.getKey(), entry.getValue().displayName());
            }
        }
    }
}
