package com.breakinblocks.bblib.client;

import com.breakinblocks.bblib.platform.Services;
import com.mojang.serialization.MapCodec;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionSet;

final class DevelopmentOnlyCheck implements PermissionCheck {
    static final DevelopmentOnlyCheck INSTANCE = new DevelopmentOnlyCheck();
    private static final MapCodec<DevelopmentOnlyCheck> MAP_CODEC = MapCodec.unit(INSTANCE);

    private DevelopmentOnlyCheck() {
    }

    @Override
    public boolean check(PermissionSet source) {
        return Services.PLATFORM.isDevelopmentEnvironment();
    }

    @Override
    public MapCodec<DevelopmentOnlyCheck> codec() {
        return MAP_CODEC;
    }
}
