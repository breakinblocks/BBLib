package com.breakinblocks.bblib.ui.hud;

import com.breakinblocks.bblib.platform.ClientServices;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/** Optional HUD controls registered by consuming mods during client initialization. */
public final class HudKeyBindings {
    private record Binding(KeyMapping key, Component displayName) {
    }

    private static final Map<String, Binding> BINDINGS = new LinkedHashMap<>();
    private static boolean globalRegistered;
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(com.breakinblocks.bblib.BBLib.id("main"));
    public static final KeyMapping EDIT_HUD = ClientServices.PLATFORM.createKey("key.bblib.edit_hud", CATEGORY);

    private HudKeyBindings() {
    }

    /**
     * Register one initially unbound editor key for a mod. The caller supplies its category
     * translation key and a unique keybinding translation key from its language file.
     */
    public static KeyMapping register(Consumer<KeyMapping> register, String modId, Component displayName,
                                      KeyMapping.Category category, String translationKey) {
        Objects.requireNonNull(register);
        Objects.requireNonNull(displayName);
        Objects.requireNonNull(category);
        Objects.requireNonNull(translationKey);
        Identifier.fromNamespaceAndPath(modId, "hud");
        if (BINDINGS.containsKey(modId)) throw new IllegalArgumentException("HUD key already registered for " + modId);
        if (translationKey.isBlank() || translationKey.equals(EDIT_HUD.getName())
                || BINDINGS.values().stream().anyMatch(binding -> binding.key().getName().equals(translationKey))) {
            throw new IllegalArgumentException("HUD key translation must be unique: " + translationKey);
        }
        KeyMapping key = ClientServices.PLATFORM.createKey(translationKey, category);
        register.accept(key);
        BINDINGS.put(modId, new Binding(key, displayName.copy()));
        return key;
    }

    /** Opt in to the shared editor key under HUD Customization. Call once during client key registration. */
    public static KeyMapping registerGlobal(Consumer<KeyMapping.Category> registerCategory, Consumer<KeyMapping> register) {
        if (globalRegistered) return EDIT_HUD;
        registerCategory.accept(CATEGORY);
        register.accept(EDIT_HUD);
        globalRegistered = true;
        return EDIT_HUD;
    }

    public static void tick(Minecraft minecraft) {
        dispatchClicks(() -> minecraft.gui.screen() == null && minecraft.player != null, HudEditScreen::openFor);
    }

    static void dispatchClicks(BooleanSupplier canOpen, BiConsumer<String, Component> open) {
        for (Map.Entry<String, Binding> entry : BINDINGS.entrySet()) {
            while (entry.getValue().key().consumeClick()) {
                if (canOpen.getAsBoolean()) open.accept(entry.getKey(), entry.getValue().displayName());
            }
        }
    }
}
