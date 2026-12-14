package com.hfstudio.functionalstorage.client.gui;

import java.math.RoundingMode;
import java.util.Locale;

import com.gtnewhorizon.gtnhlib.util.numberformatting.ExponentialFormat;
import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatConfig;
import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;
import com.gtnewhorizon.gtnhlib.util.numberformatting.options.CompactOptions;
import com.gtnewhorizon.gtnhlib.util.numberformatting.options.FormatOptions;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;

public class StorageAmountFormatter {

    private static final FormatOptions FULL_TOOLTIP_OPTIONS = new FormatOptions().disableExponentialFormatting();
    private static final CompactOptions SLOT_OPTIONS = new CompactOptions().setDecimalPlaces(0)
        .setRoundingMode(RoundingMode.DOWN);
    private static final ThreadLocal<DisplayCache> DISPLAY_CACHE = ThreadLocal.withInitial(DisplayCache::new);

    public static String formatDisplay(long amount, boolean fluid) {
        DisplayCache cache = DISPLAY_CACHE.get();
        if (!cache.matchesSettings()) {
            cache = new DisplayCache();
            DISPLAY_CACHE.set(cache);
        }
        return cache.format(amount, fluid);
    }

    public static String formatSlot(long amount, boolean fluid) {
        return fluid ? NumberFormatUtil.formatFluidCompact(amount, SLOT_OPTIONS)
            : NumberFormatUtil.formatNumberCompact(amount, SLOT_OPTIONS);
    }

    public static String formatTooltip(long amount, boolean fluid) {
        return fluid ? NumberFormatUtil.formatFluid(amount, FULL_TOOLTIP_OPTIONS)
            : NumberFormatUtil.formatNumber(amount, FULL_TOOLTIP_OPTIONS);
    }

    private static class DisplayCache {

        private static final int LIMIT = 1024;
        private final Long2ObjectLinkedOpenHashMap<String> numbers = new Long2ObjectLinkedOpenHashMap<>();
        private final Long2ObjectLinkedOpenHashMap<String> fluids = new Long2ObjectLinkedOpenHashMap<>();
        private final Locale locale = NumberFormatConfig.getActiveLocale();
        private final String fluidUnit = NumberFormatUtil.getFluidUnit();
        private final ExponentialFormat exponent = NumberFormatConfig.EXPONENTIAL_FORMAT;
        private final boolean raw = NumberFormatConfig.disableFormattedNotation;
        private final boolean disableExponent = NumberFormatConfig.globalDisableExponentialNotation;

        private boolean matchesSettings() {
            return raw == NumberFormatConfig.disableFormattedNotation
                && disableExponent == NumberFormatConfig.globalDisableExponentialNotation
                && exponent == NumberFormatConfig.EXPONENTIAL_FORMAT
                && locale.equals(NumberFormatConfig.getActiveLocale())
                && fluidUnit.equals(NumberFormatUtil.getFluidUnit());
        }

        private String format(long amount, boolean fluid) {
            Long2ObjectLinkedOpenHashMap<String> labels = fluid ? fluids : numbers;
            String label = labels.getAndMoveToFirst(amount);
            if (label == null) {
                label = fluid ? NumberFormatUtil.formatFluidCompact(amount)
                    : NumberFormatUtil.formatNumberCompact(amount);
                if (labels.size() >= LIMIT) labels.removeLast();
                labels.putAndMoveToFirst(amount, label);
            }
            return label;
        }
    }
}
