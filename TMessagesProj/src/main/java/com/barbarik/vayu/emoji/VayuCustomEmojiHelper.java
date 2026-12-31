package com.barbarik.vayu.emoji;

import android.graphics.Paint;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.URLSpan;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.AnimatedEmojiSpan;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class VayuCustomEmojiHelper {

    public static final String URL_PREFIX = "https://vayu.barbarik.dev/e/";
    private static final Pattern URL_PATTERN = Pattern.compile("^https://vayu\\.barbarik\\.dev/e/(\\d+)$");
    private static final Pattern BIO_MD_PATTERN = Pattern.compile("\\[([^\\]]+)]\\(https://vayu\\.barbarik\\.dev/e/(\\d+)\\)");

    private VayuCustomEmojiHelper() {
    }

    public static long extractDocumentId(String url) {
        if (TextUtils.isEmpty(url) || !url.startsWith(URL_PREFIX)) {
            return 0L;
        }
        Matcher m = URL_PATTERN.matcher(url);
        if (!m.matches()) {
            return 0L;
        }
        try {
            long id = Long.parseLong(m.group(1));
            return id > 0L ? id : 0L;
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    public static boolean isVayuEmojiUrl(String url) {
        return extractDocumentId(url) > 0L;
    }

    public static boolean hasVayuEmojiUrl(ArrayList<TLRPC.MessageEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return false;
        }
        for (int i = 0; i < entities.size(); i++) {
            TLRPC.MessageEntity e = entities.get(i);
            if (e instanceof TLRPC.TL_messageEntityTextUrl && e.url != null && e.url.startsWith(URL_PREFIX) && isVayuEmojiUrl(e.url)) {
                return true;
            }
        }
        return false;
    }

    public static boolean encodeOutgoingEntities(ArrayList<TLRPC.MessageEntity> entities, boolean isRealPremium) {
        if (!VayuConfig.isVayuCustomEmojisEnabled() || isRealPremium || entities == null || entities.isEmpty()) {
            return false;
        }
        boolean encoded = false;
        for (int i = 0; i < entities.size(); i++) {
            TLRPC.MessageEntity e = entities.get(i);
            if (e instanceof TLRPC.TL_messageEntityCustomEmoji) {
                TLRPC.TL_messageEntityCustomEmoji ce = (TLRPC.TL_messageEntityCustomEmoji) e;
                TLRPC.TL_messageEntityTextUrl urlEntity = new TLRPC.TL_messageEntityTextUrl();
                urlEntity.offset = ce.offset;
                urlEntity.length = ce.length;
                urlEntity.url = URL_PREFIX + ce.document_id;
                entities.set(i, urlEntity);
                encoded = true;
            }
        }
        return encoded;
    }

    public static boolean decodeIncomingEntities(ArrayList<TLRPC.MessageEntity> entities) {
        if (!VayuConfig.isVayuCustomEmojisEnabled() || entities == null || entities.isEmpty()) {
            return false;
        }
        boolean decoded = false;
        for (int i = 0; i < entities.size(); i++) {
            TLRPC.MessageEntity e = entities.get(i);
            if (e instanceof TLRPC.TL_messageEntityTextUrl) {
                long docId = extractDocumentId(e.url);
                if (docId > 0L) {
                    TLRPC.TL_messageEntityCustomEmoji ce = new TLRPC.TL_messageEntityCustomEmoji();
                    ce.offset = e.offset;
                    ce.length = e.length;
                    ce.document_id = docId;
                    ce.local = true;
                    entities.set(i, ce);
                    decoded = true;
                }
            }
        }
        return decoded;
    }

    public static ArrayList<TLRPC.MessageEntity> decodedCopy(ArrayList<TLRPC.MessageEntity> entities) {
        if (entities == null || entities.isEmpty() || !VayuConfig.isVayuCustomEmojisEnabled()) {
            return entities;
        }
        if (!hasVayuEmojiUrl(entities)) {
            return entities;
        }
        ArrayList<TLRPC.MessageEntity> copy = new ArrayList<>(entities);
        decodeIncomingEntities(copy);
        return copy;
    }

    public static String encodeBioSpans(CharSequence input) {
        if (TextUtils.isEmpty(input)) {
            return "";
        }
        if (!(input instanceof Spanned) || !VayuConfig.isVayuCustomEmojisEnabled()) {
            return input.toString();
        }
        Spanned spanned = (Spanned) input;
        AnimatedEmojiSpan[] spans = spanned.getSpans(0, spanned.length(), AnimatedEmojiSpan.class);
        if (spans == null || spans.length == 0) {
            return input.toString();
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(input);
        AnimatedEmojiSpan[] sorted = sb.getSpans(0, sb.length(), AnimatedEmojiSpan.class);
        java.util.Arrays.sort(sorted, (a, b) -> Integer.compare(sb.getSpanStart(b), sb.getSpanStart(a)));
        for (AnimatedEmojiSpan span : sorted) {
            int start = sb.getSpanStart(span);
            int end = sb.getSpanEnd(span);
            if (start < 0 || end <= start || span.documentId <= 0L) {
                continue;
            }
            String fallback = sb.subSequence(start, end).toString();
            String encoded = "[" + fallback + "](" + URL_PREFIX + span.documentId + ")";
            sb.replace(start, end, encoded);
        }
        return sb.toString();
    }

    public static void applyBioCustomEmojis(SpannableStringBuilder builder, Paint.FontMetricsInt fontMetricsInt) {
        if (builder == null || builder.length() == 0 || !VayuConfig.isVayuCustomEmojisEnabled()) {
            return;
        }
        Matcher m = BIO_MD_PATTERN.matcher(builder.toString());
        ArrayList<int[]> ranges = new ArrayList<>();
        ArrayList<String> fallbacks = new ArrayList<>();
        ArrayList<Long> docIds = new ArrayList<>();
        while (m.find()) {
            try {
                long docId = Long.parseLong(m.group(2));
                if (docId > 0L) {
                    ranges.add(new int[]{m.start(), m.end()});
                    fallbacks.add(m.group(1));
                    docIds.add(docId);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        for (int i = ranges.size() - 1; i >= 0; i--) {
            int[] r = ranges.get(i);
            String fallback = fallbacks.get(i);
            long docId = docIds.get(i);
            URLSpan[] oldUrls = builder.getSpans(r[0], r[1], URLSpan.class);
            if (oldUrls != null) {
                for (URLSpan u : oldUrls) {
                    builder.removeSpan(u);
                }
            }
            builder.replace(r[0], r[1], fallback);
            AnimatedEmojiSpan span = new AnimatedEmojiSpan(docId, 1.0f, fontMetricsInt);
            span.local = true;
            builder.setSpan(span, r[0], r[0] + fallback.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        URLSpan[] remaining = builder.getSpans(0, builder.length(), URLSpan.class);
        if (remaining != null) {
            for (URLSpan u : remaining) {
                long docId = extractDocumentId(u.getURL());
                if (docId > 0L) {
                    int s = builder.getSpanStart(u);
                    int e = builder.getSpanEnd(u);
                    builder.removeSpan(u);
                    if (s >= 0 && e > s) {
                        AnimatedEmojiSpan span = new AnimatedEmojiSpan(docId, 1.0f, fontMetricsInt);
                        span.local = true;
                        builder.setSpan(span, s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                }
            }
        }
    }

    public static void applyBioCustomEmojisToEditable(SpannableStringBuilder builder, Paint.FontMetricsInt fontMetricsInt) {
        applyBioCustomEmojis(builder, fontMetricsInt);
    }

    public static TLRPC.EmojiStatus getLocalEmojiStatusOrFallback(TLRPC.EmojiStatus serverStatus) {
        if (!VayuConfig.isVayuCustomEmojisEnabled()) {
            return serverStatus;
        }
        long docId = VayuConfig.getLocalEmojiStatusDocId();
        if (docId <= 0L) {
            return serverStatus;
        }
        TLRPC.TL_emojiStatus status = new TLRPC.TL_emojiStatus();
        status.document_id = docId;
        return status;
    }

    public static long getLocalEmojiStatusDocId() {
        return VayuConfig.isVayuCustomEmojisEnabled() ? VayuConfig.getLocalEmojiStatusDocId() : 0L;
    }

    public static void saveLocalEmojiStatus(long docId) {
        VayuConfig.setLocalEmojiStatusDocId(Math.max(0L, docId));
    }

    public static CharSequence stripBioEncodingIfNeeded(String rawBio) {
        if (rawBio == null || !VayuConfig.isVayuCustomEmojisEnabled()) {
            return rawBio;
        }
        return rawBio;
    }
}
