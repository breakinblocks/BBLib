package com.breakinblocks.bblib.ui.hud;

import com.breakinblocks.bblib.client.BBLibClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HudKeyBindingsTest {
    private static class Registration extends RegisterKeyMappingsEvent {
        final List<KeyMapping> keys = new ArrayList<>();
        final List<KeyMapping.Category> categories = new ArrayList<>();

        Registration() { super(null); }
        @Override public void register(KeyMapping key) { keys.add(key); }
        @Override public void registerCategory(KeyMapping.Category category) { categories.add(category); }
    }

    private static KeyMapping.Category category(String namespace) {
        return new KeyMapping.Category(Identifier.fromNamespaceAndPath(namespace, "controls"));
    }

    // Queue the vanilla click counter without native keyboard polling or a Minecraft window.
    private static void queueClick(KeyMapping key) throws ReflectiveOperationException {
        var clicks = KeyMapping.class.getDeclaredField("clickCount");
        clicks.setAccessible(true);
        clicks.setInt(key, clicks.getInt(key) + 1);
    }

    @Test void eachModOwnsItsCategoryLabelAndEditorTarget() throws Exception {
        Registration event = new Registration();
        var firstCategory = category("binding_a");
        var secondCategory = category("binding_b");
        KeyMapping first = HudKeyBindings.register(event::register, "binding_a", Component.literal("First Mod"),
                firstCategory, "key.binding_a.edit_hud");
        KeyMapping second = HudKeyBindings.register(event::register, "binding_b", Component.literal("Second Mod"),
                secondCategory, "key.binding_b.edit_hud");
        assertEquals(List.of(first, second), event.keys);
        assertTrue(event.categories.isEmpty(), "The helper must reuse the mod's existing category");
        assertFalse(event.keys.contains(BBLibClient.EDIT_HUD));
        assertSame(firstCategory, first.getCategory());
        assertSame(secondCategory, second.getCategory());
        assertEquals("key.binding_a.edit_hud", first.getName());
        assertEquals("key.binding_b.edit_hud", second.getName());
        assertTrue(first.isUnbound());
        assertTrue(second.isUnbound());
        assertSame(KeyConflictContext.IN_GAME, first.getKeyConflictContext());

        assertThrows(IllegalArgumentException.class, () -> HudKeyBindings.register(event::register, "binding_a",
                Component.literal("Duplicate"), firstCategory, "key.binding_a.other"));
        assertThrows(IllegalArgumentException.class, () -> HudKeyBindings.register(event::register, "binding_c",
                Component.literal("Collision"), secondCategory, first.getName()));
        assertThrows(IllegalArgumentException.class, () -> HudKeyBindings.register(event::register, "binding_c",
                Component.literal("Global collision"), secondCategory, BBLibClient.EDIT_HUD.getName()));
        assertEquals(2, event.keys.size());

        List<String> opened = new ArrayList<>();
        queueClick(first);
        HudKeyBindings.dispatchClicks(() -> true, (owner, name) -> opened.add(owner + ":" + name.getString()));
        queueClick(second);
        HudKeyBindings.dispatchClicks(() -> true, (owner, name) -> opened.add(owner + ":" + name.getString()));
        assertEquals(List.of("binding_a:First Mod", "binding_b:Second Mod"), opened);

        queueClick(first);
        HudKeyBindings.dispatchClicks(() -> false, (owner, name) -> fail("An open screen must block HUD hotkeys"));
        HudKeyBindings.dispatchClicks(() -> true, (owner, name) -> fail("Blocked clicks must be drained"));
    }

    @Test void globalBindingIsExplicitAndRetainsItsSavedIdentifier() {
        Registration event = new Registration();
        KeyMapping global = HudKeyBindings.registerGlobal(event::registerCategory, event::register);
        assertSame(global, HudKeyBindings.registerGlobal(event::registerCategory, event::register));
        assertEquals(List.of(global), event.keys);
        assertEquals(List.of(BBLibClient.CATEGORY), event.categories);
        assertEquals("key.bblib.edit_hud", global.getName());
        assertTrue(global.isUnbound());
    }
}
