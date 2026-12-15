package com.breakinblocks.bblib.ui.render;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.ui.color.Colors;
import net.minecraft.resources.ResourceLocation;

public sealed interface Paint {
    ResourceLocation RAMP = BBLib.id("textures/gui/style/ramp.png");
    ResourceLocation DITHER = BBLib.id("textures/gui/style/dither.png");

    record Area(int x, int y, int w, int h, int unit) {
    }

    void fill(UiGraphics g, int x1, int y1, int x2, int y2, float coverage, Area area);

    default boolean isVisible() {
        return true;
    }

    static Paint solid(int color) {
        return new Solid(color);
    }

    record Solid(int color) implements Paint {
        @Override
        public void fill(UiGraphics g, int x1, int y1, int x2, int y2, float coverage, Area area) {
            g.fill(x1, y1, x2, y2, coverage >= 1f ? color : Colors.multiplyAlpha(color, coverage));
        }

        @Override
        public boolean isVisible() {
            return Colors.alpha(color) > 0;
        }
    }

    record Gradient(int from, int to, boolean horizontal) implements Paint {
        @Override
        public void fill(UiGraphics g, int x1, int y1, int x2, int y2, float coverage, Area area) {
            if (horizontal) {
                g.fill(x1, y1, x2, y2, Colors.multiplyAlpha(from, coverage));
                if (area.w() <= 0) return;
                g.blitTinted(RAMP, x1, y1, x2 - x1, y2 - y1, x1 - area.x(), 0, x2 - x1, 1, area.w(), 1, Colors.multiplyAlpha(to, coverage));
                return;
            }
            if (area.h() <= 1) {
                g.fill(x1, y1, x2, y2, Colors.multiplyAlpha(from, coverage));
                return;
            }
            float t1 = (y1 - area.y()) / (float) area.h();
            float t2 = (y2 - area.y()) / (float) area.h();
            int c1 = Colors.multiplyAlpha(Colors.lerp(t1, from, to), coverage);
            if (y2 - y1 <= 1) {
                g.fill(x1, y1, x2, y2, c1);
                return;
            }
            g.fillGradient(x1, y1, x2, y2, c1, Colors.multiplyAlpha(Colors.lerp(t2, from, to), coverage));
        }

        @Override
        public boolean isVisible() {
            return Colors.alpha(from) > 0 || Colors.alpha(to) > 0;
        }
    }

    record Dither(int from, int to, int steps) implements Paint {
        @Override
        public void fill(UiGraphics g, int x1, int y1, int x2, int y2, float coverage, Area area) {
            int unit = Math.max(1, area.unit());
            int bands = Math.max(2, steps);
            int heightPx = Math.max(1, area.h() / unit);
            int y = y1;
            while (y < y2) {
                int rowPx = Math.floorDiv(y - area.y(), unit);
                float p = Math.min(bands - 1 - 1e-4f, Math.max(0f, rowPx / (float) heightPx * (bands - 1)));
                int band = (int) p;
                int level = (int) ((p - band) * 4f);
                int chunkEnd = y2;
                for (int probe = rowPx + 1; ; probe++) {
                    float q = Math.min(bands - 1 - 1e-4f, probe / (float) heightPx * (bands - 1));
                    int b = (int) q;
                    int l = (int) ((q - b) * 4f);
                    int probeY = area.y() + probe * unit;
                    if (probeY >= y2) break;
                    if (b != band || l != level || probe - rowPx >= 12) {
                        chunkEnd = probeY;
                        break;
                    }
                }
                int base = color(band, bands);
                g.fill(x1, y, x2, chunkEnd, Colors.multiplyAlpha(base, coverage));
                if (level > 0 && x2 - x1 >= unit) {
                    int over = Colors.multiplyAlpha(color(band + 1, bands), coverage);
                    int startPx = Math.floorDiv(x1 - area.x(), unit);
                    int vOff = (level - 1) * 16 + Math.floorMod(rowPx, 4);
                    int rowsPx = Math.max(1, (chunkEnd - y) / unit);
                    int x = x1;
                    while (x < x2) {
                        int spanPx = Math.min(60, Math.max(1, (x2 - x) / unit));
                        int xEnd = Math.min(x2, x + spanPx * unit);
                        int uOff = Math.floorMod(startPx + (x - x1) / unit, 4);
                        g.blitTinted(DITHER, x, y, xEnd - x, chunkEnd - y, uOff * unit, vOff * unit, spanPx * unit, rowsPx * unit, 64 * unit, 64 * unit, over);
                        x = xEnd;
                    }
                }
                y = chunkEnd;
            }
        }

        private int color(int band, int bands) {
            return Colors.lerp(band / (float) (bands - 1), from, to);
        }
    }

    record Texture(ResourceLocation texture, int size, int tint) implements Paint {
        @Override
        public void fill(UiGraphics g, int x1, int y1, int x2, int y2, float coverage, Area area) {
            int unit = Math.max(1, area.unit());
            int tile = Math.max(1, size) * unit;
            int color = Colors.multiplyAlpha(tint, coverage);
            int startCol = Math.floorDiv(x1 - area.x(), tile);
            int startRow = Math.floorDiv(y1 - area.y(), tile);
            for (int ty = area.y() + startRow * tile; ty < y2; ty += tile) {
                int cy1 = Math.max(y1, ty);
                int cy2 = Math.min(y2, ty + tile);
                if (cy2 <= cy1) continue;
                for (int tx = area.x() + startCol * tile; tx < x2; tx += tile) {
                    int cx1 = Math.max(x1, tx);
                    int cx2 = Math.min(x2, tx + tile);
                    if (cx2 <= cx1) continue;
                    g.blitTinted(texture, cx1, cy1, cx2 - cx1, cy2 - cy1, cx1 - tx, cy1 - ty, cx2 - cx1, cy2 - cy1, tile, tile, color);
                }
            }
        }

        @Override
        public boolean isVisible() {
            return Colors.alpha(tint) > 0;
        }
    }
}
