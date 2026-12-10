package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Validator;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.widget.DialogWindow;
import com.breakinblocks.bblib.ui.widget.IdField;
import com.breakinblocks.bblib.ui.widget.ListView;
import com.breakinblocks.bblib.ui.widget.RegistryPicker;
import com.breakinblocks.bblib.ui.widget.SwitchPanel;
import com.breakinblocks.bblib.util.SearchTerms;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class RegistryPickerTest {
    private static final List<RegistryPicker.Entry> ENTRIES = List.of(
            new RegistryPicker.Entry(ResourceLocation.fromNamespaceAndPath("minecraft", "diamond_sword"), Component.literal("Diamond Sword"), null),
            new RegistryPicker.Entry(ResourceLocation.fromNamespaceAndPath("minecraft", "zombie"), Component.literal("Zombie"), null),
            new RegistryPicker.Entry(ResourceLocation.fromNamespaceAndPath("examplemod", "wrench"), Component.literal("Wrench"), null,
                    tag -> tag.getPath().equals("tools")));

    private static boolean matches(int index, String query) {
        return ENTRIES.get(index).matches(SearchTerms.parse(query));
    }

    @Test
    void searchMatchesNamesIdsModsAndTags() {
        assertTrue(matches(0, "diamond"));
        assertTrue(matches(0, "diamond_sword"));
        assertTrue(matches(0, ""));
        assertFalse(matches(1, "diamond"));
        assertTrue(matches(2, "@examplemod"));
        assertFalse(matches(0, "@examplemod"));
        assertTrue(matches(2, "#examplemod:tools"));
        assertFalse(matches(1, "#examplemod:tools"));
    }

    private IdField field() {
        return new IdField(Component.literal("Pick"), () -> ENTRIES);
    }

    @Test
    void idFieldAcceptsKnownIdsIncludingTheDefaultNamespace() {
        IdField field = field();
        field.setValue("minecraft:zombie");
        assertTrue(field.field().isValid());
        field.setValue("zombie");
        assertTrue(field.field().isValid());
        assertEquals(ResourceLocation.fromNamespaceAndPath("minecraft", "zombie"), field.parsedId());
    }

    @Test
    void idFieldRejectsUnknownAndMalformedIds() {
        IdField field = field();
        field.setValue("minecraft:creeper");
        assertFalse(field.field().isValid());
        field.setValue("Not An Id");
        assertFalse(field.field().isValid());
        assertNull(field.parsedId());
    }

    @Test
    void emptyIsAllowedUnlessRequired() {
        IdField field = field();
        assertTrue(field.field().isValid());
        field.required(true);
        assertFalse(field.field().isValid());
    }

    @Test
    void extraValidationRunsAfterTheIdCheck() {
        IdField field = field().validation(Validator.of(s -> !s.contains("zombie"), Component.literal("No zombies")));
        field.setValue("zombie");
        assertEquals("No zombies", field.field().validationError().getString());
        field.setValue("diamond_sword");
        assertTrue(field.field().isValid());
    }

    @Test
    void acceptedPickSurvivesPanelRefresh() {
        UiRoot root = new UiRoot(Themes.DARK);
        root.setBounds(new Rect(0, 0, 400, 300));
        root.setScreenSize(400, 300);
        AtomicReference<String> model = new AtomicReference<>("minecraft:zombie");
        SwitchPanel<AtomicReference<String>> panel = root.add(new SwitchPanel<>(() -> model, row -> {
            IdField input = field();
            input.setValue(row.get());
            input.field().onCommit(row::set);
            return input;
        }));
        panel.sync();
        ((IdField) panel.content()).browse();
        DialogWindow dialog = (DialogWindow) root.topLayer().widget();
        ListView<?> list = (ListView<?>) dialog.main().children().get(1);
        list.select(2);
        dialog.accept();
        panel.refresh();
        assertEquals("examplemod:wrench", ((IdField) panel.content()).value());
    }

    @Test
    @SuppressWarnings("unchecked")
    void pickerReturnsTheChosenId() {
        UiRoot root = new UiRoot(Themes.DARK);
        root.setBounds(new Rect(0, 0, 400, 300));
        root.setScreenSize(400, 300);
        AtomicReference<ResourceLocation> picked = new AtomicReference<>();
        DialogWindow dialog = RegistryPicker.open(root, Component.literal("Pick"), ENTRIES,
                ResourceLocation.fromNamespaceAndPath("minecraft", "zombie"), picked::set);
        ListView<RegistryPicker.Entry> list = (ListView<RegistryPicker.Entry>) dialog.main().children().get(1);
        assertEquals("Zombie", list.selectedItem().name().getString());
        list.select(2);
        dialog.accept();
        assertEquals(ResourceLocation.fromNamespaceAndPath("examplemod", "wrench"), picked.get());
    }
}
