package com.breakinblocks.bblib.fluid;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FluidAdapterTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void nativeRoundTripPreservesFluidAmountAndComponents() {
        var patch = DataComponentPatch.builder().set(DataComponents.CUSTOM_NAME, Component.literal("Test Fluid")).build();
        var value = new FluidStack(Fluids.WATER, 1234, patch);
        var nativeValue = FabricFluids.toVariant(value);
        var restored = FabricFluids.fromVariant(nativeValue, FabricFluids.toDroplets(value.getAmount()));
        assertSame(value.getFluid(), restored.getFluid());
        assertEquals(value.getAmount(), restored.getAmount());
        assertEquals(patch, restored.getComponentsPatch());
        assertTrue(FluidStack.isSameFluidSameComponents(value, restored));
        assertEquals(FluidStack.hashFluidAndComponents(value), FluidStack.hashFluidAndComponents(restored));
        assertFalse(FluidStack.isSameFluidSameComponents(value, new FluidStack(Fluids.WATER, 1234)));
    }
}
