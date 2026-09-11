package com.breakinblocks.bblib.fluid;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;

/** Display adapters: Fabric uses 81 droplets per millibucket; components are preserved. */
public final class FabricFluids {
    private FabricFluids() {}
    public static int toMillibuckets(long droplets) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, droplets) / 81L);
    }
    public static long toDroplets(int millibuckets) { return Math.max(0L, millibuckets) * 81L; }
    public static FluidStack fromVariant(FluidVariant variant, long droplets) {
        return new FluidStack(variant.getFluid(), toMillibuckets(droplets), variant.getComponentsPatch());
    }
    public static FluidVariant toVariant(FluidStack stack) {
        return FluidVariant.of(stack.getFluid(), stack.getComponentsPatch());
    }
}
