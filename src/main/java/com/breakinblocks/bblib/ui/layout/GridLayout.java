package com.breakinblocks.bblib.ui.layout;

import com.breakinblocks.bblib.ui.core.Layout;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class GridLayout implements Layout {
    private final int columns;
    private final int rows;
    private final int cellW;
    private final int cellH;
    private int gapX;
    private int gapY;

    private GridLayout(int columns, int rows, int cellW, int cellH, int gapX, int gapY) {
        this.columns = Math.max(1, columns);
        this.rows = rows;
        this.cellW = cellW;
        this.cellH = cellH;
        this.gapX = gapX;
        this.gapY = gapY;
    }

    public static GridLayout fixed(int columns, int cellW, int cellH) {
        return new GridLayout(columns, 0, cellW, cellH, 0, 0);
    }

    public static GridLayout fixed(int columns, int cellW, int cellH, int gapX, int gapY) {
        return new GridLayout(columns, 0, cellW, cellH, gapX, gapY);
    }

    public static GridLayout split(int columns, int rows) {
        return new GridLayout(columns, Math.max(1, rows), -1, -1, 0, 0);
    }

    public static GridLayout split(int columns, int rows, int gapX, int gapY) {
        return new GridLayout(columns, Math.max(1, rows), -1, -1, gapX, gapY);
    }

    public static GridLayout slots(int columns) {
        return new GridLayout(columns, 0, 18, 18, 0, 0);
    }

    public GridLayout gap(int gapX, int gapY) {
        this.gapX = gapX;
        this.gapY = gapY;
        return this;
    }

    private boolean isSplit() {
        return cellW < 0;
    }

    private int cellWidth(Rect content) {
        if (!isSplit()) return cellW;
        return Math.max(0, (content.w() - gapX * (columns - 1)) / columns);
    }

    private int cellHeight(Rect content) {
        if (!isSplit()) return cellH;
        return Math.max(0, (content.h() - gapY * (rows - 1)) / rows);
    }

    @Override
    public void apply(Panel panel, Rect content) {
        int cw = cellWidth(content);
        int ch = cellHeight(content);
        for (Placement placement : placements(panel)) {
            Widget child = placement.widget();
            LayoutData data = child.layoutData();
            int spanW = cw * placement.columns() + gapX * (placement.columns() - 1);
            int spanH = ch * placement.rows() + gapY * (placement.rows() - 1);
            int x = content.x() + placement.column() * (cw + gapX);
            int y = content.y() + placement.row() * (ch + gapY);
            Rect cell = new Rect(x, y, spanW, spanH).inset(data.margin());
            if (data.fill() || (data.fixedW() < 0 && data.fixedH() < 0 && child.preferredSize().w() <= 0)) {
                child.setBounds(cell);
            } else {
                Size size = Layout.childSize(child);
                int w = data.fixedW() >= 0 ? data.fixedW() : Math.min(size.w(), cell.w());
                int h = data.fixedH() >= 0 ? data.fixedH() : Math.min(size.h(), cell.h());
                child.setBounds(data.anchor().place(cell, w, h, data.offsetX(), data.offsetY()));
            }
        }
    }

    @Override
    public Size measure(Panel panel) {
        List<Placement> placements = placements(panel);
        if (placements.isEmpty()) return Size.ZERO;
        int usedRows = isSplit() ? rows : placements.stream().mapToInt(p -> p.row() + p.rows()).max().orElse(0);
        int usedColumns = Math.max(columns, placements.stream().mapToInt(p -> p.column() + p.columns()).max().orElse(0));
        int cw = isSplit() ? 0 : cellW;
        int ch = isSplit() ? 0 : cellH;
        return new Size(usedColumns * cw + gapX * (usedColumns - 1), usedRows * ch + gapY * Math.max(0, usedRows - 1));
    }

    private record Placement(Widget widget, int column, int row, int columns, int rows) {
    }

    private List<Placement> placements(Panel panel) {
        List<Placement> result = new ArrayList<>();
        Set<Long> occupied = new HashSet<>();
        // Explicit cells reserve their entire span, regardless of insertion order.
        for (Widget child : panel.children()) {
            LayoutData data = child.layoutData();
            if (child.isVisible() && data.column() >= 0 && data.row() >= 0) {
                occupy(occupied, new Placement(child, data.column(), data.row(), data.columnSpan(), data.rowSpan()));
            }
        }
        for (Widget child : panel.children()) {
            if (!child.isVisible()) continue;
            LayoutData data = child.layoutData();
            int col = data.column();
            int row = data.row();
            int span = data.columnSpan();
            if (col < 0 || row < 0) {
                span = Math.min(columns, span);
                int index = 0;
                while (true) {
                    col = index % columns;
                    row = index / columns;
                    if (col + span <= columns && available(occupied, col, row, span, data.rowSpan())) break;
                    index++;
                }
            }
            Placement placement = new Placement(child, col, row, span, data.rowSpan());
            occupy(occupied, placement);
            result.add(placement);
        }
        return result;
    }

    private static long cell(int col, int row) {
        return ((long) row << 32) | (col & 0xFFFFFFFFL);
    }

    private static boolean available(Set<Long> occupied, int col, int row, int width, int height) {
        for (int y = row; y < row + height; y++) {
            for (int x = col; x < col + width; x++) {
                if (occupied.contains(cell(x, y))) return false;
            }
        }
        return true;
    }

    private static void occupy(Set<Long> occupied, Placement placement) {
        for (int y = placement.row(); y < placement.row() + placement.rows(); y++) {
            for (int x = placement.column(); x < placement.column() + placement.columns(); x++) {
                occupied.add(cell(x, y));
            }
        }
    }
}
