package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.widget.DecimalField;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class DecimalFieldTest {
    @Test
    void acceptsPartialDecimalsAndRejectsOtherText() {
        DecimalField field = new DecimalField();
        field.insertText("-1.");
        assertEquals("-1.", field.value());
        field.insertText("5");
        assertEquals("-1.5", field.value());
        field.insertText("x");
        assertEquals("-1.5", field.value());
        assertEquals(-1.5, field.doubleValue());
    }

    @Test
    void formatsWithoutTrailingZerosOrWithFixedPlaces() {
        DecimalField field = new DecimalField();
        assertEquals("2.5", field.format(2.50));
        assertEquals("3", field.format(3.0));
        assertEquals("0", field.format(-0.0));
        field.places(2);
        assertEquals("2.50", field.format(2.5));
        assertEquals("0.13", field.format(0.125));
    }

    @Test
    void valuesFromCodeAreClamped() {
        DecimalField field = new DecimalField().range(0, 1);
        field.setValue(4);
        assertEquals("1", field.value());
        field.setValue(-2);
        assertEquals("0", field.value());
    }

    @Test
    void typingPastTheMaximumSnapsAtOnce() {
        DecimalField field = new DecimalField().range(0.5, 2);
        field.insertText("7");
        assertEquals("2", field.value());
    }

    @Test
    void typingBelowTheMinimumWaitsForCommitAndShowsTheRange() {
        AtomicReference<String> committed = new AtomicReference<>();
        DecimalField field = new DecimalField().range(0.5, 2);
        field.onCommit(committed::set);
        field.insertText("0");
        assertEquals("0", field.value());
        assertFalse(field.isValid());
        assertNotNull(field.validationError());
        field.insertText(".75");
        assertEquals("0.75", field.value());
        assertTrue(field.isValid());
        field.replaceText("0.1");
        field.commit();
        assertEquals("0.5", field.value());
        assertEquals("0.5", committed.get());
    }

    @Test
    void wheelStepsByTheStepAndStaysInRange() {
        DecimalField field = new DecimalField().range(0, 1).step(0.25);
        field.setValue(0.5);
        field.mouseScrolled(0, 0, 0, 1);
        assertEquals("0.75", field.value());
        field.mouseScrolled(0, 0, 0, 1);
        field.mouseScrolled(0, 0, 0, 1);
        assertEquals("1", field.value());
    }

    @Test
    void onValueReportsTheParsedNumber() {
        AtomicReference<Double> seen = new AtomicReference<>();
        DecimalField field = new DecimalField().onValue(seen::set);
        field.insertText("1.25");
        assertEquals(1.25, seen.get());
    }
}
