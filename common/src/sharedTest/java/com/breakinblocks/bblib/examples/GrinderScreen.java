package com.breakinblocks.bblib.examples;

import com.breakinblocks.bblib.net.BBNetworking;
import com.breakinblocks.bblib.ui.core.EditSession;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.screen.BBContainerScreen;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.CycleButton;
import com.breakinblocks.bblib.ui.widget.FluidGauge;
import com.breakinblocks.bblib.ui.widget.ProgressBar;
import com.breakinblocks.bblib.ui.widget.SlotDecor;
import com.breakinblocks.bblib.ui.widget.StatBar;
import com.breakinblocks.bblib.ui.widget.TextField;
import com.breakinblocks.bblib.ui.widget.TextOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.Locale;

public class GrinderScreen extends BBContainerScreen<GrinderMenu> {
    private Button renameButton;

    public GrinderScreen(GrinderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 186);
    }

    @Override
    protected void build(UiRoot root) {
        installWindowBackground();

        root.add(new SlotDecor(44, 35, 1, 1));
        root.add(new SlotDecor(116, 35, 1, 1));
        root.add(SlotDecor.playerInventory(8, 104));
        root.add(SlotDecor.hotbar(8, 162));

        root.add(new ProgressBar(new Rect(66, 39, 44, 10), menu::progress)
                .blockedWhen(() -> !menu.isRunning())
                .tooltip(() -> List.of(Component.literal(Math.round(menu.progress() * 100) + "%"))));
        root.add(new FluidGauge(new Rect(152, 18, 16, 52), menu::lubricant, GrinderMenu.TANK_CAPACITY));

        root.add(new Button(Component.empty(), () -> sendButton(GrinderMenu.TOGGLE))
                .label(() -> Component.literal(menu.isRunning() ? "Stop" : "Start"))
                .bounds(8, 58, 40, 14));
        root.add(CycleButton.ofEnum(Grinder.Mode.class, m -> Component.literal(TextUtil.prettify(m.name().toLowerCase(Locale.ROOT))))
                .bind(menu::mode, m -> sendButton(GrinderMenu.MODE.id(m)))
                .bounds(52, 58, 46, 14));
        renameButton = new Button(Component.literal("Rename"), this::rename).bounds(102, 58, 46, 14);
        root.add(renameButton);

        root.add(new StatBar(menu::energyFraction, 0xFFE0B458)
                .label(() -> Component.literal(TextUtil.abbreviate(menu.energy()) + " FE"))
                .bounds(8, 78, 140, 15));
    }

    private void rename() {
        TextField field = new TextField().maxLength(GrinderMenu.MAX_NAME_LENGTH)
                .validator(s -> !s.isBlank(), Component.literal("Enter a name"));
        TextOverlay overlay = new TextOverlay(Component.literal("Rename grinder"), field, getTitle().getString());
        overlay.onAccept(name -> BBNetworking.sendAction(menu, GrinderMenu.ACTION_RENAME, 0, name.strip()));
        overlay.open(root, renameButton, 0, renameButton.height(), EditSession.of(accepted -> {
        }));
    }
}
