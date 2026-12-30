package com.barbarik.vayu.ghost;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.messenger.UserConfig;

import java.util.Calendar;

public final class PulseOnlineWorker extends Worker {

    public PulseOnlineWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        if (!VayuConfig.isFreezeLastSeenEnabled() || !VayuConfig.isPulseOnlineEnabled()) {
            return Result.success();
        }
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int start = VayuConfig.getPulseStartHour();
        int end = VayuConfig.getPulseEndHour();
        boolean inWindow = start <= end ? (hour >= start && hour <= end) : (hour >= start || hour <= end);
        if (inWindow) {
            LastSeenController.executePulse(UserConfig.selectedAccount);
        }
        return Result.success();
    }
}
