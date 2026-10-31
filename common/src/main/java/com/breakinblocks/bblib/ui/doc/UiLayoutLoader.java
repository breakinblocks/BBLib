package com.breakinblocks.bblib.ui.doc;

import com.google.gson.JsonElement;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.Map;

public final class UiLayoutLoader extends SimpleJsonResourceReloadListener<JsonElement> {
    public UiLayoutLoader() {
        super(ExtraCodecs.JSON, FileToIdConverter.json(UiLayouts.FOLDER));
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> map, ResourceManager resourceManager, ProfilerFiller profiler) {
        UiLayouts.setResources(map);
    }
}
