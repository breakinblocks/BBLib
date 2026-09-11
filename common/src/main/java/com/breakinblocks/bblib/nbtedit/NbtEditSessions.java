package com.breakinblocks.bblib.nbtedit;

import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

public final class NbtEditSessions {
    private record Session(CompoundTag info, BooleanSupplier targetValid) {
    }

    private static final Map<UUID, Session> OPEN = new ConcurrentHashMap<>();

    private NbtEditSessions() {
    }

    public static void put(UUID player, CompoundTag info) {
        put(player, info, () -> true);
    }

    public static void put(UUID player, CompoundTag info, BooleanSupplier targetValid) {
        OPEN.put(player, new Session(info.copy(), targetValid));
    }

    @Nullable
    public static CompoundTag get(UUID player) {
        Session session = OPEN.get(player);
        return session == null ? null : session.info().copy();
    }

    /** Consume a matching response once, rejecting targets replaced while the editor was open. */
    public static boolean consume(UUID player, CompoundTag info) {
        Session session = OPEN.get(player);
        if (session == null || !session.info().equals(info) || !OPEN.remove(player, session)) return false;
        return session.targetValid().getAsBoolean();
    }

    public static void clear(UUID player) {
        OPEN.remove(player);
    }

    public static void clearAll() {
        OPEN.clear();
    }
}
