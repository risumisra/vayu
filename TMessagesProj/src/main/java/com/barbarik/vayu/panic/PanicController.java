package com.barbarik.vayu.panic;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;
import android.view.ViewGroup;

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.ui.PanicBlurOverlayView;

import org.telegram.messenger.SharedConfig;
import org.telegram.ui.LaunchActivity;

public final class PanicController implements SensorEventListener {

    private static volatile PanicController instance;

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Activity activeActivity;
    private PanicBlurOverlayView blurOverlay;

    private int avatarTapCount = 0;
    private long lastAvatarTapMs = 0L;

    private long lastBarTapMs = 0L;

    private int shakeCount = 0;
    private long lastShakeMs = 0L;

    private PanicController() {
    }

    public static PanicController getInstance() {
        if (instance == null) {
            synchronized (PanicController.class) {
                if (instance == null) {
                    instance = new PanicController();
                }
            }
        }
        return instance;
    }

    public void attach(Activity activity) {
        activeActivity = activity;
        if (VayuConfig.isPanicShakeEnabled()) {
            registerAccelerometer(activity);
        }
    }

    public void detach(Activity activity) {
        unregisterAccelerometer();
        if (activeActivity == activity) {
            activeActivity = null;
        }
    }

    public void refreshSensorState(Context context) {
        if (VayuConfig.isPanicShakeEnabled()) {
            registerAccelerometer(context);
        } else {
            unregisterAccelerometer();
        }
    }

    private void registerAccelerometer(Context context) {
        if (sensorManager != null) {
            return;
        }
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accelerometer != null) {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    private void unregisterAccelerometer() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
            sensorManager = null;
            accelerometer = null;
        }
    }

    public void onAvatarTapped(Activity activity) {
        if (!VayuConfig.isPanicTripleTapAvatarEnabled()) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now - lastAvatarTapMs > 700L) {
            avatarTapCount = 0;
        }
        lastAvatarTapMs = now;
        avatarTapCount++;
        if (avatarTapCount >= 3) {
            avatarTapCount = 0;
            triggerPanic(activity);
        }
    }

    public void onActionBarTapped(Activity activity) {
        if (!VayuConfig.isPanicDoubleTapBarEnabled()) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now - lastBarTapMs <= 360L) {
            lastBarTapMs = 0L;
            triggerPanic(activity);
        } else {
            lastBarTapMs = now;
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!VayuConfig.isPanicShakeEnabled() || activeActivity == null) {
            return;
        }
        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];
        double magnitude = Math.sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH;
        if (magnitude > VayuConfig.getPanicShakeSensitivity()) {
            long now = SystemClock.uptimeMillis();
            if (now - lastShakeMs < 250L) {
                return;
            }
            if (now - lastShakeMs > 1800L) {
                shakeCount = 0;
            }
            lastShakeMs = now;
            shakeCount++;
            if (shakeCount >= 3) {
                shakeCount = 0;
                triggerPanic(activeActivity);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    public void triggerPanic(Activity activity) {
        if (activity == null) {
            return;
        }
        int action = VayuConfig.getPanicAction();
        if (action == VayuConfig.PANIC_ACTION_EXIT) {
            activity.finishAndRemoveTask();
            return;
        }
        if (action == VayuConfig.PANIC_ACTION_LOCK) {
            SharedConfig.appLocked = true;
            if (activity instanceof LaunchActivity) {
                ((LaunchActivity) activity).showPasscodeActivity(true, false, -1, -1, null, null);
            }
            return;
        }
        toggleBlurOverlay(activity);
    }

    public void toggleBlurOverlay(Activity activity) {
        if (activity == null) {
            return;
        }
        ViewGroup root = (ViewGroup) activity.getWindow().getDecorView();
        if (blurOverlay != null && blurOverlay.getParent() != null) {
            ((ViewGroup) blurOverlay.getParent()).removeView(blurOverlay);
            blurOverlay = null;
            return;
        }
        blurOverlay = new PanicBlurOverlayView(activity, () -> {
            if (blurOverlay != null && blurOverlay.getParent() != null) {
                ((ViewGroup) blurOverlay.getParent()).removeView(blurOverlay);
            }
            blurOverlay = null;
        });
        root.addView(blurOverlay, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }
}
