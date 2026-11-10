package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.doc.BuiltUi;
import com.breakinblocks.bblib.ui.doc.PropertySpec;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiLayouts;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.layout.TableLayout;
import com.breakinblocks.bblib.ui.widget.Checkbox;
import com.breakinblocks.bblib.ui.widget.FormRows;
import com.breakinblocks.bblib.ui.widget.FormWindow;
import com.breakinblocks.bblib.ui.widget.IntField;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.TabPanel;
import com.breakinblocks.bblib.ui.widget.TextField;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UiDocumentTest {
    private static UiDocument sample() {
        UiNode root = new UiNode("panel").id("root").prop("layout", "vertical").prop("gap", 4).prop("padding", 2)
                .child(new UiNode("textfield").id("name").prop("value", "Steve").prop("maxLength", 16).layout("fill", true).layout("height", 14))
                .child(new UiNode("intfield").id("limit").prop("min", 1).prop("max", 10).prop("value", 40).layout("weight", 1.5))
                .child(new UiNode("checkbox").id("enabled").prop("label", "Enabled").prop("checked", true).prop("tooltip", "Turns it on"));
        return new UiDocument("Sample", 200, 120, root);
    }

    @Test
    void jsonRoundTripKeepsEverything() {
        UiDocument document = sample();
        String json = document.toJsonString();
        UiDocument back = UiDocument.fromJsonString(json);
        assertEquals(json, back.toJsonString());
        assertEquals("Sample", back.name());
        assertEquals(200, back.width());
        assertEquals(List.of("textfield", "intfield", "checkbox"), back.root().children().stream().map(UiNode::type).toList());
        assertEquals(1.5, back.root().children().get(1).layout().get("weight"));
        assertEquals(40, back.root().children().get(1).props().get("value"));
    }

    @Test
    void builderAppliesPropertiesIdsAndLayoutData() {
        BuiltUi ui = UiLayouts.build(sample());
        Panel root = (Panel) ui.root();
        assertTrue(root.layoutStrategy() instanceof LinearLayout);
        assertEquals("root", root.id());
        TextField name = ui.get("name", TextField.class);
        assertEquals("Steve", name.value());
        LayoutData nameData = name.layoutData();
        assertTrue(nameData.fill());
        assertEquals(14, nameData.fixedH());
        IntField limit = ui.get("limit", IntField.class);
        assertEquals(10, limit.intValue());
        assertEquals(1.5f, limit.layoutData().weight());
        assertTrue(ui.get("enabled", Checkbox.class).isChecked());
        assertTrue(ui.get("enabled", Checkbox.class).hasTooltip());
        assertSame(root.children().get(0), name);
        assertEquals(sample().root().children().size(), root.children().size());
    }

    @Test
    void lookupsMapNodesAndWidgetsBothWays() {
        UiDocument document = sample();
        BuiltUi ui = UiLayouts.build(document);
        UiNode nameNode = document.root().children().get(0);
        Widget name = ui.widgetOf(nameNode);
        assertSame(ui.find("name"), name);
        assertSame(nameNode, ui.nodeOf(name));
        assertThrows(IllegalArgumentException.class, () -> ui.get("name", IntField.class));
        assertThrows(IllegalArgumentException.class, () -> ui.get("missing", TextField.class));
    }

    @Test
    void overridesReplaceAWidgetButKeepItsLayout() {
        TextField custom = new TextField();
        BuiltUi ui = UiLayouts.builder(sample()).override("name", node -> custom).build();
        assertSame(custom, ui.find("name"));
        assertTrue(custom.layoutData().fill());
        assertEquals("name", custom.id());
    }

    @Test
    void unknownTypesBecomeAVisiblePlaceholder() {
        UiDocument document = new UiDocument("Odd", 100, 100, new UiNode("panel").child(new UiNode("not_a_widget").id("odd")));
        BuiltUi ui = UiLayouts.build(document);
        assertTrue(ui.find("odd") instanceof Label);
    }

    @Test
    void absoluteChildrenKeepTheirPosition() {
        UiDocument document = new UiDocument("Abs", 100, 100, new UiNode("panel").prop("w", 100).prop("h", 100)
                .child(new UiNode("textfield").id("f").prop("x", 10).prop("y", 20).prop("w", 50).prop("h", 14)));
        BuiltUi ui = UiLayouts.build(document);
        Panel root = (Panel) ui.root();
        root.layoutNow();
        assertEquals(new Rect(10, 20, 50, 14), ui.find("f").bounds());
        assertFalse(ui.find("f").layoutData().isExplicit());
    }

    @Test
    void formRowsUseChildLabelsAndSections() {
        UiNode form = new UiNode("form").id("form")
                .child(new UiNode("section").prop("text", "General"))
                .child(new UiNode("textfield").id("name").layout("label", "Name"))
                .child(new UiNode("textfield").id("notes"));
        BuiltUi ui = UiLayouts.build(new UiDocument("Form", 200, 100, form));
        FormRows rows = ui.get("form", FormRows.class);
        assertEquals(List.of(FormRows.Kind.SECTION, FormRows.Kind.ROW, FormRows.Kind.FULL), rows.entries().stream().map(FormRows.Entry::kind).toList());
        assertNotNull(rows.labelOf(ui.find("name")));
    }

    @Test
    void linksBuildLabelsThatOpenTheirUrl() {
        UiNode node = new UiNode("link").id("docs").prop("text", "Docs").prop("url", "https://example.com/docs");
        BuiltUi ui = UiLayouts.build(new UiDocument("Link", 100, 20, node));
        Component text = ui.get("docs", Label.class).currentText();
        assertEquals("Docs", text.getString());
        assertTrue(text.getStyle().isUnderlined());
        ClickEvent click = text.getStyle().getClickEvent();
        assertEquals(ClickEvent.Action.OPEN_URL, click.getAction());
        assertEquals("https://example.com/docs", click.getValue());
    }

    @Test
    void formWindowsPutChildrenInTheirMainArea() {
        UiNode node = new UiNode("formwindow").id("form").prop("title", "Settings").prop("layout", "table").prop("columns", 2)
                .prop("columnSizes", "auto, *").prop("padding", 3).prop("bottomBar", false).prop("closeButton", true)
                .child(new UiNode("label").id("caption"))
                .child(new UiNode("textfield").id("name"));
        BuiltUi ui = UiLayouts.build(new UiDocument("Form", 200, 100, node));
        FormWindow form = ui.get("form", FormWindow.class);
        assertSame(form.main(), ui.find("name").parent());
        assertSame(form.main(), ui.contentOf(node));
        assertInstanceOf(TableLayout.class, form.main().layoutStrategy());
        assertEquals(3, form.main().padding().left());
        assertFalse(form.bottom().isVisible());
        assertSame(ui.find("caption"), form.main().children().get(0));
    }

    @Test
    void contentOfPlainContainersIsTheWidgetItself() {
        UiNode node = new UiNode("panel").id("panel").child(new UiNode("label").id("inner"));
        BuiltUi ui = UiLayouts.build(new UiDocument("Panel", 100, 100, node));
        assertSame(ui.find("panel"), ui.contentOf(node));
        assertNull(ui.contentOf(node.children().get(0)));
    }

    @Test
    void tabsTakeTheirTitlesFromChildLayout() {
        UiNode tabs = new UiNode("tabs").id("tabs")
                .child(new UiNode("panel").id("first").layout("tab", "First"))
                .child(new UiNode("panel").id("second").layout("tab", "Second"));
        BuiltUi ui = UiLayouts.build(new UiDocument("Tabs", 200, 100, tabs));
        assertNotNull(ui.get("tabs", TabPanel.class));
        assertNotNull(ui.find("second"));
    }

    @Test
    void valueHelpersParseLooseInput() {
        assertEquals(0xFF112233, PropertySpec.asColor("#112233"));
        assertEquals(0x80112233, PropertySpec.asColor("#80112233"));
        assertEquals(List.of("a", "b"), PropertySpec.asList("a, b"));
        assertEquals("gui.done", ((net.minecraft.network.chat.contents.TranslatableContents) PropertySpec.asText("$gui.done").getContents()).getKey());
        assertEquals(3, PropertySpec.asInt("2.6"));
        assertTrue(WidgetTypes.get("textfield").property("value") != null);
    }
}
