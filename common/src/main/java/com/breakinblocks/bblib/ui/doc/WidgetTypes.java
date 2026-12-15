package com.breakinblocks.bblib.ui.doc;

import com.breakinblocks.bblib.ui.widget.Accordion;
import com.breakinblocks.bblib.ui.widget.Card;
import com.breakinblocks.bblib.ui.widget.Stepper;
import com.breakinblocks.bblib.ui.widget.Breadcrumb;
import com.breakinblocks.bblib.ui.widget.EmptyState;
import com.breakinblocks.bblib.ui.widget.Skeleton;
import com.breakinblocks.bblib.ui.widget.Kbd;
import com.breakinblocks.bblib.ui.widget.Alert;
import com.breakinblocks.bblib.ui.widget.Avatar;
import com.breakinblocks.bblib.ui.widget.Switch;
import com.breakinblocks.bblib.ui.widget.Badge;
import com.breakinblocks.bblib.ui.widget.Icon;
import com.breakinblocks.bblib.ui.render.Icons;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.doc.PropertySpec.Kind;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.layout.AbsoluteLayout;
import com.breakinblocks.bblib.ui.layout.AnchorLayout;
import com.breakinblocks.bblib.ui.layout.FlowLayout;
import com.breakinblocks.bblib.ui.layout.GridLayout;
import com.breakinblocks.bblib.ui.layout.TableLayout;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.style.ControlSize;
import com.breakinblocks.bblib.ui.style.TextSize;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.Checkbox;
import com.breakinblocks.bblib.ui.widget.CycleButton;
import com.breakinblocks.bblib.ui.widget.DecimalField;
import com.breakinblocks.bblib.ui.widget.Dropdown;
import com.breakinblocks.bblib.ui.widget.FormRows;
import com.breakinblocks.bblib.ui.widget.FormWindow;
import com.breakinblocks.bblib.ui.widget.IdField;
import com.breakinblocks.bblib.ui.widget.Image;
import com.breakinblocks.bblib.ui.widget.IntField;
import com.breakinblocks.bblib.ui.widget.ItemView;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.ProgressBar;
import com.breakinblocks.bblib.ui.widget.ScrollPanel;
import com.breakinblocks.bblib.ui.widget.Separator;
import com.breakinblocks.bblib.ui.widget.Slider;
import com.breakinblocks.bblib.ui.widget.Spacer;
import com.breakinblocks.bblib.ui.widget.TabPanel;
import com.breakinblocks.bblib.ui.widget.TextArea;
import com.breakinblocks.bblib.ui.widget.TextBlock;
import com.breakinblocks.bblib.ui.util.TextLinks;
import com.breakinblocks.bblib.ui.widget.TextField;
import com.breakinblocks.bblib.ui.widget.ToggleButton;
import com.breakinblocks.bblib.ui.widget.Window;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class WidgetTypes {
    public static final List<String> LAYOUTS = List.of("absolute", "anchor", "vertical", "horizontal", "grid", "table", "flow");
    public static final List<String> ALIGNS = List.of("start", "center", "end");
    public static final List<String> CHROMES = List.of("none", "window", "panel", "inset", "card", "popover");
    public static final List<String> BUTTON_VARIANTS = List.of("default", "primary", "secondary", "outline", "ghost", "destructive", "link");
    public static final List<String> CONTROL_SIZES = List.of("default", "sm", "md", "lg", "icon");
    public static final List<String> TEXT_SIZES = List.of("xs", "sm", "md", "lg", "xl");
    public static final List<String> TAB_STYLES = List.of("default", "underline", "pill");
    public static final List<String> BADGE_VARIANTS = List.of("default", "primary", "secondary", "outline", "destructive", "success", "warning", "info");
    public static final List<String> ALERT_VARIANTS = List.of("default", "info", "success", "warning", "destructive");
    public static final List<String> ANCHORS = List.of("top_left", "top_center", "top_right", "center_left", "center",
            "center_right", "bottom_left", "bottom_center", "bottom_right");
    public static final List<String> REGISTRIES = List.of("items", "blocks", "entities", "effects", "sounds", "enchantments");

    public static final List<PropertySpec<Widget>> COMMON = List.of(
            PropertySpec.info("x", Kind.INT, 0),
            PropertySpec.info("y", Kind.INT, 0),
            PropertySpec.info("w", Kind.INT, 0),
            PropertySpec.info("h", Kind.INT, 0),
            PropertySpec.info("visible", Kind.BOOL, true),
            PropertySpec.info("enabled", Kind.BOOL, true),
            PropertySpec.info("tooltip", Kind.TEXT, ""));

    public static final List<PropertySpec<Widget>> LAYOUT = List.of(
            new PropertySpec<>("anchor", Kind.CHOICE, "top_left", ANCHORS, (w, v) -> {
            }),
            PropertySpec.info("offsetX", Kind.INT, 0),
            PropertySpec.info("offsetY", Kind.INT, 0),
            PropertySpec.info("weight", Kind.DECIMAL, 0.0),
            PropertySpec.info("fill", Kind.BOOL, false),
            PropertySpec.info("width", Kind.INT, -1),
            PropertySpec.info("height", Kind.INT, -1),
            PropertySpec.info("margin", Kind.STRING, ""),
            new PropertySpec<>("crossAlign", Kind.CHOICE, "start", ALIGNS, (w, v) -> {
            }),
            PropertySpec.info("column", Kind.INT, -1),
            PropertySpec.info("row", Kind.INT, -1),
            PropertySpec.info("columnSpan", Kind.INT, 1),
            PropertySpec.info("rowSpan", Kind.INT, 1),
            PropertySpec.info("lineBreak", Kind.BOOL, false));

    private static final Map<String, WidgetType<?>> TYPES = new LinkedHashMap<>();

    static {
        registerBuiltIns();
    }

    private WidgetTypes() {
    }

    public static synchronized void register(WidgetType<?> type) {
        TYPES.put(type.name(), type);
    }

    @Nullable
    public static synchronized WidgetType<?> get(String name) {
        return TYPES.get(name);
    }

    public static synchronized Collection<WidgetType<?>> all() {
        return Collections.unmodifiableCollection(new ArrayList<>(TYPES.values()));
    }

    public static <W extends Panel> List<PropertySpec<W>> panelProperties(String defaultLayout) {
        return List.of(
                new PropertySpec<>("layout", Kind.CHOICE, defaultLayout, LAYOUTS, (w, v) -> {
                }),
                PropertySpec.info("gap", Kind.INT, 0),
                PropertySpec.info("columns", Kind.INT, 2),
                PropertySpec.info("rows", Kind.INT, 1),
                PropertySpec.info("columnSizes", Kind.STRING, ""),
                PropertySpec.info("rowSizes", Kind.STRING, ""),
                PropertySpec.info("cellWidth", Kind.INT, 0),
                PropertySpec.info("cellHeight", Kind.INT, 0),
                new PropertySpec<>("mainAlign", Kind.CHOICE, "start", ALIGNS, (w, v) -> {
                }),
                new PropertySpec<>("crossAlign", Kind.CHOICE, "start", ALIGNS, (w, v) -> {
                }),
                PropertySpec.info("fillCross", Kind.BOOL, false),
                PropertySpec.of("padding", Kind.INT, 0, (w, v) -> w.padding(PropertySpec.asInt(v))),
                PropertySpec.choice("chrome", CHROMES, "none", (w, v) -> w.chrome(Panel.Chrome.valueOf(PropertySpec.asString(v).toUpperCase(Locale.ROOT)))),
                PropertySpec.of("header", Kind.TEXT, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.header(PropertySpec.asText(v));
                }),
                PropertySpec.of("surface", Kind.STRING, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isBlank()) w.chromeSurface(PropertySpec.asString(v).strip());
                }));
    }

    public static final Set<String> FORM_WINDOW_ONLY = Set.of("closeButton", "searchBox", "bottomBar", "acceptText", "cancelText");
    public static final Set<String> WINDOW_ONLY = Set.of("closable", "collapsible", "draggable", "resizable", "chrome", "header");

    private static List<PropertySpec<FormWindow>> formMainProperties() {
        List<PropertySpec<FormWindow>> specs = new ArrayList<>();
        for (PropertySpec<FormWindow> spec : WidgetTypes.<FormWindow>panelProperties("vertical")) {
            if (spec.name().equals("padding")) {
                specs.add(PropertySpec.of("padding", Kind.INT, 0, (w, v) -> w.main().padding(PropertySpec.asInt(v))));
            } else if (!spec.name().equals("chrome") && !spec.name().equals("header")) {
                specs.add(spec);
            }
        }
        return specs;
    }

    public static void applyPanelLayout(Panel panel, UiNode node, String defaultLayout) {
        String layout = node.props().containsKey("layout") ? PropertySpec.asString(node.prop("layout")) : defaultLayout;
        int gap = PropertySpec.asInt(node.prop("gap"));
        switch (layout) {
            case "anchor" -> panel.layout(AnchorLayout.INSTANCE);
            case "vertical", "horizontal" -> panel.layout((layout.equals("vertical") ? LinearLayout.vertical(gap) : LinearLayout.horizontal(gap))
                    .mainAlign(align(node.prop("mainAlign")))
                    .crossAlign(align(node.prop("crossAlign")))
                    .fillCross(PropertySpec.asBool(node.prop("fillCross"))));
            case "grid" -> {
                int columns = Math.max(1, node.props().containsKey("columns") ? PropertySpec.asInt(node.prop("columns")) : 2);
                int cellW = PropertySpec.asInt(node.prop("cellWidth"));
                int cellH = PropertySpec.asInt(node.prop("cellHeight"));
                panel.layout(cellW > 0 && cellH > 0 ? GridLayout.fixed(columns, cellW, cellH, gap, gap)
                        : GridLayout.split(columns, Math.max(1, PropertySpec.asInt(node.props().getOrDefault("rows", 1))), gap, gap));
            }
            case "table" -> panel.layout(TableLayout.create(
                            node.props().containsKey("columns") ? PropertySpec.asInt(node.prop("columns")) : 2,
                            PropertySpec.asInt(node.props().getOrDefault("rows", 1)))
                    .gap(gap, gap)
                    .columnSizes(PropertySpec.asString(node.props().getOrDefault("columnSizes", "")))
                    .rowSizes(PropertySpec.asString(node.props().getOrDefault("rowSizes", ""))));
            case "flow" -> panel.layout(FlowLayout.create(gap, gap));
            default -> panel.layout(AbsoluteLayout.INSTANCE);
        }
    }

    public static Align align(@Nullable Object value) {
        return switch (PropertySpec.asString(value).toLowerCase(Locale.ROOT)) {
            case "center" -> Align.CENTER;
            case "end" -> Align.END;
            default -> Align.START;
        };
    }

    private static ItemStack item(@Nullable Object value) {
        ResourceLocation id = PropertySpec.asId(value);
        if (id == null) return ItemStack.EMPTY;
        return BuiltInRegistries.ITEM.getOptional(id).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    private static List<String> options(UiNode node) {
        List<String> options = PropertySpec.asList(node.prop("options"));
        return options.isEmpty() ? List.of("Option") : options;
    }

    private static Component label(UiNode node, String key, String fallback) {
        return node.props().containsKey(key) ? PropertySpec.asText(node.prop(key)) : Component.literal(fallback);
    }

    private static void registerBuiltIns() {
        register(WidgetType.builder("panel", Panel.class, node -> new Panel())
                .displayName("Panel").category("Containers").props(panelProperties("absolute"))
                .after((panel, node) -> applyPanelLayout(panel, node, "absolute")).container().defaultSize(100, 60).build());
        register(WidgetType.builder("scroll", ScrollPanel.class, node -> new ScrollPanel())
                .displayName("Scroll panel").category("Containers").props(panelProperties("vertical"))
                .after((panel, node) -> applyPanelLayout(panel, node, "vertical")).container().defaultSize(120, 80).build());
        register(WidgetType.builder("window", Window.class, node -> new Window(label(node, "title", "Window")))
                .displayName("Window").category("Containers")
                .prop(PropertySpec.info("title", Kind.TEXT, "Window"))
                .prop(PropertySpec.of("closable", Kind.BOOL, true, (w, v) -> w.closable(PropertySpec.asBool(v))))
                .prop(PropertySpec.of("collapsible", Kind.BOOL, false, (w, v) -> w.collapsible(PropertySpec.asBool(v))))
                .prop(PropertySpec.of("draggable", Kind.BOOL, true, (w, v) -> w.draggable(PropertySpec.asBool(v))))
                .prop(PropertySpec.of("resizable", Kind.BOOL, false, (w, v) -> w.resizable(PropertySpec.asBool(v))))
                .props(panelProperties("vertical"))
                .after((window, node) -> applyPanelLayout(window, node, "vertical")).container().defaultSize(200, 120).build());
        register(WidgetType.builder("formwindow", FormWindow.class, node -> new FormWindow(label(node, "title", "Form")))
                .displayName("Form window").category("Containers")
                .prop(PropertySpec.info("title", Kind.TEXT, "Form"))
                .prop(PropertySpec.of("closeButton", Kind.BOOL, false, (w, v) -> w.showCloseButton(PropertySpec.asBool(v))))
                .prop(PropertySpec.of("searchBox", Kind.BOOL, false, (w, v) -> w.searchBox(PropertySpec.asBool(v))))
                .prop(PropertySpec.of("bottomBar", Kind.BOOL, true, (w, v) -> w.showBottom(PropertySpec.asBool(v))))
                .prop(PropertySpec.of("acceptText", Kind.TEXT, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.acceptButton().label(PropertySpec.asText(v));
                }))
                .prop(PropertySpec.of("cancelText", Kind.TEXT, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.cancelButton().label(PropertySpec.asText(v));
                }))
                .props(formMainProperties())
                .after((form, node) -> applyPanelLayout(form.main(), node, "vertical"))
                .content(FormWindow::main).defaultSize(220, 160).build());
        register(WidgetType.builder("tabs", TabPanel.class, node -> new TabPanel())
                .displayName("Tab panel").category("Containers")
                .prop(PropertySpec.choice("tabStyle", TAB_STYLES, "default", (w, v) -> w.tabStyle(TabPanel.TabStyle.parse(PropertySpec.asString(v)))))
                .childLayout(PropertySpec.info("tab", Kind.TEXT, "Tab"))
                .container((tabs, child, childNode, data) -> tabs.addTab(childNode.layout().containsKey("tab")
                        ? PropertySpec.asText(childNode.layout().get("tab"))
                        : Component.literal(childNode.id() != null ? childNode.id() : "Tab"), child))
                .defaultSize(160, 100).build());
        register(WidgetType.builder("card", Card.class, node -> new Card())
                .displayName("Card").category("Containers")
                .prop(PropertySpec.of("title", Kind.TEXT, "", (w, v) -> w.title(PropertySpec.asString(v).isEmpty() ? null : PropertySpec.asText(v))))
                .prop(PropertySpec.of("description", Kind.TEXT, "", (w, v) -> w.description(PropertySpec.asString(v).isEmpty() ? null : PropertySpec.asText(v))))
                .childLayout(PropertySpec.info("footer", Kind.BOOL, false))
                .container((card, child, childNode, data) -> {
                    if (PropertySpec.asBool(childNode.layout().get("footer"))) {
                        card.footer().add(child, data);
                    } else {
                        card.content().add(child, data);
                    }
                })
                .defaultSize(160, 90).build());
        register(WidgetType.builder("accordion", Accordion.class, node -> new Accordion())
                .displayName("Accordion").category("Containers")
                .prop(PropertySpec.of("multiple", Kind.BOOL, false, (w, v) -> w.multiple(PropertySpec.asBool(v))))
                .childLayout(PropertySpec.info("section", Kind.TEXT, "Section"))
                .container((accordion, child, childNode, data) -> accordion.add(childNode.layout().containsKey("section")
                        ? PropertySpec.asText(childNode.layout().get("section"))
                        : Component.literal(childNode.id() != null ? childNode.id() : "Section"), child))
                .defaultSize(160, 80).build());
        register(WidgetType.builder("form", FormRows.class, node -> new FormRows())
                .displayName("Form rows").category("Containers")
                .prop(PropertySpec.of("gap", Kind.INT, 4, (w, v) -> w.gap(PropertySpec.asInt(v))))
                .prop(PropertySpec.of("rowHeight", Kind.INT, 14, (w, v) -> w.rowHeight(PropertySpec.asInt(v))))
                .prop(PropertySpec.of("labelWidth", Kind.INT, -1, (w, v) -> w.labelWidth(PropertySpec.asInt(v))))
                .childLayout(PropertySpec.info("label", Kind.TEXT, ""))
                .container((form, child, childNode, data) -> {
                    int height = PropertySpec.asInt(childNode.layout().get("height"));
                    if (childNode.type().equals("section")) {
                        form.section(label(childNode, "text", "Section"));
                    } else if (childNode.layout().containsKey("label")) {
                        form.row(PropertySpec.asText(childNode.layout().get("label")), child, Math.max(0, height));
                    } else {
                        form.full(child, Math.max(0, height));
                    }
                })
                .defaultSize(200, 80).build());

        register(WidgetType.builder("label", Label.class, node -> new Label(label(node, "text", "Label")))
                .displayName("Label").category("Text")
                .prop(PropertySpec.info("text", Kind.TEXT, "Label"))
                .prop(PropertySpec.of("color", Kind.COLOR, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.color(PropertySpec.asColor(v));
                }))
                .prop(PropertySpec.choice("style", List.of("normal", "dim", "title", "header"), "normal", (w, v) -> {
                    switch (PropertySpec.asString(v)) {
                        case "dim" -> w.dim();
                        case "title" -> w.title();
                        case "header" -> w.header(true);
                        default -> {
                        }
                    }
                }))
                .prop(PropertySpec.choice("align", ALIGNS, "start", (w, v) -> w.align(align(v))))
                .prop(PropertySpec.of("shadow", Kind.BOOL, false, (w, v) -> w.shadow(PropertySpec.asBool(v))))
                .prop(PropertySpec.choice("textSize", TEXT_SIZES, "md", (w, v) -> w.textSize(TextSize.parse(PropertySpec.asString(v), TextSize.MD))))
                .defaultSize(60, 10).build());
        register(WidgetType.builder("text", TextBlock.class, node -> new TextBlock(label(node, "text", "Some wrapped text")))
                .displayName("Wrapped text").category("Text")
                .prop(PropertySpec.info("text", Kind.TEXT, "Some wrapped text"))
                .prop(PropertySpec.of("color", Kind.COLOR, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.color(PropertySpec.asColor(v));
                }))
                .defaultSize(120, 20).build());
        register(WidgetType.builder("link", Label.class,
                        node -> new Label(TextLinks.link(label(node, "text", "Link"), PropertySpec.asString(node.props().getOrDefault("url", "https://")))))
                .displayName("Link").category("Text")
                .prop(PropertySpec.info("text", Kind.TEXT, "Link"))
                .prop(PropertySpec.info("url", Kind.STRING, "https://"))
                .prop(PropertySpec.of("color", Kind.COLOR, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.color(PropertySpec.asColor(v));
                }))
                .prop(PropertySpec.choice("align", ALIGNS, "start", (w, v) -> w.align(align(v))))
                .defaultSize(60, 10).build());
        register(WidgetType.builder("section", Label.class, node -> new Label(label(node, "text", "Section")).header(true))
                .displayName("Section header").category("Text")
                .prop(PropertySpec.info("text", Kind.TEXT, "Section"))
                .defaultSize(100, 12).build());

        register(WidgetType.builder("button", Button.class, node -> new Button(label(node, "label", "Button")))
                .displayName("Button").category("Controls")
                .prop(PropertySpec.info("label", Kind.TEXT, "Button"))
                .prop(PropertySpec.of("icon", Kind.ID, "", (w, v) -> {
                    ResourceLocation id = PropertySpec.asId(v);
                    if (id != null) w.icon(id);
                }))
                .prop(PropertySpec.of("item", Kind.ID, "", (w, v) -> {
                    ItemStack stack = item(v);
                    if (!stack.isEmpty()) w.itemIcon(stack);
                }))
                .prop(PropertySpec.of("flat", Kind.BOOL, false, (w, v) -> w.flat(PropertySpec.asBool(v))))
                .prop(PropertySpec.choice("textAlign", ALIGNS, "center", (w, v) -> w.textAlign(align(v))))
                .prop(PropertySpec.choice("variant", BUTTON_VARIANTS, "default", (w, v) -> w.variant(Button.Variant.parse(PropertySpec.asString(v)))))
                .prop(PropertySpec.choice("controlSize", CONTROL_SIZES, "default", (w, v) -> {
                    String size = PropertySpec.asString(v);
                    if (!size.isEmpty() && !size.equals("default")) w.controlSize(ControlSize.parse(size, ControlSize.MD));
                }))
                .defaultSize(60, 14).build());
        register(WidgetType.builder("checkbox", Checkbox.class, node -> new Checkbox(label(node, "label", "Checkbox")))
                .displayName("Checkbox").category("Controls")
                .prop(PropertySpec.info("label", Kind.TEXT, "Checkbox"))
                .prop(PropertySpec.of("checked", Kind.BOOL, false, (w, v) -> w.setChecked(PropertySpec.asBool(v))))
                .defaultSize(80, 12).build());
        register(WidgetType.builder("toggle", ToggleButton.class, node -> new ToggleButton(label(node, "label", "Toggle")))
                .displayName("Toggle button").category("Controls")
                .prop(PropertySpec.info("label", Kind.TEXT, "Toggle"))
                .prop(PropertySpec.of("on", Kind.BOOL, false, (w, v) -> w.initial(PropertySpec.asBool(v))))
                .defaultSize(60, 14).build());
        register(WidgetType.builder("slider", Slider.class, node -> new Slider(
                        node.props().containsKey("min") ? PropertySpec.asDouble(node.prop("min")) : 0,
                        node.props().containsKey("max") ? PropertySpec.asDouble(node.prop("max")) : 1))
                .displayName("Slider").category("Controls")
                .prop(PropertySpec.info("min", Kind.DECIMAL, 0.0))
                .prop(PropertySpec.info("max", Kind.DECIMAL, 1.0))
                .prop(PropertySpec.of("step", Kind.DECIMAL, 0.0, (w, v) -> w.step(PropertySpec.asDouble(v))))
                .prop(PropertySpec.of("value", Kind.DECIMAL, 0.0, (w, v) -> w.setValue(PropertySpec.asDouble(v))))
                .prop(PropertySpec.of("label", Kind.TEXT, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.label(PropertySpec.asText(v));
                }))
                .defaultSize(100, 14).build());
        register(WidgetType.<CycleButton<?>>builder("cycle", castCycle(), node -> new CycleButton<>(options(node), Component::literal))
                .displayName("Cycle button").category("Controls")
                .prop(PropertySpec.info("options", Kind.LIST, List.of("One", "Two")))
                .prop(PropertySpec.of("value", Kind.STRING, "", (w, v) -> setCycle(w, PropertySpec.asString(v))))
                .defaultSize(70, 14).build());
        register(WidgetType.<Dropdown<?>>builder("dropdown", castDropdown(), node -> new Dropdown<>(options(node), Component::literal))
                .displayName("Dropdown").category("Controls")
                .prop(PropertySpec.info("options", Kind.LIST, List.of("One", "Two")))
                .prop(PropertySpec.of("value", Kind.STRING, "", (w, v) -> setDropdown(w, PropertySpec.asString(v))))
                .defaultSize(90, 14).build());

        register(WidgetType.builder("textfield", TextField.class, node -> new TextField())
                .displayName("Text field").category("Input")
                .prop(PropertySpec.of("maxLength", Kind.INT, 64, (w, v) -> w.maxLength(PropertySpec.asInt(v))))
                .prop(PropertySpec.of("value", Kind.STRING, "", (w, v) -> w.setValue(PropertySpec.asString(v))))
                .prop(PropertySpec.of("hint", Kind.TEXT, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.hint(PropertySpec.asText(v));
                }))
                .prop(PropertySpec.of("editable", Kind.BOOL, true, (w, v) -> w.editable(PropertySpec.asBool(v))))
                .defaultSize(100, 14).build());
        register(WidgetType.builder("intfield", IntField.class, node -> new IntField())
                .displayName("Integer field").category("Input")
                .prop(PropertySpec.info("min", Kind.INT, Integer.MIN_VALUE))
                .prop(PropertySpec.info("max", Kind.INT, Integer.MAX_VALUE))
                .prop(PropertySpec.of("step", Kind.INT, 1, (w, v) -> w.step(PropertySpec.asInt(v))))
                .prop(PropertySpec.info("value", Kind.INT, 0))
                .after((w, node) -> {
                    int min = node.props().containsKey("min") ? PropertySpec.asInt(node.prop("min")) : Integer.MIN_VALUE;
                    int max = node.props().containsKey("max") ? PropertySpec.asInt(node.prop("max")) : Integer.MAX_VALUE;
                    w.range(min, max);
                    if (node.props().containsKey("value")) w.setValue(PropertySpec.asInt(node.prop("value")));
                })
                .defaultSize(60, 14).build());
        register(WidgetType.builder("decimalfield", DecimalField.class, node -> new DecimalField())
                .displayName("Decimal field").category("Input")
                .prop(PropertySpec.info("min", Kind.DECIMAL, -Double.MAX_VALUE))
                .prop(PropertySpec.info("max", Kind.DECIMAL, Double.MAX_VALUE))
                .prop(PropertySpec.of("step", Kind.DECIMAL, 1.0, (w, v) -> w.step(PropertySpec.asDouble(v))))
                .prop(PropertySpec.of("places", Kind.INT, -1, (w, v) -> w.places(PropertySpec.asInt(v))))
                .prop(PropertySpec.info("value", Kind.DECIMAL, 0.0))
                .after((w, node) -> {
                    double min = node.props().containsKey("min") ? PropertySpec.asDouble(node.prop("min")) : -Double.MAX_VALUE;
                    double max = node.props().containsKey("max") ? PropertySpec.asDouble(node.prop("max")) : Double.MAX_VALUE;
                    w.range(min, max);
                    if (node.props().containsKey("value")) w.setValue(PropertySpec.asDouble(node.prop("value")));
                })
                .defaultSize(60, 14).build());
        register(WidgetType.builder("textarea", TextArea.class, node -> new TextArea())
                .displayName("Text area").category("Input")
                .prop(PropertySpec.of("maxLength", Kind.INT, 1024, (w, v) -> w.maxLength(PropertySpec.asInt(v))))
                .prop(PropertySpec.of("value", Kind.STRING, "", (w, v) -> w.setValue(PropertySpec.asString(v))))
                .prop(PropertySpec.of("placeholder", Kind.TEXT, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.placeholder(PropertySpec.asText(v));
                }))
                .defaultSize(120, 40).build());
        register(WidgetType.builder("idfield", IdField.class, node -> switch (PropertySpec.asString(node.props().getOrDefault("registry", "items"))) {
                    case "blocks" -> IdField.blocks();
                    case "entities" -> IdField.entities();
                    case "effects" -> IdField.effects();
                    case "sounds" -> IdField.sounds();
                    case "enchantments" -> IdField.enchantments();
                    default -> IdField.items();
                })
                .displayName("Registry id field").category("Input")
                .prop(new PropertySpec<>("registry", Kind.CHOICE, "items", REGISTRIES, (w, v) -> {
                }))
                .prop(PropertySpec.of("value", Kind.STRING, "", (w, v) -> w.setValue(PropertySpec.asString(v))))
                .prop(PropertySpec.of("required", Kind.BOOL, false, (w, v) -> w.required(PropertySpec.asBool(v))))
                .defaultSize(120, 14).build());

        register(WidgetType.builder("separator", Separator.class, node ->
                        new Separator(PropertySpec.asString(node.prop("axis")).equals("vertical") ? Axis.VERTICAL : Axis.HORIZONTAL))
                .displayName("Separator").category("Display")
                .prop(new PropertySpec<>("axis", Kind.CHOICE, "horizontal", List.of("horizontal", "vertical"), (w, v) -> {
                }))
                .prop(PropertySpec.of("label", Kind.TEXT, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.label(PropertySpec.asText(v));
                }))
                .defaultSize(100, 3).build());
        register(WidgetType.builder("icon", Icon.class, node -> new Icon(icon(node.prop("icon"), Icons.STAR)))
                .displayName("Icon").category("Display")
                .prop(PropertySpec.of("icon", Kind.ID, "bblib:icon/star", (w, v) -> {
                }))
                .prop(PropertySpec.of("iconSize", Kind.INT, 8, (w, v) -> w.iconSize(PropertySpec.asInt(v))))
                .prop(PropertySpec.of("color", Kind.COLOR, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.color(PropertySpec.asColor(v));
                }))
                .defaultSize(8, 8).build());
        register(WidgetType.builder("badge", Badge.class, node -> new Badge(PropertySpec.asText(node.props().getOrDefault("text", "Badge"))))
                .displayName("Badge").category("Display")
                .prop(PropertySpec.of("text", Kind.TEXT, "Badge", (w, v) -> w.text(PropertySpec.asText(v))))
                .prop(PropertySpec.choice("variant", BADGE_VARIANTS, "default", (w, v) -> w.variant(Badge.Variant.parse(PropertySpec.asString(v)))))
                .prop(PropertySpec.of("icon", Kind.ID, "", (w, v) -> w.icon(PropertySpec.asString(v).isEmpty() ? null : PropertySpec.asId(v))))
                .defaultSize(32, 11).build());
        register(WidgetType.builder("switch", Switch.class, node -> new Switch(PropertySpec.asText(node.props().getOrDefault("label", "Switch"))))
                .displayName("Switch").category("Input")
                .prop(PropertySpec.of("label", Kind.TEXT, "Switch", (w, v) -> w.label(PropertySpec.asText(v))))
                .prop(PropertySpec.of("checked", Kind.BOOL, false, (w, v) -> w.initial(PropertySpec.asBool(v))))
                .defaultSize(60, 10).build());
        register(WidgetType.builder("avatar", Avatar.class, node -> new Avatar())
                .displayName("Avatar").category("Display")
                .prop(PropertySpec.of("name", Kind.STRING, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isBlank()) w.name(PropertySpec.asString(v).strip());
                }))
                .prop(PropertySpec.of("initials", Kind.STRING, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isBlank()) w.initials(PropertySpec.asString(v).strip());
                }))
                .prop(PropertySpec.of("avatarSize", Kind.INT, 16, (w, v) -> w.avatarSize(PropertySpec.asInt(v))))
                .defaultSize(16, 16).build());
        register(WidgetType.builder("alert", Alert.class, node -> new Alert(PropertySpec.asText(node.props().getOrDefault("title", "Heads up"))))
                .displayName("Alert").category("Display")
                .prop(PropertySpec.of("title", Kind.TEXT, "Heads up", (w, v) -> w.title(PropertySpec.asText(v))))
                .prop(PropertySpec.of("description", Kind.TEXT, "", (w, v) -> w.description(PropertySpec.asString(v).isEmpty() ? null : PropertySpec.asText(v))))
                .prop(PropertySpec.choice("variant", ALERT_VARIANTS, "default", (w, v) -> w.variant(Alert.Variant.parse(PropertySpec.asString(v)))))
                .prop(PropertySpec.of("showIcon", Kind.BOOL, true, (w, v) -> w.showIcon(PropertySpec.asBool(v))))
                .defaultSize(160, 28).build());
        register(WidgetType.builder("kbd", Kbd.class, node -> new Kbd(PropertySpec.asString(node.props().getOrDefault("text", "Ctrl"))))
                .displayName("Key").category("Display")
                .prop(PropertySpec.of("text", Kind.STRING, "Ctrl", (w, v) -> w.text(PropertySpec.asString(v))))
                .defaultSize(20, 11).build());
        register(WidgetType.builder("skeleton", Skeleton.class, node -> new Skeleton())
                .displayName("Skeleton").category("Display")
                .prop(PropertySpec.of("lines", Kind.INT, 1, (w, v) -> w.lines(PropertySpec.asInt(v))))
                .prop(PropertySpec.of("barHeight", Kind.INT, 8, (w, v) -> w.barHeight(PropertySpec.asInt(v))))
                .prop(PropertySpec.of("gap", Kind.INT, 4, (w, v) -> w.gap(PropertySpec.asInt(v))))
                .defaultSize(100, 8).build());
        register(WidgetType.builder("empty", EmptyState.class, node -> new EmptyState())
                .displayName("Empty state").category("Display")
                .prop(PropertySpec.of("icon", Kind.ID, "bblib:icon/search", (w, v) -> w.icon(PropertySpec.asString(v).isEmpty() ? null : PropertySpec.asId(v))))
                .prop(PropertySpec.of("title", Kind.TEXT, "Nothing here", (w, v) -> w.title(PropertySpec.asText(v))))
                .prop(PropertySpec.of("description", Kind.TEXT, "", (w, v) -> w.description(PropertySpec.asString(v).isEmpty() ? null : PropertySpec.asText(v))))
                .defaultSize(160, 60).build());
        register(WidgetType.builder("breadcrumb", Breadcrumb.class, node -> new Breadcrumb())
                .displayName("Breadcrumb").category("Navigation")
                .prop(PropertySpec.of("segments", Kind.LIST, List.of("Home", "Page"), (w, v) -> {
                    w.clearSegments();
                    for (String segment : PropertySpec.asList(v)) w.add(Component.literal(segment), () -> {
                    });
                }))
                .prop(PropertySpec.of("separator", Kind.STRING, "/", (w, v) -> w.separator(PropertySpec.asString(v))))
                .defaultSize(100, 10).build());
        register(WidgetType.builder("stepper", Stepper.class, node -> new Stepper())
                .displayName("Stepper").category("Navigation")
                .prop(PropertySpec.of("steps", Kind.LIST, List.of("One", "Two", "Three"), (w, v) ->
                        w.steps(PropertySpec.asList(v).stream().map(s -> (Component) Component.literal(s)).toList())))
                .prop(PropertySpec.of("current", Kind.INT, 0, (w, v) -> w.current(PropertySpec.asInt(v))))
                .defaultSize(120, 24).build());
        register(WidgetType.builder("spacer", Spacer.class, node -> new Spacer(
                        node.props().containsKey("w") ? PropertySpec.asInt(node.prop("w")) : 8,
                        node.props().containsKey("h") ? PropertySpec.asInt(node.prop("h")) : 8))
                .displayName("Spacer").category("Display").defaultSize(8, 8).build());
        register(WidgetType.builder("image", Image.class, node -> {
                    ResourceLocation id = PropertySpec.asId(node.prop("sprite"));
                    return Image.sprite(id != null ? id : ResourceLocation.withDefaultNamespace("missingno"));
                })
                .displayName("Image").category("Display")
                .prop(PropertySpec.info("sprite", Kind.ID, ""))
                .prop(PropertySpec.of("tint", Kind.COLOR, "", (w, v) -> {
                    if (!PropertySpec.asString(v).isEmpty()) w.tint(PropertySpec.asColor(v));
                }))
                .defaultSize(16, 16).build());
        register(WidgetType.builder("item", ItemView.class, node -> new ItemView(item(node.prop("item"))))
                .displayName("Item").category("Display")
                .prop(PropertySpec.info("item", Kind.ID, "minecraft:diamond"))
                .prop(PropertySpec.of("slotBackground", Kind.BOOL, false, (w, v) -> w.slotBackground(PropertySpec.asBool(v))))
                .defaultSize(18, 18).build());
        register(WidgetType.builder("progress", ProgressBar.class, node -> {
                    float value = (float) PropertySpec.asDouble(node.props().getOrDefault("value", 0.5));
                    ProgressBar bar = new ProgressBar(() -> value);
                    return PropertySpec.asBool(node.prop("vertical")) ? bar.vertical() : bar;
                })
                .displayName("Progress bar").category("Display")
                .prop(PropertySpec.info("value", Kind.DECIMAL, 0.5))
                .prop(PropertySpec.info("vertical", Kind.BOOL, false))
                .defaultSize(60, 8).build());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Class<CycleButton<?>> castCycle() {
        return (Class) CycleButton.class;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Class<Dropdown<?>> castDropdown() {
        return (Class) Dropdown.class;
    }

    @SuppressWarnings("unchecked")
    private static void setCycle(CycleButton<?> button, String value) {
        ((CycleButton<String>) button).setValue(value);
    }

    @SuppressWarnings("unchecked")
    private static void setDropdown(Dropdown<?> dropdown, String value) {
        ((Dropdown<String>) dropdown).setValue(value);
    }

    static ResourceLocation icon(@Nullable Object value, ResourceLocation fallback) {
        ResourceLocation id = PropertySpec.asString(value).isEmpty() ? null : PropertySpec.asId(value);
        return id != null ? id : fallback;
    }
}
