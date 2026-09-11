package com.breakinblocks.bblib.fluid;

import com.breakinblocks.bblib.platform.Services;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import java.util.Objects;

/** Immutable fluid value for shared UI APIs. Amounts and capacities are in millibuckets. */
public final class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);
    private final Fluid fluid;
    private final int amount;
    private final DataComponentPatch components;
    public FluidStack(Fluid fluid, int amount) { this(fluid, amount, DataComponentPatch.EMPTY); }
    public FluidStack(Fluid fluid, int amount, DataComponentPatch components) {
        this.fluid = Objects.requireNonNull(fluid);
        this.amount = Math.max(0, amount);
        this.components = Objects.requireNonNull(components);
    }
    public Fluid getFluid() { return isEmpty() ? Fluids.EMPTY : fluid; }
    public int getAmount() { return isEmpty() ? 0 : amount; }
    public DataComponentPatch getComponentsPatch() { return components; }
    public boolean isEmpty() { return amount == 0 || fluid == Fluids.EMPTY; }
    public Component getHoverName() { return Services.PLATFORM.fluidName(this); }
    public static boolean isSameFluidSameComponents(FluidStack a, FluidStack b) {
        if (a.isEmpty() || b.isEmpty()) return a.isEmpty() && b.isEmpty();
        return a.fluid == b.fluid && a.components.equals(b.components);
    }
    public static int hashFluidAndComponents(FluidStack stack) {
        return stack.isEmpty() ? 0 : 31 * stack.fluid.hashCode() + stack.components.hashCode();
    }
}
