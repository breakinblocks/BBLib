package com.breakinblocks.bblib.ui.layout;

import com.breakinblocks.bblib.ui.core.Layout;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.geom.Rect;

public final class AbsoluteLayout implements Layout {
    public static final AbsoluteLayout INSTANCE = new AbsoluteLayout();

    private AbsoluteLayout() {
    }

    @Override
    public void apply(Panel panel, Rect content) {
        AnchorLayout.INSTANCE.apply(panel, content);
    }
}
