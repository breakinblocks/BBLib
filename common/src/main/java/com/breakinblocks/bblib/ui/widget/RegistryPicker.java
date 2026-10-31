package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.geom.Insets;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.util.SearchTerms;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

public final class RegistryPicker {
    public static final int ROW_HEIGHT = 20;
    public static final int VISIBLE_ROWS = 8;
    public static final int WIDTH = 260;

    public record Entry(ResourceLocation id, Component name, @Nullable ItemStack icon, Predicate<ResourceLocation> tags) {
        public Entry(ResourceLocation id, Component name, @Nullable ItemStack icon) {
            this(id, name, icon, tag -> false);
        }

        public boolean matches(SearchTerms terms) {
            return terms.isEmpty() || terms.match(id, name.getString() + " " + id.getPath(), tags);
        }
    }

    private RegistryPicker() {
    }

    public static <T> List<Entry> entries(Registry<T> registry, Function<T, Component> name, Function<T, @Nullable ItemStack> icon) {
        List<Entry> out = new ArrayList<>();
        for (T value : registry) {
            ResourceLocation id = registry.getKey(value);
            if (id != null) out.add(new Entry(id, name.apply(value), icon.apply(value)));
        }
        out.sort(Comparator.comparing(entry -> entry.id().toString()));
        return out;
    }

    public static List<Entry> items() {
        List<Entry> out = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            ItemStack stack = new ItemStack(item);
            out.add(new Entry(id, item.getDescription(), stack, tag -> stack.is(TagKey.create(Registries.ITEM, tag))));
        }
        out.sort(Comparator.comparing(entry -> entry.id().toString()));
        return out;
    }

    public static List<Entry> blocks() {
        return entries(BuiltInRegistries.BLOCK, block -> block.getName(), block -> {
            ItemStack stack = new ItemStack(block.asItem());
            return stack.isEmpty() ? null : stack;
        });
    }

    public static List<Entry> entities() {
        return entries(BuiltInRegistries.ENTITY_TYPE, type -> type.getDescription(), type -> {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "_spawn_egg"))
                    .map(ItemStack::new).orElse(null);
        });
    }

    public static List<Entry> effects() {
        return entries(BuiltInRegistries.MOB_EFFECT, effect -> effect.getDisplayName(), effect -> null);
    }

    public static List<Entry> sounds() {
        return entries(BuiltInRegistries.SOUND_EVENT, sound -> Component.literal(String.valueOf(BuiltInRegistries.SOUND_EVENT.getKey(sound))), sound -> null);
    }

    public static List<Entry> enchantments() {
        var level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        return level.registryAccess().registry(Registries.ENCHANTMENT)
                .map(registry -> entries(registry, enchantment -> enchantment.description(), enchantment -> book))
                .orElse(List.of());
    }

    public static DialogWindow open(UiRoot root, Component title, List<Entry> entries, @Nullable ResourceLocation initial,
                                    Consumer<ResourceLocation> onPick) {
        DialogWindow dialog = new DialogWindow(title).width(WIDTH);
        SearchTerms[] terms = {SearchTerms.EMPTY};
        ListView<Entry> list = new ListView<>(() -> entries, RegistryPicker::renderRow).rowHeight(ROW_HEIGHT)
                .filter(entry -> entry.matches(terms[0]))
                .emptyText(Component.translatable("gui.bblib.picker.none"))
                .rowTooltip(entry -> List.of(entry.name(), Component.literal(entry.id().toString())));
        list.onDoubleClick((entry, button) -> {
            list.selectItem(entry);
            dialog.accept();
        });
        SearchBox search = new SearchBox().onSearch(text -> {
            terms[0] = SearchTerms.parse(text);
            list.invalidateFilter();
        });
        dialog.main().add(search, LayoutData.filled().height(14).margin(new Insets(0, 0, 0, 4)));
        dialog.main().add(list, LayoutData.filled().height(VISIBLE_ROWS * ROW_HEIGHT + 2));
        if (initial != null) {
            for (Entry entry : entries) {
                if (entry.id().equals(initial)) {
                    list.selectItem(entry);
                    break;
                }
            }
        }
        dialog.validWhen(() -> list.selectedItem() != null);
        dialog.onAccept(() -> {
            Entry selected = list.selectedItem();
            if (selected != null) onPick.accept(selected.id());
        });
        return dialog.open(root);
    }

    private static void renderRow(UiGraphics g, Entry entry, int index, Rect row, boolean hovered, boolean selected) {
        int textX = row.x() + 4;
        if (entry.icon() != null && !entry.icon().isEmpty()) {
            g.item(entry.icon(), row.x() + 2, row.y() + (row.h() - 16) / 2);
            textX = row.x() + 22;
        }
        g.text(entry.name(), textX, row.y() + 2, g.color(selected ? ColorToken.ACCENT : ColorToken.TEXT));
        g.text(Component.literal(entry.id().toString()), textX, row.y() + 11, g.color(ColorToken.TEXT_DIM));
    }
}
