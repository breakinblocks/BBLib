package com.breakinblocks.bblib.fluid;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FabricFluidsTest {
    @Test void bucketAndCapacityConversionsUseFabricDroplets() {
        assertEquals(1000, FabricFluids.toMillibuckets(81000));
        assertEquals(81000, FabricFluids.toDroplets(1000));
        assertEquals(8000, FabricFluids.toMillibuckets(648000));
    }

    @Test void displayConversionsBoundAmountsWithoutOverflow() {
        assertEquals(0, FabricFluids.toMillibuckets(-1));
        assertEquals(0, FabricFluids.toMillibuckets(80));
        assertEquals(1, FabricFluids.toMillibuckets(81));
        assertEquals(Integer.MAX_VALUE, FabricFluids.toMillibuckets(Long.MAX_VALUE));
        assertEquals((long) Integer.MAX_VALUE * 81, FabricFluids.toDroplets(Integer.MAX_VALUE));
    }
}
