package com.itmecasey.oe.trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InsuranceQuoteTest {
    @Test
    void fasterTradersCostMoreAndReturnSooner() {
        double itemValue = 1000.0;
        int peddlerPrice = InsuranceQuote.price(itemValue, 0.10, 1.0);
        int quartermasterPrice = InsuranceQuote.price(itemValue, 0.14, 1.0);
        int medicPrice = InsuranceQuote.price(itemValue, 0.20, 1.0);

        int peddlerMinutes = InsuranceQuote.returnMinutes(120, 60);
        int quartermasterMinutes = InsuranceQuote.returnMinutes(75, 60);
        int medicMinutes = InsuranceQuote.returnMinutes(35, 60);

        assertEquals(100, peddlerPrice);
        assertEquals(140, quartermasterPrice);
        assertEquals(200, medicPrice);
        assertTrue(peddlerPrice < quartermasterPrice && quartermasterPrice < medicPrice);
        assertTrue(peddlerMinutes > quartermasterMinutes && quartermasterMinutes > medicMinutes);
    }

    @Test
    void formatMinutesProducesReadableLabels() {
        assertEquals("", InsuranceQuote.formatMinutes(0));
        assertEquals("", InsuranceQuote.formatMinutes(-10));
        assertEquals("35m", InsuranceQuote.formatMinutes(35));
        assertEquals("1h 15m", InsuranceQuote.formatMinutes(75));
        assertEquals("2h", InsuranceQuote.formatMinutes(120));
    }

    @Test
    void priceFactorAndMinimumOfOneApply() {
        assertEquals(1, InsuranceQuote.price(1.0, 0.10, 1.0));
        assertEquals(280, InsuranceQuote.price(1000.0, 0.14, 2.0));
        assertEquals(0, InsuranceQuote.price(0.0, 0.10, 1.0));
        assertEquals(0, InsuranceQuote.price(1000.0, 0.0, 1.0));
        assertEquals(0, InsuranceQuote.price(1000.0, 0.10, 0.0));
    }

    @Test
    void unsetReturnMinutesFallsBackToDefault() {
        assertEquals(20, InsuranceQuote.returnMinutes(0, 20));
        assertEquals(20, InsuranceQuote.returnMinutes(-5, 20));
        assertEquals(35, InsuranceQuote.returnMinutes(35, 60));
    }

    @Test
    void kitAndInvalidItemsAreRejected() {
        assertTrue(InsuranceQuote.canOffer(false, false, true, 500.0, 0.10));
        assertFalse(InsuranceQuote.canOffer(true, false, true, 500.0, 0.10));
        assertFalse(InsuranceQuote.canOffer(false, true, true, 500.0, 0.10));
        assertFalse(InsuranceQuote.canOffer(false, false, false, 500.0, 0.10));
        assertFalse(InsuranceQuote.canOffer(false, false, true, 0.0, 0.10));
        assertFalse(InsuranceQuote.canOffer(false, false, true, 500.0, 0.0));
    }
}
