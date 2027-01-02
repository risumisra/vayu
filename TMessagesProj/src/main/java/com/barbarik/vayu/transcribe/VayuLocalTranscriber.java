package com.barbarik.vayu.transcribe;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioFormat;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;

import java.io.File;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public final class VayuLocalTranscriber {

    private static final String PREFS_NAME = "vayu_local_transcripts";
    private static final int TARGET_SAMPLE_RATE = 16000;

    public interface Callback {
        void onResult(String text);
        void onError(String message);
    }

    public interface QuoteHandler {
        void onQuote(MessageObject messageObject, String quotedText);
    }

    private VayuLocalTranscriber() {
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String getCachedTranscript(Context context, long dialogId, int msgId) {
        if (context == null || msgId <= 0) {
            return null;
        }
        String val = getPrefs(context).getString(dialogId + "_" + msgId, null);
        return TextUtils.isEmpty(val) ? null : val;
    }

    private static void saveTranscript(Context context, long dialogId, int msgId, String text) {
        if (context == null || msgId <= 0 || TextUtils.isEmpty(text)) {
            return;
        }
        getPrefs(context).edit().putString(dialogId + "_" + msgId, text).apply();
    }

    public static void transcribe(Context context, MessageObject messageObject, Callback callback) {
        if (context == null || messageObject == null || messageObject.messageOwner == null) {
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onError("Invalid message"));
            }
            return;
        }
        long dialogId = messageObject.getDialogId();
        int msgId = messageObject.getId();
        String cached = getCachedTranscript(context, dialogId, msgId);
        if (!TextUtils.isEmpty(cached)) {
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onResult(cached));
            }
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onError("On-device speech recognition requires Android 13+ and an installed system speech pack."));
            }
            return;
        }
        if (!VayuConfig.isLocalTranscriptionFallbackEnabled()) {
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onError("On-device transcription fallback is disabled in Vayu Preferences."));
            }
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            File file = FileLoader.getInstance(UserConfig.selectedAccount).getPathToMessage(messageObject.messageOwner);
            if (file == null || !file.exists()) {
                AndroidUtilities.runOnUIThread(() -> {
                    if (callback != null) {
                        callback.onError("Download the voice or video message first.");
                    }
                });
                return;
            }
            runOnDevicePipeRecognition(context.getApplicationContext(), file, dialogId, msgId, callback);
        });
    }

    private static void runOnDevicePipeRecognition(Context context, File mediaFile, long dialogId, int msgId, Callback callback) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        ParcelFileDescriptor[] pipe;
        try {
            pipe = ParcelFileDescriptor.createPipe();
        } catch (Exception e) {
            AndroidUtilities.runOnUIThread(() -> {
                if (callback != null) {
                    callback.onError("Unable to create audio pipe");
                }
            });
            return;
        }
        final ParcelFileDescriptor readEnd = pipe[0];
        final ParcelFileDescriptor writeEnd = pipe[1];
        final AtomicBoolean finished = new AtomicBoolean(false);
        final StringBuilder collected = new StringBuilder();

        AndroidUtilities.runOnUIThread(() -> {
            SpeechRecognizer recognizer = null;
            try {
                if (SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
                    recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context);
                } else if (SpeechRecognizer.isRecognitionAvailable(context)) {
                    recognizer = SpeechRecognizer.createSpeechRecognizer(context);
                } else {
                    closeQuietly(readEnd);
                    closeQuietly(writeEnd);
                    if (callback != null) {
                        callback.onError("On-device speech recognition requires Android 13+ and an installed system speech pack.");
                    }
                    return;
                }
            } catch (Throwable t) {
                closeQuietly(readEnd);
                closeQuietly(writeEnd);
                if (callback != null) {
                    callback.onError("On-device speech recognition requires Android 13+ and an installed system speech pack.");
                }
                return;
            }

            final SpeechRecognizer activeRecognizer = recognizer;
            activeRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                }

                @Override
                public void onBeginningOfSpeech() {
                }

                @Override
                public void onRmsChanged(float rmsdB) {
                }

                @Override
                public void onBufferReceived(byte[] buffer) {
                }

                @Override
                public void onEndOfSpeech() {
                }

                @Override
                public void onError(int error) {
                    if (!finished.compareAndSet(false, true)) {
                        return;
                    }
                    cleanup(activeRecognizer, readEnd, writeEnd);
                    String best = collected.toString().trim();
                    if (!best.isEmpty()) {
                        saveTranscript(context, dialogId, msgId, best);
                        if (callback != null) {
                            callback.onResult(best);
                        }
                    } else if (callback != null) {
                        callback.onError("On-device speech recognition requires Android 13+ and an installed system speech pack.");
                    }
                }

                @Override
                public void onResults(Bundle results) {
                    if (!finished.compareAndSet(false, true)) {
                        return;
                    }
                    ArrayList<String> matches = results != null ? results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    if (matches != null && !matches.isEmpty() && !TextUtils.isEmpty(matches.get(0))) {
                        collected.setLength(0);
                        collected.append(matches.get(0));
                    }
                    cleanup(activeRecognizer, readEnd, writeEnd);
                    String finalText = collected.toString().trim();
                    if (!finalText.isEmpty()) {
                        saveTranscript(context, dialogId, msgId, finalText);
                        if (callback != null) {
                            callback.onResult(finalText);
                        }
                    } else if (callback != null) {
                        callback.onError("No speech detected.");
                    }
                }

                @Override
                public void onPartialResults(Bundle partialResults) {
                    ArrayList<String> matches = partialResults != null ? partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    if (matches != null && !matches.isEmpty() && !TextUtils.isEmpty(matches.get(0))) {
                        collected.setLength(0);
                        collected.append(matches.get(0));
                    }
                }

                @Override
                public void onEvent(int eventType, Bundle params) {
                }
            });

            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING, RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY);
            intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readEnd);
            intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT);
            intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, TARGET_SAMPLE_RATE);
            intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1);
            try {
                activeRecognizer.startListening(intent);
            } catch (Throwable t) {
                if (finished.compareAndSet(false, true)) {
                    cleanup(activeRecognizer, readEnd, writeEnd);
                    if (callback != null) {
                        callback.onError("Speech recognizer failed to start.");
                    }
                }
                return;
            }

            Utilities.globalQueue.postRunnable(() -> {
                try (OutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(writeEnd)) {
                    decodeAudioToPcm16kMono(mediaFile, out);
                    out.flush();
                } catch (Throwable ignored) {
                }
            });
        });
    }

    private static void decodeAudioToPcm16kMono(File inputFile, OutputStream out) throws Exception {
        MediaExtractor extractor = new MediaExtractor();
        MediaCodec codec = null;
        try {
            extractor.setDataSource(inputFile.getAbsolutePath());
            int audioTrack = -1;
            MediaFormat format = null;
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                MediaFormat f = extractor.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) {
                    audioTrack = i;
                    format = f;
                    break;
                }
            }
            if (audioTrack < 0 || format == null) {
                return;
            }
            extractor.selectTrack(audioTrack);
            String mime = format.getString(MediaFormat.KEY_MIME);
            codec = MediaCodec.createDecoderByType(mime);
            codec.configure(format, null, null, 0);
            codec.start();
            int srcRate = format.containsKey(MediaFormat.KEY_SAMPLE_RATE) ? format.getInteger(MediaFormat.KEY_SAMPLE_RATE) : TARGET_SAMPLE_RATE;
            int srcChannels = format.containsKey(MediaFormat.KEY_CHANNEL_COUNT) ? format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 1;

            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean inputDone = false;
            boolean outputDone = false;
            while (!outputDone) {
                if (!inputDone) {
                    int inIdx = codec.dequeueInputBuffer(10_000L);
                    if (inIdx >= 0) {
                        ByteBuffer inBuf = codec.getInputBuffer(inIdx);
                        if (inBuf != null) {
                            int sampleSize = extractor.readSampleData(inBuf, 0);
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                                inputDone = true;
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.getSampleTime(), 0);
                                extractor.advance();
                            }
                        }
                    }
                }
                int outIdx = codec.dequeueOutputBuffer(info, 10_000L);
                if (outIdx >= 0) {
                    if (info.size > 0) {
                        ByteBuffer outBuf = codec.getOutputBuffer(outIdx);
                        if (outBuf != null) {
                            byte[] raw = new byte[info.size];
                            outBuf.position(info.offset);
                            outBuf.get(raw, 0, info.size);
                            byte[] pcm = downmixAndResample(raw, srcRate, srcChannels);
                            out.write(pcm);
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true;
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    outputDone = true;
                }
            }
        } finally {
            if (codec != null) {
                try {
                    codec.stop();
                } catch (Throwable ignored) {
                }
                try {
                    codec.release();
                } catch (Throwable ignored) {
                }
            }
            try {
                extractor.release();
            } catch (Throwable ignored) {
            }
        }
    }

    private static byte[] downmixAndResample(byte[] raw, int srcRate, int srcChannels) {
        int totalSamples = raw.length / 2;
        int frames = srcChannels > 0 ? totalSamples / srcChannels : totalSamples;
        if (frames <= 0) {
            return new byte[0];
        }
        ByteBuffer in = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
        short[] mono = new short[frames];
        for (int i = 0; i < frames; i++) {
            int sum = 0;
            for (int c = 0; c < srcChannels; c++) {
                int idx = (i * srcChannels + c) * 2;
                if (idx + 1 < raw.length) {
                    sum += in.getShort(idx);
                }
            }
            mono[i] = (short) (sum / Math.max(1, srcChannels));
        }
        if (srcRate == TARGET_SAMPLE_RATE || srcRate <= 0) {
            return shortsToBytes(mono);
        }
        int outFrames = Math.max(1, (int) ((long) frames * TARGET_SAMPLE_RATE / srcRate));
        short[] resampled = new short[outFrames];
        for (int i = 0; i < outFrames; i++) {
            int srcIdx = Math.min(frames - 1, (int) ((long) i * srcRate / TARGET_SAMPLE_RATE));
            resampled[i] = mono[srcIdx];
        }
        return shortsToBytes(resampled);
    }

    private static byte[] shortsToBytes(short[] samples) {
        byte[] out = new byte[samples.length * 2];
        ByteBuffer bb = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN);
        for (short s : samples) {
            bb.putShort(s);
        }
        return out;
    }

    public static void showTranscriptionActionsDialog(Activity activity, MessageObject messageObject, String transcript, QuoteHandler onQuote) {
        if (activity == null || TextUtils.isEmpty(transcript)) {
            return;
        }
        ScrollView scroll = new ScrollView(activity);
        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        container.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(8));
        TextView textView = new TextView(activity);
        textView.setText(transcript);
        textView.setTextIsSelectable(true);
        textView.setTextSize(15);
        textView.setLineSpacing(AndroidUtilities.dp(3), 1f);
        textView.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        container.addView(textView);
        scroll.addView(container);

        new AlertDialog.Builder(activity)
                .setTitle("Transcription")
                .setView(scroll)
                .setNeutralButton("Copy", (d, w) -> {
                    String chosen = getSelectedOrFull(textView, transcript);
                    ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("Transcription", chosen));
                        Toast.makeText(activity, "Transcription copied", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Close", null)
                .setPositiveButton("Quote", (d, w) -> {
                    if (onQuote != null) {
                        onQuote.onQuote(messageObject, getSelectedOrFull(textView, transcript));
                    }
                })
                .show();
    }

    private static String getSelectedOrFull(TextView tv, String fallback) {
        int start = tv.getSelectionStart();
        int end = tv.getSelectionEnd();
        if (start >= 0 && end > start && end <= tv.getText().length()) {
            String sub = tv.getText().subSequence(start, end).toString().trim();
            if (!sub.isEmpty()) {
                return sub;
            }
        }
        return fallback;
    }

    private static void cleanup(SpeechRecognizer recognizer, ParcelFileDescriptor readEnd, ParcelFileDescriptor writeEnd) {
        closeQuietly(readEnd);
        closeQuietly(writeEnd);
        if (recognizer != null) {
            try {
                recognizer.destroy();
            } catch (Throwable ignored) {
            }
        }
    }

    private static void closeQuietly(ParcelFileDescriptor pfd) {
        if (pfd != null) {
            try {
                pfd.close();
            } catch (Throwable ignored) {
            }
        }
    }
}
