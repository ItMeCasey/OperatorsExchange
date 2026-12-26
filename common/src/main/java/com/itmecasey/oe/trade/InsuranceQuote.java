package com.itmecasey.oe.trade;

/** Pure pricing and return-time rules for per-trader gear insurance. */
public final class InsuranceQuote {
    private InsuranceQuote() {
    }

    /** Exact scrip cost to insure an item of {@code value} at {@code traderRate} scaled by {@code priceFactor}. Zero when disabled or unpriced. */
    public static int price(double value, double traderRate, double priceFactor) {
        if (value <= 0 || traderRate <= 0 || priceFactor <= 0) {
            return 0;
        }
        return (int) Math.max(1, Math.round(value * traderRate * priceFactor));
    }

    /** Effective return delay in real minutes: the trader's own delay when positive, or {@code defaultMinutes} otherwise. */
    public static int returnMinutes(int traderMinutes, int defaultMinutes) {
        return traderMinutes > 0 ? traderMinutes : defaultMinutes;
    }

    /** Whether an item may be offered for insurance at a trader. */
    public static boolean canOffer(boolean isEmpty, boolean isKit, boolean insurable, double value, double traderRate) {
        return !isEmpty && !isKit && insurable && value > 0 && traderRate > 0;
    }

    /** Formats a return delay nicely for UI labels (e.g. {@code 2h}, {@code 1h 15m}, {@code 35m}). */
    public static String formatMinutes(int minutes) {
        if (minutes <= 0) {
            return "";
        }
        int hours = minutes / 60;
        int mins = minutes % 60;
        if (hours == 0) {
            return mins + "m";
        }
        return mins == 0 ? hours + "h" : hours + "h " + mins + "m";
    }
}
