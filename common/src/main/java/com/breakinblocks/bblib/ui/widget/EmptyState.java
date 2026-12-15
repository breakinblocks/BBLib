package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class EmptyState extends Panel {
    private static final int DEFAULT_WIDTH = 160;
    private static final int PAD = 8;
    private static final int GAP = 4;

    @Nullable
    private ResourceLocation icon;
    @Nullable
    private ItemStack itemIcon;
    private int iconSize = 16;
    @Nullable
    private Component title;
    @Nullable
    private Component description;
    @Nullable
    private Component actionLabel;
    @Nullable
    private Runnable action;

    public EmptyState() {
        layout(LinearLayout.vertical(GAP).crossAlign(Align.CENTER));
        padding(PAD);
    }

    public EmptyState(Component title) {
        this();
        this.title = title;
        rebuild();
    }

    public EmptyState icon(@Nullable ResourceLocation icon) {
        this.icon = icon;
        this.itemIcon = null;
        rebuild();
        return this;
    }

    public EmptyState itemIcon(@Nullable ItemStack stack) {
        this.itemIcon = stack;
        this.icon = null;
        rebuild();
        return this;
    }

    public EmptyState iconSize(int size) {
        this.iconSize = Math.max(4, size);
        rebuild();
        return this;
    }

    public EmptyState title(@Nullable Component title) {
        this.title = title;
        rebuild();
        return this;
    }

    public EmptyState description(@Nullable Component description) {
        this.description = description;
        rebuild();
        return this;
    }

    public EmptyState action(@Nullable Component label, @Nullable Runnable action) {
        this.actionLabel = label;
        this.action = action;
        rebuild();
        return this;
    }

    private void rebuild() {
        clear();
        if (icon != null) {
            add(new Icon(icon).iconSize(iconSize).colorToken(ColorToken.TEXT_DIM).preferredSize(iconSize, iconSize));
        } else if (itemIcon != null) {
            add(new ItemView(itemIcon).decorations(false));
        }
        if (title != null) {
            add(new Label(title).title().centered().layout(LayoutData.filled()));
        }
        if (description != null) {
            add(new TextBlock(description).colorToken(ColorToken.TEXT_DIM).align(Align.CENTER).layout(LayoutData.filled()));
        }
        if (actionLabel != null) {
            Button button = new Button(actionLabel, action == null ? () -> {} : action);
            add(button.primary());
        }
        requestLayout();
    }

    @Override
    protected Size measure() {
        int w = width() > 0 ? width() : DEFAULT_WIDTH;
        int inner = Math.max(1, w - PAD * 2);
        int h = PAD * 2;
        int count = 0;
        for (var child : children()) {
            if (!child.isVisible()) continue;
            int along = child.measureAlong(Axis.VERTICAL, inner);
            h += along > 0 ? along : child.preferredSize().h();
            count++;
        }
        if (count > 1) h += GAP * (count - 1);
        return new Size(w, height() > 0 ? height() : h);
    }
}
