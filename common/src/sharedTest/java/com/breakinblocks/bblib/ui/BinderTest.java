package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.form.Binder;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.Checkbox;
import com.breakinblocks.bblib.ui.widget.CycleButton;
import com.breakinblocks.bblib.ui.widget.DecimalField;
import com.breakinblocks.bblib.ui.widget.Dropdown;
import com.breakinblocks.bblib.ui.widget.IntField;
import com.breakinblocks.bblib.ui.widget.TextField;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class BinderTest {
    private static final class Model {
        String name = "Steve";
        int limit = 8;
        double ratio = 1.5;
        boolean enabled = true;
        String mode = "b";
        String cycle = "y";
    }

    private final Model model = new Model();
    private final TextField name = new TextField().validator(s -> !s.isBlank(), Component.literal("Enter a name"));
    private final IntField limit = new IntField().range(1, 64);
    private final DecimalField ratio = new DecimalField().range(0, 2);
    private final Checkbox enabled = new Checkbox(Component.literal("Enabled"));
    private final Dropdown<String> mode = new Dropdown<>(List.of("a", "b", "c"), Component::literal);
    private final CycleButton<String> cycle = new CycleButton<>(List.of("x", "y", "z"), Component::literal);

    private Binder binder() {
        return new Binder()
                .text(name, () -> model.name, v -> model.name = v)
                .integer(limit, () -> model.limit, v -> model.limit = v)
                .decimal(ratio, () -> model.ratio, v -> model.ratio = v)
                .checkbox(enabled, () -> model.enabled, v -> model.enabled = v)
                .dropdown(mode, () -> model.mode, v -> model.mode = v)
                .cycle(cycle, () -> model.cycle, v -> model.cycle = v)
                .load();
    }

    @Test
    void loadCopiesTheModelIntoTheWidgets() {
        Binder binder = binder();
        assertEquals("Steve", name.value());
        assertEquals(8, limit.intValue());
        assertEquals(1.5, ratio.doubleValue());
        assertTrue(enabled.isChecked());
        assertEquals("b", mode.value());
        assertEquals("y", cycle.value());
        assertFalse(binder.isDirty());
    }

    @Test
    void editsAreDirtyUntilAppliedAndOnlyThenReachTheModel() {
        Binder binder = binder();
        name.setValue("Alex");
        enabled.setChecked(false);
        mode.setValue("c");
        assertTrue(binder.isDirty());
        assertTrue(binder.isDirty(name));
        assertFalse(binder.isDirty(limit));
        assertEquals("Steve", model.name);
        assertTrue(binder.apply());
        assertEquals("Alex", model.name);
        assertFalse(model.enabled);
        assertEquals("c", model.mode);
        assertFalse(binder.isDirty());
    }

    @Test
    void resetPutsTheModelValuesBack() {
        AtomicInteger resets = new AtomicInteger();
        Binder binder = binder().onReset(resets::incrementAndGet);
        limit.setValue(40);
        cycle.setValue("z");
        binder.reset();
        assertEquals(8, limit.intValue());
        assertEquals("y", cycle.value());
        assertFalse(binder.isDirty());
        assertEquals(1, resets.get());
    }

    @Test
    void applyIsAllOrNothingWhileAFieldIsInvalid() {
        AtomicInteger applied = new AtomicInteger();
        Binder binder = binder().onApply(applied::incrementAndGet);
        name.setValue("");
        limit.setValue(30);
        assertFalse(binder.isValid());
        assertEquals("Enter a name", binder.validationError().getString());
        assertFalse(binder.apply());
        assertEquals(8, model.limit);
        assertEquals(0, applied.get());
    }

    @Test
    void binderLevelRulesBlockApply() {
        Binder binder = binder().validWhen(() -> limit.intValue() <= 32, Component.literal("Too many"));
        limit.setValue(40);
        assertEquals("Too many", binder.validationError().getString());
        assertFalse(binder.apply());
        limit.setValue(20);
        assertTrue(binder.apply());
        assertEquals(20, model.limit);
    }

    @Test
    void generatedButtonsFollowDirtyAndValidState() {
        Binder binder = binder();
        Button apply = binder.applyButton(Component.literal("Apply"));
        Button reset = binder.resetButton(Component.literal("Reset"));
        assertFalse(apply.isEnabled());
        assertFalse(reset.isEnabled());
        ratio.setValue(0.25);
        assertTrue(apply.isEnabled());
        assertTrue(reset.isEnabled());
        name.setValue("");
        assertFalse(apply.isEnabled());
        assertTrue(reset.isEnabled());
    }

    @Test
    void hiddenFieldsDoNotBlockApply() {
        Binder binder = binder();
        name.setValue("");
        name.setVisible(false);
        assertTrue(binder.isValid());
    }
}
