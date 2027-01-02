package com.barbarik.vayu.ghost;

import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.tl.TL_account;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class LastSeenController {

    private static final String PULSE_WORK_NAME = "vayu_pulse_online_work";
    private static final AtomicBoolean allowPulseOnline = new AtomicBoolean(false);

    private LastSeenController() {
    }

    public static boolean shouldBlockStatusRequest(TLObject request) {
        if (!(request instanceof TL_account.updateStatus)) {
            return false;
        }
        TL_account.updateStatus req = (TL_account.updateStatus) request;
        if (req.offline) {
            return false;
        }
        if (!VayuConfig.isFreezeLastSeenEnabled()) {
            return false;
        }
        return !allowPulseOnline.get();
    }

    public static void forceOffline(int account) {
        TL_account.updateStatus req = new TL_account.updateStatus();
        req.offline = true;
        ConnectionsManager.getInstance(account).sendRequest(req, null);
    }

    public static void onOutgoingMessageSent(int account) {
        if (VayuConfig.isFreezeLastSeenEnabled() && !allowPulseOnline.get()) {
            forceOffline(account);
        }
    }

    public static void executePulse(int account) {
        allowPulseOnline.set(true);
        TL_account.updateStatus online = new TL_account.updateStatus();
        online.offline = false;
        ConnectionsManager.getInstance(account).sendRequest(online, (response, error) -> {
            allowPulseOnline.set(false);
            TL_account.updateStatus offline = new TL_account.updateStatus();
            offline.offline = true;
            ConnectionsManager.getInstance(account).sendRequest(offline, null);
        });
    }

    public static void syncSchedule(Context context) {
        WorkManager wm = WorkManager.getInstance(context);
        if (!VayuConfig.isFreezeLastSeenEnabled() || !VayuConfig.isPulseOnlineEnabled()) {
            wm.cancelUniqueWork(PULSE_WORK_NAME);
            return;
        }
        long interval = VayuConfig.getPulseIntervalMinutes();
        PeriodicWorkRequest work = new PeriodicWorkRequest.Builder(
                PulseOnlineWorker.class,
                interval,
                TimeUnit.MINUTES
        ).build();
        wm.enqueueUniquePeriodicWork(PULSE_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, work);
    }
}
