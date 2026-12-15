package com.breakinblocks.bblib.ui.render;

import com.breakinblocks.bblib.ui.color.Colors;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.style.CornerMode;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Shapes {
    private static final Map<Integer, int[]> TABLES = new ConcurrentHashMap<>();

    private Shapes() {
    }

    public static int[] cornerTable(int radius, CornerMode mode) {
        if (radius <= 0) return new int[0];
        int key = radius * 4 + mode.ordinal();
        return TABLES.computeIfAbsent(key, k -> buildTable(radius, mode));
    }

    private static int[] buildTable(int radius, CornerMode mode) {
        int[] table = new int[radius];
        for (int row = 0; row < radius; row++) {
            if (mode == CornerMode.CHAMFER) {
                table[row] = radius - row;
            } else if (mode == CornerMode.SQUARE) {
                table[row] = 0;
            } else {
                double dy = radius - (row + 0.5);
                double dx = Math.sqrt(Math.max(0, radius * (double) radius - dy * dy));
                table[row] = Math.max(0, (int) Math.ceil(radius - dx - 0.25));
            }
        }
        if (mode != CornerMode.SQUARE && table[0] == 0) table[0] = 1;
        return table;
    }

    public static int rowInset(int radius, CornerMode mode, int rowFromEdge) {
        if (radius <= 0 || rowFromEdge >= radius || rowFromEdge < 0) return 0;
        return cornerTable(radius, mode)[rowFromEdge];
    }

    private static final class Raster {
        final CornerMode mode;
        final int unit;
        final int tl;
        final int tr;
        final int br;
        final int bl;
        final int h;

        Raster(Corners corners, CornerMode mode, int unit, int h) {
            this.mode = mode;
            this.unit = unit;
            this.tl = corners.topLeft();
            this.tr = corners.topRight();
            this.br = corners.bottomRight();
            this.bl = corners.bottomLeft();
            this.h = h;
        }

        float left(int row) {
            if (row < tl * unit) return corner(tl, row);
            int fromBottom = h - 1 - row;
            if (fromBottom < bl * unit) return corner(bl, fromBottom);
            return 0f;
        }

        float right(int row) {
            if (row < tr * unit) return corner(tr, row);
            int fromBottom = h - 1 - row;
            if (fromBottom < br * unit) return corner(br, fromBottom);
            return 0f;
        }

        private float corner(int radius, int row) {
            if (mode != CornerMode.SMOOTH) {
                return rowInset(radius, mode, row);
            }
            float r = radius * unit;
            float dy = r - (row + 0.5f);
            return r - (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
        }
    }

    public static int unitFor(UiGraphics g, CornerMode mode) {
        if (mode != CornerMode.SMOOTH) return 1;
        return Math.max(1, Math.round(g.physicalScale()));
    }

    public static void fill(UiGraphics g, Rect r, Corners corners, CornerMode mode, Paint paint) {
        if (r.isEmpty() || !paint.isVisible()) return;
        Corners c = corners.clamp(r.w(), r.h());
        if (mode == CornerMode.SQUARE || c.isSquare()) {
            paint.fill(g, r.x(), r.y(), r.right(), r.bottom(), 1f, new Paint.Area(r.x(), r.y(), r.w(), r.h(), 1));
            return;
        }
        int unit = unitFor(g, mode);
        if (unit > 1) g.pushTransform(0, 0, 1f / unit);
        int x = r.x() * unit;
        int y = r.y() * unit;
        int w = r.w() * unit;
        int h = r.h() * unit;
        Paint.Area area = new Paint.Area(x, y, w, h, unit);
        Raster raster = new Raster(c, mode, unit, h);
        boolean aa = mode == CornerMode.SMOOTH;
        int row = 0;
        while (row < h) {
            float l = raster.left(row);
            float rr = raster.right(row);
            int end = row + 1;
            while (end < h && raster.left(end) == l && raster.right(end) == rr) end++;
            segment(g, paint, x + l, x + w - rr, y + row, y + end, aa, area);
            row = end;
        }
        if (unit > 1) g.popTransform();
    }

    public static void ring(UiGraphics g, Rect r, Corners corners, CornerMode mode, int width, Paint paint) {
        if (r.isEmpty() || width <= 0 || !paint.isVisible()) return;
        if (r.w() <= width * 2 || r.h() <= width * 2) {
            fill(g, r, corners, mode, paint);
            return;
        }
        Corners c = corners.clamp(r.w(), r.h());
        Rect innerRect = r.inset(width);
        Corners ci = c.shrink(width).clamp(innerRect.w(), innerRect.h());
        if (mode == CornerMode.SQUARE || c.isSquare()) {
            Paint.Area area = new Paint.Area(r.x(), r.y(), r.w(), r.h(), 1);
            paint.fill(g, r.x(), r.y(), r.right(), r.y() + width, 1f, area);
            paint.fill(g, r.x(), r.bottom() - width, r.right(), r.bottom(), 1f, area);
            paint.fill(g, r.x(), r.y() + width, r.x() + width, r.bottom() - width, 1f, area);
            paint.fill(g, r.right() - width, r.y() + width, r.right(), r.bottom() - width, 1f, area);
            return;
        }
        int unit = unitFor(g, mode);
        if (unit > 1) g.pushTransform(0, 0, 1f / unit);
        int x = r.x() * unit;
        int y = r.y() * unit;
        int w = r.w() * unit;
        int h = r.h() * unit;
        int wu = width * unit;
        Paint.Area area = new Paint.Area(x, y, w, h, unit);
        Raster outer = new Raster(c, mode, unit, h);
        Raster inner = new Raster(ci, mode, unit, h - wu * 2);
        boolean aa = mode == CornerMode.SMOOTH;
        int row = 0;
        float[] cur = new float[4];
        float[] next = new float[4];
        while (row < h) {
            ringRow(outer, inner, row, w, h, wu, cur);
            int end = row + 1;
            while (end < h) {
                ringRow(outer, inner, end, w, h, wu, next);
                if (next[0] != cur[0] || next[1] != cur[1] || next[2] != cur[2] || next[3] != cur[3]) break;
                end++;
            }
            if (cur[1] < 0) {
                segment(g, paint, x + cur[0], x + w - cur[3], y + row, y + end, aa, area);
            } else {
                segment(g, paint, x + cur[0], x + cur[1], y + row, y + end, aa, area);
                segment(g, paint, x + cur[2], x + w - cur[3], y + row, y + end, aa, area);
            }
            row = end;
        }
        if (unit > 1) g.popTransform();
    }

    private static void ringRow(Raster outer, Raster inner, int row, int w, int h, int wu, float[] out) {
        out[0] = outer.left(row);
        out[3] = outer.right(row);
        if (row < wu || row >= h - wu) {
            out[1] = -1f;
            out[2] = -1f;
            return;
        }
        int ir = row - wu;
        out[1] = wu + inner.left(ir);
        out[2] = w - wu - inner.right(ir);
    }

    private static void segment(UiGraphics g, Paint paint, float a, float b, int y1, int y2, boolean aa, Paint.Area area) {
        if (b <= a) return;
        if (!aa) {
            paint.fill(g, Math.round(a), y1, Math.round(b), y2, 1f, area);
            return;
        }
        int fa = (int) Math.floor(a);
        int fb = (int) Math.floor(b);
        if (fa == fb) {
            paint.fill(g, fa, y1, fa + 1, y2, b - a, area);
            return;
        }
        int solidStart = fa;
        if (a > fa) {
            paint.fill(g, fa, y1, fa + 1, y2, fa + 1 - a, area);
            solidStart = fa + 1;
        }
        if (fb > solidStart) {
            paint.fill(g, solidStart, y1, fb, y2, 1f, area);
        }
        if (b > fb) {
            paint.fill(g, fb, y1, fb + 1, y2, b - fb, area);
        }
    }

    public static void shadow(UiGraphics g, Rect r, Corners corners, CornerMode mode, int dx, int dy, int blur, int spread, int color) {
        if (Colors.alpha(color) == 0) return;
        Rect base = r.offset(dx, dy).grow(spread);
        if (base.isEmpty()) return;
        Corners c = corners.shrink(-spread);
        if (blur <= 0) {
            fill(g, base, c, mode, Paint.solid(color));
            return;
        }
        CornerMode soft = mode == CornerMode.SQUARE || mode == CornerMode.CHAMFER ? CornerMode.PIXEL : mode;
        fill(g, base, c, mode, Paint.solid(Colors.multiplyAlpha(color, 0.85f)));
        for (int i = 1; i <= blur; i++) {
            float fade = 1f - i / (float) (blur + 1);
            Corners grown = new Corners(grow(c.topLeft(), i), grow(c.topRight(), i), grow(c.bottomRight(), i), grow(c.bottomLeft(), i));
            ring(g, base.grow(i), grown, soft, 1, Paint.solid(Colors.multiplyAlpha(color, 0.85f * fade * fade)));
        }
    }

    private static int grow(int radius, int amount) {
        return radius > 0 ? radius + amount : amount;
    }

    public static void glint(UiGraphics g, Rect r, Corners corners, CornerMode mode, int color, long timeMillis) {
        if (r.isEmpty() || Colors.alpha(color) == 0) return;
        Corners c = corners.clamp(r.w(), r.h());
        CornerMode pixelMode = mode == CornerMode.SMOOTH ? CornerMode.PIXEL : mode;
        int period = r.w() + r.h() + 24;
        int band = Math.max(3, Math.min(10, r.h() / 2));
        int pos = (int) ((timeMillis / 18L) % (period + band * 2)) - band;
        for (int row = 0; row < r.h(); row++) {
            int left = rowInsetAt(c.topLeft(), c.bottomLeft(), pixelMode, row, r.h());
            int right = r.w() - rowInsetAt(c.topRight(), c.bottomRight(), pixelMode, row, r.h());
            int start = pos - row;
            int s = Math.max(left, start);
            int e = Math.min(right, start + band);
            if (e <= s) continue;
            int mid = start + band / 2;
            for (int x = s; x < e; x++) {
                float t = 1f - Math.abs(x - mid) / (band / 2f + 0.5f);
                if (t <= 0f) continue;
                g.fill(r.x() + x, r.y() + row, r.x() + x + 1, r.y() + row + 1, Colors.multiplyAlpha(color, t));
            }
        }
    }

    private static int rowInsetAt(int top, int bottom, CornerMode mode, int row, int h) {
        if (mode == CornerMode.SQUARE) return 0;
        if (row < top) return rowInset(top, mode, row);
        int fromBottom = h - 1 - row;
        if (fromBottom < bottom) return rowInset(bottom, mode, fromBottom);
        return 0;
    }

    public static void edgeLine(UiGraphics g, Rect r, Corners corners, CornerMode mode, boolean top, int color) {
        if (r.isEmpty() || Colors.alpha(color) == 0) return;
        Corners c = corners.clamp(r.w(), r.h());
        CornerMode pixelMode = mode == CornerMode.SMOOTH ? CornerMode.PIXEL : mode;
        int row = top ? 0 : r.h() - 1;
        int left = rowInsetAt(c.topLeft(), c.bottomLeft(), pixelMode, row, r.h());
        int right = r.w() - rowInsetAt(c.topRight(), c.bottomRight(), pixelMode, row, r.h());
        if (pixelMode != CornerMode.SQUARE) {
            int radiusL = top ? c.topLeft() : c.bottomLeft();
            int radiusR = top ? c.topRight() : c.bottomRight();
            left = Math.max(left, radiusL > 0 ? Math.max(1, radiusL / 2) : 0);
            right = Math.min(right, r.w() - (radiusR > 0 ? Math.max(1, radiusR / 2) : 0));
        }
        if (right <= left) return;
        int y = r.y() + row;
        g.fill(r.x() + left, y, r.x() + right, y + 1, color);
    }
}
