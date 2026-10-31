package com.breakinblocks.bblib.examples;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.EditSession;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.screen.BBScreen;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.Confirm;
import com.breakinblocks.bblib.ui.widget.KeyValueRows;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.ListView;
import com.breakinblocks.bblib.ui.widget.MenuItem;
import com.breakinblocks.bblib.ui.widget.SearchBox;
import com.breakinblocks.bblib.ui.widget.TextField;
import com.breakinblocks.bblib.ui.widget.TextOverlay;
import com.breakinblocks.bblib.ui.widget.Toasts;
import com.breakinblocks.bblib.ui.widget.Window;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.ToIntFunction;

public class WaypointScreen extends BBScreen {
    public record Waypoint(String name, BlockPos pos, int color) {
    }

    private final List<Waypoint> waypoints;
    private String query = "";
    @Nullable
    private Waypoint selected;
    private ListView<Waypoint> list;
    private Button renameButton;

    public WaypointScreen(List<Waypoint> waypoints) {
        super(Component.literal("Waypoints"));
        this.waypoints = waypoints;
    }

    @Override
    protected void build(UiRoot root) {
        Window window = new Window(getTitle()).resizable(280, 160, 560, 360);
        window.setBounds(new Rect(0, 0, 320, 200));
        window.layout(LinearLayout.horizontal(6));
        window.add(buildListColumn(), LayoutData.weighted(1).fill(true));
        window.add(buildDetail(), LayoutData.create().width(120).fill(true));
        openCentered(window);
    }

    private Panel buildListColumn() {
        list = new ListView<>(() -> waypoints, this::renderRow)
                .rowHeight(20)
                .filter(w -> w.name().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
                .emptyText(Component.literal("No waypoints"))
                .onSelect(w -> selected = w)
                .onDoubleClick((w, button) -> rename(w))
                .onClick((w, button) -> {
                    if (button == 1) openContextMenu(w);
                });
        if (selected != null) list.selectItem(selected);
        SearchBox search = new SearchBox().onSearch(text -> {
            query = text;
            list.invalidateFilter();
        });
        search.setValue(query);
        Panel column = new Panel().layout(LinearLayout.vertical(4).fillCross(true));
        column.add(search, LayoutData.create().height(14));
        column.add(list, LayoutData.weighted(1));
        return column;
    }

    private Panel buildDetail() {
        Panel detail = new Panel().chrome(Panel.Chrome.INSET).padding(4).layout(LinearLayout.vertical(4).fillCross(true));
        detail.add(new Label(() -> Component.literal(selected == null ? "Nothing selected" : selected.name())).title());
        detail.add(new KeyValueRows().rowHeight(11)
                .row(Component.literal("X"), () -> coordinate(BlockPos::getX))
                .row(Component.literal("Y"), () -> coordinate(BlockPos::getY))
                .row(Component.literal("Z"), () -> coordinate(BlockPos::getZ)));
        renameButton = new Button(Component.literal("Rename"), () -> rename(selected)).enabledWhen(() -> selected != null);
        Button delete = new Button(Component.literal("Delete"), this::confirmDelete).enabledWhen(() -> selected != null);
        detail.add(renameButton, LayoutData.create().height(14));
        detail.add(delete, LayoutData.create().height(14));
        return detail;
    }

    private Component coordinate(ToIntFunction<BlockPos> axis) {
        return Component.literal(selected == null ? "-" : Integer.toString(axis.applyAsInt(selected.pos())));
    }

    private void renderRow(UiGraphics g, Waypoint w, int index, Rect row, boolean hovered, boolean isSelected) {
        g.box(new Rect(row.x() + 4, row.y() + 5, 10, 10), 0xFF000000 | w.color(), g.color(ColorToken.BORDER_OUT));
        g.text(Component.literal(w.name()), row.x() + 18, row.y() + 2, g.color(isSelected ? ColorToken.ACCENT : ColorToken.TEXT));
        g.text(Component.literal(w.pos().toShortString()), row.x() + 18, row.y() + 11, g.color(ColorToken.TEXT_DIM));
    }

    private void openContextMenu(Waypoint w) {
        root.openContextMenu(List.of(
                MenuItem.title(Component.literal(w.name())),
                MenuItem.of(Component.literal("Rename"), () -> rename(w)),
                MenuItem.separator(),
                MenuItem.of(Component.literal("Delete"), () -> delete(w)).confirm(Component.literal("Delete " + w.name() + "?"))));
    }

    private void rename(@Nullable Waypoint w) {
        if (w == null) return;
        TextField field = new TextField().maxLength(32).validation(s -> {
            String name = s.strip();
            if (name.isEmpty()) return Component.literal("Enter a name");
            boolean taken = waypoints.stream().anyMatch(other -> other != w && other.name().equalsIgnoreCase(name));
            return taken ? Component.literal("That name is already used") : null;
        });
        TextOverlay overlay = new TextOverlay(Component.literal("Rename waypoint"), field, w.name());
        overlay.onAccept(text -> {
            Waypoint renamed = new Waypoint(text.strip(), w.pos(), w.color());
            waypoints.set(waypoints.indexOf(w), renamed);
            list.invalidateFilter();
            list.selectItem(renamed);
            selected = renamed;
        });
        overlay.open(root, renameButton, 0, renameButton.height(), EditSession.of(accepted -> {
        }));
    }

    private void confirmDelete() {
        Waypoint w = selected;
        if (w == null) return;
        Confirm.ask(root, Component.literal("Delete waypoint"), Component.literal("Delete " + w.name() + "? This cannot be undone."),
                () -> delete(w));
    }

    private void delete(Waypoint w) {
        waypoints.remove(w);
        list.invalidateFilter();
        list.clearSelection();
        selected = null;
        Toasts.info(Component.literal("Waypoint deleted"), Component.literal(w.name()));
    }
}
