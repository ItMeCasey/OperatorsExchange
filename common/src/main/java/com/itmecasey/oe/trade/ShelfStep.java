package com.itmecasey.oe.trade;

import java.util.List;

/** What a collection of at least {@code have} pieces does: traders pay {@code pays} more, and prices recover {@code back} times as fast. */
public record ShelfStep(int have, double pays, double back) {
    public static final ShelfStep NONE = new ShelfStep(0, 0, 1);

    public static ShelfStep of(List<ShelfStep> steps, int pieces) {
        ShelfStep best = NONE;
        for (ShelfStep step : steps) {
            if (pieces >= step.have && step.have >= best.have) {
                best = step;
            }
        }
        return best;
    }
}
