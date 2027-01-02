package com.barbarik.vayu.format;

import android.content.Context;
import android.text.format.DateFormat;

import com.barbarik.vayu.config.VayuConfig;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class VayuTimeFormatter {

    private static String cachedKey = "";
    private static SimpleDateFormat cachedFormatter;
    private static SimpleDateFormat cachedListFormatter;
    private static final Date REUSABLE_DATE = new Date();

    private VayuTimeFormatter() {
    }

    public static void invalidateCache() {
        cachedKey = "";
        cachedFormatter = null;
        cachedListFormatter = null;
    }

    public static boolean hasCustomTimestamp() {
        return VayuConfig.isShowTimestampSecondsEnabled()
                || VayuConfig.getTimestampHourFormat() != VayuConfig.TIME_FORMAT_SYSTEM
                || VayuConfig.isShowDateOnBubblesEnabled();
    }

    public static String formatMessageTimestamp(Context context, long dateSeconds) {
        if (dateSeconds <= 0L) {
            return "";
        }
        SimpleDateFormat fmt = getMessageFormatter(context);
        synchronized (REUSABLE_DATE) {
            REUSABLE_DATE.setTime(dateSeconds * 1000L);
            return fmt.format(REUSABLE_DATE);
        }
    }

    public static String formatShortTime(Context context, long dateSeconds) {
        if (dateSeconds <= 0L) {
            return "";
        }
        SimpleDateFormat fmt = getListFormatter(context);
        synchronized (REUSABLE_DATE) {
            REUSABLE_DATE.setTime(dateSeconds * 1000L);
            return fmt.format(REUSABLE_DATE);
        }
    }

    private static SimpleDateFormat getMessageFormatter(Context context) {
        ensureFormatters(context);
        return cachedFormatter;
    }

    private static SimpleDateFormat getListFormatter(Context context) {
        ensureFormatters(context);
        return cachedListFormatter;
    }

    private static synchronized void ensureFormatters(Context context) {
        Locale locale = Locale.getDefault();
        boolean showSeconds = VayuConfig.isShowTimestampSecondsEnabled();
        int hourMode = VayuConfig.getTimestampHourFormat();
        boolean showDate = VayuConfig.isShowDateOnBubblesEnabled();
        boolean is24;
        if (hourMode == VayuConfig.TIME_FORMAT_24H) {
            is24 = true;
        } else if (hourMode == VayuConfig.TIME_FORMAT_12H) {
            is24 = false;
        } else {
            is24 = context != null && DateFormat.is24HourFormat(context);
        }
        String key = locale.toLanguageTag() + "|" + showSeconds + "|" + is24 + "|" + showDate;
        if (key.equals(cachedKey) && cachedFormatter != null && cachedListFormatter != null) {
            return;
        }
        String timePattern = is24
                ? (showSeconds ? "HH:mm:ss" : "HH:mm")
                : (showSeconds ? "h:mm:ss a" : "h:mm a");
        String bubblePattern = showDate ? ("MMM d, " + timePattern) : timePattern;
        cachedFormatter = new SimpleDateFormat(bubblePattern, locale);
        cachedListFormatter = new SimpleDateFormat(timePattern, locale);
        cachedKey = key;
    }
}
