package com.barbarik.vayu.memory;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.Utilities;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ChatCacheEvictor {

    private static final Map<Long, Long> closedTimestamps = new ConcurrentHashMap<>();

    private ChatCacheEvictor() {
    }

    public static void onChatClosed(int account, long dialogId) {
        if (!VayuConfig.isMemoryEvictionEnabled() || dialogId == 0L) {
            return;
        }
        closedTimestamps.put(dialogId, System.currentTimeMillis());
        scheduleSweep(account);
    }

    public static void onChatOpened(long dialogId) {
        closedTimestamps.remove(dialogId);
    }

    private static void scheduleSweep(int account) {
        Utilities.globalQueue.postRunnable(() -> {
            if (!VayuConfig.isMemoryEvictionEnabled()) {
                return;
            }
            long ttlMs = VayuConfig.getMemoryEvictionMinutes() * 60_000L;
            long now = System.currentTimeMillis();
            boolean evictedAny = false;
            Iterator<Map.Entry<Long, Long>> it = closedTimestamps.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Long, Long> entry = it.next();
                if (now - entry.getValue() >= ttlMs) {
                    long dialogId = entry.getKey();
                    it.remove();
                    AndroidUtilities.runOnUIThread(() -> {
                        try {
                            MessagesController mc = MessagesController.getInstance(account);
                            mc.dialogs_read_inbox_max.remove(dialogId);
                            mc.dialogs_read_outbox_max.remove(dialogId);
                        } catch (Throwable ignored) {
                        }
                    });
                    evictedAny = true;
                }
            }
            if (evictedAny) {
                System.gc();
            }
        }, 60_000L);
    }
}
