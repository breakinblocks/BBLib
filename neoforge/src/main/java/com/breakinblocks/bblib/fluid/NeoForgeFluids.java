package com.breakinblocks.bblib.fluid;
/** Conversions preserve fluid components and millibucket amounts. */
public final class NeoForgeFluids {
    private NeoForgeFluids() {}
    public static FluidStack fromStack(net.neoforged.neoforge.fluids.FluidStack stack) {
        return stack.isEmpty() ? FluidStack.EMPTY : new FluidStack(stack.getFluid(), stack.getAmount(), stack.getComponentsPatch());
    }
    public static net.neoforged.neoforge.fluids.FluidStack toStack(FluidStack stack) {
        if (stack.isEmpty()) return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
        var result = new net.neoforged.neoforge.fluids.FluidStack(stack.getFluid(), stack.getAmount());
        result.applyComponents(stack.getComponentsPatch());
        return result;
    }
}
