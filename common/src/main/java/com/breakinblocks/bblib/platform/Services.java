package com.breakinblocks.bblib.platform;

import com.breakinblocks.bblib.platform.services.IPlatformHelper;
import com.breakinblocks.bblib.platform.services.INetworkHelper;
import java.util.ServiceLoader;

public final class Services {
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);
    public static final INetworkHelper NETWORK = load(INetworkHelper.class);
    private Services() {}
    public static <T> T load(Class<T> type) {
        return ServiceLoader.load(type, Services.class.getClassLoader()).findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing BBLib platform service: " + type.getName()));
    }
}
