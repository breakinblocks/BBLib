package com.breakinblocks.bblib.net;

import net.minecraft.world.entity.player.Player;
import java.util.function.Consumer;

/** Loader-independent receiving player and main-thread executor. */
public record PayloadContext(Player player, Consumer<Runnable> executor) {
    public void enqueueWork(Runnable work) { executor.accept(work); }
}
