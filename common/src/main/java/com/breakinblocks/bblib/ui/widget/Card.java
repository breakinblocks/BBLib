package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.geom.Align;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class Card extends Panel {
    @Nullable
    private Component title;
    @Nullable
    private Component description;
    private final Label titleLabel;
    private final TextBlock descriptionBlock;
    private final Panel content = new Panel();
    private final Panel footer = new Panel();

    public Card() {
        this(null);
    }

    public Card(@Nullable Component title) {
        this.title = title;
        chrome(Chrome.CARD);
        padding(6);
        layout(LinearLayout.vertical(4).fillCross(true));

        titleLabel = new Label(() -> this.title == null ? Component.empty() : this.title).title();
        titleLabel.fitToWidth(true);
        titleLabel.visibleWhen(() -> this.title != null);

        descriptionBlock = new TextBlock(() -> this.description == null ? Component.empty() : this.description)
                .colorToken(ColorToken.TEXT_DIM);
        descriptionBlock.visibleWhen(() -> this.description != null);

        content.layout(LinearLayout.vertical(4));

        footer.layout(LinearLayout.horizontal(4).mainAlign(Align.END).crossAlign(Align.CENTER));
        footer.visibleWhen(() -> !footer.children().isEmpty());

        add(titleLabel);
        add(descriptionBlock);
        add(content, LayoutData.weighted(1f));
        add(footer);
    }

    public Card title(@Nullable Component title) {
        this.title = title;
        requestLayout();
        return this;
    }

    @Nullable
    public Component title() {
        return title;
    }

    public Card description(@Nullable Component description) {
        this.description = description;
        requestLayout();
        return this;
    }

    @Nullable
    public Component description() {
        return description;
    }

    public Panel content() {
        return content;
    }

    public Panel footer() {
        return footer;
    }
}
