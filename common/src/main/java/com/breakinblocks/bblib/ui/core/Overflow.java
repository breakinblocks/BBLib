package com.breakinblocks.bblib.ui.core;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.platform.Services;
import com.breakinblocks.bblib.ui.geom.Rect;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class Overflow {
    private static final int WARNED_LIMIT = 512;
    private static final Set<String> WARNED = Collections.newSetFromMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
            return size() > WARNED_LIMIT;
        }
    });
    @Nullable
    private static Boolean warningsEnabled;

    private Overflow() {
    }

    public static Rect reachable(Widget widget) {
        Rect local = widget.localRect();
        Rect own = widget.toScreenRect(local);
        Rect screen = own;
        for (Panel p = widget.parent(); p != null && p.parent() != null && !p.scrollsContent(); p = p.parent()) {
            screen = screen.intersect(p.toScreenRect(hitArea(p)));
        }
        if (screen.equals(own)) return local;
        if (screen.w() <= 0 || screen.h() <= 0) return new Rect(local.x(), local.y(), 0, 0);
        int x = (int) Math.ceil(widget.fromScreenX(screen.x()));
        int y = (int) Math.ceil(widget.fromScreenY(screen.y()));
        int right = (int) Math.floor(widget.fromScreenX(screen.right()));
        int bottom = (int) Math.floor(widget.fromScreenY(screen.bottom()));
        return local.intersect(new Rect(x, y, Math.max(0, right - x), Math.max(0, bottom - y)));
    }

    public static boolean overflowsParent(Widget child) {
        return spaceIfOverflowing(child) != null;
    }

    @Nullable
    public static Rect parentSpace(Widget child) {
        Panel parent = child.parent();
        if (parent == null || parent instanceof UiRoot || parent.scrollsContent()) return null;
        Rect hit = hitArea(parent);
        int x = (int) Math.floor(parent.toChildX(hit.x()));
        int y = (int) Math.floor(parent.toChildY(hit.y()));
        int right = (int) Math.ceil(parent.toChildX(hit.right()));
        int bottom = (int) Math.ceil(parent.toChildY(hit.bottom()));
        return new Rect(x, y, right - x, bottom - y);
    }

    @Nullable
    private static Rect spaceIfOverflowing(Widget child) {
        if (!child.isVisible()) return null;
        Rect b = child.bounds();
        if (b.w() <= 0 || b.h() <= 0) return null;
        Rect space = parentSpace(child);
        if (space == null) return null;
        boolean inside = b.x() >= space.x() && b.y() >= space.y() && b.right() <= space.right() && b.bottom() <= space.bottom();
        return inside ? null : space;
    }

    static void checkChildren(Panel panel) {
        if (!warningsEnabled()) return;
        for (Widget child : panel.children()) {
            Rect space = spaceIfOverflowing(child);
            if (space == null || !warnsFor(panel)) continue;
            String key = describe(child) + child.bounds() + describe(panel) + space;
            synchronized (WARNED) {
                if (!WARNED.add(key)) continue;
            }
            BBLib.LOGGER.warn("UI {} at {} extends past its parent {} (space {}). The part outside cannot be clicked or scrolled; "
                    + "give it a size that fits, or put it in a ScrollPanel.", describe(child), child.bounds(), describe(panel), space);
        }
    }

    private static boolean warnsFor(Panel panel) {
        for (Panel p = panel; p != null; p = p.parent()) {
            if (!p.overflowWarnings()) return false;
        }
        return true;
    }

    private static Rect hitArea(Panel panel) {
        return panel.clips() ? panel.contentRect() : panel.localRect();
    }

    private static String describe(Widget widget) {
        String name = widget.getClass().getSimpleName();
        if (name.isEmpty()) name = widget.getClass().getName();
        String id = widget.id();
        return id == null || id.isEmpty() ? name : name + " '" + id + "'";
    }

    private static boolean warningsEnabled() {
        Boolean enabled = warningsEnabled;
        if (enabled == null) {
            try {
                enabled = Services.PLATFORM.isDevelopmentEnvironment();
            } catch (Throwable t) {
                enabled = false;
            }
            warningsEnabled = enabled;
        }
        return enabled;
    }
}
