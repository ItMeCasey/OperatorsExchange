package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;

/** Escape from Varga / Departures visual palette and crisp geometry helpers for the trading terminal. */
final class TradeStyle {
    static final int BG_DEEP = 0xFF101210;
    static final int BG_PANEL = 0xFF141417;
    static final int BG_SURFACE = 0xFF1D201D;
    static final int BG_HOVER = 0xFF262A26;
    static final int BORDER_STEEL = 0xFF3A3A40;
    static final int BORDER_DIM = 0xFF26282B;
    static final int AMBER = 0xFFF0A020;
    static final int AMBER_SOFT = 0xFFE5A13B;
    static final int AMBER_DIM = 0xFF6B4812;
    static final int AMBER_BG = 0xFF261E11;
    static final int TEXT = 0xFFF0ECE4;
    static final int TEXT_MUTED = 0xFF8C928C;
    static final int TEXT_DIM = 0xFF5A5F5A;
    static final int GREEN = 0xFF5AC478;
    static final int RED = 0xFFE05A4E;
    static final int DIM_SCRIM = 0xB80A0B0A;

    private TradeStyle() {
    }

    /** Crisp filled panel with a 1px steel or amber hairline border. */
    static void box(Canvas canvas, int x, int y, int w, int h, int bg, int border) {
        if (w <= 0 || h <= 0) {
            return;
        }
        canvas.fill(x, y, x + w, y + h, bg);
        canvas.outline(x, y, w, h, border);
    }

    /** Minimal pixel padlock icon at {@code (x, y)}, 6×7 px. */
    static void lock(Canvas canvas, int x, int y, int color) {
        canvas.fill(x + 1, y, x + 5, y + 1, color);
        canvas.fill(x + 1, y + 1, x + 2, y + 3, color);
        canvas.fill(x + 4, y + 1, x + 5, y + 3, color);
        canvas.fill(x, y + 3, x + 6, y + 7, color);
        canvas.fill(x + 2, y + 4, x + 4, y + 6, BG_DEEP);
    }

    /** Compact Roman numeral for loyalty levels 1..4. */
    static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> Integer.toString(level);
        };
    }

    /** Draws a compact pill/badge with optional fill and border. */
    static void pill(Canvas canvas, int x, int y, int w, int h, String label, int bg, int border, int textColor) {
        box(canvas, x, y, w, h, bg, border);
        int tw = canvas.font().width(label);
        canvas.text(net.minecraft.network.chat.Component.literal(label), x + (w - tw) / 2, y + (h - 7) / 2, textColor);
    }

    /** Shortens text with no ellipsis overflow to fit {@code maxWidth}. */
    static String fit(Canvas canvas, String text, int maxWidth) {
        if (maxWidth <= 0) {
            return "";
        }
        if (canvas.font().width(text) <= maxWidth) {
            return text;
        }
        return canvas.font().plainSubstrByWidth(text, maxWidth);
    }

    /** Formats a restock countdown in compact {@code H:MM:SS} or {@code M:SS}. */
    static String timer(long seconds) {
        if (seconds >= 3600) {
            return String.format(java.util.Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
        }
        return String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** Compact standing/currency readout (e.g. {@code 12.4k}, {@code 1.2M}). */
    static String compact(long amount) {
        if (amount >= 1_000_000) {
            return String.format(java.util.Locale.ROOT, "%.1fM", amount / 1_000_000.0);
        }
        if (amount >= 10_000) {
            return String.format(java.util.Locale.ROOT, "%.1fk", amount / 1_000.0);
        }
        return String.format(java.util.Locale.US, "%,d", amount);
    }
}
