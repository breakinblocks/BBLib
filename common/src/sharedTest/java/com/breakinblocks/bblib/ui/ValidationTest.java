package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Validator;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.AnchorLayout;
import com.breakinblocks.bblib.ui.widget.FormWindow;
import com.breakinblocks.bblib.ui.widget.IntField;
import com.breakinblocks.bblib.ui.widget.TextField;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ValidationTest {
    private static String text(Component component) {
        return component == null ? null : component.getString();
    }

    @Test
    void validatorWithMessageReportsIt() {
        TextField field = new TextField().validator(s -> !s.isBlank(), Component.literal("Required"));
        assertFalse(field.isValid());
        assertEquals("Required", text(field.validationError()));
        field.setValue("x");
        assertTrue(field.isValid());
        assertNull(field.validationError());
    }

    @Test
    void predicateValidatorHasNoMessageAndNullClearsIt() {
        TextField field = new TextField().validator(s -> false);
        assertFalse(field.isValid());
        assertFalse(Validator.hasMessage(field.validationError()));
        field.validator(null);
        assertTrue(field.isValid());
    }

    @Test
    void crossFieldValidatorFollowsTheOtherField() {
        IntField min = new IntField().range(0, 100);
        IntField max = new IntField().range(0, 100);
        max.validation(s -> max.intValue() >= min.intValue() ? null : Component.literal("Max is below min"));
        min.setValue(5);
        max.setValue(3);
        assertEquals("Max is below min", text(max.validationError()));
        min.setValue(2);
        assertTrue(max.isValid());
    }

    @Test
    void invalidValueIsNotCommitted() {
        AtomicReference<String> committed = new AtomicReference<>();
        TextField field = new TextField().validator(s -> s.length() >= 3).onCommit(committed::set);
        field.insertText("ab");
        field.commit();
        assertNull(committed.get());
        assertTrue(field.isDirty());
        field.insertText("c");
        field.commit();
        assertEquals("abc", committed.get());
        assertFalse(field.isDirty());
    }

    @Test
    void throwingValidatorCountsAsInvalid() {
        TextField field = new TextField().validator(s -> Integer.parseInt(s) > 0);
        field.setValue("-");
        assertFalse(field.isValid());
        assertNotNull(field.validationError());
        field.setValue("5");
        assertTrue(field.isValid());
    }

    @Test
    void andReturnsTheFirstFailure() {
        Validator<String> validator = Validator.<String>of(s -> !s.isEmpty(), Component.literal("Required"))
                .and(s -> s.length() <= 3 ? null : Component.literal("Too long"));
        assertEquals("Required", text(validator.validate("")));
        assertEquals("Too long", text(validator.validate("abcd")));
        assertNull(validator.validate("ab"));
        assertTrue(validator.test("ab"));
    }

    @Test
    void dynamicMessageIsResolvedOnFailure() {
        AtomicInteger limit = new AtomicInteger(2);
        Validator<String> validator = Validator.of(s -> s.length() <= limit.get(), () -> Component.literal("Max " + limit.get()));
        assertEquals("Max 2", text(validator.validate("abc")));
        limit.set(5);
        assertNull(validator.validate("abc"));
    }

    @Test
    void errorLineGoesAboveTheTooltip() {
        List<Component> base = List.of(Component.literal("Hint"));
        assertSame(base, Validator.withError(base, null));
        assertSame(base, Validator.withError(base, Component.empty()));
        List<Component> lines = Validator.withError(base, Component.literal("Bad"));
        assertEquals(2, lines.size());
        assertEquals("Bad", lines.get(0).getString());
        assertEquals("Hint", lines.get(1).getString());
    }

    @Test
    void invalidFieldBlocksFormAcceptAndShiftEnter() {
        AtomicInteger accepted = new AtomicInteger();
        FormWindow form = new FormWindow(Component.literal("Form")).onAccept(accepted::incrementAndGet);
        TextField name = new TextField().validator(s -> !s.isBlank(), Component.literal("Name required"));
        form.main().add(name);

        assertFalse(form.isValid());
        assertFalse(form.acceptButton().isEnabled());
        assertEquals("Name required", text(form.validationError()));
        assertEquals(List.of(name), form.invalidFields());
        form.accept();
        form.onShiftEnter();
        assertEquals(0, accepted.get());

        name.setValue("Steve");
        assertTrue(form.acceptButton().isEnabled());
        form.onShiftEnter();
        assertEquals(1, accepted.get());
    }

    @Test
    void validWhenGatesAcceptWithItsMessage() {
        AtomicBoolean ready = new AtomicBoolean();
        AtomicInteger accepted = new AtomicInteger();
        FormWindow form = new FormWindow(Component.literal("Form")).onAccept(accepted::incrementAndGet)
                .validWhen(ready::get, Component.literal("Not ready"));
        assertEquals("Not ready", text(form.validationError()));
        form.accept();
        assertEquals(0, accepted.get());
        ready.set(true);
        form.accept();
        assertEquals(1, accepted.get());
        form.validWhen(null);
        assertTrue(form.isValid());
    }

    @Test
    void fieldMessageWinsOverAnEmptyError() {
        FormWindow form = new FormWindow(Component.literal("Form"));
        form.main().add(new TextField().validator(s -> false));
        form.main().add(new TextField().validator(s -> false, Component.literal("Second")));
        assertEquals("Second", text(form.validationError()));
        assertEquals(2, form.invalidFields().size());
    }

    @Test
    void formLevelMessageShowsWhenFieldsHaveNone() {
        FormWindow form = new FormWindow(Component.literal("Form"))
                .validation(() -> Component.literal("Form rule"));
        form.main().add(new TextField().validator(s -> false));
        assertEquals("Form rule", text(form.validationError()));
    }

    @Test
    void hiddenAndDisabledFieldsDoNotBlock() {
        FormWindow form = new FormWindow(Component.literal("Form"));
        Panel group = new Panel();
        TextField field = new TextField().validator(s -> false);
        group.add(field);
        form.main().add(group);
        assertFalse(form.isValid());

        field.setVisible(false);
        assertTrue(form.isValid());
        field.setVisible(true);

        field.setEnabled(false);
        assertTrue(form.isValid());
        field.setEnabled(true);

        group.setVisible(false);
        assertTrue(form.isValid());
    }

    @Test
    void fieldValidationCanBeTurnedOff() {
        AtomicInteger accepted = new AtomicInteger();
        FormWindow form = new FormWindow(Component.literal("Form")).onAccept(accepted::incrementAndGet).validateFields(false);
        form.main().add(new TextField().validator(s -> false));
        assertTrue(form.isValid());
        form.accept();
        assertEquals(1, accepted.get());
        assertEquals(1, form.invalidFields().size());
    }

    @Test
    void subclassOverridingOnlyIsValidStillBlocksTheForm() {
        FormWindow form = new FormWindow(Component.literal("Form"));
        form.main().add(new TextField() {
            @Override
            public boolean isValid() {
                return false;
            }
        });
        assertFalse(form.isValid());
    }

    @Test
    void throwingFormCheckCountsAsInvalid() {
        FormWindow form = new FormWindow(Component.literal("Form")).validWhen(() -> {
            throw new IllegalStateException("boom");
        });
        assertFalse(form.isValid());
    }

    @Test
    void validatorThatReadsTheFormDoesNotRecurse() {
        FormWindow form = new FormWindow(Component.literal("Form"));
        TextField field = new TextField().validator(s -> form.isValid());
        form.main().add(field);
        assertDoesNotThrow(form::isValid);
        assertDoesNotThrow(() -> form.acceptButton().isEnabled());
    }

    @Test
    void dirtyFieldsCommitBeforeOnAccept() {
        AtomicReference<String> committed = new AtomicReference<>();
        AtomicReference<String> seen = new AtomicReference<>();
        FormWindow form = new FormWindow(Component.literal("Form"));
        TextField field = new TextField().onCommit(committed::set);
        form.main().add(field);
        form.onAccept(() -> seen.set(committed.get()));
        field.insertText("typed");
        form.onShiftEnter();
        assertEquals("typed", seen.get());
        assertFalse(field.isDirty());
    }

    @Test
    void failedAcceptFocusesTheFirstInvalidField() {
        UiRoot root = new UiRoot(Themes.DARK);
        root.setBounds(new Rect(0, 0, 400, 300));
        root.setScreenSize(400, 300);
        root.layout(AnchorLayout.INSTANCE);
        FormWindow form = new FormWindow(Component.literal("Form"));
        form.setBounds(new Rect(20, 20, 300, 200));
        TextField valid = new TextField();
        TextField invalid = new TextField().validator(s -> false);
        form.main().add(valid);
        form.main().add(invalid);
        root.add(form);

        form.accept();
        assertSame(invalid, root.focused());
    }
}
