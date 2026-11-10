package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.doc.JavaExporter;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.WidgetType;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JavaExporterTest {
    static UiDocument everyType() {
        UiNode root = new UiNode("window").id("root").prop("title", "$gui.bblib.demo").prop("layout", "vertical").prop("gap", 4).prop("padding", 4)
                .prop("resizable", true);
        root.child(new UiNode("form").id("form").layout("weight", 1.0).layout("fill", true)
                .child(new UiNode("section").prop("text", "General"))
                .child(new UiNode("textfield").id("label").prop("hint", "Grinder").prop("maxLength", 32).layout("label", "Label"))
                .child(new UiNode("intfield").id("radius").prop("min", 1).prop("max", 32).prop("value", 4).layout("label", "Radius"))
                .child(new UiNode("decimalfield").id("speed").prop("min", 0.5).prop("places", 2).layout("label", "Speed"))
                .child(new UiNode("idfield").id("block").prop("registry", "blocks").prop("required", true).layout("label", "Block"))
                .child(new UiNode("textarea").id("notes").prop("placeholder", "Notes").layout("height", 30)));
        root.child(new UiNode("panel").id("row").prop("layout", "horizontal").prop("gap", 2).prop("crossAlign", "center").layout("height", 18)
                .child(new UiNode("checkbox").id("enabled").prop("label", "Enabled").prop("checked", true))
                .child(new UiNode("slider").id("volume").prop("min", 0).prop("max", 100).prop("step", 5).prop("value", 50).layout("weight", 1.0))
                .child(new UiNode("cycle").id("mode").prop("options", List.of("Fast", "Slow")).prop("value", "Slow"))
                .child(new UiNode("dropdown").id("side").prop("options", List.of("Top", "Bottom")))
                .child(new UiNode("item").prop("item", "minecraft:diamond").prop("slotBackground", true))
                .child(new UiNode("image").prop("sprite", "bblib:icon/check").prop("tint", "#FF8800")));
        root.child(new UiNode("tabs").id("tabs").layout("height", 40)
                .child(new UiNode("panel").id("first").prop("layout", "grid").prop("columns", 3).layout("tab", "First")
                        .child(new UiNode("label").prop("text", "Cell").prop("style", "dim").layout("column", 1).layout("row", 0)))
                .child(new UiNode("scroll").id("second").layout("tab", "$gui.done")
                        .child(new UiNode("text").prop("text", "Line \"one\"\nLine two"))));
        root.child(new UiNode("panel").id("abs").prop("layout", "anchor").layout("height", 30)
                .child(new UiNode("progress").prop("value", 0.25).layout("anchor", "center").layout("offsetX", 3))
                .child(new UiNode("separator").prop("axis", "vertical").layout("anchor", "top_right").layout("margin", "2,1")));
        root.child(new UiNode("panel").id("flow").prop("layout", "flow").prop("gap", 2).layout("height", 20)
                .child(new UiNode("spacer").prop("w", 4).prop("h", 4))
                .child(new UiNode("button").id("save").prop("label", "$gui.done").prop("item", "minecraft:emerald").layout("lineBreak", true)));
        return new UiDocument("Every type", 260, 240, root);
    }

    @Test
    void everyBuiltInTypeHasATemplate() {
        String code = JavaExporter.export(everyType());
        assertFalse(code.contains("Unknown widget type"), code);
        for (WidgetType<?> type : WidgetTypes.all()) {
            UiNode node = new UiNode(type.name());
            String single = JavaExporter.export(new UiDocument("One", 100, 100, node));
            assertFalse(single.contains("Unknown widget type"), type.name());
        }
    }

    @Test
    void exportUsesSeparateStatementsAndImports() {
        String code = JavaExporter.export(everyType());
        assertTrue(code.startsWith("import "), code);
        assertTrue(code.contains("public static Window buildEveryType() {"), code);
        assertTrue(code.contains("Window root = new Window(Component.translatable(\"gui.bblib.demo\"));"), code);
        assertTrue(code.contains("root.layout(LinearLayout.vertical(4));"), code);
        assertTrue(code.contains("form.section(Component.literal(\"General\"));"), code);
        assertTrue(code.contains("form.row(Component.literal(\"Label\"), label);"), code);
        assertTrue(code.contains("form.full(notes, 30);"), code);
        assertTrue(code.contains("radius.range(1, 32);"), code);
        assertTrue(code.contains("tabs.addTab(Component.literal(\"First\"), first);"), code);
        assertTrue(code.contains("abs.add(progress, LayoutData.anchored(Anchor.CENTER).offset(3, 0));"), code);
        assertTrue(code.contains("Component.literal(\"Line \\\"one\\\"\\nLine two\")"), code);
        assertTrue(code.contains("import com.breakinblocks.bblib.ui.core.LayoutData;"), code);
        assertTrue(code.trim().endsWith("return root;\n}".trim()), code);
    }

    @Test
    void linksExportThroughTextLinks() {
        UiNode node = new UiNode("link").id("docs").prop("text", "Docs").prop("url", "https://example.com");
        String code = JavaExporter.export(new UiDocument("Link", 100, 20, node));
        assertTrue(code.contains("import com.breakinblocks.bblib.ui.util.TextLinks;"), code);
        assertTrue(code.contains("new Label(TextLinks.link(Component.literal(\"Docs\"), \"https://example.com\"))"), code);
    }

    @Test
    void namesStayUniqueAndValid() {
        UiNode root = new UiNode("panel")
                .child(new UiNode("label"))
                .child(new UiNode("label"))
                .child(new UiNode("button").id("new"))
                .child(new UiNode("button").id("save-all"));
        String code = JavaExporter.export(new UiDocument("x", 10, 10, root));
        assertTrue(code.contains("Label label = "), code);
        assertTrue(code.contains("Label label1 = "), code);
        assertTrue(code.contains("Button newWidget = "), code);
        assertTrue(code.contains("Button saveAll = "), code);
        assertEquals("w3d", JavaExporter.identifier("3d"));
    }

    @Test
    void formWindowsAddChildrenToTheirMainArea() {
        UiNode root = new UiNode("formwindow").id("form").prop("title", "$gui.settings").prop("layout", "table").prop("columnSizes", "auto, *")
                .prop("closeButton", true).prop("acceptText", "Save")
                .child(new UiNode("label").id("caption"))
                .child(new UiNode("textfield").id("name").layout("fill", true));
        String code = JavaExporter.export(new UiDocument("Settings", 200, 120, root));
        assertTrue(code.contains("public static FormWindow buildSettings()"), code);
        assertTrue(code.contains("FormWindow form = new FormWindow(Component.translatable(\"gui.settings\"));"), code);
        assertTrue(code.contains("form.showCloseButton(true);"), code);
        assertTrue(code.contains("form.acceptButton().label(Component.literal(\"Save\"));"), code);
        assertTrue(code.contains("form.main().layout(TableLayout.create("), code);
        assertTrue(code.contains("form.main().add(caption);"), code);
        assertTrue(code.contains("form.main().add(name, LayoutData.create().fill(true));"), code);
    }
}
