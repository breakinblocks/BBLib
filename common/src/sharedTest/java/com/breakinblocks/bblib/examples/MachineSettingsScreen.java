package com.breakinblocks.bblib.examples;

import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Insets;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.screen.FormScreen;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.breakinblocks.bblib.ui.widget.Checkbox;
import com.breakinblocks.bblib.ui.widget.Dropdown;
import com.breakinblocks.bblib.ui.widget.FormWindow;
import com.breakinblocks.bblib.ui.widget.IntField;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.Slider;
import com.breakinblocks.bblib.ui.widget.TextField;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MachineSettingsScreen extends FormScreen {
    private final MachineSettings target;
    private final MachineSettings draft;
    private final Set<String> takenLabels;

    public MachineSettingsScreen(@Nullable Screen parent, MachineSettings target, Set<String> takenLabels) {
        super(Component.literal("Machine Settings"), parent);
        this.target = target;
        this.draft = target.copy();
        this.takenLabels = takenLabels;
    }

    @Override
    protected Rect formBounds() {
        int w = Math.min(width - 20, 260);
        int h = Math.min(height - 20, 220);
        return new Rect((width - w) / 2, (height - h) / 2, w, h);
    }

    @Override
    protected void buildForm(FormWindow form) {
        form.mainInset(Insets.all(6));

        section(form, "General");
        TextField label = new TextField().maxLength(32).validation(s -> {
            if (s.isBlank()) return Component.literal("Enter a label");
            if (!s.equals(target.label) && takenLabels.contains(s)) return Component.literal("That label is taken");
            return null;
        });
        label.setValue(draft.label);
        label.responder(s -> draft.label = s.strip());
        row(form, "Label", label);

        IntField radius = new IntField().range(1, 32);
        radius.setValue(draft.radius);
        radius.onValue(v -> draft.radius = v);
        row(form, "Radius", radius);

        section(form, "Working height");
        IntField minY = new IntField().range(-64, 320);
        minY.setValue(draft.minY);
        minY.onValue(v -> draft.minY = v);
        row(form, "Lowest Y", minY);

        IntField maxY = new IntField().range(-64, 320);
        maxY.setValue(draft.maxY);
        maxY.onValue(v -> draft.maxY = v);
        maxY.validation(s -> maxY.intValue() >= minY.intValue() ? null : Component.literal("Highest Y is below lowest Y"));
        row(form, "Highest Y", maxY);

        section(form, "Behavior");
        Dropdown<MachineSettings.RedstoneMode> redstone = new Dropdown<>(List.of(MachineSettings.RedstoneMode.values()),
                mode -> Component.literal(TextUtil.prettify(mode.name().toLowerCase(Locale.ROOT))))
                .bind(() -> draft.redstone, mode -> draft.redstone = mode);
        row(form, "Redstone", redstone);
        row(form, "Effects", new Checkbox(Component.literal("Show particles"), draft.particles, v -> draft.particles = v));
        row(form, "Volume", new Slider(0, 1).bind(() -> draft.volume, v -> draft.volume = v).step(0.05)
                .formatter(v -> Component.literal(Math.round(v * 100) + "%")));

        form.validWhen(() -> draft.redstone != MachineSettings.RedstoneMode.PULSE || draft.radius <= 16,
                Component.literal("Pulse mode supports a radius of 16 or less"));
    }

    private static void section(FormWindow form, String title) {
        form.main().add(new Label(Component.literal(title)).header(true), LayoutData.filled().height(14).margin(new Insets(0, 6, 0, 2)));
    }

    private static void row(FormWindow form, String label, Widget control) {
        Panel row = new Panel().layout(LinearLayout.horizontal(6).crossAlign(Align.CENTER));
        row.add(new Label(Component.literal(label)).dim(), LayoutData.create().width(70));
        row.add(control, LayoutData.weighted(1).height(14));
        form.main().add(row, LayoutData.filled().height(18));
    }

    @Override
    protected void onAccept() {
        target.apply(draft);
        super.onAccept();
    }
}
