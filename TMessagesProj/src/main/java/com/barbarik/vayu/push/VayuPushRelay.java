package com.barbarik.vayu.push;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import android.text.TextUtils;
import android.util.Base64;

import androidx.core.app.NotificationCompat;

import com.barbarik.vayu.config.VayuConfig;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.PushListenerController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.AlgorithmParameters;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class VayuPushRelay {

    private static final String PREFS_NAME = "vayu_push_relay";
    private static final String KEY_DEVICE_ID = "device_id";
    private static final String KEY_PRIV_B64 = "ecdh_priv";
    private static final String KEY_PUB_B64 = "ecdh_pub";
    private static final String KEY_AUTH_B64 = "auth_secret";
    private static final String KEY_FCM_TOKEN = "fcm_token";
    private static final String KEY_LAST_SYNC_MS = "last_sync_ms";
    private static final String KEY_LAST_TG_REG_MS = "last_tg_reg_ms";
    private static final String KEY_REGISTERED_RELAY = "registered_relay";
    private static final String KEY_LAST_ERROR = "last_error";
    private static final String KEY_LAST_TG_STATUS = "last_tg_status";

    public static final int PUSH_TYPE_WEBPUSH = 10;
    private static final long SYNC_INTERVAL_MS = 24L * 60L * 60L * 1000L;
    private static final long WAKE_LOCK_TIMEOUT_MS = 12_000L;
    private static final long WAKE_HOLD_MS = 9_000L;
    private static final int HTTP_TIMEOUT_MS = 8_000;
    private static final String TEST_CHANNEL_ID = "vayu_instant_push_test";

    private static volatile boolean syncing = false;
    private static volatile boolean allowingFallback = false;

    private VayuPushRelay() {
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String getRelayBaseUrl() {
        String raw = BuildConfig.VAYU_PUSH_RELAY_URL;
        if (TextUtils.isEmpty(raw)) {
            return "";
        }
        String trimmed = raw.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    public static boolean isRelayConfigured() {
        return !TextUtils.isEmpty(getRelayBaseUrl());
    }

    public static boolean shouldInterceptFirebaseRegistration() {
        return !allowingFallback && isRelayConfigured() && VayuConfig.isInstantPushEnabled();
    }

    public static String getStatusLabel(Context context) {
        if (!isRelayConfigured()) {
            return "Setup Needed";
        }
        if (!VayuConfig.isInstantPushEnabled()) {
            return "Standard FCM Fallback";
        }
        if (context == null) {
            return "Standard FCM Fallback";
        }
        SharedPreferences prefs = getPrefs(context);
        if (prefs.getBoolean(KEY_REGISTERED_RELAY, false) && !TextUtils.isEmpty(prefs.getString(KEY_FCM_TOKEN, ""))) {
            String tgStatus = prefs.getString(KEY_LAST_TG_STATUS, "");
            if (!TextUtils.isEmpty(tgStatus) && !"TG OK".equals(tgStatus)) {
                return "Relay OK (" + tgStatus + ")";
            }
            return "High-Priority Relay Active";
        }
        return "Standard FCM Fallback";
    }

    private static String ensureDeviceId(SharedPreferences prefs) {
        String existing = prefs.getString(KEY_DEVICE_ID, "");
        if (!TextUtils.isEmpty(existing)) {
            return existing;
        }
        String fresh = UUID.randomUUID().toString();
        prefs.edit().putString(KEY_DEVICE_ID, fresh).apply();
        return fresh;
    }

    private static synchronized boolean ensureKeys(SharedPreferences prefs) {
        String priv = prefs.getString(KEY_PRIV_B64, "");
        String pub = prefs.getString(KEY_PUB_B64, "");
        String auth = prefs.getString(KEY_AUTH_B64, "");
        if (!TextUtils.isEmpty(priv) && !TextUtils.isEmpty(pub) && !TextUtils.isEmpty(auth)) {
            return true;
        }
        try {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC");
            kpg.initialize(new ECGenParameterSpec("secp256r1"));
            KeyPair kp = kpg.generateKeyPair();
            byte[] privBytes = kp.getPrivate().getEncoded();
            byte[] pubRaw = encodeUncompressedPoint((ECPublicKey) kp.getPublic());
            byte[] authBytes = new byte[16];
            new SecureRandom().nextBytes(authBytes);
            prefs.edit()
                    .putString(KEY_PRIV_B64, b64Url(privBytes))
                    .putString(KEY_PUB_B64, b64Url(pubRaw))
                    .putString(KEY_AUTH_B64, b64Url(authBytes))
                    .apply();
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static String getLastError(Context context) {
        if (context == null) {
            return "";
        }
        return getPrefs(context).getString(KEY_LAST_ERROR, "");
    }

    private static void setLastError(SharedPreferences prefs, String err) {
        prefs.edit().putString(KEY_LAST_ERROR, err == null ? "" : err).apply();
    }

    public static void ensureSynced(Context context) {
        ensureSynced(context, false, null);
    }

    public static void ensureSynced(Context context, boolean force, Runnable onFinished) {
        if (context == null) {
            return;
        }
        Context appContext = context.getApplicationContext();
        SharedPreferences prefs = getPrefs(appContext);
        if (!isRelayConfigured()) {
            setLastError(prefs, "Relay URL missing in build");
            if (onFinished != null) {
                AndroidUtilities.runOnUIThread(onFinished);
            }
            return;
        }
        if (!VayuConfig.isInstantPushEnabled()) {
            if (onFinished != null) {
                AndroidUtilities.runOnUIThread(onFinished);
            }
            return;
        }
        long now = System.currentTimeMillis();
        long last = prefs.getLong(KEY_LAST_SYNC_MS, 0L);
        if (!force && prefs.getBoolean(KEY_REGISTERED_RELAY, false) && (now - last) < SYNC_INTERVAL_MS) {
            if (onFinished != null) {
                AndroidUtilities.runOnUIThread(onFinished);
            }
            return;
        }
        String savedToken = prefs.getString(KEY_FCM_TOKEN, "");
        if (!force && !TextUtils.isEmpty(savedToken)) {
            onFcmToken(appContext, savedToken, false, onFinished);
            return;
        }
        try {
            FirebaseApp.initializeApp(appContext);
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                if (task.isSuccessful() && !TextUtils.isEmpty(task.getResult())) {
                    onFcmToken(appContext, task.getResult(), force, onFinished);
                } else {
                    Exception ex = task.getException();
                    String msg = ex != null ? ex.getClass().getSimpleName() + ": " + ex.getMessage() : "Empty FCM token";
                    setLastError(prefs, "FCM: " + msg);
                    if (onFinished != null) {
                        AndroidUtilities.runOnUIThread(onFinished);
                    }
                }
            });
        } catch (Throwable t) {
            setLastError(prefs, "FCM init: " + t.getClass().getSimpleName());
            if (onFinished != null) {
                AndroidUtilities.runOnUIThread(onFinished);
            }
        }
    }

    public static void onFcmToken(Context context, String fcmToken, boolean force) {
        onFcmToken(context, fcmToken, force, null);
    }

    public static void onFcmToken(Context context, String fcmToken, boolean force, Runnable onFinished) {
        if (context == null || TextUtils.isEmpty(fcmToken)) {
            if (onFinished != null) {
                AndroidUtilities.runOnUIThread(onFinished);
            }
            return;
        }
        final Context appContext = context.getApplicationContext();
        SharedPreferences prefs = getPrefs(appContext);
        prefs.edit().putString(KEY_FCM_TOKEN, fcmToken).apply();

        if (!isRelayConfigured() || !VayuConfig.isInstantPushEnabled()) {
            PushListenerController.sendRegistrationToServer(PushListenerController.PUSH_TYPE_FIREBASE, fcmToken);
            if (onFinished != null) {
                AndroidUtilities.runOnUIThread(onFinished);
            }
            return;
        }
        if (syncing) {
            if (onFinished != null) {
                AndroidUtilities.runOnUIThread(onFinished);
            }
            return;
        }
        long now = System.currentTimeMillis();
        if (!force && prefs.getBoolean(KEY_REGISTERED_RELAY, false) && (now - prefs.getLong(KEY_LAST_SYNC_MS, 0L)) < SYNC_INTERVAL_MS) {
            if (onFinished != null) {
                AndroidUtilities.runOnUIThread(onFinished);
            }
            return;
        }
        syncing = true;
        Utilities.globalQueue.postRunnable(() -> {
            try {
                if (!ensureKeys(prefs)) {
                    setLastError(prefs, "Keygen failed");
                    fallbackToStandardFcm(fcmToken);
                    return;
                }
                String deviceId = ensureDeviceId(prefs);
                String relayUrl = getRelayBaseUrl();
                JSONObject body = new JSONObject();
                body.put("device_id", deviceId);
                body.put("fcm_token", fcmToken);
                String cleanToken = BuildConfig.VAYU_STATS_TOKEN != null ? BuildConfig.VAYU_STATS_TOKEN.trim() : "";
                int code = postJson(relayUrl + "/push-register", body.toString(), cleanToken);
                if (code >= 200 && code < 300) {
                    String pub = prefs.getString(KEY_PUB_B64, "");
                    String auth = prefs.getString(KEY_AUTH_B64, "");
                    JSONObject keys = new JSONObject();
                    keys.put("p256dh", pub);
                    keys.put("auth", auth);
                    JSONObject webPushToken = new JSONObject();
                    webPushToken.put("endpoint", relayUrl + "/push/" + deviceId);
                    webPushToken.put("keys", keys);
                    String tokenJson = webPushToken.toString();
                    registerWebPushWithTelegram(appContext, tokenJson);
                    prefs.edit()
                            .putBoolean(KEY_REGISTERED_RELAY, true)
                            .putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis())
                            .putLong(KEY_LAST_TG_REG_MS, System.currentTimeMillis())
                            .putString(KEY_LAST_ERROR, "")
                            .apply();
                } else {
                    prefs.edit().putBoolean(KEY_REGISTERED_RELAY, false).putString(KEY_LAST_ERROR, "HTTP " + code).apply();
                    fallbackToStandardFcm(fcmToken);
                }
            } catch (Throwable t) {
                prefs.edit().putBoolean(KEY_REGISTERED_RELAY, false).putString(KEY_LAST_ERROR, t.getClass().getSimpleName()).apply();
                fallbackToStandardFcm(fcmToken);
            } finally {
                syncing = false;
                if (onFinished != null) {
                    AndroidUtilities.runOnUIThread(onFinished);
                }
            }
        });
    }

    public static void onToggleChanged(Context context, boolean enabled) {
        if (context == null) {
            return;
        }
        Context appContext = context.getApplicationContext();
        SharedPreferences prefs = getPrefs(appContext);
        String fcmToken = prefs.getString(KEY_FCM_TOKEN, "");
        if (enabled) {
            if (!TextUtils.isEmpty(fcmToken)) {
                onFcmToken(appContext, fcmToken, true);
            } else {
                ensureSynced(appContext);
            }
        } else {
            unregisterRelay(appContext);
            if (!TextUtils.isEmpty(fcmToken)) {
                fallbackToStandardFcm(fcmToken);
            }
        }
    }

    public static void unregisterRelay(Context context) {
        if (context == null) {
            return;
        }
        SharedPreferences prefs = getPrefs(context);
        String deviceId = prefs.getString(KEY_DEVICE_ID, "");
        String relayUrl = getRelayBaseUrl();
        prefs.edit().putBoolean(KEY_REGISTERED_RELAY, false).putLong(KEY_LAST_SYNC_MS, 0L).apply();
        if (TextUtils.isEmpty(deviceId) || TextUtils.isEmpty(relayUrl)) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("device_id", deviceId);
                String cleanToken = BuildConfig.VAYU_STATS_TOKEN != null ? BuildConfig.VAYU_STATS_TOKEN.trim() : "";
                postJson(relayUrl + "/push-unregister", body.toString(), cleanToken);
            } catch (Throwable ignored) {
            }
        });
    }

    private static void fallbackToStandardFcm(String fcmToken) {
        if (TextUtils.isEmpty(fcmToken)) {
            return;
        }
        allowingFallback = true;
        try {
            PushListenerController.sendRegistrationToServer(PushListenerController.PUSH_TYPE_FIREBASE, fcmToken);
        } finally {
            allowingFallback = false;
        }
    }

    private static void registerWebPushWithTelegram(Context context, String webPushJson) {
        SharedPreferences prefs = getPrefs(context);
        Utilities.stageQueue.postRunnable(() -> {
            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                UserConfig userConfig = UserConfig.getInstance(a);
                if (!userConfig.isClientActivated() || userConfig.getClientUserId() == 0) {
                    continue;
                }
                final int account = a;
                TL_account.registerDevice req = new TL_account.registerDevice();
                req.token_type = PUSH_TYPE_WEBPUSH;
                req.token = webPushJson;
                req.app_sandbox = false;
                req.no_muted = false;
                req.secret = new byte[0];
                for (int b = 0; b < UserConfig.MAX_ACCOUNT_COUNT; b++) {
                    UserConfig other = UserConfig.getInstance(b);
                    if (b != account && other.isClientActivated()) {
                        req.other_uids.add(other.getClientUserId());
                    }
                }
                ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> {
                    if (response instanceof TLRPC.TL_boolTrue) {
                        userConfig.registeredForPush = true;
                        SharedConfig.pushString = webPushJson;
                        SharedConfig.pushType = PUSH_TYPE_WEBPUSH;
                        SharedConfig.saveConfig();
                        userConfig.saveConfig(false);
                        prefs.edit().putString(KEY_LAST_TG_STATUS, "TG OK").apply();
                    } else if (error != null) {
                        prefs.edit().putString(KEY_LAST_TG_STATUS, "TG " + error.code + ": " + error.text).apply();
                    } else {
                        prefs.edit().putString(KEY_LAST_TG_STATUS, "TG false").apply();
                    }
                });
            }
        });
    }

    public static boolean handleRelayMessage(Context context, Map<String, String> data, long sentTime) {
        if (context == null || data == null || !"1".equals(data.get("vayu_relay"))) {
            return false;
        }
        if ("1".equals(data.get("vayu_test"))) {
            showTestNotification(context);
            return true;
        }
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = null;
        boolean holdAsync = false;
        try {
            if (pm != null) {
                wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "vayu:push_relay");
                wl.setReferenceCounted(false);
                wl.acquire(WAKE_LOCK_TIMEOUT_MS);
            }
            boolean handledPayload = false;
            if (!"1".equals(data.get("vayu_wakeup"))) {
                String bodyB64 = data.get("body_b64");
                if (!TextUtils.isEmpty(bodyB64)) {
                    String decrypted = decryptWebPush(context, bodyB64, data.get("content_encoding"), data.get("encryption"), data.get("crypto_key"));
                    if (!TextUtils.isEmpty(decrypted)) {
                        String inner = extractTelegramPayload(decrypted);
                        if (!TextUtils.isEmpty(inner) && !inner.trim().startsWith("{")) {
                            PushListenerController.processRemoteMessage(PushListenerController.PUSH_TYPE_FIREBASE, inner, sentTime);
                            handledPayload = true;
                        }
                    }
                }
            }
            if (!handledPayload) {
                holdAsync = true;
                for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                    if (UserConfig.getInstance(a).isClientActivated()) {
                        ConnectionsManager.getInstance(a).resumeNetworkMaybe();
                        ConnectionsManager.onInternalPushReceived(a);
                    }
                }
                final PowerManager.WakeLock held = wl;
                if (held != null) {
                    AndroidUtilities.runOnUIThread(() -> {
                        try {
                            if (held.isHeld()) {
                                held.release();
                            }
                        } catch (Throwable ignored) {
                        }
                    }, WAKE_HOLD_MS);
                }
            }
        } catch (Throwable ignored) {
            try {
                ConnectionsManager.getInstance(UserConfig.selectedAccount).resumeNetworkMaybe();
            } catch (Throwable ignored2) {
            }
        } finally {
            if (!holdAsync && wl != null && wl.isHeld()) {
                try {
                    wl.release();
                } catch (Throwable ignored) {
                }
            }
        }
        return true;
    }

    public static void sendTestPing(Context context, Runnable onSuccess, Runnable onFailure) {
        if (context == null || !isRelayConfigured()) {
            if (context != null) {
                setLastError(getPrefs(context), "Relay URL missing");
            }
            if (onFailure != null) {
                AndroidUtilities.runOnUIThread(onFailure);
            }
            return;
        }
        SharedPreferences prefs = getPrefs(context);
        String deviceId = prefs.getString(KEY_DEVICE_ID, "");
        if (TextUtils.isEmpty(deviceId) || !prefs.getBoolean(KEY_REGISTERED_RELAY, false)) {
            setLastError(prefs, "Not registered yet");
            if (onFailure != null) {
                AndroidUtilities.runOnUIThread(onFailure);
            }
            return;
        }
        String relayUrl = getRelayBaseUrl();
        Utilities.globalQueue.postRunnable(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("device_id", deviceId);
                String cleanToken = BuildConfig.VAYU_STATS_TOKEN != null ? BuildConfig.VAYU_STATS_TOKEN.trim() : "";
                int code = postJson(relayUrl + "/push-test", body.toString(), cleanToken);
                if (code >= 200 && code < 300) {
                    setLastError(prefs, "");
                    if (onSuccess != null) {
                        AndroidUtilities.runOnUIThread(onSuccess);
                    }
                } else {
                    setLastError(prefs, "Test HTTP " + code);
                    if (onFailure != null) {
                        AndroidUtilities.runOnUIThread(onFailure);
                    }
                }
            } catch (Throwable t) {
                setLastError(prefs, "Test " + t.getClass().getSimpleName());
                if (onFailure != null) {
                    AndroidUtilities.runOnUIThread(onFailure);
                }
            }
        });
    }

    private static void showTestNotification(Context context) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(TEST_CHANNEL_ID, "Instant Push Test", NotificationManager.IMPORTANCE_HIGH);
                nm.createNotificationChannel(ch);
            }
            NotificationCompat.Builder b = new NotificationCompat.Builder(context, TEST_CHANNEL_ID)
                    .setSmallIcon(R.drawable.notification)
                    .setContentTitle("Instant Push Working")
                    .setContentText("High-priority FCM relay delivered successfully.")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true);
            nm.notify(94012, b.build());
        } catch (Throwable ignored) {
        }
    }

    private static String extractTelegramPayload(String rawJson) {
        try {
            JSONObject obj = new JSONObject(rawJson);
            if (obj.has("p")) {
                return obj.optString("p", rawJson);
            }
            return rawJson;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String decryptWebPush(Context context, String bodyB64, String contentEncoding, String encryptionHeader, String cryptoKeyHeader) {
        try {
            SharedPreferences prefs = getPrefs(context);
            byte[] privBytes = b64UrlDecode(prefs.getString(KEY_PRIV_B64, ""));
            byte[] uaPub = b64UrlDecode(prefs.getString(KEY_PUB_B64, ""));
            byte[] authSecret = b64UrlDecode(prefs.getString(KEY_AUTH_B64, ""));
            byte[] body = Base64.decode(bodyB64, Base64.DEFAULT);
            if (privBytes.length == 0 || uaPub.length != 65 || authSecret.length != 16 || body.length < 18) {
                return null;
            }
            KeyFactory kf = KeyFactory.getInstance("EC");
            PrivateKey privKey = kf.generatePrivate(new PKCS8EncodedKeySpec(privBytes));
            ECParameterSpec params = ((ECPrivateKey) privKey).getParams();

            String enc = contentEncoding != null ? contentEncoding.toLowerCase() : "";
            if (enc.contains("aes128gcm") || TextUtils.isEmpty(cryptoKeyHeader)) {
                return decryptAes128Gcm(body, privKey, uaPub, authSecret, params);
            }
            return decryptAesGcmLegacy(body, privKey, uaPub, authSecret, params, encryptionHeader, cryptoKeyHeader);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String decryptAes128Gcm(byte[] body, PrivateKey privKey, byte[] uaPub, byte[] authSecret, ECParameterSpec params) throws Exception {
        if (body.length < 21) {
            return null;
        }
        byte[] salt = Arrays.copyOfRange(body, 0, 16);
        int idLen = body[20] & 0xFF;
        if (idLen != 65 || body.length < 21 + idLen + 17) {
            return null;
        }
        byte[] asPub = Arrays.copyOfRange(body, 21, 21 + idLen);
        byte[] ciphertext = Arrays.copyOfRange(body, 21 + idLen, body.length);

        byte[] shared = ecdh(privKey, asPub, params);
        byte[] prkKey = hkdfExtract(authSecret, shared);
        byte[] keyInfo = concat("WebPush: info\0".getBytes(StandardCharsets.US_ASCII), uaPub, asPub);
        byte[] ikm = hkdfExpand(prkKey, keyInfo, 32);
        byte[] prk = hkdfExtract(salt, ikm);
        byte[] cek = hkdfExpand(prk, "Content-Encoding: aes128gcm\0".getBytes(StandardCharsets.US_ASCII), 16);
        byte[] nonce = hkdfExpand(prk, "Content-Encoding: nonce\0".getBytes(StandardCharsets.US_ASCII), 12);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
        byte[] plain = cipher.doFinal(ciphertext);
        int end = plain.length;
        while (end > 0 && plain[end - 1] == 0) {
            end--;
        }
        if (end == 0 || plain[end - 1] != 2) {
            return null;
        }
        return new String(plain, 0, end - 1, StandardCharsets.UTF_8);
    }

    private static String decryptAesGcmLegacy(byte[] body, PrivateKey privKey, byte[] uaPub, byte[] authSecret, ECParameterSpec params, String encryptionHeader, String cryptoKeyHeader) throws Exception {
        String saltB64 = extractHeaderParam(encryptionHeader, "salt");
        String dhB64 = extractHeaderParam(cryptoKeyHeader, "dh");
        if (TextUtils.isEmpty(saltB64) || TextUtils.isEmpty(dhB64)) {
            return null;
        }
        byte[] salt = b64UrlDecode(saltB64);
        byte[] asPub = b64UrlDecode(dhB64);
        if (salt.length != 16 || asPub.length != 65) {
            return null;
        }
        byte[] shared = ecdh(privKey, asPub, params);
        byte[] prk = hkdfExtract(authSecret, shared);
        byte[] ikm = hkdfExpand(prk, "Content-Encoding: auth\0".getBytes(StandardCharsets.US_ASCII), 32);
        ByteArrayOutputStream ctxOut = new ByteArrayOutputStream();
        ctxOut.write("P-256\0".getBytes(StandardCharsets.US_ASCII));
        ctxOut.write(new byte[]{0, 65});
        ctxOut.write(uaPub);
        ctxOut.write(new byte[]{0, 65});
        ctxOut.write(asPub);
        byte[] context = ctxOut.toByteArray();
        byte[] prk2 = hkdfExtract(salt, ikm);
        byte[] cek = hkdfExpand(prk2, concat("Content-Encoding: aesgcm\0".getBytes(StandardCharsets.US_ASCII), context), 16);
        byte[] nonce = hkdfExpand(prk2, concat("Content-Encoding: nonce\0".getBytes(StandardCharsets.US_ASCII), context), 12);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
        byte[] plain = cipher.doFinal(body);
        if (plain.length < 2) {
            return null;
        }
        int padLen = ((plain[0] & 0xFF) << 8) | (plain[1] & 0xFF);
        int start = 2 + padLen;
        if (start > plain.length) {
            return null;
        }
        return new String(plain, start, plain.length - start, StandardCharsets.UTF_8);
    }

    private static String extractHeaderParam(String header, String name) {
        if (TextUtils.isEmpty(header)) {
            return "";
        }
        String[] parts = header.split("[;,]");
        String prefix = name + "=";
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.startsWith(prefix)) {
                return trimmed.substring(prefix.length()).trim();
            }
        }
        return "";
    }

    private static byte[] ecdh(PrivateKey privKey, byte[] peerUncompressed, ECParameterSpec params) throws Exception {
        if (peerUncompressed.length != 65 || peerUncompressed[0] != 4) {
            throw new IllegalArgumentException("Invalid EC point");
        }
        BigInteger x = new BigInteger(1, Arrays.copyOfRange(peerUncompressed, 1, 33));
        BigInteger y = new BigInteger(1, Arrays.copyOfRange(peerUncompressed, 33, 65));
        ECPublicKeySpec pubSpec = new ECPublicKeySpec(new ECPoint(x, y), params);
        PublicKey peerPub = KeyFactory.getInstance("EC").generatePublic(pubSpec);
        KeyAgreement ka = KeyAgreement.getInstance("ECDH");
        ka.init(privKey);
        ka.doPhase(peerPub, true);
        return ka.generateSecret();
    }

    private static byte[] hkdfExtract(byte[] salt, byte[] ikm) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(salt.length == 0 ? new byte[32] : salt, "HmacSHA256"));
        return mac.doFinal(ikm);
    }

    private static byte[] hkdfExpand(byte[] prk, byte[] info, int len) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(prk, "HmacSHA256"));
        mac.update(info);
        mac.update((byte) 1);
        byte[] okm = mac.doFinal();
        return Arrays.copyOf(okm, len);
    }

    private static byte[] encodeUncompressedPoint(ECPublicKey key) {
        byte[] x = toFixed32(key.getW().getAffineX());
        byte[] y = toFixed32(key.getW().getAffineY());
        byte[] out = new byte[65];
        out[0] = 4;
        System.arraycopy(x, 0, out, 1, 32);
        System.arraycopy(y, 0, out, 33, 32);
        return out;
    }

    private static byte[] toFixed32(BigInteger v) {
        byte[] raw = v.toByteArray();
        if (raw.length == 32) {
            return raw;
        }
        byte[] out = new byte[32];
        if (raw.length > 32) {
            System.arraycopy(raw, raw.length - 32, out, 0, 32);
        } else {
            System.arraycopy(raw, 0, out, 32 - raw.length, raw.length);
        }
        return out;
    }

    private static byte[] concat(byte[]... parts) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] p : parts) {
            out.write(p);
        }
        return out.toByteArray();
    }

    private static String b64Url(byte[] data) {
        return Base64.encodeToString(data, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
    }

    private static byte[] b64UrlDecode(String s) {
        if (TextUtils.isEmpty(s)) {
            return new byte[0];
        }
        return Base64.decode(s, Base64.URL_SAFE | Base64.NO_WRAP);
    }

    private static int postJson(String endpoint, String jsonBody, String token) throws Exception {
        HttpURLConnection conn = null;
        try {
            byte[] body = jsonBody.getBytes(StandardCharsets.UTF_8);
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(HTTP_TIMEOUT_MS);
            conn.setReadTimeout(HTTP_TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setFixedLengthStreamingMode(body.length);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            if (!TextUtils.isEmpty(token)) {
                conn.setRequestProperty("X-Vayu-Token", token);
            }
            try (OutputStream out = conn.getOutputStream()) {
                out.write(body);
                out.flush();
            }
            return conn.getResponseCode();
        } finally {
            if (conn != null) {
                try {
                    conn.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
