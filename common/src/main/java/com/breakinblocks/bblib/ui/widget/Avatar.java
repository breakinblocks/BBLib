package com.breakinblocks.bblib.ui.widget;

import com.breakinblocks.bblib.ui.color.ColorToken;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.geom.Size;
import com.breakinblocks.bblib.ui.render.Painter;
import com.breakinblocks.bblib.ui.render.UiGraphics;
import com.breakinblocks.bblib.ui.style.SurfaceKind;
import com.breakinblocks.bblib.ui.style.SurfaceStyle;
import com.breakinblocks.bblib.ui.util.TextUtil;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;

public class Avatar extends Widget {
    @Nullable
    private GameProfile profile;
    @Nullable
    private Supplier<PlayerSkin> skin;
    @Nullable
    private String initials;
    private int size = 16;

    public Avatar() {
    }

    public Avatar(GameProfile profile) {
        profile(profile);
    }

    public Avatar(UUID id) {
        uuid(id);
    }

    public Avatar(String name) {
        name(name);
    }

    public Avatar(ResolvableProfile profile) {
        resolvable(profile);
    }

    public Avatar profile(@Nullable GameProfile profile) {
        this.profile = profile;
        this.skin = null;
        return this;
    }

    public Avatar uuid(UUID id) {
        return profile(new GameProfile(id, ""));
    }

    public Avatar name(@Nullable String name) {
        if (name == null || name.isBlank()) return profile(null);
        String trimmed = name.strip();
        return profile(new GameProfile(UUIDUtil.createOfflinePlayerUUID(trimmed), trimmed));
    }

    public Avatar resolvable(ResolvableProfile resolvable) {
        return profile(resolvable.gameProfile());
    }

    public Avatar initials(@Nullable String initials) {
        this.initials = initials;
        return this;
    }

    public Avatar avatarSize(int size) {
        this.size = Math.max(4, size);
        return this;
    }

    public int avatarSize() {
        return size;
    }

    private PlayerSkin currentSkin() {
        if (profile == null) return DefaultPlayerSkin.get(new UUID(0L, 0L));
        if (skin == null) {
            Minecraft minecraft = Minecraft.getInstance();
            GameProfile target = profile;
            skin = minecraft == null ? () -> DefaultPlayerSkin.get(target) : minecraft.getSkinManager().lookupInsecure(target);
        }
        return skin.get();
    }

    private String displayInitials() {
        if (initials != null && !initials.isEmpty()) return initials;
        if (profile != null && !profile.getName().isEmpty()) {
            return profile.getName().substring(0, 1).toUpperCase(Locale.ROOT);
        }
        return "";
    }

    @Override
    protected Size measure() {
        return new Size(width() > 0 ? width() : size, height() > 0 ? height() : size);
    }

    @Override
    protected void paint(UiGraphics g) {
        Rect r = localRect();
        int side = Math.min(r.w(), r.h());
        Rect frame = new Rect((r.w() - side) / 2, (r.h() - side) / 2, side, side);
        SurfaceStyle.Resolved style = Painter.surface(g, frame, SurfaceKind.AVATAR);
        if (profile != null && initials == null) {
            int inset = Math.max(1, style.contentInset());
            int face = side - inset * 2;
            if (face > 0) {
                PlayerFaceRenderer.draw(g.gui(), currentSkin(), frame.x() + inset, frame.y() + inset, face);
            }
            return;
        }
        String text = displayInitials();
        if (text.isEmpty()) return;
        int color = style.textOr(g.color(ColorToken.TEXT));
        g.centeredText(text, frame.centerX() + style.offsetX(), frame.y() + TextUtil.centerY(side) + style.offsetY(), color, Painter.textShadow(g, style));
    }
}
