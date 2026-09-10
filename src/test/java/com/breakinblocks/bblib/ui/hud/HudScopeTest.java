package com.breakinblocks.bblib.ui.hud;

import com.breakinblocks.bblib.ui.core.UiRoot;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HudScopeTest {
    private final List<Identifier> registered = new ArrayList<>();

    private static class Element extends HudElement {
        final List<Boolean> editing = new ArrayList<>();
        int ticks;

        Element() { super(30, 20); }
        @Override public void onEditModeChanged(boolean value) { editing.add(value); }
        @Override protected void onTick() { ticks++; }
    }

    private HudRegistry.Entry register(String id) {
        Identifier key = Identifier.parse(id);
        registered.add(key);
        return HudRegistry.register(key, new Element(), HudRegistry.Placement.at(0.1f, 0.2f));
    }

    @AfterEach void cleanup() {
        HudRegistry.setEditing(false);
        registered.forEach(HudRegistry::unregister);
    }

    @Test void editsAndDefaultsApplyOnlyToExactNamespace() {
        HudRegistry.Entry owned = register("scope_a:meter");
        HudRegistry.Entry other = register("scope_b:meter");
        HudRegistry.Entry similar = register("scope_a_extra:meter");
        var changed = owned.defaults().withPosition(0.6f, 0.7f).withScale(2).withEnabled(false);
        owned.setPlacement(changed);
        other.setPlacement(changed);
        similar.setPlacement(changed);

        HudLayoutEdit edit = new HudLayoutEdit("scope_a");
        assertEquals(List.of(owned), edit.entries());
        assertThrows(IllegalArgumentException.class, () -> edit.stage(other, other.defaults()));
        edit.resetToDefaults();
        assertEquals(changed, owned.placement(), "Defaults must remain staged until Save");
        assertEquals(owned.defaults(), edit.placement(owned));
        edit.apply();
        assertEquals(owned.defaults(), owned.placement());
        assertEquals(changed, other.placement());
        assertEquals(changed, similar.placement());
    }

    @Test void cancellationLeavesPositionScaleAndVisibilityUnchanged() {
        HudRegistry.Entry owned = register("scope_a:meter");
        HudRegistry.Entry other = register("scope_b:meter");
        var initial = owned.placement();
        HudLayoutEdit edit = new HudLayoutEdit("scope_a");
        edit.stage(owned, initial.withPosition(0.8f, 0.9f).withScale(2).withEnabled(false));
        assertNotEquals(initial, edit.placement(owned));
        // Closing without applying discards the editor, preserving the registry.
        assertEquals(initial, owned.placement());
        assertEquals(initial, new HudLayoutEdit("scope_a").placement(owned));
        assertEquals(other.defaults(), other.placement());
    }

    @Test void savingRetainsAllStagedPropertiesAndOtherOwnersLiveChanges() {
        HudRegistry.Entry owned = register("scope_a:meter");
        HudRegistry.Entry other = register("scope_b:meter");
        HudLayoutEdit edit = new HudLayoutEdit("scope_a");
        var changed = owned.placement().withEnabled(false).withScale(2).withPosition(0.6f, 0.7f);
        edit.stage(owned, changed);
        var external = other.placement().withScale(3);
        other.setPlacement(external);
        edit.apply();
        assertEquals(changed, owned.placement());
        assertEquals(external, other.placement());
    }

    @Test void globalEditorStillIncludesAndResetsEveryOwner() {
        HudRegistry.Entry first = register("scope_a:meter");
        HudRegistry.Entry second = register("scope_b:meter");
        first.setPlacement(first.placement().withScale(2));
        second.setPlacement(second.placement().withEnabled(false));
        HudLayoutEdit edit = new HudLayoutEdit(null);
        assertTrue(edit.entries().containsAll(List.of(first, second)));
        edit.resetToDefaults();
        edit.apply();
        assertEquals(first.defaults(), first.placement());
        assertEquals(second.defaults(), second.placement());
    }

    @Test void editCallbacksAndTicksRespectOwnerAndScopeTransitions() {
        HudRegistry.Entry first = register("scope_a:meter");
        HudRegistry.Entry second = register("scope_b:meter");
        Element a = (Element) first.element();
        Element b = (Element) second.element();
        HudRegistry.setEditing(true, "scope_a");
        HudRegistry.setEditing(true, "scope_a");
        assertTrue(HudRegistry.isEditing(first));
        assertFalse(HudRegistry.isEditing(second));
        assertEquals(List.of(true), a.editing);
        assertTrue(b.editing.isEmpty());
        HudRegistry.tick();
        assertEquals(0, a.ticks);
        assertEquals(1, b.ticks);

        HudRegistry.setEditing(true, "scope_b");
        assertEquals(List.of(true, false), a.editing);
        assertEquals(List.of(true), b.editing);
        HudRegistry.setEditing(false);
        assertEquals(List.of(true, false), b.editing);
        assertFalse(HudRegistry.isEditing());
    }

    @Test void scopedScreenRemovalRestoresOwnedElementsWithoutReparentingOthers() {
        HudRegistry.Entry owned = register("scope_a:meter");
        HudRegistry.Entry other = register("scope_b:meter");
        HudEditScreen screen = new HudEditScreen(null, "scope_a", Component.literal("Example Mod"), null, new Font(null));
        screen.root().add(owned.element());
        UiRoot othersRoot = HudRegistry.hudRoot();
        HudRegistry.setEditing(true, "scope_a");
        screen.removed();
        screen.removed();
        assertSame(othersRoot, owned.element().parent());
        assertSame(othersRoot, other.element().parent());
        assertEquals(List.of(true, false), ((Element) owned.element()).editing);
        assertTrue(((Element) other.element()).editing.isEmpty());
    }

    @Test void unknownOwnerCannotChangeOtherHudsAndInvalidOwnerIsRejected() {
        HudRegistry.Entry entry = register("scope_a:meter");
        var changed = entry.placement().withScale(2);
        entry.setPlacement(changed);
        HudLayoutEdit edit = new HudLayoutEdit("scope_unknown");
        assertTrue(edit.entries().isEmpty());
        edit.resetToDefaults();
        edit.apply();
        assertEquals(changed, entry.placement());
        assertThrows(net.minecraft.IdentifierException.class, () -> new HudLayoutEdit("invalid:namespace"));
    }
}
