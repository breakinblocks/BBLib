package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.LayerOptions;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.style.SurfaceState;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.util.UiSounds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

public class CommandPalette extends Panel {
    public record Command(Component label, @Nullable Component hint, @Nullable ItemStack icon, Runnable action) {
        public static Command of(Component label, Runnable action) {
            return new Command(label, null, null, action);
        }

        public static Command of(Component label, Component hint, Runnable action) {
            return new Command(label, hint, null, action);
        }
    }

    private record Match(int score, boolean[] flags) {
    }

    private record Entry(Command command, int score, boolean[] flags) {
    }

    private static final List<Supplier<List<Command>>> REGISTRY = new CopyOnWriteArrayList<>();
    private static final int WIDTH = 220;
    private static final int MAX_ROWS = 8;
    private static final int FIELD_HEIGHT = 16;
    private static final int GAP = 4;
    private static final int SCROLL_WIDTH = 4;

    private final List<Command> commands;
    private final List<Entry> results = new ArrayList<>();
    private final PaletteField field = new PaletteField();
    private final ResultList list = new ResultList();
    private final int rowHeight;
    private int selected;
    private int scroll;
    private int paletteWidth = WIDTH;
    private boolean opened;

    public static void register(Supplier<List<Command>> supplier) {
        if (supplier != null && !REGISTRY.contains(supplier)) REGISTRY.add(supplier);
    }

    public static boolean hasRegistered() {
        return !REGISTRY.isEmpty();
    }

    public static void unregister(Supplier<List<Command>> supplier) {
        REGISTRY.remove(supplier);
    }

    public static CommandPalette open(UiRoot root) {
        return open(root, List.of());
    }

    public static CommandPalette open(UiRoot root, List<Command> extra) {
        List<Command> all = new ArrayList<>();
        for (Supplier<List<Command>> supplier : REGISTRY) {
            List<Command> provided = supplier.get();
            if (provided != null) all.addAll(provided);
        }
        if (extra != null) all.addAll(extra);
        CommandPalette palette = new CommandPalette(all, root);
        palette.show(root);
        return palette;
    }

    private CommandPalette(List<Command> commands, UiRoot root) {
        this.commands = commands;
        boolean anyIcon = commands.stream().anyMatch(c -> c.icon() != null && !c.icon().isEmpty());
        this.rowHeight = Math.max(root.theme().rowHeight(), anyIcon ? 18 : 12);
        chrome(Chrome.POPOVER);
        padding(4);
        overflowWarnings(false);
        layout(LinearLayout.vertical(GAP).fillCross(true));
        field.hint(Component.translatable("gui.bblib.command_palette.search"));
        field.background(false);
        field.commitOnFocusLoss(false);
        field.responder(text -> refresh());
        add(field, LayoutData.create().height(FIELD_HEIGHT));
        add(list, LayoutData.create().height(rowHeight));
        refresh();
    }

    public boolean isOpen() {
        return opened;
    }

    public void close() {
        UiRoot root = root();
        if (opened && root != null) root.removeLayer(this);
    }

    private void show(UiRoot root) {
        Rect screen = root.screenRectLocal().offset(-root.contentOriginX(), -root.contentOriginY());
        paletteWidth = Math.min(WIDTH, Math.max(80, screen.w() - 16));
        refresh();
        int x = screen.x() + (screen.w() - paletteWidth) / 2;
        int y = screen.y() + screen.h() / 3;
        setPos(x, y);
        root.clampWithMargin(this, 8);
        opened = true;
        root.pushLayer(this, LayerOptions.modal().onClose(() -> opened = false));
        field.requestFocus();
    }

    private void refresh() {
        String query = field.value().strip();
        results.clear();
        for (Command command : commands) {
            Match match = match(query, command.label().getString());
            if (match != null) results.add(new Entry(command, match.score(), match.flags()));
        }
        results.sort((a, b) -> Integer.compare(b.score(), a.score()));
        selected = 0;
        scroll = 0;
        int rows = Math.max(1, Math.min(MAX_ROWS, results.size()));
        int listHeight = rows * rowHeight;
        list.layout(LayoutData.create().height(listHeight));
        int total = chromeInset() * 2 + padding().vertical() + FIELD_HEIGHT + GAP + listHeight;
        setSize(paletteWidth, total);
    }

    private void move(int delta) {
        if (results.isEmpty()) return;
        selected = Math.floorMod(selected + delta, results.size());
        reveal();
    }

    private void moveTo(int index) {
        if (results.isEmpty()) return;
        selected = Math.max(0, Math.min(results.size() - 1, index));
        reveal();
    }

    private void reveal() {
        if (selected < scroll) {
            scroll = selected;
        } else if (selected >= scroll + MAX_ROWS) {
            scroll = selected - MAX_ROWS + 1;
        }
        scroll = Math.max(0, Math.min(scroll, Math.max(0, results.size() - MAX_ROWS)));
    }

    private void run(int index) {
        if (index < 0 || index >= results.size()) return;
        Command command = results.get(index).command();
        close();
        UiSounds.click();
        command.action().run();
    }

    private static boolean wordStart(String text, int index) {
        return index == 0 || !Character.isLetterOrDigit(text.charAt(index - 1));
    }

    private static String lower(String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) chars[i] = Character.toLowerCase(chars[i]);
        return new String(chars);
    }

    @Nullable
    private static Match match(String query, String text) {
        if (query.isEmpty()) return new Match(0, new boolean[text.length()]);
        String q = lower(query);
        String t = lower(text);
        int at = t.indexOf(q);
        if (at >= 0) {
            boolean[] flags = new boolean[text.length()];
            for (int i = 0; i < q.length(); i++) flags[at + i] = true;
            int score = at == 0 ? 1000 : wordStart(t, at) ? 800 : 600 - Math.min(at, 100);
            score -= Math.min(t.length() - q.length(), 100) / 4;
            return new Match(score, flags);
        }
        String compact = q.replace(" ", "");
        if (compact.isEmpty()) return new Match(0, new boolean[text.length()]);
        boolean[] flags = new boolean[text.length()];
        int pos = 0;
        int previous = -2;
        int score = 300;
        for (int i = 0; i < compact.length(); i++) {
            int found = t.indexOf(compact.charAt(i), pos);
            if (found < 0) return null;
            flags[found] = true;
            if (found == previous + 1) score += 6;
            if (wordStart(t, found)) score += 10;
            score -= Math.min(found - pos, 10);
            previous = found;
            pos = found + 1;
        }
        return new Match(score, flags);
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        field.requestFocus();
        return true;
    }

    private final class PaletteField extends TextField {
        @Override
        protected void paint(UiGraphics g) {
            Painter.surface(g, localRect(), SurfaceKind.COMMAND_INPUT, SurfaceState.of(true, false, false, false, isFocused()));
            super.paint(g);
        }

        @Override
        protected boolean onKeyPressed(int key, int scanCode, int modifiers) {
            if (key == InputConstants.KEY_DOWN) {
                move(1);
                return true;
            }
            if (key == InputConstants.KEY_UP) {
                move(-1);
                return true;
            }
            if (key == InputConstants.KEY_PAGEDOWN) {
                moveTo(selected + MAX_ROWS);
                return true;
            }
            if (key == InputConstants.KEY_PAGEUP) {
                moveTo(selected - MAX_ROWS);
                return true;
            }
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                run(selected);
                return true;
            }
            if (key == InputConstants.KEY_ESCAPE) {
                close();
                return true;
            }
            return super.onKeyPressed(key, scanCode, modifiers);
        }
    }

    private final class ResultList extends Widget {
        private double lastMouseX = Double.NaN;
        private double lastMouseY = Double.NaN;

        private int rowAt(double ly) {
            int index = scroll + (int) Math.floor(ly / rowHeight);
            return ly >= 0 && index >= 0 && index < results.size() && index < scroll + MAX_ROWS ? index : -1;
        }

        @Override
        protected void paint(UiGraphics g) {
            Rect r = localRect();
            if (results.isEmpty()) {
                g.centeredText(Component.translatable("gui.bblib.command_palette.no_results"), r.centerX(), TextUtil.centerY(rowHeight),
                        g.color(ColorToken.TEXT_DIM));
                return;
            }
            boolean scrollable = results.size() > MAX_ROWS;
            int rowWidth = r.w() - (scrollable ? SCROLL_WIDTH + 1 : 0);
            int end = Math.min(results.size(), scroll + MAX_ROWS);
            int normal = g.color(ColorToken.TEXT);
            int accent = g.color(ColorToken.ACCENT);
            for (int i = scroll; i < end; i++) {
                Entry entry = results.get(i);
                Rect row = new Rect(0, (i - scroll) * rowHeight, rowWidth, rowHeight);
                if (i == selected) Painter.selectionTint(g, row);
                paintRow(g, entry, row, normal, accent);
            }
            if (scrollable) {
                Rect track = new Rect(r.right() - SCROLL_WIDTH, 0, SCROLL_WIDTH, r.h());
                float position = (float) scroll / (results.size() - MAX_ROWS);
                float fraction = (float) MAX_ROWS / results.size();
                Painter.scrollbar(g, track, position, fraction, Axis.VERTICAL, false);
            }
        }

        private void paintRow(UiGraphics g, Entry entry, Rect row, int normal, int accent) {
            Command command = entry.command();
            int textX = row.x() + 4;
            int textY = row.y() + TextUtil.centerY(row.h());
            ItemStack icon = command.icon();
            if (icon != null && !icon.isEmpty()) {
                g.item(icon, row.x() + 2, row.y() + (row.h() - 16) / 2);
                textX = row.x() + 22;
            }
            int right = row.right() - 4;
            Component hint = command.hint();
            if (hint != null) {
                int hintWidth = g.textWidth(hint);
                int kbdW = hintWidth + 8;
                int kbdH = Math.min(row.h() - 2, 11);
                Rect kbd = new Rect(row.right() - kbdW - 3, row.y() + (row.h() - kbdH) / 2, kbdW, kbdH);
                var style = Painter.surface(g, kbd, SurfaceKind.KBD);
                g.text(hint, kbd.x() + 4, kbd.y() + TextUtil.centerY(kbd.h()), style.textOr(g.color(ColorToken.TEXT_DIM)), false);
                right = kbd.x() - 4;
            }
            drawLabel(g, command.label().getString(), entry.flags(), textX, textY, row, right, normal, accent);
        }

        private void drawLabel(UiGraphics g, String text, boolean[] flags, int x, int y, Rect row, int right, int normal, int accent) {
            g.pushScissor(new Rect(x, row.y(), Math.max(0, right - x), row.h()));
            int cursor = x;
            int start = 0;
            while (start < text.length()) {
                boolean hit = start < flags.length && flags[start];
                int stop = start + 1;
                while (stop < text.length() && (stop < flags.length && flags[stop]) == hit) stop++;
                String run = text.substring(start, stop);
                g.text(run, cursor, y, hit ? accent : normal, false);
                cursor += g.textWidth(run);
                start = stop;
            }
            g.popScissor();
        }

        @Override
        protected void onMouseMoved(double lx, double ly) {
            if (lx == lastMouseX && ly == lastMouseY) return;
            lastMouseX = lx;
            lastMouseY = ly;
            int index = rowAt(ly);
            if (index >= 0) selected = index;
        }

        @Override
        protected void onMouseExit() {
            lastMouseX = Double.NaN;
            lastMouseY = Double.NaN;
        }

        @Override
        protected boolean onMouseClicked(double lx, double ly, int button) {
            if (button != 0) return false;
            int index = rowAt(ly);
            if (index < 0) return true;
            run(index);
            return true;
        }

        @Override
        protected boolean onMouseScrolled(double lx, double ly, double scrollX, double scrollY) {
            if (results.size() <= MAX_ROWS) return false;
            int max = results.size() - MAX_ROWS;
            scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY)));
            return true;
        }
    }
}
