package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.ui.doc.PropertySpec;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.WidgetType;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
import com.breakinblocks.bblib.ui.layout.CellLayout;
import com.breakinblocks.bblib.ui.layout.CellLayout.Cell;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class EditorRules {
    public static final String ROOT = "root";
    public static final String OTHER = "other";

    private static final Set<String> LINEAR = Set.of("vertical", "horizontal");

    public enum CellMove {
        NONE, MOVED, SWAPPED, BLOCKED
    }

    private EditorRules() {
    }

    public static String layoutOf(UiNode container) {
        WidgetType<?> type = WidgetTypes.get(container.type());
        if (type == null) return OTHER;
        PropertySpec<?> layout = type.property("layout");
        if (layout != null) {
            Object value = container.props().get("layout");
            return PropertySpec.asString(value != null ? value : layout.defaultValue());
        }
        return switch (container.type()) {
            case "tabs", "form" -> container.type();
            default -> OTHER;
        };
    }

    public static String parentLayout(UiDocument doc, UiNode node) {
        if (node == doc.root()) return ROOT;
        UiNode parent = doc.root().parentOf(node);
        return parent == null ? OTHER : layoutOf(parent);
    }

    public static boolean isContainer(UiNode node) {
        WidgetType<?> type = WidgetTypes.get(node.type());
        return type != null && type.isContainer();
    }

    public static boolean isCellContainer(UiNode node) {
        String layout = layoutOf(node);
        return layout.equals("grid") || layout.equals("table");
    }

    public static void configureTable(UiNode node, int columns, int rows) {
        node.prop("layout", "table").prop("columns", columns).prop("rows", rows).prop("gap", 4);
        node.prop("columnSizes", columns == 2 ? "auto, *" : String.join(", ", Collections.nCopies(columns, "*")));
    }

    private static int declaredColumns(UiNode table) {
        return Math.max(1, table.props().containsKey("columns") ? PropertySpec.asInt(table.prop("columns")) : 2);
    }

    private static int declaredRows(UiNode table) {
        if (layoutOf(table).equals("grid") && PropertySpec.asInt(table.prop("cellWidth")) > 0 && PropertySpec.asInt(table.prop("cellHeight")) > 0) return 0;
        return Math.max(1, PropertySpec.asInt(table.props().getOrDefault("rows", 1)));
    }

    public static Map<UiNode, Cell> cells(UiNode table) {
        return cellsExcept(table, List.of());
    }

    private static Map<UiNode, Cell> cellsExcept(UiNode table, Collection<UiNode> skipped) {
        List<UiNode> placed = new ArrayList<>();
        List<Cell> requested = new ArrayList<>();
        for (UiNode child : table.children()) {
            if (skipped.contains(child)) continue;
            if (child.props().containsKey("visible") && !PropertySpec.asBool(child.prop("visible"))) continue;
            placed.add(child);
            requested.add(requestedCell(child));
        }
        List<Cell> assigned = CellLayout.assignCells(requested, declaredColumns(table));
        Map<UiNode, Cell> out = new LinkedHashMap<>();
        for (int i = 0; i < placed.size(); i++) out.put(placed.get(i), assigned.get(i));
        return out;
    }

    private static Cell requestedCell(UiNode child) {
        Map<String, Object> l = child.layout();
        boolean explicit = l.containsKey("column") || l.containsKey("row");
        return new Cell(explicit ? PropertySpec.asInt(l.getOrDefault("column", 0)) : -1,
                explicit ? PropertySpec.asInt(l.getOrDefault("row", 0)) : -1,
                Math.max(1, PropertySpec.asInt(l.getOrDefault("columnSpan", 1))),
                Math.max(1, PropertySpec.asInt(l.getOrDefault("rowSpan", 1))));
    }

    public static int columnCount(UiNode table) {
        int count = declaredColumns(table);
        for (Cell cell : cells(table).values()) count = Math.max(count, cell.column() + cell.columns());
        return count;
    }

    public static int rowCount(UiNode table) {
        int count = declaredRows(table);
        for (Cell cell : cells(table).values()) count = Math.max(count, cell.row() + cell.rows());
        return count;
    }

    @Nullable
    public static UiNode occupant(UiNode table, int column, int row) {
        for (Map.Entry<UiNode, Cell> entry : cells(table).entrySet()) {
            if (entry.getValue().covers(column, row)) return entry.getKey();
        }
        return null;
    }

    public static void clearCell(UiNode node) {
        node.layout("column", null);
        node.layout("row", null);
    }

    private static void writeCell(UiNode node, Cell cell) {
        node.layout("column", cell.column());
        node.layout("row", cell.row());
        node.layout("columnSpan", cell.columns() > 1 ? cell.columns() : null);
        node.layout("rowSpan", cell.rows() > 1 ? cell.rows() : null);
    }

    private static void pin(Map<UiNode, Cell> cells) {
        cells.forEach(EditorRules::writeCell);
    }

    private static boolean fits(UiNode table, Map<UiNode, Cell> cells, UiNode node, Cell wanted) {
        if (wanted.column() < 0 || wanted.row() < 0) return false;
        if (wanted.column() + wanted.columns() > columnCount(table) || wanted.row() + wanted.rows() > rowCount(table)) return false;
        for (Map.Entry<UiNode, Cell> entry : cells.entrySet()) {
            if (entry.getKey() != node && entry.getValue().overlaps(wanted)) return false;
        }
        return true;
    }

    public static CellMove cellMove(UiNode table, UiNode node, int column, int row) {
        Map<UiNode, Cell> cells = cells(table);
        Cell from = cells.get(node);
        if (from == null) return CellMove.BLOCKED;
        if (from.column() == column && from.row() == row) return CellMove.NONE;
        if (fits(table, cells, node, new Cell(column, row, from.columns(), from.rows()))) return CellMove.MOVED;
        UiNode other = occupant(table, column, row);
        if (other == null || other == node) return CellMove.BLOCKED;
        Cell theirs = cells.get(other);
        boolean single = from.columns() == 1 && from.rows() == 1 && theirs.columns() == 1 && theirs.rows() == 1;
        return single ? CellMove.SWAPPED : CellMove.BLOCKED;
    }

    public static CellMove moveToCell(UiNode table, UiNode node, int column, int row) {
        CellMove move = cellMove(table, node, column, row);
        if (move == CellMove.NONE || move == CellMove.BLOCKED) return move;
        Map<UiNode, Cell> cells = cells(table);
        Cell from = cells.get(node);
        UiNode other = occupant(table, column, row);
        pin(cells);
        if (move == CellMove.SWAPPED) writeCell(other, from);
        writeCell(node, new Cell(column, row, from.columns(), from.rows()));
        return move;
    }

    public static int[] clampSpan(UiNode table, UiNode node, int columns, int rows) {
        Map<UiNode, Cell> cells = cells(table);
        Cell from = cells.get(node);
        if (from == null) return new int[]{1, 1};
        int width = 1;
        while (width < columns && fits(table, cells, node, new Cell(from.column(), from.row(), width + 1, 1))) width++;
        int height = 1;
        while (height < rows && fits(table, cells, node, new Cell(from.column(), from.row(), width, height + 1))) height++;
        return new int[]{width, height};
    }

    public static void setSpan(UiNode table, UiNode node, int columns, int rows) {
        int[] span = clampSpan(table, node, columns, rows);
        Map<UiNode, Cell> cells = cells(table);
        Cell from = cells.get(node);
        if (from == null) return;
        pin(cells);
        writeCell(node, new Cell(from.column(), from.row(), span[0], span[1]));
        if ((span[0] > 1 || span[1] > 1) && !node.layout().containsKey("fill")) node.layout("fill", true);
    }

    public static void placeInCells(UiNode table, List<UiNode> nodes, int column, int row) {
        Map<UiNode, Cell> others = cellsExcept(table, nodes);
        pin(others);
        List<Cell> taken = new ArrayList<>(others.values());
        int columns = declaredColumns(table);
        for (Cell cell : others.values()) columns = Math.max(columns, cell.column() + cell.columns());
        int rows = declaredRows(table);
        int index = row * columns + column;
        for (UiNode node : nodes) {
            Cell wanted = requestedCell(node);
            int span = Math.min(columns, wanted.columns());
            while (true) {
                Cell cell = new Cell(index % columns, index / columns, span, wanted.rows());
                index++;
                if (cell.column() + span > columns || taken.stream().anyMatch(cell::overlaps)) continue;
                writeCell(node, cell);
                taken.add(cell);
                rows = Math.max(rows, cell.row() + cell.rows());
                break;
            }
        }
        if (declaredRows(table) > 0 && rows > declaredRows(table)) table.prop("rows", rows);
    }

    public static void insertTrack(UiNode table, boolean column, int index) {
        int count = column ? columnCount(table) : rowCount(table);
        List<String> sizes = trackSizes(table, column, Math.max(count, index));
        pin(cells(table));
        String startKey = column ? "column" : "row";
        String spanKey = column ? "columnSpan" : "rowSpan";
        for (UiNode child : table.children()) {
            if (!child.layout().containsKey(startKey)) continue;
            int start = PropertySpec.asInt(child.layout().get(startKey));
            int span = Math.max(1, PropertySpec.asInt(child.layout().getOrDefault(spanKey, 1)));
            if (start >= index) child.layout(startKey, start + 1);
            else if (start + span > index) child.layout(spanKey, span + 1);
        }
        table.prop(column ? "columns" : "rows", count + 1);
        sizes.add(index, "auto");
        storeTrackSizes(table, column, sizes);
    }

    public static int deleteTrack(UiNode table, boolean column, int index) {
        int count = column ? columnCount(table) : rowCount(table);
        if (count <= 1 || index < 0 || index >= count) return -1;
        List<String> sizes = trackSizes(table, column, count);
        pin(cells(table));
        String startKey = column ? "column" : "row";
        String spanKey = column ? "columnSpan" : "rowSpan";
        int removed = 0;
        for (UiNode child : new ArrayList<>(table.children())) {
            if (!child.layout().containsKey(startKey)) continue;
            int start = PropertySpec.asInt(child.layout().get(startKey));
            int span = Math.max(1, PropertySpec.asInt(child.layout().getOrDefault(spanKey, 1)));
            if (start > index) {
                child.layout(startKey, start - 1);
            } else if (start + span > index) {
                if (span == 1) {
                    table.children().remove(child);
                    removed++;
                } else {
                    child.layout(spanKey, span > 2 ? span - 1 : null);
                }
            }
        }
        table.prop(column ? "columns" : "rows", count - 1);
        sizes.remove(index);
        storeTrackSizes(table, column, sizes);
        return removed;
    }

    public static String trackSize(UiNode table, boolean column, int index) {
        return trackSizes(table, column, index + 1).get(index);
    }

    public static void setTrackSize(UiNode table, boolean column, int index, String size) {
        List<String> sizes = trackSizes(table, column, index + 1);
        sizes.set(index, size);
        storeTrackSizes(table, column, sizes);
    }

    private static List<String> trackSizes(UiNode table, boolean column, int atLeast) {
        List<String> sizes = new ArrayList<>();
        String stored = PropertySpec.asString(table.props().getOrDefault(column ? "columnSizes" : "rowSizes", ""));
        if (!stored.isBlank()) {
            for (String part : stored.split(",")) sizes.add(part.strip());
        }
        while (sizes.size() < atLeast) sizes.add("auto");
        return sizes;
    }

    private static void storeTrackSizes(UiNode table, boolean column, List<String> sizes) {
        if (!layoutOf(table).equals("table")) return;
        List<String> kept = new ArrayList<>(sizes);
        while (!kept.isEmpty() && kept.get(kept.size() - 1).equals("auto")) kept.remove(kept.size() - 1);
        table.prop(column ? "columnSizes" : "rowSizes", kept.isEmpty() ? null : String.join(", ", kept));
    }

    public static boolean canMove(UiDocument doc, UiNode node) {
        String layout = parentLayout(doc, node);
        return layout.equals(ROOT) || layout.equals("absolute") || layout.equals("anchor");
    }

    public static boolean canResizeWidth(UiDocument doc, UiNode node) {
        String layout = parentLayout(doc, node);
        return !layout.equals("tabs") && !layout.equals("form") && !layout.equals(OTHER);
    }

    public static boolean canResizeHeight(UiDocument doc, UiNode node) {
        String layout = parentLayout(doc, node);
        return !layout.equals("tabs") && !layout.equals(OTHER);
    }

    public static boolean resizesFromAnyEdge(UiDocument doc, UiNode node) {
        return parentLayout(doc, node).equals("absolute");
    }

    public static List<String> layoutKeys(String parentLayout) {
        if (LINEAR.contains(parentLayout)) return List.of("weight", "fill", "width", "height", "margin", "crossAlign");
        return switch (parentLayout) {
            case "anchor" -> List.of("anchor", "offsetX", "offsetY", "width", "height", "fill");
            case "grid", "table" -> List.of("column", "row", "columnSpan", "rowSpan", "anchor", "fill", "width", "height", "margin");
            case "flow" -> List.of("lineBreak", "width", "height", "margin");
            case "form" -> List.of("height");
            default -> List.of();
        };
    }

    public static int[] position(UiDocument doc, UiNode node) {
        if (parentLayout(doc, node).equals("anchor")) {
            return new int[]{PropertySpec.asInt(node.layout().get("offsetX")), PropertySpec.asInt(node.layout().get("offsetY"))};
        }
        return new int[]{PropertySpec.asInt(node.prop("x")), PropertySpec.asInt(node.prop("y"))};
    }

    public static void setPosition(UiDocument doc, UiNode node, int x, int y) {
        if (parentLayout(doc, node).equals("anchor")) {
            if (!node.layout().containsKey("anchor")) node.layout("anchor", "top_left");
            node.layout("offsetX", x == 0 ? null : x);
            node.layout("offsetY", y == 0 ? null : y);
        } else {
            node.prop("x", x);
            node.prop("y", y);
        }
    }

    public static boolean sizesByProps(UiDocument doc, UiNode node) {
        String layout = parentLayout(doc, node);
        return layout.equals("absolute") || layout.equals(ROOT) && (node.props().containsKey("w") || node.props().containsKey("h"));
    }

    public static void setSize(UiDocument doc, UiNode node, int w, int h, boolean width, boolean height) {
        String layout = parentLayout(doc, node);
        if (layout.equals(ROOT) && !sizesByProps(doc, node)) {
            doc.size(width ? w : doc.width(), height ? h : doc.height());
        } else if (sizesByProps(doc, node)) {
            if (width) node.prop("w", w);
            if (height) node.prop("h", h);
        } else {
            if (width) node.layout("width", w);
            if (height) node.layout("height", h);
        }
    }

    public static List<Integer> pathOf(UiNode root, UiNode node) {
        List<Integer> path = new ArrayList<>();
        UiNode current = node;
        while (current != root) {
            UiNode parent = root.parentOf(current);
            if (parent == null) return List.of();
            path.add(0, parent.children().indexOf(current));
            current = parent;
        }
        return path;
    }

    @Nullable
    public static UiNode atPath(UiNode root, List<Integer> path) {
        UiNode current = root;
        for (int index : path) {
            if (current.children().isEmpty()) return current;
            current = current.children().get(Math.min(Math.max(0, index), current.children().size() - 1));
        }
        return current;
    }

    public static String uniqueId(UiNode root, String base) {
        String clean = base.replaceAll("[^A-Za-z0-9_]", "_");
        for (int i = 1; ; i++) {
            String id = clean + i;
            if (root.findById(id) == null) return id;
        }
    }

    public static boolean contains(UiNode ancestor, UiNode node) {
        if (ancestor == node) return true;
        for (UiNode child : ancestor.children()) {
            if (contains(child, node)) return true;
        }
        return false;
    }

    public static List<UiNode> topLevel(UiNode root, Collection<UiNode> nodes) {
        List<UiNode> out = new ArrayList<>();
        collectTopLevel(root, nodes, out);
        return out;
    }

    private static void collectTopLevel(UiNode node, Collection<UiNode> nodes, List<UiNode> out) {
        for (UiNode child : node.children()) {
            if (nodes.contains(child)) out.add(child);
            else collectTopLevel(child, nodes, out);
        }
    }

    public static List<UiNode> siblingsOf(UiNode root, @Nullable UiNode node) {
        UiNode parent = node == null || node == root ? root : root.parentOf(node);
        return parent == null ? List.of() : List.copyOf(parent.children());
    }

    public static boolean shiftAmongSiblings(UiNode root, List<UiNode> group, int delta) {
        Map<UiNode, Boolean> parents = new LinkedHashMap<>();
        for (UiNode node : group) {
            UiNode parent = root.parentOf(node);
            if (parent != null) parents.put(parent, true);
        }
        boolean changed = false;
        for (UiNode parent : parents.keySet()) {
            List<UiNode> children = parent.children();
            if (delta < 0) {
                for (int i = 1; i < children.size(); i++) {
                    if (group.contains(children.get(i)) && !group.contains(children.get(i - 1))) {
                        Collections.swap(children, i, i - 1);
                        changed = true;
                    }
                }
            } else {
                for (int i = children.size() - 2; i >= 0; i--) {
                    if (group.contains(children.get(i)) && !group.contains(children.get(i + 1))) {
                        Collections.swap(children, i, i + 1);
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }

    public static JsonElement nodesToJson(List<UiNode> nodes) {
        if (nodes.size() == 1) return nodes.get(0).toJson();
        JsonArray array = new JsonArray();
        for (UiNode node : nodes) array.add(node.toJson());
        return array;
    }

    public static List<UiNode> nodesFromJson(JsonElement json) {
        List<UiNode> out = new ArrayList<>();
        if (json.isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray()) {
                UiNode node = nodeFromJson(element);
                if (node == null) return List.of();
                out.add(node);
            }
            return out;
        }
        UiNode node = nodeFromJson(json);
        if (node != null) out.add(node);
        return out;
    }

    @Nullable
    private static UiNode nodeFromJson(JsonElement json) {
        if (!json.isJsonObject()) return null;
        JsonObject object = json.getAsJsonObject();
        if (object.has("root") && object.get("root").isJsonObject()) object = object.getAsJsonObject("root");
        return object.has("type") ? UiNode.fromJson(object) : null;
    }
}
