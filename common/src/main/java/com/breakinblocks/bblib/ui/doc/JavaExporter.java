package com.breakinblocks.bblib.ui.doc;

import com.breakinblocks.bblib.ui.widget.Alert;
import com.breakinblocks.bblib.ui.widget.Badge;
import com.breakinblocks.bblib.ui.style.ControlSize;
import com.breakinblocks.bblib.ui.style.TextSize;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.TabPanel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class JavaExporter {
    public interface Template {
        String className();

        String classImport();

        String constructor(UiNode node, Context context);

        void statements(String var, UiNode node, Context context, List<String> out);
    }

    public static final class Context {
        private final Set<String> imports = new TreeSet<>();
        private final Set<String> names = new HashSet<>();
        private final Map<String, Integer> counters = new HashMap<>();

        public void use(String fullClassName) {
            imports.add(fullClassName);
        }

        public String text(Object value) {
            use("net.minecraft.network.chat.Component");
            String text = PropertySpec.asString(value);
            return text.startsWith("$") ? "Component.translatable(" + quote(text.substring(1)) + ")" : "Component.literal(" + quote(text) + ")";
        }

        String name(UiNode node) {
            String base = node.id() != null ? identifier(node.id()) : identifier(node.type());
            String name = base;
            while (!names.add(name)) {
                int n = counters.merge(base, 1, Integer::sum);
                name = base + n;
            }
            return name;
        }
    }

    private static final String W = "com.breakinblocks.bblib.ui.widget.";
    private static final Map<String, Template> TEMPLATES = new HashMap<>();

    static {
        registerBuiltIns();
    }

    private JavaExporter() {
    }

    public static synchronized void register(String type, Template template) {
        TEMPLATES.put(type, template);
    }

    public static String export(UiDocument document) {
        return export(document, "build" + capitalize(identifier(document.name())));
    }

    public static String export(UiDocument document, String methodName) {
        Context context = new Context();
        List<String> body = new ArrayList<>();
        String rootVar = emit(document.root(), null, null, context, body);
        Template rootTemplate = template(document.root().type());
        StringBuilder out = new StringBuilder();
        for (String use : context.imports) {
            out.append("import ").append(use).append(";\n");
        }
        out.append("\npublic static ").append(rootTemplate.className()).append(' ').append(methodName).append("() {\n");
        for (String line : body) {
            out.append("    ").append(line).append('\n');
        }
        out.append("    return ").append(rootVar).append(";\n}\n");
        return out.toString();
    }

    private static Template template(String type) {
        Template template;
        synchronized (JavaExporter.class) {
            template = TEMPLATES.get(type);
        }
        return template != null ? template : TEMPLATES.get("$unknown");
    }

    private static String emit(UiNode node, String parentVar, UiNode parent, Context context, List<String> out) {
        if (parent != null && parent.type().equals("form") && node.type().equals("section")) {
            out.add(parentVar + ".section(" + context.text(node.props().getOrDefault("text", "Section")) + ");");
            return null;
        }
        Template template = template(node.type());
        context.use(template.classImport());
        String var = context.name(node);
        out.add(template.className() + " " + var + " = " + template.constructor(node, context) + ";");
        common(var, node, context, out);
        template.statements(var, node, context, out);
        if (parentVar != null) attach(parentVar, parent, var, node, context, out);
        for (UiNode child : node.children()) {
            emit(child, var, node, context, out);
        }
        return var;
    }

    private static void common(String var, UiNode node, Context context, List<String> out) {
        Map<String, Object> p = node.props();
        if (node.id() != null) out.add(var + ".id(" + quote(node.id()) + ");");
        if (p.containsKey("x") || p.containsKey("y")) out.add(var + ".setPos(" + PropertySpec.asInt(p.get("x")) + ", " + PropertySpec.asInt(p.get("y")) + ");");
        if (p.containsKey("w") || p.containsKey("h")) {
            out.add(var + ".setSize(" + (p.containsKey("w") ? Integer.toString(PropertySpec.asInt(p.get("w"))) : var + ".width()") + ", "
                    + (p.containsKey("h") ? Integer.toString(PropertySpec.asInt(p.get("h"))) : var + ".height()") + ");");
        }
        if (p.containsKey("visible") && !PropertySpec.asBool(p.get("visible"))) out.add(var + ".setVisible(false);");
        if (p.containsKey("enabled") && !PropertySpec.asBool(p.get("enabled"))) out.add(var + ".setEnabled(false);");
        if (p.containsKey("tooltip") && !PropertySpec.asString(p.get("tooltip")).isEmpty()) {
            out.add(var + ".tooltip(" + context.text(p.get("tooltip")) + ");");
        }
    }

    private static void attach(String parentVar, UiNode parent, String var, UiNode node, Context context, List<String> out) {
        Map<String, Object> l = node.layout();
        switch (parent.type()) {
            case "tabs" -> out.add(parentVar + ".addTab(" + context.text(l.getOrDefault("tab", node.id() != null ? node.id() : "Tab")) + ", " + var + ");");
            case "card" -> {
                String data = layoutData(node, context);
                String target = PropertySpec.asBool(l.get("footer")) ? parentVar + ".footer()" : parentVar + ".content()";
                out.add(target + ".add(" + var + (data.isEmpty() ? "" : ", " + data) + ");");
            }
            case "accordion" -> out.add(parentVar + ".add(" + context.text(l.getOrDefault("section", node.id() != null ? node.id() : "Section")) + ", " + var + ");");
            case "form" -> {
                int height = Math.max(0, PropertySpec.asInt(l.get("height")));
                String suffix = height > 0 ? ", " + height + ");" : ");";
                if (l.containsKey("label")) {
                    out.add(parentVar + ".row(" + context.text(l.get("label")) + ", " + var + suffix);
                } else {
                    out.add(parentVar + ".full(" + var + suffix);
                }
            }
            default -> {
                String data = layoutData(node, context);
                String target = parent.type().equals("formwindow") ? parentVar + ".main()" : parentVar;
                out.add(target + ".add(" + var + (data.isEmpty() ? "" : ", " + data) + ");");
            }
        }
    }

    static String layoutData(UiNode node, Context context) {
        Map<String, Object> l = node.layout();
        StringBuilder data = new StringBuilder();
        if (l.containsKey("anchor")) {
            context.use("com.breakinblocks.bblib.ui.geom.Anchor");
            data.append("LayoutData.anchored(Anchor.").append(UiBuilder.anchor(l.get("anchor")).name()).append(')');
        } else {
            data.append("LayoutData.create()");
        }
        int base = data.length();
        if (l.containsKey("offsetX") || l.containsKey("offsetY")) {
            data.append(".offset(").append(PropertySpec.asInt(l.get("offsetX"))).append(", ").append(PropertySpec.asInt(l.get("offsetY"))).append(')');
        }
        if (l.containsKey("weight") && PropertySpec.asDouble(l.get("weight")) > 0) data.append(".weight(").append(floatLiteral(l.get("weight"))).append(')');
        if (PropertySpec.asBool(l.get("fill"))) data.append(".fill(true)");
        if (l.containsKey("width") && PropertySpec.asInt(l.get("width")) >= 0) data.append(".width(").append(PropertySpec.asInt(l.get("width"))).append(')');
        if (l.containsKey("height") && PropertySpec.asInt(l.get("height")) >= 0) data.append(".height(").append(PropertySpec.asInt(l.get("height"))).append(')');
        if (l.containsKey("margin") && !PropertySpec.asString(l.get("margin")).isBlank()) {
            context.use("com.breakinblocks.bblib.ui.geom.Insets");
            var m = UiBuilder.insets(l.get("margin"));
            data.append(".margin(new Insets(").append(m.left()).append(", ").append(m.top()).append(", ").append(m.right()).append(", ").append(m.bottom()).append("))");
        }
        if (l.containsKey("crossAlign")) {
            context.use("com.breakinblocks.bblib.ui.geom.Align");
            data.append(".crossAlign(Align.").append(WidgetTypes.align(l.get("crossAlign")).name()).append(')');
        }
        if (l.containsKey("column") || l.containsKey("row")) {
            data.append(".at(").append(PropertySpec.asInt(l.getOrDefault("column", 0))).append(", ").append(PropertySpec.asInt(l.getOrDefault("row", 0))).append(')');
        }
        if (l.containsKey("columnSpan") || l.containsKey("rowSpan")) {
            data.append(".span(").append(Math.max(1, PropertySpec.asInt(l.getOrDefault("columnSpan", 1)))).append(", ")
                    .append(Math.max(1, PropertySpec.asInt(l.getOrDefault("rowSpan", 1)))).append(')');
        }
        if (PropertySpec.asBool(l.get("lineBreak"))) data.append(".lineBreak(true)");
        if (data.length() == base && !l.containsKey("anchor")) return "";
        context.use("com.breakinblocks.bblib.ui.core.LayoutData");
        return data.toString();
    }

    private static void panel(String var, UiNode node, Context context, List<String> out, String defaultLayout) {
        Map<String, Object> p = node.props();
        String layout = p.containsKey("layout") ? PropertySpec.asString(p.get("layout")) : defaultLayout;
        int gap = PropertySpec.asInt(p.get("gap"));
        String expr = switch (layout) {
            case "anchor" -> {
                context.use("com.breakinblocks.bblib.ui.layout.AnchorLayout");
                yield "AnchorLayout.INSTANCE";
            }
            case "vertical", "horizontal" -> {
                context.use("com.breakinblocks.bblib.ui.layout.LinearLayout");
                StringBuilder linear = new StringBuilder("LinearLayout.").append(layout).append('(').append(gap).append(')');
                if (p.containsKey("mainAlign") && !PropertySpec.asString(p.get("mainAlign")).equals("start")) {
                    context.use("com.breakinblocks.bblib.ui.geom.Align");
                    linear.append(".mainAlign(Align.").append(WidgetTypes.align(p.get("mainAlign")).name()).append(')');
                }
                if (p.containsKey("crossAlign") && !PropertySpec.asString(p.get("crossAlign")).equals("start")) {
                    context.use("com.breakinblocks.bblib.ui.geom.Align");
                    linear.append(".crossAlign(Align.").append(WidgetTypes.align(p.get("crossAlign")).name()).append(')');
                }
                if (PropertySpec.asBool(p.get("fillCross"))) linear.append(".fillCross(true)");
                yield linear.toString();
            }
            case "grid" -> {
                context.use("com.breakinblocks.bblib.ui.layout.GridLayout");
                int columns = Math.max(1, p.containsKey("columns") ? PropertySpec.asInt(p.get("columns")) : 2);
                int cellW = PropertySpec.asInt(p.get("cellWidth"));
                int cellH = PropertySpec.asInt(p.get("cellHeight"));
                yield cellW > 0 && cellH > 0
                        ? "GridLayout.fixed(" + columns + ", " + cellW + ", " + cellH + ", " + gap + ", " + gap + ")"
                        : "GridLayout.split(" + columns + ", " + Math.max(1, PropertySpec.asInt(p.getOrDefault("rows", 1))) + ", " + gap + ", " + gap + ")";
            }
            case "table" -> {
                context.use("com.breakinblocks.bblib.ui.layout.TableLayout");
                StringBuilder table = new StringBuilder("TableLayout.create(")
                        .append(p.containsKey("columns") ? PropertySpec.asInt(p.get("columns")) : 2).append(", ")
                        .append(Math.max(1, PropertySpec.asInt(p.getOrDefault("rows", 1)))).append(").gap(").append(gap).append(", ").append(gap).append(')');
                for (String key : List.of("columnSizes", "rowSizes")) {
                    String sizes = PropertySpec.asString(p.getOrDefault(key, "")).replace("\\", "").replace("\"", "");
                    if (!sizes.isBlank()) table.append('.').append(key).append("(\"").append(sizes).append("\")");
                }
                yield table.toString();
            }
            case "flow" -> {
                context.use("com.breakinblocks.bblib.ui.layout.FlowLayout");
                yield "FlowLayout.create(" + gap + ", " + gap + ")";
            }
            default -> null;
        };
        if (expr != null) out.add(var + ".layout(" + expr + ");");
        if (p.containsKey("padding")) out.add(var + ".padding(" + PropertySpec.asInt(p.get("padding")) + ");");
        if (p.containsKey("chrome")) {
            context.use("com.breakinblocks.bblib.ui.core.Panel");
            out.add(var + ".chrome(Panel.Chrome." + PropertySpec.asString(p.get("chrome")).toUpperCase(Locale.ROOT) + ");");
        }
        if (p.containsKey("header") && !PropertySpec.asString(p.get("header")).isEmpty()) out.add(var + ".header(" + context.text(p.get("header")) + ");");
        if (p.containsKey("surface") && !PropertySpec.asString(p.get("surface")).isBlank()) {
            out.add(var + ".chromeSurface(" + quote(PropertySpec.asString(p.get("surface")).strip()) + ");");
        }
    }

    private static Template simple(String className, String classImport, java.util.function.BiFunction<UiNode, Context, String> constructor,
                                   Setters setters) {
        return new Template() {
            public String className() {
                return className;
            }

            public String classImport() {
                return classImport;
            }

            public String constructor(UiNode node, Context context) {
                return constructor.apply(node, context);
            }

            public void statements(String var, UiNode node, Context context, List<String> out) {
                setters.write(var, node, context, out);
            }
        };
    }

    private interface Setters {
        void write(String var, UiNode node, Context context, List<String> out);
    }

    private static void registerBuiltIns() {
        register("$unknown", simple("Label", W + "Label",
                (n, c) -> "new Label(" + c.text("Unknown widget type: " + n.type()) + ")", (v, n, c, o) -> {
                }));
        register("panel", simple("Panel", "com.breakinblocks.bblib.ui.core.Panel", (n, c) -> "new Panel()",
                (v, n, c, o) -> panel(v, n, c, o, "absolute")));
        register("scroll", simple("ScrollPanel", W + "ScrollPanel", (n, c) -> "new ScrollPanel()",
                (v, n, c, o) -> panel(v, n, c, o, "vertical")));
        register("window", simple("Window", W + "Window", (n, c) -> "new Window(" + c.text(n.props().getOrDefault("title", "Window")) + ")",
                (v, n, c, o) -> {
                    bool(v, n, "closable", true, "closable", o);
                    bool(v, n, "collapsible", false, "collapsible", o);
                    bool(v, n, "draggable", true, "draggable", o);
                    bool(v, n, "resizable", false, "resizable", o);
                    panel(v, n, c, o, "vertical");
                }));
        register("formwindow", simple("FormWindow", W + "FormWindow", (n, c) -> "new FormWindow(" + c.text(n.props().getOrDefault("title", "Form")) + ")",
                (v, n, c, o) -> {
                    bool(v, n, "closeButton", false, "showCloseButton", o);
                    bool(v, n, "searchBox", false, "searchBox", o);
                    bool(v, n, "bottomBar", true, "showBottom", o);
                    if (!PropertySpec.asString(n.prop("acceptText")).isEmpty()) o.add(v + ".acceptButton().label(" + c.text(n.prop("acceptText")) + ");");
                    if (!PropertySpec.asString(n.prop("cancelText")).isEmpty()) o.add(v + ".cancelButton().label(" + c.text(n.prop("cancelText")) + ");");
                    panel(v + ".main()", n, c, o, "vertical");
                }));
        register("tabs", simple("TabPanel", W + "TabPanel", (n, c) -> "new TabPanel()", (v, n, c, o) -> {
            String style = PropertySpec.asString(n.prop("tabStyle"));
            if (!style.isEmpty() && !style.equals("default")) {
                o.add(v + ".tabStyle(TabPanel.TabStyle." + TabPanel.TabStyle.parse(style).name() + ");");
            }
        }));
        register("card", simple("Card", W + "Card", (n, c) -> "new Card()", (v, n, c, o) -> {
            if (!PropertySpec.asString(n.prop("title")).isEmpty()) o.add(v + ".title(" + c.text(n.prop("title")) + ");");
            if (!PropertySpec.asString(n.prop("description")).isEmpty()) o.add(v + ".description(" + c.text(n.prop("description")) + ");");
        }));
        register("accordion", simple("Accordion", W + "Accordion", (n, c) -> "new Accordion()", (v, n, c, o) -> bool(v, n, "multiple", false, "multiple", o)));
        register("form", simple("FormRows", W + "FormRows", (n, c) -> "new FormRows()", (v, n, c, o) -> {
            intSetter(v, n, "gap", "gap", o);
            intSetter(v, n, "rowHeight", "rowHeight", o);
            intSetter(v, n, "labelWidth", "labelWidth", o);
        }));
        register("label", simple("Label", W + "Label", (n, c) -> "new Label(" + c.text(n.props().getOrDefault("text", "Label")) + ")", JavaExporter::labelSetters));
        register("link", simple("Label", W + "Label", (n, c) -> {
            c.use("com.breakinblocks.bblib.ui.util.TextLinks");
            return "new Label(TextLinks.link(" + c.text(n.props().getOrDefault("text", "Link")) + ", "
                    + quote(PropertySpec.asString(n.props().getOrDefault("url", "https://"))) + "))";
        }, JavaExporter::labelSetters));
        register("section", simple("Label", W + "Label", (n, c) -> "new Label(" + c.text(n.props().getOrDefault("text", "Section")) + ")",
                (v, n, c, o) -> o.add(v + ".header(true);")));
        register("text", simple("TextBlock", W + "TextBlock", (n, c) -> "new TextBlock(" + c.text(n.props().getOrDefault("text", "")) + ")", (v, n, c, o) -> {
            if (!PropertySpec.asString(n.prop("color")).isEmpty()) o.add(v + ".color(" + hex(n.prop("color")) + ");");
        }));
        register("button", simple("Button", W + "Button", (n, c) -> "new Button(" + c.text(n.props().getOrDefault("label", "Button")) + ")", (v, n, c, o) -> {
            if (PropertySpec.asId(n.prop("icon")) != null) {
                c.use("net.minecraft.resources.ResourceLocation");
                o.add(v + ".icon(ResourceLocation.parse(" + quote(PropertySpec.asString(n.prop("icon"))) + "));");
            }
            if (PropertySpec.asId(n.prop("item")) != null) {
                c.use("net.minecraft.core.registries.BuiltInRegistries");
                c.use("net.minecraft.resources.ResourceLocation");
                c.use("net.minecraft.world.item.ItemStack");
                o.add(v + ".itemIcon(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(" + quote(PropertySpec.asString(n.prop("item"))) + "))));");
            }
            bool(v, n, "flat", false, "flat", o);
            String variant = PropertySpec.asString(n.prop("variant"));
            if (!variant.isEmpty() && !variant.equals("default")) {
                o.add(v + ".variant(Button.Variant." + Button.Variant.parse(variant).name() + ");");
            }
            String controlSize = PropertySpec.asString(n.prop("controlSize"));
            if (!controlSize.isEmpty() && !controlSize.equals("default")) {
                c.use("com.breakinblocks.bblib.ui.style.ControlSize");
                o.add(v + ".controlSize(ControlSize." + ControlSize.parse(controlSize, ControlSize.MD).name() + ");");
            }
            if (n.props().containsKey("textAlign")) {
                c.use("com.breakinblocks.bblib.ui.geom.Align");
                o.add(v + ".textAlign(Align." + WidgetTypes.align(n.prop("textAlign")).name() + ");");
            }
        }));
        register("checkbox", simple("Checkbox", W + "Checkbox", (n, c) -> "new Checkbox(" + c.text(n.props().getOrDefault("label", "Checkbox")) + ")",
                (v, n, c, o) -> {
                    if (PropertySpec.asBool(n.prop("checked"))) o.add(v + ".setChecked(true);");
                }));
        register("toggle", simple("ToggleButton", W + "ToggleButton", (n, c) -> "new ToggleButton(" + c.text(n.props().getOrDefault("label", "Toggle")) + ")",
                (v, n, c, o) -> {
                    if (PropertySpec.asBool(n.prop("on"))) o.add(v + ".initial(true);");
                }));
        register("slider", simple("Slider", W + "Slider", (n, c) -> "new Slider(" + doubleLiteral(n.props().getOrDefault("min", 0)) + ", "
                + doubleLiteral(n.props().getOrDefault("max", 1)) + ")", (v, n, c, o) -> {
            if (n.props().containsKey("step")) o.add(v + ".step(" + doubleLiteral(n.prop("step")) + ");");
            if (n.props().containsKey("value")) o.add(v + ".setValue(" + doubleLiteral(n.prop("value")) + ");");
            if (!PropertySpec.asString(n.prop("label")).isEmpty()) o.add(v + ".label(" + c.text(n.prop("label")) + ");");
        }));
        register("cycle", simple("CycleButton<String>", W + "CycleButton", (n, c) -> "new CycleButton<>(" + options(n, c) + ", Component::literal)",
                (v, n, c, o) -> {
                    if (!PropertySpec.asString(n.prop("value")).isEmpty()) o.add(v + ".setValue(" + quote(PropertySpec.asString(n.prop("value"))) + ");");
                }));
        register("dropdown", simple("Dropdown<String>", W + "Dropdown", (n, c) -> "new Dropdown<>(" + options(n, c) + ", Component::literal)",
                (v, n, c, o) -> {
                    if (!PropertySpec.asString(n.prop("value")).isEmpty()) o.add(v + ".setValue(" + quote(PropertySpec.asString(n.prop("value"))) + ");");
                }));
        register("textfield", simple("TextField", W + "TextField", (n, c) -> "new TextField()", (v, n, c, o) -> {
            intSetter(v, n, "maxLength", "maxLength", o);
            if (n.props().containsKey("value")) o.add(v + ".setValue(" + quote(PropertySpec.asString(n.prop("value"))) + ");");
            if (!PropertySpec.asString(n.prop("hint")).isEmpty()) o.add(v + ".hint(" + c.text(n.prop("hint")) + ");");
            bool(v, n, "editable", true, "editable", o);
        }));
        register("textarea", simple("TextArea", W + "TextArea", (n, c) -> "new TextArea()", (v, n, c, o) -> {
            intSetter(v, n, "maxLength", "maxLength", o);
            if (n.props().containsKey("value")) o.add(v + ".setValue(" + quote(PropertySpec.asString(n.prop("value"))) + ");");
            if (!PropertySpec.asString(n.prop("placeholder")).isEmpty()) o.add(v + ".placeholder(" + c.text(n.prop("placeholder")) + ");");
        }));
        register("intfield", simple("IntField", W + "IntField", (n, c) -> "new IntField()", (v, n, c, o) -> {
            if (n.props().containsKey("min") || n.props().containsKey("max")) {
                o.add(v + ".range(" + intOr(n.prop("min"), "Integer.MIN_VALUE") + ", " + intOr(n.prop("max"), "Integer.MAX_VALUE") + ");");
            }
            intSetter(v, n, "step", "step", o);
            if (n.props().containsKey("value")) o.add(v + ".setValue(" + PropertySpec.asInt(n.prop("value")) + ");");
        }));
        register("decimalfield", simple("DecimalField", W + "DecimalField", (n, c) -> "new DecimalField()", (v, n, c, o) -> {
            if (n.props().containsKey("min") || n.props().containsKey("max")) {
                o.add(v + ".range(" + (n.props().containsKey("min") ? doubleLiteral(n.prop("min")) : "-Double.MAX_VALUE") + ", "
                        + (n.props().containsKey("max") ? doubleLiteral(n.prop("max")) : "Double.MAX_VALUE") + ");");
            }
            if (n.props().containsKey("step")) o.add(v + ".step(" + doubleLiteral(n.prop("step")) + ");");
            intSetter(v, n, "places", "places", o);
            if (n.props().containsKey("value")) o.add(v + ".setValue(" + doubleLiteral(n.prop("value")) + ");");
        }));
        register("idfield", simple("IdField", W + "IdField", (n, c) -> "IdField." + PropertySpec.asString(n.props().getOrDefault("registry", "items")) + "()",
                (v, n, c, o) -> {
                    if (n.props().containsKey("value")) o.add(v + ".setValue(" + quote(PropertySpec.asString(n.prop("value"))) + ");");
                    if (PropertySpec.asBool(n.prop("required"))) o.add(v + ".required(true);");
                }));
        register("separator", simple("Separator", W + "Separator", (n, c) -> {
            c.use("com.breakinblocks.bblib.ui.geom.Axis");
            return "new Separator(Axis." + (PropertySpec.asString(n.prop("axis")).equals("vertical") ? "VERTICAL" : "HORIZONTAL") + ")";
        }, (v, n, c, o) -> {
            if (!PropertySpec.asString(n.prop("label")).isEmpty()) o.add(v + ".label(" + c.text(n.prop("label")) + ");");
        }));
        register("icon", simple("Icon", W + "Icon", (n, c) -> "new Icon(" + idExpr(n.prop("icon"), "bblib:icon/star", c) + ")", (v, n, c, o) -> {
            if (n.props().containsKey("iconSize")) o.add(v + ".iconSize(" + PropertySpec.asInt(n.prop("iconSize")) + ");");
            if (!PropertySpec.asString(n.prop("color")).isEmpty()) o.add(v + ".color(" + hex(n.prop("color")) + ");");
        }));
        register("badge", simple("Badge", W + "Badge", (n, c) -> "new Badge(" + c.text(n.props().getOrDefault("text", "Badge")) + ")", (v, n, c, o) -> {
            String variant = PropertySpec.asString(n.prop("variant"));
            if (!variant.isEmpty() && !variant.equals("default")) o.add(v + ".variant(Badge.Variant." + Badge.Variant.parse(variant).name() + ");");
            if (!PropertySpec.asString(n.prop("icon")).isEmpty()) o.add(v + ".icon(" + idExpr(n.prop("icon"), "bblib:icon/dot", c) + ");");
        }));
        register("switch", simple("Switch", W + "Switch", (n, c) -> "new Switch(" + c.text(n.props().getOrDefault("label", "Switch")) + ")", (v, n, c, o) -> {
            if (PropertySpec.asBool(n.prop("checked"))) o.add(v + ".initial(true);");
        }));
        register("avatar", simple("Avatar", W + "Avatar", (n, c) -> {
            String name = PropertySpec.asString(n.prop("name")).strip();
            return name.isEmpty() ? "new Avatar()" : "new Avatar(" + quote(name) + ")";
        }, (v, n, c, o) -> {
            if (!PropertySpec.asString(n.prop("initials")).isBlank()) o.add(v + ".initials(" + quote(PropertySpec.asString(n.prop("initials")).strip()) + ");");
            if (n.props().containsKey("avatarSize")) o.add(v + ".avatarSize(" + PropertySpec.asInt(n.prop("avatarSize")) + ");");
        }));
        register("alert", simple("Alert", W + "Alert", (n, c) -> "new Alert(" + c.text(n.props().getOrDefault("title", "Heads up")) + ")", (v, n, c, o) -> {
            if (!PropertySpec.asString(n.prop("description")).isEmpty()) o.add(v + ".description(" + c.text(n.prop("description")) + ");");
            String variant = PropertySpec.asString(n.prop("variant"));
            if (!variant.isEmpty() && !variant.equals("default")) o.add(v + ".variant(Alert.Variant." + Alert.Variant.parse(variant).name() + ");");
            bool(v, n, "showIcon", true, "showIcon", o);
        }));
        register("kbd", simple("Kbd", W + "Kbd", (n, c) -> "new Kbd(" + quote(PropertySpec.asString(n.props().getOrDefault("text", "Ctrl"))) + ")", (v, n, c, o) -> {
        }));
        register("skeleton", simple("Skeleton", W + "Skeleton", (n, c) -> "new Skeleton(" + (n.props().containsKey("lines") ? PropertySpec.asInt(n.prop("lines")) : 1) + ")", (v, n, c, o) -> {
            intSetter(v, n, "barHeight", "barHeight", o);
            intSetter(v, n, "gap", "gap", o);
        }));
        register("empty", simple("EmptyState", W + "EmptyState", (n, c) -> "new EmptyState(" + c.text(n.props().getOrDefault("title", "Nothing here")) + ")", (v, n, c, o) -> {
            if (!PropertySpec.asString(n.props().getOrDefault("icon", "bblib:icon/search")).isEmpty()) {
                o.add(v + ".icon(" + idExpr(n.props().getOrDefault("icon", "bblib:icon/search"), "bblib:icon/search", c) + ");");
            }
            if (!PropertySpec.asString(n.prop("description")).isEmpty()) o.add(v + ".description(" + c.text(n.prop("description")) + ");");
        }));
        register("breadcrumb", simple("Breadcrumb", W + "Breadcrumb", (n, c) -> "new Breadcrumb()", (v, n, c, o) -> {
            List<String> segments = PropertySpec.asList(n.props().getOrDefault("segments", List.of("Home", "Page")));
            for (int i = 0; i < segments.size(); i++) {
                o.add(v + ".add(" + c.text(segments.get(i)) + (i < segments.size() - 1 ? ", () -> {\n})" : ")") + ";");
            }
            String sep = PropertySpec.asString(n.prop("separator"));
            if (!sep.isEmpty() && !sep.equals("/")) o.add(v + ".separator(" + quote(sep) + ");");
        }));
        register("stepper", simple("Stepper", W + "Stepper", (n, c) -> {
            c.use("java.util.List");
            List<String> steps = PropertySpec.asList(n.props().getOrDefault("steps", List.of("One", "Two", "Three")));
            List<String> parts = new ArrayList<>();
            for (String step : steps) parts.add(c.text(step));
            return "new Stepper(List.of(" + String.join(", ", parts) + "))";
        }, (v, n, c, o) -> {
            if (PropertySpec.asInt(n.prop("current")) != 0) o.add(v + ".current(" + PropertySpec.asInt(n.prop("current")) + ");");
        }));
        register("spacer", simple("Spacer", W + "Spacer", (n, c) -> "new Spacer(" + (n.props().containsKey("w") ? PropertySpec.asInt(n.prop("w")) : 8) + ", "
                + (n.props().containsKey("h") ? PropertySpec.asInt(n.prop("h")) : 8) + ")", (v, n, c, o) -> {
        }));
        register("image", simple("Image", W + "Image", (n, c) -> {
            c.use("net.minecraft.resources.ResourceLocation");
            String sprite = PropertySpec.asString(n.prop("sprite"));
            return "Image.sprite(ResourceLocation.parse(" + quote(sprite.isEmpty() ? "minecraft:missingno" : sprite) + "))";
        }, (v, n, c, o) -> {
            if (!PropertySpec.asString(n.prop("tint")).isEmpty()) o.add(v + ".tint(" + hex(n.prop("tint")) + ");");
        }));
        register("item", simple("ItemView", W + "ItemView", (n, c) -> {
            c.use("net.minecraft.core.registries.BuiltInRegistries");
            c.use("net.minecraft.resources.ResourceLocation");
            c.use("net.minecraft.world.item.ItemStack");
            return "new ItemView(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(" + quote(PropertySpec.asString(n.props().getOrDefault("item", "minecraft:air"))) + "))))";
        }, (v, n, c, o) -> bool(v, n, "slotBackground", false, "slotBackground", o)));
        register("progress", simple("ProgressBar", W + "ProgressBar", (n, c) -> "new ProgressBar(() -> " + floatLiteral(n.props().getOrDefault("value", 0.5)) + ")",
                (v, n, c, o) -> {
                    if (PropertySpec.asBool(n.prop("vertical"))) o.add(v + ".vertical();");
                }));
    }

    private static void labelSetters(String v, UiNode n, Context c, List<String> o) {
        if (!PropertySpec.asString(n.prop("color")).isEmpty()) o.add(v + ".color(" + hex(n.prop("color")) + ");");
        switch (PropertySpec.asString(n.prop("style"))) {
            case "dim" -> o.add(v + ".dim();");
            case "title" -> o.add(v + ".title();");
            case "header" -> o.add(v + ".header(true);");
            default -> {
            }
        }
        if (n.props().containsKey("align")) {
            c.use("com.breakinblocks.bblib.ui.geom.Align");
            o.add(v + ".align(Align." + WidgetTypes.align(n.prop("align")).name() + ");");
        }
        bool(v, n, "shadow", false, "shadow", o);
        String size = PropertySpec.asString(n.prop("textSize"));
        if (!size.isEmpty() && !size.equals("md")) {
            c.use("com.breakinblocks.bblib.ui.style.TextSize");
            o.add(v + ".textSize(TextSize." + TextSize.parse(size, TextSize.MD).name() + ");");
        }
    }

    private static void bool(String var, UiNode node, String key, boolean defaultValue, String method, List<String> out) {
        if (node.props().containsKey(key) && PropertySpec.asBool(node.prop(key)) != defaultValue) {
            out.add(var + "." + method + "(" + !defaultValue + ");");
        }
    }

    private static String idExpr(Object value, String fallback, Context c) {
        c.use("net.minecraft.resources.ResourceLocation");
        String id = PropertySpec.asString(value);
        return "ResourceLocation.parse(" + quote(id.isEmpty() ? fallback : id) + ")";
    }

    private static void intSetter(String var, UiNode node, String key, String method, List<String> out) {
        if (node.props().containsKey(key)) out.add(var + "." + method + "(" + PropertySpec.asInt(node.prop(key)) + ");");
    }

    private static String options(UiNode node, Context context) {
        context.use("java.util.List");
        context.use("net.minecraft.network.chat.Component");
        List<String> options = PropertySpec.asList(node.prop("options"));
        if (options.isEmpty()) options = List.of("Option");
        StringBuilder out = new StringBuilder("List.of(");
        for (int i = 0; i < options.size(); i++) {
            if (i > 0) out.append(", ");
            out.append(quote(options.get(i)));
        }
        return out.append(')').toString();
    }

    private static String intOr(Object value, String fallback) {
        return value == null ? fallback : Integer.toString(PropertySpec.asInt(value));
    }

    private static String doubleLiteral(Object value) {
        double d = PropertySpec.asDouble(value);
        return d == Math.rint(d) && Math.abs(d) < 1e15 ? (long) d + ".0" : Double.toString(d);
    }

    private static String floatLiteral(Object value) {
        return (float) PropertySpec.asDouble(value) + "f";
    }

    private static String hex(Object value) {
        return String.format(Locale.ROOT, "0x%08X", PropertySpec.asColor(value));
    }

    public static String quote(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20 || c > 0x7E) out.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.append('"').toString();
    }

    public static String identifier(String text) {
        StringBuilder out = new StringBuilder();
        boolean upper = false;
        for (char c : text.toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                out.append(upper && out.length() > 0 ? Character.toUpperCase(c) : c);
                upper = false;
            } else {
                upper = true;
            }
        }
        if (out.length() == 0 || !Character.isJavaIdentifierStart(out.charAt(0))) out.insert(0, 'w');
        String result = out.substring(0, 1).toLowerCase(Locale.ROOT) + out.substring(1);
        return switch (result) {
            case "new", "class", "default", "switch", "case", "public", "static", "final", "return", "int", "boolean", "double", "float" -> result + "Widget";
            default -> result;
        };
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
