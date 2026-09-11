package com.breakinblocks.bblib.platform;

import com.breakinblocks.bblib.platform.services.IClientHelper;

/** Kept separate so dedicated servers never load client service implementations. */
public final class ClientServices {
    public static final IClientHelper PLATFORM = Services.load(IClientHelper.class);
    private ClientServices() {}
}
