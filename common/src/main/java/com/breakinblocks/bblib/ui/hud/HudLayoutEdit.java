package com.breakinblocks.bblib.ui.hud;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Staged placements for one owner's HUDs, or every HUD when owner is null. */
final class HudLayoutEdit {
    @Nullable
    private final String owner;
    private final Map<ResourceLocation, HudRegistry.Placement> staged = new HashMap<>();

    HudLayoutEdit(@Nullable String owner) {
        if (owner != null) ResourceLocation.fromNamespaceAndPath(owner, "hud");
        this.owner = owner;
    }

    boolean includes(HudRegistry.Entry entry) {
        return owner == null || owner.equals(entry.key().getNamespace());
    }

    List<HudRegistry.Entry> entries() {
        return HudRegistry.entries().stream().filter(this::includes).toList();
    }

    HudRegistry.Placement placement(HudRegistry.Entry entry) {
        return staged.getOrDefault(entry.key(), entry.placement());
    }

    void stage(HudRegistry.Entry entry, HudRegistry.Placement placement) {
        if (!includes(entry)) throw new IllegalArgumentException("HUD is outside this editor's scope: " + entry.key());
        staged.put(entry.key(), placement);
    }

    void resetToDefaults() {
        staged.clear();
        for (HudRegistry.Entry entry : entries()) stage(entry, entry.defaults());
    }

    void apply() {
        for (HudRegistry.Entry entry : entries()) {
            HudRegistry.Placement placement = staged.get(entry.key());
            if (placement != null) entry.setPlacement(placement);
        }
        staged.clear();
    }
}
