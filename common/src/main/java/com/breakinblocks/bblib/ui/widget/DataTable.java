package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.style.SurfaceState;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.util.UiSounds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import com.breakinblocks.bblib.math.MathUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class DataTable<T> extends Widget {
    public static final class Column<T> {
        private final Component title;
        private final Function<T, Component> cell;
        private int width;
        private float weight;
        private Align align = Align.START;
        @Nullable
        private Comparator<T> comparator;

        private Column(Component title, int width, float weight, Function<T, Component> cell) {
            this.title = title;
            this.width = width;
            this.weight = weight;
            this.cell = cell;
        }

        public Column<T> sortable(Comparator<T> comparator) {
            this.comparator = comparator;
            return this;
        }

        public Column<T> align(Align align) {
            this.align = align;
            return this;
        }

        public Column<T> width(int width) {
            this.width = Math.max(8, width);
            this.weight = 0f;
            return this;
        }

        public Column<T> weight(float weight) {
            this.weight = Math.max(0f, weight);
            return this;
        }

        public Component title() {
            return title;
        }

        public boolean isSortable() {
            return comparator != null;
        }
    }

    private static final int BAR_WIDTH = 5;
    private static final int NONE = 0;
    private static final int ASCENDING = 1;
    private static final int DESCENDING = 2;

    private final List<Column<T>> columns = new ArrayList<>();
    private Supplier<List<T>> source = List::of;
    private int rowHeight = 12;
    private int scroll;
    @Nullable
    private T selectedItem;
    private boolean striped = true;
    @Nullable
    private Component emptyText;
    private int sortColumn = -1;
    private int sortDirection = NONE;
    @Nullable
    private List<T> sortedCache;
    private int cacheColumn = -1;
    private int cacheDirection = NONE;
    private int cacheSize = -1;
    private int cacheHash;
    @Nullable
    private Consumer<T> onSelect;
    @Nullable
    private Consumer<T> onActivate;
    private final ScrollBar bar = new ScrollBar(Axis.VERTICAL).bind(this::contentHeight, this::viewHeight, () -> scroll, this::setScroll);

    public DataTable() {
        focusable(true);
    }

    public Column<T> column(Component title, int width, Function<T, Component> cell) {
        Column<T> column = new Column<>(title, Math.max(8, width), 0f, cell);
        columns.add(column);
        return column;
    }

    public Column<T> column(Component title, float weight, Function<T, Component> cell) {
        Column<T> column = new Column<>(title, 0, Math.max(0.01f, weight), cell);
        columns.add(column);
        return column;
    }

    public DataTable<T> rows(Supplier<List<T>> source) {
        this.source = source;
        sortedCache = null;
        return this;
    }

    public DataTable<T> rows(List<T> rows) {
        return rows(() -> rows);
    }

    public DataTable<T> onSelect(@Nullable Consumer<T> onSelect) {
        this.onSelect = onSelect;
        return this;
    }

    public DataTable<T> onActivate(@Nullable Consumer<T> onActivate) {
        this.onActivate = onActivate;
        return this;
    }

    public DataTable<T> striped(boolean striped) {
        this.striped = striped;
        return this;
    }

    public DataTable<T> emptyText(@Nullable Component text) {
        this.emptyText = text;
        return this;
    }

    public DataTable<T> sortBy(int column, boolean ascending) {
        if (column < 0 || column >= columns.size() || columns.get(column).comparator == null) return this;
        sortColumn = column;
        sortDirection = ascending ? ASCENDING : DESCENDING;
        sortedCache = null;
        return this;
    }

    public DataTable<T> clearSort() {
        sortColumn = -1;
        sortDirection = NONE;
        sortedCache = null;
        return this;
    }

    public void refresh() {
        sortedCache = null;
    }

    @Nullable
    public T selected() {
        return selectedItem;
    }

    public void select(@Nullable T item) {
        selectedItem = item;
        if (item != null) revealSelection();
    }

    public void clearSelection() {
        selectedItem = null;
    }

    public List<T> currentRows() {
        List<T> base = source.get();
        if (sortDirection == NONE || sortColumn < 0 || sortColumn >= columns.size()) return base;
        Comparator<T> comparator = columns.get(sortColumn).comparator;
        if (comparator == null) return base;
        int hash = base.hashCode();
        if (sortedCache != null && cacheColumn == sortColumn && cacheDirection == sortDirection && cacheSize == base.size() && cacheHash == hash) {
            return sortedCache;
        }
        List<T> sorted = new ArrayList<>(base);
        sorted.sort(sortDirection == ASCENDING ? comparator : comparator.reversed());
        sortedCache = sorted;
        cacheColumn = sortColumn;
        cacheDirection = sortDirection;
        cacheSize = base.size();
        cacheHash = hash;
        return sorted;
    }

    private int contentHeight() {
        return currentRows().size() * rowHeight;
    }

    private int viewHeight() {
        return Math.max(0, height() - rowHeight);
    }

    private int maxScroll() {
        return Math.max(0, contentHeight() - viewHeight());
    }

    public void setScroll(int value) {
        scroll = MathUtil.clamp(value, 0, maxScroll());
    }

    private int barWidth() {
        return bar.isScrollable() ? BAR_WIDTH : 0;
    }

    private Rect barRect() {
        return new Rect(width() - BAR_WIDTH, rowHeight + 1, BAR_WIDTH - 1, Math.max(0, height() - rowHeight - 2));
    }

    private int[] columnWidths(int available) {
        int count = columns.size();
        int[] widths = new int[count];
        int fixed = 0;
        float weights = 0f;
        for (int i = 0; i < count; i++) {
            Column<T> column = columns.get(i);
            if (column.weight > 0f) {
                weights += column.weight;
            } else {
                widths[i] = column.width;
                fixed += column.width;
            }
        }
        if (weights > 0f) {
            int remaining = Math.max(0, available - fixed);
            int used = 0;
            int last = -1;
            for (int i = 0; i < count; i++) {
                Column<T> column = columns.get(i);
                if (column.weight > 0f) {
                    widths[i] = Math.round(remaining * column.weight / weights);
                    used += widths[i];
                    last = i;
                }
            }
            if (last >= 0) widths[last] += remaining - used;
        }
        return widths;
    }

    private int columnAt(double lx) {
        int[] widths = columnWidths(width() - barWidth());
        int x = 0;
        for (int i = 0; i < widths.length; i++) {
            if (lx >= x && lx < x + widths[i]) return i;
            x += widths[i];
        }
        return -1;
    }

    private int rowAt(double lx, double ly) {
        if (ly < rowHeight || lx < 0 || lx >= width() - barWidth() || ly >= height()) return -1;
        int index = (int) Math.floor((ly - rowHeight + scroll) / rowHeight);
        return index >= 0 && index < currentRows().size() ? index : -1;
    }

    private int selectedIndex() {
        if (selectedItem == null) return -1;
        return currentRows().indexOf(selectedItem);
    }

    private void revealSelection() {
        int index = selectedIndex();
        if (index < 0) return;
        int top = index * rowHeight;
        int bottom = top + rowHeight;
        if (top < scroll) {
            setScroll(top);
        } else if (bottom > scroll + viewHeight()) {
            setScroll(bottom - viewHeight());
        } else {
            setScroll(scroll);
        }
    }

    private void choose(int index, boolean notify) {
        List<T> rows = currentRows();
        if (index < 0 || index >= rows.size()) return;
        selectedItem = rows.get(index);
        revealSelection();
        if (notify && onSelect != null) onSelect.accept(selectedItem);
    }

    private void cycleSort(int column) {
        if (column < 0 || column >= columns.size() || columns.get(column).comparator == null) return;
        if (sortColumn != column) {
            sortColumn = column;
            sortDirection = ASCENDING;
        } else if (sortDirection == ASCENDING) {
            sortDirection = DESCENDING;
        } else {
            sortDirection = NONE;
            sortColumn = -1;
        }
        sortedCache = null;
    }

    @Override
    protected Size measure() {
        if (width() > 0 && height() > 0) return new Size(width(), height());
        int w = 0;
        for (Column<T> column : columns) {
            w += column.weight > 0f ? Math.round(60 * column.weight) : column.width;
        }
        int rows = Math.min(8, Math.max(1, currentRows().size()));
        return new Size(Math.max(w, 40), (rows + 1) * rowHeight);
    }

    @Override
    protected void paint(UiGraphics g) {
        rowHeight = Math.max(8, g.theme().rowHeight());
        Rect r = localRect();
        List<T> rows = currentRows();
        setScroll(scroll);
        int barW = barWidth();
        int[] widths = columnWidths(r.w() - barW);
        paintHeader(g, r, widths, barW);
        Rect body = new Rect(0, rowHeight, r.w() - barW, Math.max(0, r.h() - rowHeight));
        if (rows.isEmpty()) {
            if (emptyText != null) {
                g.centeredText(emptyText, body.centerX(), body.y() + 4, g.color(ColorToken.TEXT_DIM));
            }
        } else {
            paintRows(g, rows, widths, body);
        }
        if (bar.isScrollable()) {
            bar.setBounds(barRect());
            bar.setHovered(isHovered() && bar.bounds().contains(g.localMouseX(), g.localMouseY()));
            bar.render(g);
        }
        if (isFocused()) {
            Painter.focusRing(g, r);
        }
    }

    private void paintHeader(UiGraphics g, Rect r, int[] widths, int barW) {
        Rect header = new Rect(0, 0, r.w(), rowHeight);
        var style = Painter.surface(g, header, SurfaceKind.TABLE_HEADER);
        int color = style.textOr(g.color(ColorToken.TEXT));
        int separator = g.color(ColorToken.BORDER_SOFT);
        int hoveredColumn = isHovered() && g.localMouseY() < rowHeight ? columnAt(g.localMouseX()) : -1;
        int x = 0;
        for (int i = 0; i < widths.length; i++) {
            Column<T> column = columns.get(i);
            Rect cell = new Rect(x, 0, widths[i], rowHeight);
            if (i == hoveredColumn && column.comparator != null) {
                Painter.hoverTint(g, cell);
            }
            boolean sorted = i == sortColumn && sortDirection != NONE;
            int reserve = column.comparator != null ? 10 : 0;
            String text = g.fit(column.title, Math.max(0, cell.w() - 8 - reserve));
            g.text(text, cell.x() + 4, TextUtil.centerY(rowHeight), color, false);
            if (sorted) {
                drawSortArrow(g, cell.right() - 9, rowHeight / 2, sortDirection == ASCENDING, color);
            }
            if (i < widths.length - 1) {
                g.fill(cell.right() - 1, 2, cell.right(), rowHeight - 2, separator);
            }
            x += widths[i];
        }
        g.fill(0, rowHeight - 1, r.w() - barW, rowHeight, separator);
    }

    private static void drawSortArrow(UiGraphics g, int x, int centerY, boolean ascending, int color) {
        for (int i = 0; i < 3; i++) {
            if (ascending) {
                g.fill(x + i, centerY - 1 + (2 - i), x + 5 - i, centerY + (2 - i), color);
            } else {
                g.fill(x + i, centerY - 1 + i, x + 5 - i, centerY + i, color);
            }
        }
    }

    private void paintRows(UiGraphics g, List<T> rows, int[] widths, Rect body) {
        g.pushScissor(body);
        int hovered = isHovered() ? rowAt(g.localMouseX(), g.localMouseY()) : -1;
        int first = Math.max(0, scroll / rowHeight);
        int last = Math.min(rows.size() - 1, (scroll + body.h()) / rowHeight);
        int fallback = g.color(ColorToken.TEXT);
        for (int i = first; i <= last; i++) {
            T item = rows.get(i);
            int rowY = body.y() + i * rowHeight - scroll;
            Rect row = new Rect(0, rowY, body.w(), rowHeight);
            boolean isSelected = selectedItem != null && selectedItem.equals(item);
            if (striped && (i & 1) == 1) {
                Painter.surface(g, row, SurfaceKind.TABLE_ROW_ALT);
            }
            int flags = SurfaceState.of(isEnabled(), i == hovered, false, isSelected, false);
            var style = Painter.surface(g, row, SurfaceKind.TABLE_ROW, flags);
            int color = style.textOr(fallback);
            int x = 0;
            for (int c = 0; c < widths.length; c++) {
                Component value = columns.get(c).cell.apply(item);
                if (value != null && widths[c] > 8) {
                    String text = g.fit(value, widths[c] - 8);
                    int textWidth = g.textWidth(text);
                    int offset = switch (columns.get(c).align) {
                        case START -> 4;
                        case CENTER -> (widths[c] - textWidth) / 2;
                        case END -> widths[c] - 4 - textWidth;
                    };
                    g.text(text, x + offset, rowY + TextUtil.centerY(rowHeight), color, false);
                }
                x += widths[c];
            }
        }
        g.popScissor();
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        if (bar.isScrollable() && barRect().contains(lx, ly)) {
            bar.setBounds(barRect());
            return bar.mouseClicked(lx - bar.x(), ly - bar.y(), button);
        }
        requestFocus();
        if (button != 0) return false;
        if (ly < rowHeight) {
            int column = columnAt(lx);
            if (column >= 0 && columns.get(column).comparator != null) {
                UiSounds.click();
                cycleSort(column);
            }
            return true;
        }
        int index = rowAt(lx, ly);
        if (index >= 0) {
            UiSounds.click();
            choose(index, true);
        }
        return true;
    }

    @Override
    protected boolean onMouseDoubleClicked(double lx, double ly, int button) {
        if (button != 0 || onActivate == null) return false;
        int index = rowAt(lx, ly);
        if (index < 0) return false;
        onActivate.accept(currentRows().get(index));
        return true;
    }

    @Override
    protected boolean onMouseDragged(double lx, double ly, int button, double dx, double dy) {
        return bar.mouseDragged(lx - bar.x(), ly - bar.y(), button, dx, dy);
    }

    @Override
    protected boolean onMouseReleased(double lx, double ly, int button) {
        return bar.mouseReleased(lx - bar.x(), ly - bar.y(), button);
    }

    @Override
    protected boolean onMouseScrolled(double lx, double ly, double scrollX, double scrollY) {
        if (maxScroll() <= 0) return false;
        setScroll(scroll - (int) Math.round(scrollY * rowHeight * 2));
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int scanCode, int modifiers) {
        if (!isFocused()) return false;
        List<T> rows = currentRows();
        if (rows.isEmpty()) return false;
        int index = selectedIndex();
        int page = Math.max(1, viewHeight() / rowHeight - 1);
        switch (key) {
            case InputConstants.KEY_DOWN -> choose(Math.min(rows.size() - 1, index + 1), true);
            case InputConstants.KEY_UP -> choose(index < 0 ? 0 : Math.max(0, index - 1), true);
            case InputConstants.KEY_PAGEDOWN -> choose(Math.min(rows.size() - 1, Math.max(0, index) + page), true);
            case InputConstants.KEY_PAGEUP -> choose(Math.max(0, index - page), true);
            case InputConstants.KEY_HOME -> choose(0, true);
            case InputConstants.KEY_END -> choose(rows.size() - 1, true);
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> {
                if (index < 0 || onActivate == null) return false;
                onActivate.accept(rows.get(index));
            }
            default -> {
                return false;
            }
        }
        return true;
    }
}
