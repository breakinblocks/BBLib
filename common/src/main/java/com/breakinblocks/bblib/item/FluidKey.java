package com.breakinblocks.bblib.item;

import com.breakinblocks.bblib.fluid.FluidStack;

public record FluidKey(FluidStack stack) {
    @Override
    public boolean equals(Object obj) {
        return obj instanceof FluidKey other && FluidStack.isSameFluidSameComponents(stack, other.stack);
    }

    @Override
    public int hashCode() {
        return FluidStack.hashFluidAndComponents(stack);
    }
}
