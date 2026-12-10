package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Validator;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class IdField extends Panel {
    public static final int BROWSE_WIDTH = 16;

    private final TextField field;
    private final Button browse;
    private final Component pickerTitle;
    private final Supplier<List<RegistryPicker.Entry>> entries;
    @Nullable
    private Set<ResourceLocation> known;
    private boolean required;
    @Nullable
    private Validator<String> extra;
    @Nullable
    private Consumer<ResourceLocation> onPick;

    public IdField(Component pickerTitle, Supplier<List<RegistryPicker.Entry>> entries) {
        this.pickerTitle = pickerTitle;
        this.entries = entries;
        layout(LinearLayout.horizontal(2).fillCross(true));
        field = new TextField().maxLength(256);
        field.validation(this::check);
        browse = new Button(Component.literal("..."), this::browse).tooltip(Component.translatable("gui.bblib.picker.browse"));
        add(field, LayoutData.weighted(1));
        add(browse, LayoutData.create().width(BROWSE_WIDTH));
    }

    public static IdField items() {
        return new IdField(Component.translatable("gui.bblib.picker.items"), RegistryPicker::items);
    }

    public static IdField blocks() {
        return new IdField(Component.translatable("gui.bblib.picker.blocks"), RegistryPicker::blocks);
    }

    public static IdField entities() {
        return new IdField(Component.translatable("gui.bblib.picker.entities"), RegistryPicker::entities);
    }

    public static IdField effects() {
        return new IdField(Component.translatable("gui.bblib.picker.effects"), RegistryPicker::effects);
    }

    public static IdField sounds() {
        return new IdField(Component.translatable("gui.bblib.picker.sounds"), RegistryPicker::sounds);
    }

    public static IdField enchantments() {
        return new IdField(Component.translatable("gui.bblib.picker.enchantments"), RegistryPicker::enchantments);
    }

    public IdField required(boolean required) {
        this.required = required;
        return this;
    }

    public IdField validation(@Nullable Validator<String> validator) {
        this.extra = validator;
        return this;
    }

    public IdField onPick(@Nullable Consumer<ResourceLocation> action) {
        this.onPick = action;
        return this;
    }

    public TextField field() {
        return field;
    }

    public Button browseButton() {
        return browse;
    }

    public String value() {
        return field.value();
    }

    public void setValue(@Nullable String id) {
        field.setValue(id == null ? "" : id);
    }

    @Nullable
    public ResourceLocation parsedId() {
        String text = field.value().strip();
        return text.isEmpty() ? null : ResourceLocation.tryParse(text);
    }

    public boolean isKnown(ResourceLocation id) {
        if (known == null) {
            Set<ResourceLocation> ids = new HashSet<>();
            for (RegistryPicker.Entry entry : entries.get()) ids.add(entry.id());
            known = ids;
        }
        return known.contains(id);
    }

    public void browse() {
        UiRoot root = root();
        if (root == null) return;
        RegistryPicker.open(root, pickerTitle, entries.get(), parsedId(), picked -> {
            field.setValue(picked.toString());
            field.markDirty();
            field.commit();
            if (onPick != null) onPick.accept(picked);
        });
    }

    @Nullable
    private Component check(String value) {
        String text = value.strip();
        if (text.isEmpty()) {
            if (required) return Component.translatable("bblib.validation.required");
        } else {
            ResourceLocation id = ResourceLocation.tryParse(text);
            if (id == null || !isKnown(id)) return Component.translatable("bblib.validation.unknown_id", text);
        }
        return Validator.check(extra, value);
    }
}
