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

    record Cell(int column, int row, int columns, int rows) {
        public boolean isExplicit() {
            return column >= 0 && row >= 0;
        }

        public boolean covers(int c, int r) {
            return c >= column && c < column + columns && r >= row && r < row + rows;
        }

        public boolean overlaps(Cell other) {
            return column < other.column + other.columns && other.column < column + columns
                    && row < other.row + other.rows && other.row < row + rows;
        }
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

        public int columnAt(double x) {
            return trackAt(columnStarts, columnSizes, x);
        }

        public int rowAt(double y) {
            return trackAt(rowStarts, rowSizes, y);
        }

        private static int trackAt(int[] starts, int[] sizes, double position) {
            for (int i = starts.length - 1; i >= 0; i--) {
                if (position < starts[i]) continue;
                return i == starts.length - 1 && position >= starts[i] + sizes[i] ? -1 : i;
            }
            return -1;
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
        List<Widget> visible = new ArrayList<>();
        List<Cell> requested = new ArrayList<>();
        for (Widget child : panel.children()) {
            if (!child.isVisible()) continue;
            LayoutData data = child.layoutData();
            visible.add(child);
            requested.add(new Cell(data.column(), data.row(), data.columnSpan(), data.rowSpan()));
        }
        List<Cell> cells = assignCells(requested, columns);
        List<Placement> result = new ArrayList<>();
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            result.add(new Placement(visible.get(i), cell.column(), cell.row(), cell.columns(), cell.rows()));
        }
        return result;
    }

    static List<Cell> assignCells(List<Cell> requested, int columns) {
        Set<Long> occupied = new HashSet<>();
        for (Cell cell : requested) {
            if (cell.isExplicit()) occupy(occupied, cell);
        }
        List<Cell> result = new ArrayList<>();
        for (Cell cell : requested) {
            Cell placed = cell;
            if (!cell.isExplicit()) {
                int span = Math.min(columns, cell.columns());
                int index = 0;
                while (true) {
                    int col = index % columns;
                    int row = index / columns;
                    if (col + span <= columns && available(occupied, col, row, span, cell.rows())) {
                        placed = new Cell(col, row, span, cell.rows());
                        break;
                    }
                    index++;
                }
            }
            occupy(occupied, placed);
            result.add(placed);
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

    private static void occupy(Set<Long> occupied, Cell placed) {
        for (int y = placed.row(); y < placed.row() + placed.rows(); y++) {
            for (int x = placed.column(); x < placed.column() + placed.columns(); x++) {
                occupied.add(cell(x, y));
            }
        }
    }
}
