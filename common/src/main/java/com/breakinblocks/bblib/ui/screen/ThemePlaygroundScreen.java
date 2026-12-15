package com.breakinblocks.bblib.ui.screen;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.color.Colors;
import com.breakinblocks.bblib.ui.color.Theme;
import com.breakinblocks.bblib.ui.color.ThemeLoader;
import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.EditSession;
import com.breakinblocks.bblib.ui.core.LayoutData;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Axis;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.layout.FlowLayout;
import com.breakinblocks.bblib.ui.layout.LinearLayout;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.style.ControlSize;
import com.breakinblocks.bblib.ui.style.CornerMode;
import com.breakinblocks.bblib.ui.style.TextSize;
import com.breakinblocks.bblib.ui.util.UiSounds;
import com.breakinblocks.bblib.ui.widget.Alert;
import com.breakinblocks.bblib.ui.widget.Avatar;
import com.breakinblocks.bblib.ui.widget.Badge;
import com.breakinblocks.bblib.ui.widget.Breadcrumb;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.Card;
import com.breakinblocks.bblib.ui.widget.Checkbox;
import com.breakinblocks.bblib.ui.widget.ColorPicker;
import com.breakinblocks.bblib.ui.widget.Dropdown;
import com.breakinblocks.bblib.ui.widget.FormRows;
import com.breakinblocks.bblib.ui.widget.Kbd;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.ProgressBar;
import com.breakinblocks.bblib.ui.widget.RadioGroup;
import com.breakinblocks.bblib.ui.widget.ScrollPanel;
import com.breakinblocks.bblib.ui.widget.Separator;
import com.breakinblocks.bblib.ui.widget.Skeleton;
import com.breakinblocks.bblib.ui.widget.Slider;
import com.breakinblocks.bblib.ui.widget.Stepper;
import com.breakinblocks.bblib.ui.widget.Switch;
import com.breakinblocks.bblib.ui.widget.TabPanel;
import com.breakinblocks.bblib.ui.widget.TextField;
import com.breakinblocks.bblib.ui.widget.Toasts;
import com.breakinblocks.bblib.ui.widget.Window;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ThemePlaygroundScreen extends BBScreen {
    private static final List<ColorToken> EDITABLE = List.of(
            ColorToken.BACKGROUND, ColorToken.FOREGROUND, ColorToken.WINDOW_BG, ColorToken.PANEL_BG, ColorToken.CARD,
            ColorToken.POPOVER, ColorToken.INSET_BG, ColorToken.TITLE_BAR, ColorToken.TITLE_BAR_ACTIVE, ColorToken.TEXT,
            ColorToken.TEXT_DIM, ColorToken.TEXT_TITLE, ColorToken.PRIMARY, ColorToken.PRIMARY_FG, ColorToken.SECONDARY,
            ColorToken.SECONDARY_FG, ColorToken.MUTED, ColorToken.MUTED_FG, ColorToken.ACCENT, ColorToken.BUTTON_BG,
            ColorToken.BUTTON_HOVER, ColorToken.BORDER, ColorToken.BORDER_OUT, ColorToken.INPUT, ColorToken.RING,
            ColorToken.DESTRUCTIVE, ColorToken.POSITIVE, ColorToken.WARNING, ColorToken.INFO, ColorToken.SHADOW,
            ColorToken.HIGHLIGHT);
    private static final List<String> CORNERS = List.of("auto", "square", "chamfer", "pixel", "smooth");

    private ResourceLocation baseId;
    private Theme.Style style;
    private String corners = "auto";
    private int radius;
    private int motion;
    private boolean textShadow;
    private boolean uppercase;
    private boolean blur;
    private final Map<ColorToken, Integer> colors = new LinkedHashMap<>();
    private String saveId = "bblib:custom";
    @Nullable
    private Theme edited;
    @Nullable
    private ScrollPanel preview;
    private float progress = 0.62f;
    private boolean checkA = true;
    private boolean checkB;
    private boolean switchA = true;
    private double sliderValue = 40;

    public ThemePlaygroundScreen(@Nullable Screen parent) {
        super(Component.translatable("gui.bblib.playground.title"), parent);
        load(Themes.getDefaultId());
    }

    private void load(ResourceLocation id) {
        Theme base = Themes.find(id);
        if (base == null) base = Themes.DARK;
        baseId = base.id();
        style = base.style();
        int mode = base.metric(Theme.CORNER_MODE, -1);
        corners = mode < 0 || mode >= CornerMode.values().length ? "auto" : CornerMode.values()[mode].id();
        radius = base.radius("md");
        motion = base.motion();
        textShadow = base.textShadow();
        uppercase = base.flag(Theme.UPPERCASE_HEADERS, false);
        blur = base.blurBackground();
        colors.clear();
        changed();
    }

    private Theme base() {
        Theme base = Themes.find(baseId);
        return base != null ? base : Themes.DARK;
    }

    private Theme edited() {
        if (edited == null) {
            Theme base = base();
            Theme.Builder builder = base.derive(ResourceLocation.tryParse(saveId) != null ? ResourceLocation.parse(saveId) : BBLib.id("custom"))
                    .style(style)
                    .metric(Theme.RADIUS, radius)
                    .metric(Theme.MOTION, motion)
                    .metric(Theme.CORNER_MODE, corners.equals("auto") ? -1 : CornerMode.parse(corners, CornerMode.PIXEL).ordinal())
                    .flag(Theme.TEXT_SHADOW, textShadow)
                    .flag(Theme.UPPERCASE_HEADERS, uppercase)
                    .flag(Theme.BLUR_BACKGROUND, blur);
            colors.forEach(builder::color);
            edited = builder.build();
        }
        return edited;
    }

    private void changed() {
        edited = null;
        if (preview != null) preview.refreshThemeOverride();
    }

    @Override
    protected void build(UiRoot root) {
        Window main = new Window(getTitle()).resizable(320, 200, 900, 600);
        main.setBounds(new Rect(0, 0, Math.min(width - 16, 520), Math.min(height - 16, 300)));
        main.layout(LinearLayout.horizontal(4).fillCross(true));
        main.add(buildControls(root), LayoutData.create().width(170));
        main.add(new Separator(Axis.VERTICAL), LayoutData.create().width(3));
        preview = new ScrollPanel().layout(LinearLayout.vertical(6).fillCross(true)).padding(6);
        preview.themeOverride(theme -> edited());
        buildPreview(root, preview);
        main.add(preview, LayoutData.weighted(1));
        openCentered(main);
    }

    private Panel buildControls(UiRoot root) {
        ScrollPanel scroll = new ScrollPanel().layout(LinearLayout.vertical(0).fillCross(true)).padding(2);
        Dropdown<ResourceLocation> baseBox = new Dropdown<>(Themes::ids, id -> Component.literal(id.toString()))
                .bind(() -> baseId, this::load);
        Dropdown<Theme.Style> styleBox = new Dropdown<>(Arrays.asList(Theme.Style.values()), s -> Component.literal(s.name().toLowerCase(Locale.ROOT)))
                .bind(() -> style, s -> {
                    style = s;
                    changed();
                });
        Dropdown<String> cornerBox = new Dropdown<>(CORNERS, Component::literal).bind(() -> corners, c -> {
            corners = c;
            changed();
        });
        Slider radiusSlider = new Slider(0, 10).step(1).bind(() -> radius, v -> {
            radius = (int) Math.round(v);
            changed();
        }).formatter(v -> Component.literal(Math.round(v) + " px"));
        Slider motionSlider = new Slider(0, 400).step(10).bind(() -> motion, v -> {
            motion = (int) Math.round(v);
            changed();
        }).formatter(v -> Component.literal(Math.round(v) + " ms"));
        Checkbox shadowBox = new Checkbox(Component.translatable("gui.bblib.playground.text_shadow")).bind(() -> textShadow, v -> {
            textShadow = v;
            changed();
        });
        Checkbox upperBox = new Checkbox(Component.translatable("gui.bblib.playground.uppercase")).bind(() -> uppercase, v -> {
            uppercase = v;
            changed();
        });
        Checkbox blurBox = new Checkbox(Component.translatable("gui.bblib.playground.blur")).bind(() -> blur, v -> {
            blur = v;
            changed();
        });
        TextField idField = new TextField().hint(Component.literal("namespace:id"));
        idField.setValue(saveId);
        idField.validator(s -> ResourceLocation.tryParse(s.strip()) != null, Component.translatable("gui.bblib.playground.bad_id"));
        idField.responder(s -> {
            saveId = s.strip();
            changed();
        });
        FormRows form = new FormRows()
                .section(Component.translatable("gui.bblib.playground.base"))
                .row(Component.translatable("gui.bblib.playground.theme"), baseBox)
                .row(Component.translatable("gui.bblib.playground.style"), styleBox)
                .row(Component.translatable("gui.bblib.playground.corners"), cornerBox)
                .row(Component.translatable("gui.bblib.playground.radius"), radiusSlider)
                .row(Component.translatable("gui.bblib.playground.motion"), motionSlider)
                .full(shadowBox)
                .full(upperBox)
                .full(blurBox)
                .section(Component.translatable("gui.bblib.playground.colors"));
        for (ColorToken token : EDITABLE) {
            form.row(Component.literal(token.name().toLowerCase(Locale.ROOT)), new Swatch(root, token));
        }
        form.section(Component.translatable("gui.bblib.playground.output"))
                .row(Component.translatable("gui.bblib.playground.id"), idField)
                .buttons(new Button(Component.translatable("gui.bblib.playground.copy"), this::copyJson).controlSize(ControlSize.SM),
                        new Button(Component.translatable("gui.bblib.playground.save"), this::save).primary().controlSize(ControlSize.SM),
                        new Button(Component.translatable("gui.bblib.playground.reset"), () -> load(baseId)).ghost().controlSize(ControlSize.SM));
        scroll.add(form);
        return scroll;
    }

    private JsonObject exportJson() {
        JsonObject json = edited().toJson();
        json.addProperty("parent", baseId.toString());
        return json;
    }

    private void copyJson() {
        Minecraft.getInstance().keyboardHandler.setClipboard(new GsonBuilder().setPrettyPrinting().create().toJson(exportJson()));
        Toasts.info(Component.translatable("gui.bblib.playground.copied"), Component.literal(saveId));
    }

    private void save() {
        ResourceLocation id = ResourceLocation.tryParse(saveId);
        if (id == null) return;
        ThemeLoader.saveTheme(id, exportJson(), true);
        Toasts.info(Component.translatable("gui.bblib.playground.saved"), Component.literal(ThemeLoader.configFile().toString()));
    }

    private void buildPreview(UiRoot root, Panel preview) {
        preview.add(new Label(Component.translatable("gui.bblib.playground.preview")).textSize(TextSize.LG).colorToken(ColorToken.TEXT_TITLE));

        Panel variants = new Panel().layout(FlowLayout.create(4, 4));
        for (Button.Variant variant : Button.Variant.values()) {
            variants.add(new Button(Component.literal(variant.id()), () -> {
            }).variant(variant));
        }
        variants.add(new Button(Component.literal("disabled"), () -> {
        }).enabled(false));
        preview.add(section("gui.bblib.playground.buttons"));
        preview.add(variants);

        Panel sizes = new Panel().layout(LinearLayout.horizontal(4));
        sizes.add(new Button(Component.literal("Small"), () -> {
        }).primary().controlSize(ControlSize.SM));
        sizes.add(new Button(Component.literal("Medium"), () -> {
        }).primary().controlSize(ControlSize.MD));
        sizes.add(new Button(Component.literal("Large"), () -> {
        }).primary().controlSize(ControlSize.LG));
        sizes.add(new Button(Component.literal("+"), () -> {
        }).outline().controlSize(ControlSize.ICON));
        preview.add(sizes);

        Card card = new Card(Component.literal("Card title")).description(Component.literal("Cards group related content and actions."));
        card.content().layout(LinearLayout.vertical(4).fillCross(true));
        card.content().add(new Switch(Component.literal("Notifications")).bind(() -> switchA, v -> switchA = v));
        card.content().add(new Checkbox(Component.literal("Remember me")).bind(() -> checkA, v -> checkA = v));
        card.content().add(new TextField().hint(Component.literal("Email")), LayoutData.create().height(14));
        card.footer().add(new Button(Component.literal("Cancel"), () -> {
        }).ghost().controlSize(ControlSize.SM));
        card.footer().add(new Button(Component.literal("Continue"), () -> {
        }).primary().controlSize(ControlSize.SM));
        preview.add(section("gui.bblib.playground.cards"));
        preview.add(card);

        preview.add(section("gui.bblib.playground.inputs"));
        RadioGroup group = new RadioGroup();
        Panel radios = new Panel().layout(LinearLayout.horizontal(8));
        for (String option : List.of("Easy", "Normal", "Hard")) {
            Checkbox box = new Checkbox(Component.literal(option));
            group.add(box);
            radios.add(box);
        }
        group.select(1);
        preview.add(radios);
        preview.add(new Checkbox(Component.literal("Unchecked")).bind(() -> checkB, v -> checkB = v));
        preview.add(new Slider(0, 100).step(1).bind(() -> sliderValue, v -> sliderValue = v), LayoutData.create().height(14));
        preview.add(new ProgressBar(() -> progress), LayoutData.create().height(8));

        preview.add(section("gui.bblib.playground.tabs"));
        for (TabPanel.TabStyle tabStyle : TabPanel.TabStyle.values()) {
            TabPanel tabs = new TabPanel().tabStyle(tabStyle);
            tabs.addTab(Component.literal("Overview"), new Label(Component.literal(tabStyle.name().toLowerCase(Locale.ROOT) + " tabs")).dim());
            tabs.addTab(Component.literal("Stats"), new Label(Component.literal("Second tab")));
            tabs.addTab(Component.literal("Settings"), new Label(Component.literal("Third tab")));
            preview.add(tabs, LayoutData.create().height(40));
        }

        preview.add(section("gui.bblib.playground.feedback"));
        Panel badges = new Panel().layout(FlowLayout.create(4, 4));
        for (Badge.Variant variant : Badge.Variant.values()) {
            badges.add(new Badge(Component.literal(variant.id())).variant(variant));
        }
        preview.add(badges);
        for (Alert.Variant variant : Alert.Variant.values()) {
            preview.add(new Alert(Component.literal(variant.id() + " alert"), Component.literal("Alerts call out something the player should notice."))
                    .variant(variant));
        }
        Panel keys = new Panel().layout(LinearLayout.horizontal(3));
        keys.add(new Kbd("Ctrl"));
        keys.add(new Kbd("Shift"));
        keys.add(new Kbd("K"));
        keys.add(new Label(Component.literal("opens the command palette")).dim());
        preview.add(keys);
        preview.add(new Skeleton(3));

        preview.add(section("gui.bblib.playground.navigation"));
        preview.add(new Breadcrumb().add(Component.literal("Home"), () -> {
        }).add(Component.literal("Settings"), () -> {
        }).add(Component.literal("Theme")));
        preview.add(new Stepper(List.of(Component.literal("Base"), Component.literal("Colors"), Component.literal("Save"))).current(1));
        Panel people = new Panel().layout(LinearLayout.horizontal(4));
        var player = Minecraft.getInstance().player;
        people.add(player != null ? new Avatar(player.getGameProfile()) : new Avatar().initials("BB"));
        people.add(new Avatar().initials("AB"));
        people.add(new Label(Component.literal("Avatars")).dim());
        preview.add(people);
    }

    private static Label section(String key) {
        return new Label(Component.translatable(key)).header(true);
    }

    private final class Swatch extends Widget {
        private final UiRoot root;
        private final ColorToken token;

        Swatch(UiRoot root, ColorToken token) {
            this.root = root;
            this.token = token;
            focusable(true);
        }

        private int current() {
            Integer value = colors.get(token);
            return value != null ? value : base().color(token);
        }

        @Override
        protected Size measure() {
            return new Size(60, 10);
        }

        @Override
        protected void paint(UiGraphics g) {
            Rect r = localRect();
            Rect box = new Rect(0, 0, 14, r.h());
            Painter.inset(g, box);
            g.fill(box.inset(1), current());
            String hex = Colors.toHex(current());
            g.text(hex, 18, (r.h() - 8) / 2 + 1, colors.containsKey(token) ? g.color(ColorToken.ACCENT) : g.color(ColorToken.TEXT_DIM), false);
            if (isHovered()) Painter.hoverTint(g, r);
        }

        @Override
        public boolean mouseClicked(double lx, double ly, int button) {
            if (button == 1 && colors.remove(token) != null) {
                changed();
                return true;
            }
            if (button != 0) return false;
            UiSounds.click();
            int start = current();
            ColorPicker picker = new ColorPicker(start).allowAlpha(true).preview(color -> {
                colors.put(token, color);
                changed();
            });
            picker.open(root, EditSession.of(accepted -> {
                if (!accepted) {
                    if (start == base().color(token)) {
                        colors.remove(token);
                    } else {
                        colors.put(token, start);
                    }
                    changed();
                }
            }));
            return true;
        }
    }
}
