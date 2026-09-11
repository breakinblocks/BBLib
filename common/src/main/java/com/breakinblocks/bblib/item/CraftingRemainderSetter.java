package com.breakinblocks.bblib.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import org.jetbrains.annotations.Nullable;

public interface CraftingRemainderSetter {
    void bblib$setCraftingRemainder(@Nullable ItemStackTemplate template);

    static void set(Item target, @Nullable ItemStackTemplate remainder) {
        ((CraftingRemainderSetter) target).bblib$setCraftingRemainder(remainder);
    }

    static void set(Item target, @Nullable Item remainder) {
        set(target, remainder == null ? null : new ItemStackTemplate(remainder));
    }
}
