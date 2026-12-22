package com.breakinblocks.bblib;

import com.breakinblocks.bblib.ui.behavior.ResizeBehavior;
import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.*;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.screen.BBScreen;
import com.breakinblocks.bblib.ui.widget.*;
import org.junit.jupiter.api.Test;
import com.breakinblocks.bblib.color.Color;
import com.breakinblocks.bblib.text.StringUtil;
import com.breakinblocks.bblib.ui.layout.GridLayout;
import com.breakinblocks.bblib.ui.layout.FlowLayout;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import java.util.Map;
import com.breakinblocks.bblib.ui.hud.HudEditScreen;
import com.breakinblocks.bblib.ui.hud.HudRegistry;
import com.breakinblocks.bblib.color.MutableColor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.StringSplitter;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

class ReviewRegressionTest {
    private static class HeadlessHudEditScreen extends HudEditScreen {
        HeadlessHudEditScreen() {
            super(null, null, new Font(null));
        }
    }

    private UiRoot root() {
        UiRoot root = new UiRoot(Themes.DARK);
        root.setBounds(new Rect(0, 0, 500, 400));
        root.setScreenSize(500, 400);
        return root;
    }

    @Test void resizingTracksTotalPointerDisplacement() {
        UiRoot root = root();
        Spacer box = root.add(new Spacer(100, 100));
        box.behavior(ResizeBehavior.create());
        assertTrue(root.handleMouseClicked(99, 50, 0));
        root.handleMouseDragged(109, 50, 0, 10, 0);
        assertEquals(110, box.width());
        root.handleMouseDragged(119, 50, 0, 10, 0);
        assertEquals(120, box.width());
    }

    @Test void returningFromAChildScreenPreservesUncommittedParentControls() {
        class Parent extends BBScreen {
            Parent() {
                super(Component.literal("Parent"), null, Themes.DARK, null, new Font(null));
            }

            @Override protected void build(UiRoot root) {
                root.add(new TextField().commitOnFocusLoss(false));
                root.add(new Checkbox(Component.literal("Enabled")));
            }

            void returnFromChild() {
                init();
            }
        }
        Parent parent = new Parent();
        parent.width = 400;
        parent.height = 300;
        UiRoot root = parent.root();
        root.setScreenSize(parent.width, parent.height);
        parent.build(root);
        TextField field = (TextField) root.children().getFirst();
        Checkbox checkbox = (Checkbox) root.children().get(1);
        field.requestFocus();
        root.handleCharTyped('x');
        checkbox.setChecked(true);

        parent.removed();
        parent.returnFromChild();

        assertSame(field, root.children().getFirst());
        assertEquals("x", field.value());
        assertTrue(field.isDirty());
        assertSame(checkbox, root.children().get(1));
        assertTrue(checkbox.isChecked());
    }

    @Test void rootWantsTextInputOnlyWhileAnEditableFieldHasFocus() {
        UiRoot root = root();
        TextField field = root.add(new TextField());
        assertFalse(root.wantsTextInput());
        field.requestFocus();
        assertTrue(root.wantsTextInput());
        field.editable(false);
        assertFalse(root.wantsTextInput());
        field.editable(true);
        field.setEnabled(false);
        assertFalse(root.wantsTextInput());
        field.setEnabled(true);
        field.requestFocus();
        assertTrue(root.wantsTextInput());
        root.clearFocus();
        assertFalse(root.wantsTextInput());
    }

    @Test void dialogFieldWantsTextInputUntilTheDialogCloses() {
        UiRoot root = root();
        DialogWindow dialog = new DialogWindow(Component.literal("Rename"));
        TextField field = new TextField();
        dialog.main().add(field, LayoutData.filled());
        dialog.open(root);
        field.requestFocus();
        assertTrue(root.wantsTextInput());
        root.handleCharTyped('x');
        assertEquals("x", field.value());
        root.removeLayer(dialog);
        assertFalse(root.wantsTextInput());
    }

    @Test void inventoryKeyDoesNotCloseAScreenWhileTyping() {
        int[] closes = {0};
        class InventoryScreen extends BBScreen {
            InventoryScreen() {
                super(Component.literal("Inventory"), null, Themes.DARK, null, new Font(null));
            }

            @Override protected void build(UiRoot root) {
            }

            @Override protected boolean isInventoryKey(KeyEvent event) {
                return true;
            }

            @Override protected boolean closesOnInventoryKey() {
                return true;
            }

            @Override protected void onEscape() {
                closes[0]++;
            }
        }
        InventoryScreen screen = new InventoryScreen();
        TextField field = screen.root().add(new TextField());
        field.requestFocus();
        screen.keyPressed(new KeyEvent(InputConstants.KEY_E, 0, 0, false));
        assertEquals(0, closes[0]);
        screen.root().clearFocus();
        screen.keyPressed(new KeyEvent(InputConstants.KEY_E, 0, 0, false));
        assertEquals(1, closes[0]);
    }

    @Test void modalBlocksUnderlyingTextField() {
        UiRoot root = root();
        TextField field = root.add(new TextField());
        field.requestFocus();
        root.pushLayer(new Panel(new Rect(100, 100, 100, 100)));
        root.handleCharTyped('x');
        assertEquals("", field.value());
    }

    @Test void hiddenAncestorBlocksFocusedTextField() {
        UiRoot root = root();
        Panel parent = root.add(new Panel());
        TextField field = parent.add(new TextField());
        field.requestFocus();
        parent.setVisible(false);
        root.handleCharTyped('x');
        assertEquals("", field.value());
    }

    @Test void escapeRevertsColorPreview() {
        UiRoot root = root();
        int initial = 0xFFFF0000;
        int[] preview = {initial};
        ColorPicker picker = new ColorPicker(initial).preview(c -> preview[0] = c);
        picker.open(root, EditSession.of(accepted -> {}));
        picker.layoutNow();
        picker.children().get(0).mouseClicked(32, 32, 0);
        assertNotEquals(initial, preview[0]);
        root.handleEscape();
        assertEquals(initial, preview[0]);
    }

    @Test void sliderCallbackStaysInRange() {
        double[] sent = {0};
        Slider slider = new Slider(0, 1).step(0.6).onChange(v -> sent[0] = v);
        slider.setValue(1);
        assertTrue(sent[0] <= 1, "callback received " + sent[0]);
    }

    @Test void visibilityChangesRelayoutSiblings() {
        Panel panel = new Panel(new Rect(0, 0, 100, 100)).layout(LinearLayout.vertical(0));
        Spacer first = panel.add(new Spacer(10, 20));
        Spacer second = panel.add(new Spacer(10, 20));
        panel.layoutNow();
        assertEquals(20, second.y());
        first.setVisible(false);
        panel.layoutIfNeeded();
        assertEquals(0, second.y());
    }

    @Test void scaledScreenRectMatchesRenderedExtent() {
        UiRoot root = root();
        Panel panel = root.add(new Panel(new Rect(0, 0, 100, 100)).scale(2));
        Spacer child = panel.add(new Spacer(10, 20));
        assertEquals(new Rect(0, 0, 20, 40), child.screenRect());
    }

    @Test void colorEqualityIsSymmetric() {
        assertEquals(Color.EMPTY.equals(Color.WHITE), Color.WHITE.equals(Color.EMPTY));
    }

    @Test void themeGlobalOpacityAppliedOnce() {
        Identifier child = Identifier.fromNamespaceAndPath("review", "child");
        JsonObject definition = new JsonObject();
        definition.addProperty("parent", "bblib:dark");
        try {
            Themes.setResourceJson(Map.of(child, definition));
            Themes.setGlobalOpacity(0.5f);
            assertEquals(0.5f, Themes.get(child).opacity());
        } finally {
            Themes.setGlobalOpacity(1f);
            Themes.setResourceJson(Map.of());
        }
    }

    @Test void gridDoesNotOverlapRowSpans() {
        Panel panel = new Panel(new Rect(0, 0, 100, 100)).layout(GridLayout.fixed(2, 10, 10));
        Spacer tall = panel.add(new Spacer(10, 20), LayoutData.filled().span(1, 2));
        panel.add(new Spacer(10, 10), LayoutData.filled());
        Spacer third = panel.add(new Spacer(10, 10), LayoutData.filled());
        panel.layoutNow();
        assertFalse(tall.bounds().intersects(third.bounds()), tall.bounds() + " intersects " + third.bounds());
    }

    @Test void flowContentIncludesWrappedRows() {
        ScrollPanel panel = new ScrollPanel(new Rect(0, 0, 50, 20));
        panel.layout(FlowLayout.create(0, 0));
        panel.add(new Spacer(30, 15));
        panel.add(new Spacer(30, 15));
        panel.layoutNow();
        assertEquals(30, panel.contentLength());
        assertEquals(10, panel.maxOffset());
    }

    @Test void strictIdsAllowUnderscores() {
        assertEquals("my_id", StringUtil.getID("my_id", StringUtil.ONLY_UNDERLINE));
    }

    @Test void invalidColorCodecReturnsError() {
        assertDoesNotThrow(() -> assertTrue(Color.STRING_CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("#GGGGGG")).error().isPresent()));
    }

    @Test void nestedContentGrowthUpdatesOuterLayout() {
        Panel outer = new Panel(new Rect(0, 0, 100, 100)).layout(LinearLayout.vertical(0));
        Panel inner = outer.add(new Panel().layout(LinearLayout.vertical(0)));
        inner.add(new Spacer(10, 20));
        Spacer following = outer.add(new Spacer(10, 20));
        outer.layoutNow();
        assertEquals(20, inner.height());
        inner.add(new Spacer(10, 20));
        outer.layoutIfNeeded();
        assertEquals(40, inner.height());
        assertEquals(40, following.y());
    }

    @Test void escapeRunsHudCleanupBeforeClosing() {
        HudEditScreen screen = new HeadlessHudEditScreen() {
            @Override public void close() { /* Stop before Minecraft.setScreen. */ }
        };
        try {
            HudRegistry.setEditing(true);
            assertTrue(screen.keyPressed(new net.minecraft.client.input.KeyEvent(InputConstants.KEY_ESCAPE, 0, 0, false)));
            assertFalse(HudRegistry.isEditing());
        } finally {
            HudRegistry.setEditing(false);
        }
    }

    @Test void removalAlsoRestoresHudMode() {
        HudEditScreen screen = new HeadlessHudEditScreen();
        try {
            HudRegistry.setEditing(true);
            screen.removed();
            screen.removed();
            assertFalse(HudRegistry.isEditing());
        } finally {
            HudRegistry.setEditing(false);
        }
    }

    @Test void resizingLeftAndTopKeepsOppositeCornerFixed() {
        UiRoot root = root();
        Spacer box = root.add(new Spacer(100, 100).pos(100, 100));
        box.behavior(ResizeBehavior.create().min(50, 50));
        assertTrue(root.handleMouseClicked(101, 101, 0));
        root.handleMouseDragged(91, 91, 0, -10, -10);
        root.handleMouseDragged(81, 81, 0, -10, -10);
        assertEquals(new Rect(80, 80, 120, 120), box.bounds());
        root.handleMouseDragged(190, 190, 0, 109, 109);
        assertEquals(new Rect(150, 150, 50, 50), box.bounds());
        root.handleMouseDragged(101, 101, 0, -89, -89);
        assertEquals(new Rect(100, 100, 100, 100), box.bounds());
    }

    @Test void modalFocusAndAllKeyboardEventsStayInsideModal() {
        UiRoot root = root();
        int[] calls = {0};
        Widget underlying = root.add(new Spacer(10, 10) {
            @Override protected boolean onKeyPressed(int key, int scan, int mods) { calls[0]++; return true; }
            @Override protected boolean onKeyReleased(int key, int scan, int mods) { calls[0]++; return true; }
        }.focusable(true));
        underlying.requestFocus();
        Panel modal = new Panel(new Rect(100, 100, 100, 100));
        TextField input = modal.add(new TextField());
        root.pushLayer(modal);
        assertSame(input, root.focused());
        underlying.requestFocus();
        assertSame(input, root.focused());
        root.handleCharTyped('x');
        assertEquals("x", input.value());
        root.handleKeyReleased(InputConstants.KEY_A, 0, 0);
        root.pushLayer(new Panel(), new LayerOptions().modal(false));
        root.cycleFocus(true);
        assertSame(input, root.focused());
        assertEquals(0, calls[0]);
    }

    @Test void disabledAncestorBlocksKeyboardInput() {
        UiRoot root = root();
        Panel panel = root.add(new Panel());
        TextField input = panel.add(new TextField());
        input.requestFocus();
        panel.setEnabled(false);
        root.handleCharTyped('x');
        assertEquals("", input.value());
        assertNull(root.focused());
    }

    @Test void textAreaCommitsValidEditsOnModalOpenAndFormAccept() {
        UiRoot root = root();
        Font font = new Font(null) {
            private final StringSplitter splitter = new StringSplitter((codepoint, style) -> 1);

            @Override public StringSplitter getSplitter() { return splitter; }
        };
        FormWindow form = root.add(new FormWindow(Component.literal("Edit")));
        List<String> events = new ArrayList<>();
        TextArea area = form.main().add(new TextArea(font).onCommit(events::add));
        area.setValue("initial");
        area.requestFocus();
        root.clearFocus();
        assertTrue(events.isEmpty());

        area.requestFocus();
        area.insertText("\nline");
        root.pushLayer(new Panel());
        assertEquals(List.of("initial\nline"), events);
        root.popLayer();

        area.commitOnFocusLoss(false).validator(value -> value.endsWith("ok"));
        area.requestFocus();
        area.insertText("o");
        root.clearFocus();
        form.accept();
        assertTrue(area.isDirty());
        assertEquals(1, events.size());
        area.insertText("k");
        form.onAccept(() -> events.add("accepted"));
        form.accept();
        assertEquals(List.of("initial\nline", "initial\nlineok", "accepted"), events);
        assertFalse(area.isDirty());
    }

    @Test void shiftEnterAcceptsEnclosingModalWithFocusedTextArea() {
        UiRoot root = root();
        class Editor extends Panel implements AcceptsShiftEnter {
            int accepted;
            @Override public void onShiftEnter() { accepted++; }
        }
        Editor editor = new Editor();
        Font font = new Font(null); // Empty text never requests glyphs or effects.
        TextArea area = editor.add(new TextArea(font));
        root.pushLayer(editor);
        area.requestFocus();
        assertTrue(root.handleKeyPressed(InputConstants.KEY_RETURN, 0, InputConstants.MOD_SHIFT));
        assertEquals(1, editor.accepted);
        assertEquals("", area.value());
    }

    @Test void visibilitySupplierAndPreferredSizeReflowAncestors() {
        boolean[] visible = {true};
        Panel outer = new Panel(new Rect(0, 0, 100, 100)).layout(LinearLayout.vertical(0));
        Panel inner = outer.add(new Panel().layout(LinearLayout.vertical(0)));
        inner.add(new Spacer(10, 20).visibleWhen(() -> visible[0]));
        Spacer second = inner.add(new Spacer(10, 20));
        Spacer following = outer.add(new Spacer(10, 20));
        outer.layoutIfNeeded();
        visible[0] = false;
        outer.layoutIfNeeded();
        assertEquals(0, second.y());
        assertEquals(20, following.y());
        second.preferredSize(10, 35);
        outer.layoutIfNeeded();
        assertEquals(35, following.y());
        assertFalse(outer.isLayoutDirty());
        assertFalse(inner.isLayoutDirty());
    }

    @Test void doubleClicksUseScaledLocalCoordinates() {
        UiRoot root = root();
        root.setPos(10, 20);
        Panel panel = root.add(new Panel(new Rect(5, 8, 100, 100)).padding(2).scale(2));
        double[] click = {-1, -1};
        Widget target = panel.add(new Spacer(20, 20) {
            @Override protected boolean onMouseClicked(double x, double y, int button) { return true; }
            @Override protected boolean onMouseDoubleClicked(double x, double y, int button) {
                click[0] = x; click[1] = y; return true;
            }
        }.pos(3, 4));
        double x = target.toScreenX(7);
        double y = target.toScreenY(9);
        root.handleMouseClicked(x, y, 0);
        root.handleMouseClicked(x, y, 0);
        assertArrayEquals(new double[]{7, 9}, click, 0.00001);
        assertEquals(new Rect(23, 38, 40, 40), target.screenRect());
    }

    @Test void gridReservesExplicitCellsAndMeasuresTheirFullSpan() {
        GridLayout layout = GridLayout.fixed(2, 10, 10, 2, 3);
        Panel panel = new Panel(new Rect(0, 0, 100, 100)).layout(layout);
        Widget automatic = panel.add(new Spacer(10, 10), LayoutData.filled());
        Widget explicit = panel.add(new Spacer(10, 10), LayoutData.cell(0, 0).span(1, 3).fill(true));
        panel.layoutNow();
        assertEquals(12, automatic.x());
        assertFalse(automatic.bounds().intersects(explicit.bounds()));
        assertEquals(36, layout.measure(panel).h());
    }

    @Test void flowMeasurementHonorsLineBreaksAndWidthChanges() {
        ScrollPanel panel = new ScrollPanel(new Rect(0, 0, 100, 20));
        panel.layout(FlowLayout.create(2, 3));
        panel.add(new Spacer(30, 15));
        panel.add(new Spacer(30, 15), LayoutData.create().lineBreak(true));
        panel.add(new Spacer(30, 15));
        panel.layoutNow();
        assertEquals(33, panel.contentLength());
        panel.setSize(50, 20);
        panel.layoutIfNeeded();
        assertEquals(51, panel.contentLength());
        assertEquals(31, panel.maxOffset());
    }

    @Test void allColorPickerDismissalsRollbackExactlyOnceEvenWithDirtyHex() {
        for (int close = 0; close < 5; close++) {
            UiRoot root = root();
            int initial = 0xFFFF0000;
            List<Integer> previews = new ArrayList<>();
            List<Boolean> results = new ArrayList<>();
            ColorPicker picker = new ColorPicker(initial).preview(previews::add);
            picker.open(root, EditSession.of(results::add));
            picker.layoutNow();
            picker.children().get(0).mouseClicked(32, 32, 0);
            TextField hex = (TextField) picker.children().get(3);
            hex.requestFocus();
            hex.replaceText("#00FF00");
            switch (close) {
                case 0 -> root.handleEscape();
                case 1 -> root.handleMouseClicked(499, 399, 0);
                case 2 -> root.closeAllLayers();
                case 3 -> picker.cancel();
                case 4 -> root.removeLayer(picker);
            }
            picker.cancel();
            assertEquals(List.of(false), results);
            assertEquals(initial, previews.getLast());
            assertEquals(1, previews.stream().filter(color -> color == initial).count());
            assertFalse(root.hasLayers());
        }
    }

    @Test void acceptingColorCommitsHexAndDoesNotRollback() {
        UiRoot root = root();
        List<Integer> previews = new ArrayList<>();
        List<Boolean> results = new ArrayList<>();
        ColorPicker picker = new ColorPicker(0xFFFF0000).preview(previews::add);
        picker.open(root, EditSession.of(results::add));
        TextField hex = (TextField) picker.children().get(3);
        hex.requestFocus();
        hex.replaceText("#00FF00");
        picker.accept();
        assertEquals(List.of(true), results);
        assertEquals(0xFF00FF00, picker.currentColor());
        assertEquals(0xFF00FF00, previews.getLast());
    }

    @Test void colorSentinelsObeyEqualityAndHashContracts() {
        MutableColor empty = Color.EMPTY.mutable();
        assertFalse(Color.WHITE.equals(empty));
        assertFalse(empty.equals(Color.WHITE));
        assertEquals(3, new HashSet<>(List.of(Color.WHITE, Color.EMPTY, empty)).size());
        empty.set(255, 255, 255, 255);
        assertEquals(Color.WHITE, empty);
        assertEquals(empty, Color.WHITE);
        assertEquals(Color.WHITE.hashCode(), empty.hashCode());
        for (String malformed : List.of("#GGGGGG", "#-12345", "#+12345", "#112233G4")) {
            assertSame(Color.EMPTY, Color.fromString(malformed));
            assertSame(Color.EMPTY, Color.JSON_CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(malformed)).getOrThrow());
        }
    }

    @Test void replacingScreenCancelsColorPreview() {
        HudEditScreen screen = new HeadlessHudEditScreen();
        int[] preview = {0xFFFF0000};
        ColorPicker picker = new ColorPicker(preview[0]).preview(color -> preview[0] = color);
        picker.open(screen.root(), EditSession.of(accepted -> {}));
        picker.layoutNow();
        picker.children().get(0).mouseClicked(32, 32, 0);
        screen.removed();
        assertEquals(0xFFFF0000, preview[0]);
        assertFalse(screen.root().hasLayers());
    }

    @Test void inheritedOpacityRemainsStableAcrossThreeLevelsAndReloads() {
        Identifier parent = Identifier.parse("test:parent");
        Identifier child = Identifier.parse("test:child");
        Identifier grandchild = Identifier.parse("test:grandchild");
        JsonObject p = new JsonObject();
        p.addProperty("parent", "bblib:dark");
        p.addProperty("opacity", 0.8f);
        JsonObject c = new JsonObject();
        c.addProperty("parent", parent.toString());
        JsonObject g = new JsonObject();
        g.addProperty("parent", child.toString());
        try {
            Themes.setResourceJson(Map.of(parent, p, child, c, grandchild, g));
            Themes.setGlobalOpacity(0.5f);
            assertEquals(0.4f, Themes.get(grandchild).opacity(), 0.0001f);
            Themes.setGlobalOpacity(0.25f);
            assertEquals(0.2f, Themes.get(grandchild).opacity(), 0.0001f);
            Themes.setGlobalOpacity(1f);
            assertEquals(0.8f, Themes.get(grandchild).opacity(), 0.0001f);
        } finally {
            Themes.setGlobalOpacity(1f);
            Themes.setResourceJson(Map.of());
        }
    }
}
