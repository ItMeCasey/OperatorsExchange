package com.itmecasey.oe.trade;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactionGateTest {
    @Test
    void unalignedGoodsAreAlwaysVisible() {
        assertTrue(FactionGate.allows("", null));
        assertTrue(FactionGate.allows("", "longstone"));
        assertTrue(FactionGate.allows("", "rubezh"));
        assertTrue(FactionGate.allows("", "kuroshio"));
    }

    @Test
    void factionGoodsRequireExactMatch() {
        for (String faction : new String[]{"longstone", "rubezh", "kuroshio"}) {
            assertTrue(FactionGate.allows(faction, faction));
            assertFalse(FactionGate.allows(faction, null));
            for (String other : new String[]{"longstone", "rubezh", "kuroshio"}) {
                if (!other.equals(faction)) {
                    assertFalse(FactionGate.allows(faction, other));
                }
            }
        }
    }
}
