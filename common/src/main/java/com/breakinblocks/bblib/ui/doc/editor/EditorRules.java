package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.ui.doc.PropertySpec;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.breakinblocks.bblib.ui.doc.UiNode;
import com.breakinblocks.bblib.ui.doc.WidgetType;
import com.breakinblocks.bblib.ui.doc.WidgetTypes;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.CellLayout;
import com.breakinblocks.bblib.ui.layout.CellLayout.Cell;
import com.breakinblocks.bblib.ui.layout.TrackSize;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class EditorRules {
    public static final String ROOT = "root";
    public static final String OTHER = "other";

    static final Set<String> NAMED_CATEGORIES = Set.of("Containers", "Controls", "Input");

    private static final Set<String> LINEAR = Set.of("vertical", "horizontal");
    private static final int CASCADE = 8;
    private static final int MIN_TRACK = 4;

    public enum CellMove {
        NONE, MOVED, SWAPPED, BLOCKED
    }

    public enum Align {
        LEFT, CENTER, RIGHT, TOP, MIDDLE, BOTTOM
    }

    public record Snap(int offset, List<Integer> lines) {
    }

    public record Drop(UiNode parent, int index, int column, int row, int x, int y, boolean positioned) {
        public static Drop into(UiNode parent, int index) {
            return new Drop(parent, index, -1, -1, 0, 0, false);
        }

        public static Drop cell(UiNode parent, int index, int column, int row) {
            return new Drop(parent, index, column, row, 0, 0, false);
        }

        public static Drop at(UiNode parent, int index, int x, int y) {
            return new Drop(parent, index, -1, -1, x, y, true);
        }

        public boolean hasCell() {
            return column >= 0 && row >= 0;
        }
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

    private static int columnsAround(UiNode table, Map<UiNode, Cell> others) {
        int columns = declaredColumns(table);
        for (Cell cell : others.values()) columns = Math.max(columns, cell.column() + cell.columns());
        return columns;
    }

    private static Cell firstFree(int start, int columns, Cell wanted, List<Cell> taken) {
        int span = Math.min(columns, wanted.columns());
        for (int index = start; ; index++) {
            Cell cell = new Cell(index % columns, index / columns, span, wanted.rows());
            if (cell.column() + span <= columns && taken.stream().noneMatch(cell::overlaps)) return cell;
        }
    }

    public static void placeInCells(UiNode table, List<UiNode> nodes, int column, int row) {
        Map<UiNode, Cell> others = cellsExcept(table, nodes);
        pin(others);
        List<Cell> taken = new ArrayList<>(others.values());
        int columns = columnsAround(table, others);
        int rows = declaredRows(table);
        int index = row * columns + column;
        for (UiNode node : nodes) {
            Cell cell = firstFree(index, columns, requestedCell(node), taken);
            index = cell.row() * columns + cell.column() + 1;
            writeCell(node, cell);
            taken.add(cell);
            rows = Math.max(rows, cell.row() + cell.rows());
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

    public static boolean lineCrossesWidget(UiNode table, boolean column, int line, int across) {
        for (Cell cell : cells(table).values()) {
            boolean crosses = column
                    ? cell.covers(line, across) && cell.covers(line + 1, across)
                    : cell.covers(across, line) && cell.covers(across, line + 1);
            if (crosses) return true;
        }
        return false;
    }

    public static void resizeTrackLine(UiNode table, boolean column, int line, List<String> original, int[] measured, int delta, int grid) {
        List<String> sizes = new ArrayList<>(original);
        while (sizes.size() < measured.length) sizes.add("auto");
        int next = line + 1;
        boolean hasNext = next < measured.length;
        TrackSize.Kind kind = TrackSize.parse(sizes.get(line)).kind();
        TrackSize.Kind nextKind = hasNext ? TrackSize.parse(sizes.get(next)).kind() : TrackSize.Kind.AUTO;
        if (kind == TrackSize.Kind.STAR && nextKind == TrackSize.Kind.STAR) {
            int total = measured[line] + measured[next];
            if (total < MIN_TRACK * 2) return;
            int size = clamp(measured[line] + delta, MIN_TRACK, total - MIN_TRACK);
            float weight = TrackSize.parse(sizes.get(line)).value() + TrackSize.parse(sizes.get(next)).value();
            float first = Math.max(0.01f, Math.min(weight - 0.01f, Math.round(weight * size / total * 100) / 100f));
            sizes.set(line, starText(first));
            sizes.set(next, starText(weight - first));
        } else if (kind == TrackSize.Kind.STAR && hasNext) {
            int max = Math.max(MIN_TRACK, measured[line] + measured[next] - MIN_TRACK);
            sizes.set(next, String.valueOf(clamp(roundTo(measured[next] - delta, grid), MIN_TRACK, max)));
        } else {
            int spare = 0;
            int stars = 0;
            for (int i = 0; i < measured.length; i++) {
                if (i != line && TrackSize.parse(sizes.get(i)).kind() == TrackSize.Kind.STAR) {
                    spare += measured[i];
                    stars++;
                }
            }
            int max = stars > 0 ? Math.max(MIN_TRACK, measured[line] + spare - stars * MIN_TRACK) : Integer.MAX_VALUE;
            sizes.set(line, String.valueOf(clamp(roundTo(measured[line] + delta, grid), MIN_TRACK, max)));
        }
        storeTrackSizes(table, column, sizes);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int roundTo(int value, int grid) {
        return grid <= 1 ? value : Math.round(value / (float) grid) * grid;
    }

    private static String starText(float weight) {
        String text = String.format(Locale.ROOT, "%.2f", weight).replaceAll("\\.?0+$", "");
        return text.equals("1") ? "*" : text + "*";
    }

    public static boolean sameParent(UiNode root, Collection<UiNode> nodes) {
        if (nodes.isEmpty()) return false;
        UiNode parent = root.parentOf(nodes.iterator().next());
        for (UiNode node : nodes) {
            if (root.parentOf(node) != parent) return false;
        }
        return parent != null;
    }

    public static boolean canArrange(UiDocument doc, Collection<UiNode> nodes) {
        if (!sameParent(doc.root(), nodes)) return false;
        for (UiNode node : nodes) {
            if (!canMove(doc, node)) return false;
        }
        return true;
    }

    public static Rect union(List<Rect> rects) {
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (Rect rect : rects) {
            left = Math.min(left, rect.x());
            top = Math.min(top, rect.y());
            right = Math.max(right, rect.right());
            bottom = Math.max(bottom, rect.bottom());
        }
        return rects.isEmpty() ? Rect.EMPTY : new Rect(left, top, right - left, bottom - top);
    }

    public static List<int[]> alignOffsets(List<Rect> rects, Align how, Rect parentArea) {
        Rect area = rects.size() == 1 ? parentArea : union(rects);
        List<int[]> offsets = new ArrayList<>();
        for (Rect rect : rects) {
            offsets.add(switch (how) {
                case LEFT -> new int[]{area.x() - rect.x(), 0};
                case CENTER -> new int[]{area.x() + (area.w() - rect.w()) / 2 - rect.x(), 0};
                case RIGHT -> new int[]{area.right() - rect.right(), 0};
                case TOP -> new int[]{0, area.y() - rect.y()};
                case MIDDLE -> new int[]{0, area.y() + (area.h() - rect.h()) / 2 - rect.y()};
                case BOTTOM -> new int[]{0, area.bottom() - rect.bottom()};
            });
        }
        return offsets;
    }

    public static List<int[]> distributeOffsets(List<Rect> rects, boolean horizontal) {
        List<int[]> offsets = new ArrayList<>();
        for (int i = 0; i < rects.size(); i++) offsets.add(new int[2]);
        if (rects.size() < 3) return offsets;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < rects.size(); i++) order.add(i);
        order.sort((a, b) -> Integer.compare(startOf(rects.get(a), horizontal), startOf(rects.get(b), horizontal)));
        Rect first = rects.get(order.get(0));
        Rect last = rects.get(order.get(order.size() - 1));
        int firstEnd = startOf(first, horizontal) + sizeOf(first, horizontal);
        int middle = 0;
        for (int i = 1; i < order.size() - 1; i++) middle += sizeOf(rects.get(order.get(i)), horizontal);
        float gap = (startOf(last, horizontal) - firstEnd - middle) / (float) (order.size() - 1);
        int used = 0;
        for (int i = 1; i < order.size() - 1; i++) {
            Rect rect = rects.get(order.get(i));
            int target = firstEnd + used + Math.round(gap * i);
            offsets.get(order.get(i))[horizontal ? 0 : 1] = target - startOf(rect, horizontal);
            used += sizeOf(rect, horizontal);
        }
        return offsets;
    }

    private static int startOf(Rect rect, boolean horizontal) {
        return horizontal ? rect.x() : rect.y();
    }

    private static int sizeOf(Rect rect, boolean horizontal) {
        return horizontal ? rect.w() : rect.h();
    }

    public static Set<Integer> guideTargets(List<Rect> others, Rect parentArea, boolean horizontal) {
        Set<Integer> targets = new TreeSet<>();
        addTargets(targets, parentArea, horizontal);
        for (Rect other : others) addTargets(targets, other, horizontal);
        return targets;
    }

    private static void addTargets(Set<Integer> targets, Rect rect, boolean horizontal) {
        int start = startOf(rect, horizontal);
        int size = sizeOf(rect, horizontal);
        targets.add(start);
        targets.add(start + size / 2);
        targets.add(start + size);
    }

    @Nullable
    public static Snap snapAxis(int start, int size, Collection<Integer> targets, int tolerance) {
        int[] edges = {start, start + size / 2, start + size};
        Integer best = null;
        for (int edge : edges) {
            for (int target : targets) {
                int distance = target - edge;
                if (Math.abs(distance) <= tolerance && (best == null || Math.abs(distance) < Math.abs(best))) best = distance;
            }
        }
        if (best == null) return null;
        Set<Integer> lines = new TreeSet<>();
        for (int edge : edges) {
            if (targets.contains(edge + best)) lines.add(edge + best);
        }
        return new Snap(best, List.copyOf(lines));
    }

    static List<String> trackSizes(UiNode table, boolean column, int atLeast) {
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

    public static boolean canDrop(UiNode parent, Collection<UiNode> moving) {
        if (!isContainer(parent)) return false;
        for (UiNode node : moving) {
            if (contains(node, parent)) return false;
        }
        return true;
    }

    public static List<UiNode> remaining(UiNode parent, Collection<UiNode> moving) {
        List<UiNode> out = new ArrayList<>(parent.children());
        out.removeAll(moving);
        return out;
    }

    public static int insertionIndex(String layout, List<@Nullable Rect> rects, double x, double y) {
        for (int i = 0; i < rects.size(); i++) {
            Rect rect = rects.get(i);
            if (rect == null) continue;
            boolean before = switch (layout) {
                case "vertical", "form" -> y < rect.centerY();
                case "horizontal" -> x < rect.centerX();
                case "flow" -> y < rect.y() || y < rect.bottom() && x < rect.centerX();
                default -> false;
            };
            if (before) return i;
        }
        return rects.size();
    }

    @Nullable
    public static Drop treeDrop(UiNode root, UiNode row, double fraction, Collection<UiNode> moving) {
        for (UiNode node : moving) {
            if (contains(node, row)) return null;
        }
        boolean middle = fraction >= 0.25 && fraction <= 0.75;
        if (isContainer(row) && (row == root || middle)) {
            return canDrop(row, moving) ? Drop.into(row, remaining(row, moving).size()) : null;
        }
        UiNode parent = root.parentOf(row);
        if (parent == null || !canDrop(parent, moving)) return null;
        int index = remaining(parent, moving).indexOf(row);
        return Drop.into(parent, fraction < 0.5 ? index : index + 1);
    }

    private static boolean movesOneInside(UiNode root, List<UiNode> nodes, Drop drop) {
        return drop.hasCell() && nodes.size() == 1 && root.parentOf(nodes.get(0)) == drop.parent();
    }

    public static boolean dropBlocked(UiNode root, List<UiNode> nodes, Drop drop) {
        return movesOneInside(root, nodes, drop) && cellMove(drop.parent(), nodes.get(0), drop.column(), drop.row()) == CellMove.BLOCKED;
    }

    public static Cell dropCell(UiNode root, List<UiNode> nodes, Drop drop) {
        UiNode table = drop.parent();
        if (movesOneInside(root, nodes, drop)) {
            Cell from = cells(table).get(nodes.get(0));
            if (from != null) return new Cell(drop.column(), drop.row(), from.columns(), from.rows());
        }
        Map<UiNode, Cell> others = cellsExcept(table, nodes);
        int columns = columnsAround(table, others);
        Cell wanted = nodes.isEmpty() ? new Cell(-1, -1, 1, 1) : requestedCell(nodes.get(0));
        int start = Math.max(0, drop.row()) * columns + Math.max(0, drop.column());
        return firstFree(start, columns, wanted, new ArrayList<>(others.values()));
    }

    public static boolean moveNodes(UiDocument doc, List<UiNode> nodes, Drop drop) {
        UiNode parent = drop.parent();
        if (nodes.isEmpty() || !canDrop(parent, nodes)) return false;
        UiNode root = doc.root();
        if (movesOneInside(root, nodes, drop)) {
            CellMove move = moveToCell(parent, nodes.get(0), drop.column(), drop.row());
            return move == CellMove.MOVED || move == CellMove.SWAPPED;
        }
        List<UiNode> before = new ArrayList<>(parent.children());
        List<UiNode> arriving = new ArrayList<>();
        for (UiNode node : nodes) {
            UiNode owner = root.parentOf(node);
            if (owner != null) owner.children().remove(node);
            if (owner != parent) arriving.add(node);
        }
        for (UiNode node : arriving) adaptToParent(node, parent);
        parent.children().addAll(Math.max(0, Math.min(drop.index(), parent.children().size())), nodes);
        if (drop.positioned()) {
            for (int i = 0; i < nodes.size(); i++) {
                setPosition(doc, nodes.get(i), drop.x() + i * CASCADE, drop.y() + i * CASCADE);
            }
        }
        boolean placed = isCellContainer(parent) && (drop.hasCell() || !arriving.isEmpty());
        if (placed) placeInCells(parent, nodes, Math.max(0, drop.column()), Math.max(0, drop.row()));
        return placed || drop.positioned() || !arriving.isEmpty() || !before.equals(parent.children());
    }

    private static void adaptToParent(UiNode node, UiNode parent) {
        String layout = layoutOf(parent);
        if (layout.equals("absolute")) {
            carrySize(node, "width", "w");
            carrySize(node, "height", "h");
        } else {
            node.props().remove("x");
            node.props().remove("y");
        }
        Set<String> keep = new HashSet<>(layoutKeys(layout));
        WidgetType<?> parentType = WidgetTypes.get(parent.type());
        if (parentType != null) {
            for (PropertySpec<?> spec : parentType.childLayout()) keep.add(spec.name());
        }
        keep.removeAll(List.of("fill", "anchor", "column", "row"));
        node.layout().keySet().retainAll(keep);
        prepare(node, parent);
    }

    private static void carrySize(UiNode node, String layoutKey, String propKey) {
        Object size = node.layout().get(layoutKey);
        if (size != null && PropertySpec.asInt(size) >= 0) node.prop(propKey, size);
    }

    public static void prepare(UiNode node, UiNode parent) {
        WidgetType<?> type = WidgetTypes.get(node.type());
        int defaultW = type != null ? type.defaultWidth() : 60;
        int defaultH = type != null ? type.defaultHeight() : 14;
        String layout = layoutOf(parent);
        switch (layout) {
            case "absolute" -> {
                if (!node.props().containsKey("x") && !node.props().containsKey("y")) {
                    int n = parent.children().size() % CASCADE;
                    node.prop("x", 4 + n * CASCADE).prop("y", 4 + n * CASCADE);
                }
                if (!node.props().containsKey("w")) node.prop("w", defaultW);
                if (!node.props().containsKey("h")) node.prop("h", defaultH);
            }
            case "tabs" -> {
                if (!node.layout().containsKey("tab")) node.layout("tab", "Tab " + (parent.children().size() + 1));
            }
            case "form" -> {
                if (type != null && !node.type().equals("section") && !node.layout().containsKey("label") && NAMED_CATEGORIES.contains(type.category())
                        && !type.isContainer()) {
                    node.layout("label", type.displayName());
                }
            }
            default -> {
                boolean linear = LINEAR.contains(layout);
                if (linear && type != null && type.isContainer()) {
                    boolean vertical = layout.equals("vertical");
                    String key = vertical ? "height" : "width";
                    String prop = vertical ? "h" : "w";
                    boolean growsWithRows = vertical && layoutOf(node).equals("table");
                    int size = node.props().containsKey(prop) ? PropertySpec.asInt(node.prop(prop)) : vertical ? defaultH : defaultW;
                    if (!growsWithRows && !node.layout().containsKey(key)) node.layout(key, size);
                    if (!node.layout().containsKey("fill")) node.layout("fill", true);
                } else if (!node.props().containsKey("w") && !node.props().containsKey("h")) {
                    node.prop("w", defaultW).prop("h", defaultH);
                }
                if (layout.equals("anchor") && !node.layout().containsKey("anchor")) node.layout("anchor", "top_left");
                if (layout.equals("vertical") && !node.layout().containsKey("fill")) node.layout("fill", true);
                if (isCellContainer(parent) && type != null) {
                    boolean fills = type.isContainer() || type.category().equals("Input");
                    if (fills && !node.layout().containsKey("fill")) node.layout("fill", true);
                    if (!fills && !node.layout().containsKey("anchor")) node.layout("anchor", "center_left");
                }
            }
        }
    }

    public static boolean panelUses(String layout, String property) {
        boolean cells = layout.equals("grid") || layout.equals("table");
        return switch (property) {
            case "gap" -> cells || LINEAR.contains(layout) || layout.equals("flow");
            case "columns", "rows" -> cells;
            case "columnSizes", "rowSizes" -> layout.equals("table");
            case "cellWidth", "cellHeight" -> layout.equals("grid");
            case "mainAlign", "crossAlign", "fillCross" -> LINEAR.contains(layout);
            default -> true;
        };
    }

    public static boolean showsCommon(UiDocument doc, UiNode node, String property) {
        boolean position = property.equals("x") || property.equals("y");
        return !position || parentLayout(doc, node).equals("absolute");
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
            if (inCell(doc, node)) node.layout("fill", null);
        }
    }

    @Nullable
    public static String convertedWindowType(UiNode node) {
        return switch (node.type()) {
            case "window" -> "formwindow";
            case "formwindow" -> "window";
            default -> null;
        };
    }

    public static boolean convertWindow(UiNode node) {
        String target = convertedWindowType(node);
        if (target == null) return false;
        Set<String> dropped = target.equals("formwindow") ? WidgetTypes.WINDOW_ONLY : WidgetTypes.FORM_WINDOW_ONLY;
        for (String key : dropped) node.prop(key, null);
        node.type(target);
        return true;
    }

    public static boolean inCell(UiDocument doc, UiNode node) {
        if (node == doc.root()) return false;
        UiNode parent = doc.root().parentOf(node);
        return parent != null && isCellContainer(parent);
    }

    public static boolean fillsCell(UiNode node) {
        return PropertySpec.asBool(node.layout().get("fill"));
    }

    public static void setFillCell(UiNode node, boolean fill) {
        if (fill) {
            node.layout("fill", true);
            node.layout("width", null);
            node.layout("height", null);
        } else {
            node.layout("fill", null);
            if (!node.layout().containsKey("anchor")) node.layout("anchor", "center_left");
        }
    }

    public static void setAnchor(UiDocument doc, UiNode node, String anchor) {
        node.layout("anchor", anchor);
        if (inCell(doc, node)) node.layout("fill", null);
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
