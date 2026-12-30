package com.barbarik.vayu.analytics;

import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.data.VayuDatabase.MessageEventRecord;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ChatAnalyticsEngine {

    public static final class DialogStats {
        public long dialogId;
        public int totalMessages;
        public int incomingCount;
        public int outgoingCount;
        public long avgReplyTimeSeconds;
        public long longestLeftOnReadSeconds;
        public int peakHour;
    }

    private ChatAnalyticsEngine() {
    }

    public static DialogStats computeForDialog(long dialogId) {
        List<MessageEventRecord> events = VayuDatabase.getInstance().getMessageEvents(dialogId);
        DialogStats stats = new DialogStats();
        stats.dialogId = dialogId;
        if (events.isEmpty()) {
            return stats;
        }
        int[] hourBuckets = new int[24];
        Calendar cal = Calendar.getInstance();

        long lastIncomingMs = 0L;
        long lastOutgoingMs = 0L;
        long replySumMs = 0L;
        int replySamples = 0;
        long maxGhostMs = 0L;

        for (MessageEventRecord e : events) {
            stats.totalMessages++;
            cal.setTimeInMillis(e.timestampMs);
            hourBuckets[cal.get(Calendar.HOUR_OF_DAY)]++;
            if (e.outgoing) {
                stats.outgoingCount++;
                if (lastIncomingMs > 0L) {
                    long delta = e.timestampMs - lastIncomingMs;
                    if (delta > 0L && delta < 7L * 24L * 3600L * 1000L) {
                        replySumMs += delta;
                        replySamples++;
                    }
                    lastIncomingMs = 0L;
                }
                if (lastOutgoingMs == 0L) {
                    lastOutgoingMs = e.timestampMs;
                }
            } else {
                stats.incomingCount++;
                if (lastOutgoingMs > 0L) {
                    long gap = e.timestampMs - lastOutgoingMs;
                    if (gap > maxGhostMs) {
                        maxGhostMs = gap;
                    }
                    lastOutgoingMs = 0L;
                }
                lastIncomingMs = e.timestampMs;
            }
        }

        if (lastOutgoingMs > 0L) {
            long ongoing = System.currentTimeMillis() - lastOutgoingMs;
            if (ongoing > maxGhostMs) {
                maxGhostMs = ongoing;
            }
        }

        stats.avgReplyTimeSeconds = replySamples > 0 ? (replySumMs / replySamples) / 1000L : 0L;
        stats.longestLeftOnReadSeconds = maxGhostMs / 1000L;

        int peakHour = 0;
        for (int h = 1; h < 24; h++) {
            if (hourBuckets[h] > hourBuckets[peakHour]) {
                peakHour = h;
            }
        }
        stats.peakHour = peakHour;
        return stats;
    }

    public static Map<Long, Integer> getVolumeByDialog() {
        Map<Long, Integer> map = new HashMap<>();
        List<MessageEventRecord> all = VayuDatabase.getInstance().getMessageEvents(0L);
        for (MessageEventRecord e : all) {
            Integer cur = map.get(e.dialogId);
            map.put(e.dialogId, cur == null ? 1 : cur + 1);
        }
        return map;
    }

    public static String formatDuration(long seconds) {
        if (seconds <= 0L) {
            return "—";
        }
        if (seconds < 60L) {
            return seconds + "s";
        }
        long minutes = seconds / 60L;
        if (minutes < 60L) {
            return minutes + "m";
        }
        long hours = minutes / 60L;
        long remMin = minutes % 60L;
        return hours + "h " + remMin + "m";
    }
}
