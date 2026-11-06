package com.breakinblocks.bblib.ui.layout;

import com.breakinblocks.bblib.ui.core.Layout;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public interface CellLayout extends Layout {
    record Placement(Widget widget, int column, int row, int columns, int rows) {
    }

    record Tracks(int[] columnStarts, int[] columnSizes, int[] rowStarts, int[] rowSizes) {
        public static Tracks of(int[] columnSizes, int[] rowSizes, Rect content, int gapX, int gapY) {
            return new Tracks(starts(columnSizes, content.x(), gapX), columnSizes, starts(rowSizes, content.y(), gapY), rowSizes);
        }

        private static int[] starts(int[] sizes, int origin, int gap) {
            int[] starts = new int[sizes.length];
            int position = origin;
            for (int i = 0; i < sizes.length; i++) {
                starts[i] = position;
                position += sizes[i] + gap;
            }
            return starts;
        }

        public int columnCount() {
            return columnSizes.length;
        }

        public int rowCount() {
            return rowSizes.length;
        }

        public Rect cell(int column, int row, int columns, int rows) {
            int lastColumn = column + columns - 1;
            int lastRow = row + rows - 1;
            return new Rect(columnStarts[column], rowStarts[row],
                    columnStarts[lastColumn] + columnSizes[lastColumn] - columnStarts[column],
                    rowStarts[lastRow] + rowSizes[lastRow] - rowStarts[row]);
        }
    }

    List<Placement> placements(Panel panel);

    Tracks tracks(Panel panel, Rect content);

    static List<Placement> placeChildren(Panel panel, int columns) {
        List<Placement> result = new ArrayList<>();
        Set<Long> occupied = new HashSet<>();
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

    static int usedColumns(List<Placement> placements) {
        return placements.stream().mapToInt(p -> p.column() + p.columns()).max().orElse(0);
    }

    static int usedRows(List<Placement> placements) {
        return placements.stream().mapToInt(p -> p.row() + p.rows()).max().orElse(0);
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
