package com.itmecasey.oe.client;

import com.itmecasey.oe.Ids;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** Custom bitmap barred-D (Đ) currency symbol and formatting helpers for Draks. */
public final class Drak {
    public static final FontDescription.Resource FONT = new FontDescription.Resource(Ids.id("drak"));
    public static final String CHAR = "\u0110";

    private Drak() {
    }

    /** Crisp barred-D glyph rendered with the custom {@code oe:drak} bitmap font. */
    public static Component glyph() {
        return Component.literal(CHAR).withStyle(style -> style.withFont(FONT));
    }

    /** Formats {@code value} as {@code Đ1,234} using the custom glyph. */
    public static MutableComponent amount(long value) {
        return Component.empty().append(glyph()).append(Component.literal(String.format(Locale.US, "%,d", value)));
    }

    /** Formats {@code value} with compact suffix as {@code Đ12.4k}. */
    public static MutableComponent compact(long value) {
        return Component.empty().append(glyph()).append(Component.literal(TradeStyle.compact(value)));
    }

    /** Formats signed delta as {@code +Đ1,234}, {@code -Đ1,234}, or {@code Đ0}. */
    public static MutableComponent signed(long value) {
        if (value > 0) {
            return Component.literal("+").append(amount(value));
        }
        if (value < 0) {
            return Component.literal("-").append(amount(-value));
        }
        return amount(0);
    }
}
