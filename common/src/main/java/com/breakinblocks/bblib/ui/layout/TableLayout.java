package com.breakinblocks.bblib.ui.layout;

import com.breakinblocks.bblib.ui.core.Layout;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;

import java.util.ArrayList;
import java.util.List;

public final class TableLayout implements CellLayout {
    private static final int MEASURING = -1;

    private final int columns;
    private final int rows;
    private List<TrackSize> columnSizes = List.of();
    private List<TrackSize> rowSizes = List.of();
    private int gapX;
    private int gapY;
    private int emptyTrackSize;

    private TableLayout(int columns, int rows) {
        this.columns = Math.max(1, columns);
        this.rows = Math.max(1, rows);
    }

    public static TableLayout create(int columns, int rows) {
        return new TableLayout(columns, rows);
    }

    public TableLayout gap(int gapX, int gapY) {
        this.gapX = gapX;
        this.gapY = gapY;
        return this;
    }

    public TableLayout emptyTrackSize(int size) {
        this.emptyTrackSize = Math.max(0, size);
        return this;
    }

    public TableLayout columnSizes(String sizes) {
        this.columnSizes = TrackSize.parseList(sizes);
        return this;
    }

    public TableLayout rowSizes(String sizes) {
        this.rowSizes = TrackSize.parseList(sizes);
        return this;
    }

    @Override
    public void apply(Panel panel, Rect content) {
        List<Placement> placements = placements(panel);
        Tracks tracks = solve(placements, content, content.w(), content.h());
        for (Placement placement : placements) {
            Widget child = placement.widget();
            LayoutData data = child.layoutData();
            Rect cell = tracks.cell(placement.column(), placement.row(), placement.columns(), placement.rows()).inset(data.margin());
            Size size = Layout.childSize(child);
            if (data.fill() || (size.w() <= 0 && size.h() <= 0)) {
                child.setBounds(cell);
            } else {
                int w = data.fixedW() >= 0 ? data.fixedW() : Math.min(size.w(), cell.w());
                int h = data.fixedH() >= 0 ? data.fixedH() : Math.min(Layout.childMain(child, Axis.VERTICAL, w), cell.h());
                child.setBounds(data.anchor().place(cell, w, h, data.offsetX(), data.offsetY()));
            }
        }
    }

    @Override
    public Size measure(Panel panel) {
        Tracks tracks = solve(placements(panel), Rect.EMPTY, MEASURING, MEASURING);
        return new Size(total(tracks.columnSizes(), gapX), total(tracks.rowSizes(), gapY));
    }

    @Override
    public List<Placement> placements(Panel panel) {
        return CellLayout.placeChildren(panel, columns);
    }

    @Override
    public Tracks tracks(Panel panel, Rect content) {
        return solve(placements(panel), content, content.w(), content.h());
    }

    private record Extent(int start, int span, int size) {
    }

    private Tracks solve(List<Placement> placements, Rect content, int availableW, int availableH) {
        List<Extent> widths = new ArrayList<>();
        for (Placement placement : placements) {
            Widget child = placement.widget();
            widths.add(new Extent(placement.column(), placement.columns(), Layout.childSize(child).w() + child.layoutData().margin().horizontal()));
        }
        int columnCount = Math.max(columns, CellLayout.usedColumns(placements));
        int[] columnTracks = solveAxis(columnSizes, columnCount, availableW, gapX, emptyTrackSize, widths);

        List<Extent> heights = new ArrayList<>();
        for (Placement placement : placements) {
            Widget child = placement.widget();
            int spanned = -gapX;
            for (int i = placement.column(); i < placement.column() + placement.columns(); i++) spanned += columnTracks[i] + gapX;
            int inner = Math.max(0, spanned - child.layoutData().margin().horizontal());
            int width = child.layoutData().fixedW() >= 0 ? child.layoutData().fixedW() : inner;
            heights.add(new Extent(placement.row(), placement.rows(), Layout.childMain(child, Axis.VERTICAL, width) + child.layoutData().margin().vertical()));
        }
        int rowCount = Math.max(rows, CellLayout.usedRows(placements));
        int[] rowTracks = solveAxis(rowSizes, rowCount, availableH, gapY, emptyTrackSize, heights);
        return Tracks.of(columnTracks, rowTracks, content, gapX, gapY);
    }

    private static int[] solveAxis(List<TrackSize> defined, int count, int available, int gap, int empty, List<Extent> extents) {
        boolean measuring = available == MEASURING;
        TrackSize[] kinds = new TrackSize[count];
        int[] sizes = new int[count];
        for (int i = 0; i < count; i++) {
            kinds[i] = i < defined.size() ? defined.get(i) : TrackSize.AUTO;
            if (kinds[i].kind() == TrackSize.Kind.FIXED) sizes[i] = (int) kinds[i].value();
        }
        for (Extent extent : extents) {
            if (extent.span() == 1 && followsContent(kinds[extent.start()], measuring)) {
                sizes[extent.start()] = Math.max(sizes[extent.start()], extent.size());
            }
        }
        for (Extent extent : extents) {
            if (extent.span() > 1) growForSpan(extent, kinds, sizes, gap, measuring);
        }
        for (int i = 0; i < count; i++) {
            if (sizes[i] == 0 && followsContent(kinds[i], measuring)) sizes[i] = empty;
        }
        if (!measuring) shareSpace(kinds, sizes, available, gap);
        return sizes;
    }

    private static boolean followsContent(TrackSize track, boolean measuring) {
        return track.kind() == TrackSize.Kind.AUTO || (measuring && track.kind() == TrackSize.Kind.STAR);
    }

    private static void growForSpan(Extent extent, TrackSize[] kinds, int[] sizes, int gap, boolean measuring) {
        int used = gap * (extent.span() - 1);
        int target = -1;
        for (int i = extent.start(); i < extent.start() + extent.span(); i++) {
            used += sizes[i];
            if (kinds[i].kind() == TrackSize.Kind.STAR && !measuring) return;
            if (followsContent(kinds[i], measuring)) target = i;
        }
        if (target >= 0 && extent.size() > used) sizes[target] += extent.size() - used;
    }

    private static void shareSpace(TrackSize[] kinds, int[] sizes, int available, int gap) {
        float weight = 0;
        int spare = available - gap * (sizes.length - 1);
        for (int i = 0; i < sizes.length; i++) {
            if (kinds[i].kind() == TrackSize.Kind.STAR) weight += kinds[i].value();
            else spare -= sizes[i];
        }
        if (weight <= 0 || spare <= 0) return;
        float passed = 0;
        int assigned = 0;
        for (int i = 0; i < sizes.length; i++) {
            if (kinds[i].kind() != TrackSize.Kind.STAR) continue;
            passed += kinds[i].value();
            int end = Math.round(spare * passed / weight);
            sizes[i] = end - assigned;
            assigned = end;
        }
    }

    private static int total(int[] sizes, int gap) {
        int total = gap * Math.max(0, sizes.length - 1);
        for (int size : sizes) total += size;
        return total;
    }
}
