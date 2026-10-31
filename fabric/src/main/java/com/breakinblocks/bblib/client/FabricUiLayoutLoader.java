package com.breakinblocks.bblib.client;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.ui.doc.UiLayoutLoader;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class FabricUiLayoutLoader implements IdentifiableResourceReloadListener {
    private final UiLayoutLoader delegate = new UiLayoutLoader();
    public ResourceLocation getFabricId() { return BBLib.id("ui_layouts"); }
    public CompletableFuture<Void> reload(PreparableReloadListener.PreparationBarrier barrier, ResourceManager resources,
            ProfilerFiller preparationProfiler, ProfilerFiller reloadProfiler, Executor background, Executor game) {
        return delegate.reload(barrier, resources, preparationProfiler, reloadProfiler, background, game);
    }
}
