package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.doc.PropertySpec;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.WidgetType;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
import com.breakinblocks.bblib.ui.widget.Checkbox;
import com.breakinblocks.bblib.ui.widget.DecimalField;
import com.breakinblocks.bblib.ui.widget.Dropdown;
import com.breakinblocks.bblib.ui.widget.FormRows;
import com.breakinblocks.bblib.ui.widget.IntField;
import com.breakinblocks.bblib.ui.widget.TextBlock;
import com.breakinblocks.bblib.ui.widget.TextField;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

final class PropertyEditor {
    private static final Map<String, Integer> MINIMUMS = Map.ofEntries(
            Map.entry("gap", 0), Map.entry("padding", 0), Map.entry("columns", 1), Map.entry("rows", 1),
            Map.entry("cellWidth", 0), Map.entry("cellHeight", 0), Map.entry("columnSpan", 1), Map.entry("rowSpan", 1),
            Map.entry("column", -1), Map.entry("row", -1), Map.entry("maxLength", 1), Map.entry("rowHeight", 1),
            Map.entry("w", 0), Map.entry("h", 0), Map.entry("width", -1), Map.entry("height", -1),
            Map.entry("labelWidth", -1), Map.entry("places", -1), Map.entry("step", 1));

    private PropertyEditor() {
    }

    static IntField intField(int min, int max) {
        IntField field = new IntField() {
            @Override
            public boolean acceptsScrollWhileFocused() {
                return false;
            }

            @Override
            protected boolean onMouseScrolled(double lx, double ly, double scrollX, double scrollY) {
                return isFocused() && super.onMouseScrolled(lx, ly, scrollX, scrollY);
            }
        };
        field.range(min, max);
        return field;
    }

    static DecimalField decimalField() {
        return new DecimalField() {
            @Override
            public boolean acceptsScrollWhileFocused() {
                return false;
            }

            @Override
            protected boolean onMouseScrolled(double lx, double ly, double scrollX, double scrollY) {
                return isFocused() && super.onMouseScrolled(lx, ly, scrollX, scrollY);
            }
        };
    }

    static FormRows build(UiEditorScreen editor, @Nullable UiNode node) {
        UiDocument doc = editor.document();
        FormRows form = new FormRows().labelWidth(56).gap(3);
        if (editor.isGroup()) {
            form.full(new TextBlock(Component.literal(editor.selectionCount() + " widgets selected")), 12);
            return form;
        }
        if (node == null) {
            form.full(new TextBlock(Component.literal("Select a widget on the canvas or in the structure list.")), 30);
            return form;
        }
        WidgetType<?> type = WidgetTypes.get(node.type());
        if (node == doc.root()) {
            form.section("Document");
            TextField name = new TextField().maxLength(64);
            name.setValue(doc.name());
            name.responder(v -> editor.editDocument("name", () -> doc.name(v)));
            IntField width = intField(16, 4096);
            width.setValue(doc.width());
            width.onValue(v -> editor.editDocument("width", () -> doc.size(v, doc.height())));
            IntField height = intField(16, 4096);
            height.setValue(doc.height());
            height.onValue(v -> editor.editDocument("height", () -> doc.size(doc.width(), v)));
            form.row("Name", name).row("Width", width).row("Height", height);
        }
        form.section(type != null ? type.displayName() : node.type());
        TextField id = new TextField().maxLength(64).hint(Component.literal("none"));
        id.setValue(node.id() == null ? "" : node.id());
        id.responder(v -> editor.editNode(node, "id", () -> node.id(v.isBlank() ? null : v.strip()), true));
        form.row("Id", id);
        if (type != null) {
            String panelLayout = type.property("layout") != null ? EditorRules.layoutOf(node) : null;
            for (PropertySpec<?> spec : type.properties()) {
                if (panelLayout != null && !EditorRules.panelUses(panelLayout, spec.name())) continue;
                form.row(label(spec.name()), field(spec, node.props().get(spec.name()), v -> editor.setValue(node, spec, v, false)));
            }
        }
        form.section("Common");
        for (PropertySpec<?> spec : WidgetTypes.COMMON) {
            if (!EditorRules.showsCommon(doc, node, spec.name())) continue;
            form.row(label(spec.name()), field(spec, node.props().get(spec.name()), v -> editor.setValue(node, spec, v, false)));
        }
        UiNode parent = doc.root().parentOf(node);
        if (parent != null) {
            List<PropertySpec<?>> specs = new ArrayList<>();
            WidgetType<?> parentType = WidgetTypes.get(parent.type());
            if (parentType != null) specs.addAll(parentType.childLayout());
            String layout = EditorRules.layoutOf(parent);
            for (String key : EditorRules.layoutKeys(layout)) {
                for (PropertySpec<Widget> spec : WidgetTypes.LAYOUT) {
                    if (spec.name().equals(key)) specs.add(spec);
                }
            }
            if (!specs.isEmpty()) {
                form.section("Layout (" + layout + ")");
                boolean cell = EditorRules.isCellContainer(parent);
                for (PropertySpec<?> spec : specs) {
                    Object current = node.layout().get(spec.name());
                    if (spec.name().equals("anchor")) {
                        String value = PropertySpec.asString(current != null ? current : spec.defaultValue());
                        AnchorPicker picker = new AnchorPicker(value, v -> editor.pickAnchor(node, v)).dimmed(cell && EditorRules.fillsCell(node));
                        form.row(label(spec.name()), picker);
                        continue;
                    }
                    if (cell && spec.name().equals("fill")) {
                        form.row(label(spec.name()), field(spec, current, v -> editor.setFillCell(node, PropertySpec.asBool(v))));
                        continue;
                    }
                    form.row(label(spec.name()), field(spec, current, v -> editor.setValue(node, spec, v, true)));
                }
            }
        }
        return form;
    }

    static boolean isDefault(PropertySpec<?> spec, @Nullable Object value) {
        if (value == null) return true;
        if (value instanceof String s && s.isEmpty()) return true;
        if (value instanceof List<?> list && list.isEmpty()) return true;
        Object def = spec.defaultValue();
        if (value instanceof Number a && def instanceof Number b) return a.doubleValue() == b.doubleValue();
        return Objects.equals(value, def);
    }

    static Widget field(PropertySpec<?> spec, @Nullable Object current, Consumer<Object> set) {
        Object value = current != null ? current : spec.defaultValue();
        return switch (spec.kind()) {
            case BOOL -> {
                Checkbox box = new Checkbox(Component.empty());
                box.setChecked(PropertySpec.asBool(value));
                box.onChange(set::accept);
                yield box;
            }
            case INT -> {
                IntField field = intField(MINIMUMS.getOrDefault(spec.name(), Integer.MIN_VALUE), Integer.MAX_VALUE);
                field.setValue(PropertySpec.asInt(value));
                field.onValue(set::accept);
                yield field;
            }
            case DECIMAL -> {
                DecimalField field = decimalField();
                field.setValue(PropertySpec.asDouble(value));
                field.onValue(set::accept);
                yield field;
            }
            case CHOICE -> {
                Dropdown<String> dropdown = new Dropdown<>(spec.options(), Component::literal);
                dropdown.setValue(PropertySpec.asString(value));
                dropdown.onSelect(set::accept);
                yield dropdown;
            }
            case LIST -> {
                TextField field = new TextField().maxLength(2048).hint(Component.literal("one, two"));
                field.setValue(String.join(", ", PropertySpec.asList(value)));
                field.responder(v -> set.accept(PropertySpec.asList(v)));
                yield field;
            }
            default -> {
                TextField field = new TextField().maxLength(1024);
                switch (spec.kind()) {
                    case TEXT -> field.hint(Component.literal("$key translates"));
                    case COLOR -> field.hint(Component.literal("#RRGGBB"));
                    case ID -> field.hint(Component.literal("namespace:path"));
                    default -> {
                    }
                }
                field.setValue(PropertySpec.asString(current != null ? current : ""));
                field.responder(set::accept);
                yield field;
            }
        };
    }

    static String label(String name) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (i == 0) {
                out.append(Character.toUpperCase(c));
            } else if (Character.isUpperCase(c)) {
                boolean last = i == name.length() - 1;
                out.append(' ').append(last ? c : Character.toLowerCase(c));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
