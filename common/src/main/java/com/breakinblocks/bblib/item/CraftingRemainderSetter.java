package com.breakinblocks.bblib.item;

import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

public interface CraftingRemainderSetter {
    void bblib$setCraftingRemainingItem(@Nullable Item item);

    static void set(Item target, @Nullable Item remainder) {
        ((CraftingRemainderSetter) target).bblib$setCraftingRemainingItem(remainder);
    }
}
