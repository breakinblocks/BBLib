package com.breakinblocks.bblib.ui.util;

import com.breakinblocks.bblib.BBLib;

import java.util.ArrayList;
import java.util.List;

public final class ClientTasks {
    private static final List<Runnable> QUEUE = new ArrayList<>();

    private ClientTasks() {
    }

    public static void later(Runnable task) {
        synchronized (QUEUE) {
            QUEUE.add(task);
        }
    }

    public static void drain() {
        List<Runnable> tasks;
        synchronized (QUEUE) {
            if (QUEUE.isEmpty()) return;
            tasks = new ArrayList<>(QUEUE);
            QUEUE.clear();
        }
        for (Runnable task : tasks) {
            try {
                task.run();
            } catch (Exception e) {
                BBLib.LOGGER.error("Client task failed", e);
            }
        }
    }
}
