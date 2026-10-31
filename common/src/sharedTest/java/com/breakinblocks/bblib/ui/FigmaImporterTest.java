package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.figma.FigmaClient;
import com.breakinblocks.bblib.ui.doc.figma.FigmaImporter;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FigmaImporterTest {
    private static JsonObject json(String text) {
        return JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
    }

    private static final String AUTO_LAYOUT = """
            {'id':'1:2','name':'Machine settings','type':'FRAME','layoutMode':'VERTICAL','itemSpacing':8,
             'paddingLeft':8,'paddingRight':8,'paddingTop':8,'paddingBottom':8,'counterAxisAlignItems':'CENTER',
             'absoluteBoundingBox':{'x':100,'y':200,'width':480,'height':320},
             'children':[
               {'id':'1:3','name':'Title','type':'TEXT','characters':'Settings','absoluteBoundingBox':{'x':108,'y':208,'width':100,'height':18},
                'fills':[{'type':'SOLID','color':{'r':1,'g':0.5,'b':0,'a':1}}]},
               {'id':'1:4','name':'TextField#label','type':'INSTANCE','layoutSizingHorizontal':'FILL','layoutSizingVertical':'FIXED',
                'absoluteBoundingBox':{'x':108,'y':234,'width':464,'height':28},
                'children':[{'id':'1:5','name':'Placeholder','type':'TEXT','characters':'Grinder','absoluteBoundingBox':{'x':112,'y':238,'width':60,'height':16}}]},
               {'id':'1:6','name':'Row','type':'FRAME','layoutMode':'HORIZONTAL','itemSpacing':4,'layoutGrow':1,'layoutAlign':'STRETCH',
                'absoluteBoundingBox':{'x':108,'y':270,'width':464,'height':200},
                'children':[
                  {'id':'1:7','name':'Button/Primary, State=Default','type':'INSTANCE','layoutSizingHorizontal':'HUG','layoutSizingVertical':'HUG',
                   'absoluteBoundingBox':{'x':108,'y':270,'width':80,'height':28},
                   'children':[{'id':'1:8','name':'Label','type':'TEXT','characters':'Save','absoluteBoundingBox':{'x':120,'y':276,'width':40,'height':16}}]},
                  {'id':'1:9','name':'Hidden','type':'TEXT','characters':'nope','visible':false,'absoluteBoundingBox':{'x':0,'y':0,'width':1,'height':1}},
                  {'id':'1:10','name':'checkbox#auto','type':'FRAME','layoutGrow':1,
                   'absoluteBoundingBox':{'x':192,'y':270,'width':200,'height':28},
                   'children':[{'id':'1:11','name':'t','type':'TEXT','characters':'Run automatically','absoluteBoundingBox':{'x':0,'y':0,'width':1,'height':1}}]}
                ]}
             ]}
            """;

    @Test
    void autoLayoutFramesBecomeLinearPanels() {
        UiDocument doc = FigmaImporter.convert(json(AUTO_LAYOUT), 2);
        assertEquals("Machine settings", doc.name());
        assertEquals(240, doc.width());
        assertEquals(160, doc.height());
        UiNode root = doc.root();
        assertEquals("panel", root.type());
        assertEquals("vertical", root.prop("layout"));
        assertEquals(4, root.prop("gap"));
        assertEquals(4, root.prop("padding"));
        assertEquals("center", root.prop("crossAlign"));
        assertEquals("window", root.prop("chrome"));
        assertFalse(root.props().containsKey("x"));

        UiNode title = root.children().get(0);
        assertEquals("label", title.type());
        assertEquals("Settings", title.prop("text"));
        assertEquals("#FF8000", title.prop("color"));

        UiNode field = root.findById("label");
        assertEquals("textfield", field.type());
        assertEquals("Grinder", field.prop("hint"));
        assertEquals(true, field.layout().get("fill"));
        assertEquals(14, field.layout().get("height"));
        assertFalse(field.layout().containsKey("width"));

        UiNode row = root.children().get(2);
        assertEquals("horizontal", row.prop("layout"));
        assertEquals(1.0, row.layout().get("weight"));
        assertEquals(true, row.layout().get("fill"));
        assertEquals(2, row.children().size());
        UiNode button = row.children().get(0);
        assertEquals("button", button.type());
        assertEquals("Save", button.prop("label"));
        assertTrue(button.layout().isEmpty());
        UiNode check = row.findById("auto");
        assertEquals("checkbox", check.type());
        assertEquals("Run automatically", check.prop("label"));
        assertEquals(1.0, check.layout().get("weight"));
        assertEquals(14, check.layout().get("height"));
    }

    @Test
    void framesWithoutAutoLayoutKeepAbsolutePositions() {
        JsonObject frame = json("""
                {'name':'Window','type':'FRAME','absoluteBoundingBox':{'x':10,'y':10,'width':176,'height':166},
                 'children':[
                   {'name':'title','type':'TEXT','characters':'Grinder','absoluteBoundingBox':{'x':18,'y':14,'width':40,'height':9}},
                   {'name':'progress#bar','type':'RECTANGLE','absoluteBoundingBox':{'x':40,'y':50,'width':24,'height':6}},
                   {'name':'Line','type':'LINE','absoluteBoundingBox':{'x':10,'y':80,'width':176,'height':0}},
                   {'name':'Star','type':'STAR','absoluteBoundingBox':{'x':100,'y':100,'width':10,'height':10}}
                 ]}
                """);
        UiDocument doc = FigmaImporter.convert(frame, 1);
        UiNode root = doc.root();
        assertEquals("window", root.type());
        assertEquals("Grinder", root.prop("title"));
        assertEquals("absolute", root.prop("layout"));
        assertEquals(3, root.children().size());
        UiNode bar = root.findById("bar");
        assertEquals("progress", bar.type());
        assertEquals(List.of(30, 40, 24, 6), List.of(bar.prop("x"), bar.prop("y"), bar.prop("w"), bar.prop("h")));
        assertEquals("separator", root.children().get(1).type());
        assertEquals("spacer", root.children().get(2).type());
    }

    @Test
    void sharedPluginDataRestoresPropertiesFigmaCannotShow() {
        String stored = new UiNode("intfield").id("radius").prop("min", 1).prop("max", 32).layout("label", "Radius").toJson().toString();
        JsonObject field = new JsonObject();
        field.addProperty("name", "intfield#radius");
        field.addProperty("type", "FRAME");
        JsonObject box = new JsonObject();
        box.addProperty("x", 0);
        box.addProperty("y", 0);
        box.addProperty("width", 60);
        box.addProperty("height", 14);
        field.add("absoluteBoundingBox", box);
        JsonObject shared = new JsonObject();
        JsonObject data = new JsonObject();
        data.addProperty(FigmaImporter.PLUGIN_KEY, stored);
        shared.add(FigmaImporter.PLUGIN_NAMESPACE, data);
        field.add("sharedPluginData", shared);
        JsonObject form = json("{'name':'form#form','type':'FRAME','layoutMode':'VERTICAL','absoluteBoundingBox':{'x':0,'y':0,'width':200,'height':100}}");
        form.add("children", new com.google.gson.JsonArray());
        form.getAsJsonArray("children").add(field);
        UiDocument doc = FigmaImporter.convert(form, 1);
        UiNode radius = doc.root().findById("radius");
        assertEquals("form", doc.root().type());
        assertEquals(32, radius.prop("max"));
        assertEquals("Radius", radius.layout().get("label"));
    }

    @Test
    void layerNamesMapToTypesAndIds() {
        assertEquals("textfield", FigmaImporter.explicitType("Text field", "FRAME"));
        assertEquals("textfield", FigmaImporter.explicitType("Input/Large", "INSTANCE"));
        assertEquals("button", FigmaImporter.explicitType("button#ok", "FRAME"));
        assertNull(FigmaImporter.explicitType("Button", "TEXT"));
        assertEquals("label", FigmaImporter.explicitType("label#title", "TEXT"));
        assertNull(FigmaImporter.explicitType("Frame 12", "FRAME"));
        assertEquals("ok", FigmaImporter.idFrom("Button#ok"));
        assertEquals("my_id", FigmaImporter.idFrom("#my id"));
        assertNull(FigmaImporter.idFrom("Button"));
    }

    @Test
    void linksParseFileKeysAndNodeIds() {
        FigmaClient.Link link = FigmaClient.parseLink("https://www.figma.com/design/AbCdEf123456/My-UI?node-id=12-345&t=x");
        assertEquals("AbCdEf123456", link.fileKey());
        assertEquals("12:345", link.nodeId());
        FigmaClient.Link old = FigmaClient.parseLink("https://www.figma.com/file/AbCdEf123456/My-UI?node-id=1%3A2");
        assertEquals("1:2", old.nodeId());
        assertNull(FigmaClient.parseLink("https://www.figma.com/design/AbCdEf123456/My-UI").nodeId());
        assertNull(FigmaClient.parseLink("not a link"));
    }
}
