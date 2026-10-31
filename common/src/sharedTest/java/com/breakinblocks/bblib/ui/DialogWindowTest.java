package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.widget.DialogWindow;
import com.breakinblocks.bblib.ui.widget.ListView;
import com.breakinblocks.bblib.ui.widget.Prompt;
import com.breakinblocks.bblib.ui.widget.TextField;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class DialogWindowTest {
    private static UiRoot root() {
        UiRoot root = new UiRoot(Themes.DARK);
        root.setBounds(new Rect(0, 0, 400, 300));
        root.setScreenSize(400, 300);
        return root;
    }

    @Test
    void acceptRunsTheCallbackAndClosesTheLayer() {
        UiRoot root = root();
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger cancelled = new AtomicInteger();
        DialogWindow dialog = new DialogWindow(Component.literal("Dialog")).onAccept(accepted::incrementAndGet).onCancel(cancelled::incrementAndGet);
        dialog.main().add(new TextField(), LayoutData.filled());
        dialog.open(root);
        assertTrue(dialog.isOpen());
        assertTrue(root.layers().stream().anyMatch(layer -> layer.widget() == dialog));
        dialog.accept();
        assertEquals(1, accepted.get());
        assertEquals(0, cancelled.get());
        assertFalse(dialog.isOpen());
        assertTrue(root.layers().isEmpty());
    }

    @Test
    void escapeCancelsExactlyOnce() {
        UiRoot root = root();
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger cancelled = new AtomicInteger();
        DialogWindow dialog = new DialogWindow(Component.literal("Dialog")).onAccept(accepted::incrementAndGet).onCancel(cancelled::incrementAndGet);
        dialog.open(root);
        assertTrue(root.handleEscape());
        assertEquals(0, accepted.get());
        assertEquals(1, cancelled.get());
        dialog.cancel();
        assertEquals(1, cancelled.get());
    }

    @Test
    void anInvalidFieldKeepsTheDialogOpen() {
        UiRoot root = root();
        AtomicInteger accepted = new AtomicInteger();
        DialogWindow dialog = new DialogWindow(Component.literal("Dialog")).onAccept(accepted::incrementAndGet);
        TextField field = new TextField().validator(s -> !s.isBlank(), Component.literal("Required"));
        dialog.main().add(field, LayoutData.filled());
        dialog.open(root);
        dialog.accept();
        assertEquals(0, accepted.get());
        assertTrue(dialog.isOpen());
        field.setValue("ok");
        dialog.accept();
        assertEquals(1, accepted.get());
    }

    @Test
    void acceptingFromAFieldCommitRunsOnce() {
        UiRoot root = root();
        AtomicInteger accepted = new AtomicInteger();
        DialogWindow dialog = new DialogWindow(Component.literal("Dialog")).onAccept(accepted::incrementAndGet);
        TextField field = new TextField();
        field.onCommit(value -> dialog.accept());
        dialog.main().add(field, LayoutData.filled());
        dialog.open(root);
        field.insertText("typed");
        field.commit();
        assertEquals(1, accepted.get());
        assertFalse(dialog.isOpen());
        assertFalse(field.isDirty());
    }

    @Test
    void heightFitsTheContent() {
        UiRoot root = root();
        DialogWindow dialog = new DialogWindow(Component.literal("Dialog"));
        dialog.main().add(new TextField(), LayoutData.filled().height(14));
        dialog.open(root);
        assertEquals(dialog.fittedHeight(), dialog.height());
        assertEquals(DialogWindow.DEFAULT_WIDTH, dialog.width());
    }

    @Test
    @SuppressWarnings("unchecked")
    void chooseNeedsASelectionAndReturnsIt() {
        UiRoot root = root();
        AtomicReference<String> chosen = new AtomicReference<>();
        DialogWindow dialog = Prompt.choose(root, Component.literal("Pick"), List.of("a", "b", "c"), Component::literal, chosen::set);
        ListView<String> list = (ListView<String>) dialog.main().children().get(0);
        assertFalse(dialog.isValid());
        dialog.accept();
        assertNull(chosen.get());
        list.select(1);
        dialog.accept();
        assertEquals("b", chosen.get());
        assertFalse(dialog.isOpen());
    }

    @Test
    @SuppressWarnings("unchecked")
    void chooseStartsOnTheInitialValue() {
        UiRoot root = root();
        DialogWindow dialog = Prompt.choose(root, Component.literal("Pick"), List.of("a", "b", "c"), Component::literal, "c", s -> {
        });
        ListView<String> list = (ListView<String>) dialog.main().children().get(0);
        assertEquals("c", list.selectedItem());
        assertTrue(dialog.isValid());
    }
}
