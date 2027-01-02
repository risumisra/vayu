package com.barbarik.vayu.format;

import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.util.LruCache;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.tgnet.TLRPC;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public final class PlainFontsNormalizer {

    private static final Map<Integer, Character> SMALL_CAPS_MAP = new HashMap<>();
    private static final Map<Integer, Character> LOOKALIKE_MAP = new HashMap<>();
    private static final LruCache<String, String> NAME_CACHE = new LruCache<>(1024);
    private static final LruCache<String, String> MESSAGE_CACHE = new LruCache<>(512);

    static {
        SMALL_CAPS_MAP.put(0x1D00, 'a');
        SMALL_CAPS_MAP.put(0x0299, 'b');
        SMALL_CAPS_MAP.put(0x1D04, 'c');
        SMALL_CAPS_MAP.put(0x1D05, 'd');
        SMALL_CAPS_MAP.put(0x1D07, 'e');
        SMALL_CAPS_MAP.put(0xA730, 'f');
        SMALL_CAPS_MAP.put(0x0262, 'g');
        SMALL_CAPS_MAP.put(0x029C, 'h');
        SMALL_CAPS_MAP.put(0x026A, 'i');
        SMALL_CAPS_MAP.put(0x1D0A, 'j');
        SMALL_CAPS_MAP.put(0x1D0B, 'k');
        SMALL_CAPS_MAP.put(0x029F, 'l');
        SMALL_CAPS_MAP.put(0x1D0D, 'm');
        SMALL_CAPS_MAP.put(0x0274, 'n');
        SMALL_CAPS_MAP.put(0x1D0F, 'o');
        SMALL_CAPS_MAP.put(0x1D18, 'p');
        SMALL_CAPS_MAP.put(0x01EB, 'q');
        SMALL_CAPS_MAP.put(0x0280, 'r');
        SMALL_CAPS_MAP.put(0xA731, 's');
        SMALL_CAPS_MAP.put(0x1D1B, 't');
        SMALL_CAPS_MAP.put(0x1D1C, 'u');
        SMALL_CAPS_MAP.put(0x1D20, 'v');
        SMALL_CAPS_MAP.put(0x1D21, 'w');
        SMALL_CAPS_MAP.put(0x028F, 'y');
        SMALL_CAPS_MAP.put(0x1D22, 'z');
        SMALL_CAPS_MAP.put(0x0251, 'a');
        SMALL_CAPS_MAP.put(0x0260, 'g');
        SMALL_CAPS_MAP.put(0x0271, 'm');
        SMALL_CAPS_MAP.put(0x0275, 'o');
        SMALL_CAPS_MAP.put(0x0282, 's');
        SMALL_CAPS_MAP.put(0x0290, 'z');

        LOOKALIKE_MAP.put((int) '\u03B1', 'a');
        LOOKALIKE_MAP.put((int) '\u03B2', 'b');
        LOOKALIKE_MAP.put((int) '\u03B4', 'd');
        LOOKALIKE_MAP.put((int) '\u03B5', 'e');
        LOOKALIKE_MAP.put((int) '\u03B7', 'n');
        LOOKALIKE_MAP.put((int) '\u03B9', 'i');
        LOOKALIKE_MAP.put((int) '\u03AF', 'i');
        LOOKALIKE_MAP.put((int) '\u03BA', 'k');
        LOOKALIKE_MAP.put((int) '\u03BB', 'l');
        LOOKALIKE_MAP.put((int) '\u03BC', 'm');
        LOOKALIKE_MAP.put((int) '\u03BD', 'v');
        LOOKALIKE_MAP.put((int) '\u03BF', 'o');
        LOOKALIKE_MAP.put((int) '\u03C1', 'p');
        LOOKALIKE_MAP.put((int) '\u03C3', 's');
        LOOKALIKE_MAP.put((int) '\u03C2', 'c');
        LOOKALIKE_MAP.put((int) '\u03C4', 't');
        LOOKALIKE_MAP.put((int) '\u03C5', 'u');
        LOOKALIKE_MAP.put((int) '\u03C7', 'x');
        LOOKALIKE_MAP.put((int) '\u03C9', 'w');
        LOOKALIKE_MAP.put((int) '\u0391', 'A');
        LOOKALIKE_MAP.put((int) '\u0392', 'B');
        LOOKALIKE_MAP.put((int) '\u0395', 'E');
        LOOKALIKE_MAP.put((int) '\u0396', 'Z');
        LOOKALIKE_MAP.put((int) '\u0397', 'H');
        LOOKALIKE_MAP.put((int) '\u0399', 'I');
        LOOKALIKE_MAP.put((int) '\u039A', 'K');
        LOOKALIKE_MAP.put((int) '\u039C', 'M');
        LOOKALIKE_MAP.put((int) '\u039D', 'N');
        LOOKALIKE_MAP.put((int) '\u039F', 'O');
        LOOKALIKE_MAP.put((int) '\u03A1', 'P');
        LOOKALIKE_MAP.put((int) '\u03A4', 'T');
        LOOKALIKE_MAP.put((int) '\u03A7', 'X');
        LOOKALIKE_MAP.put((int) '\u0430', 'a');
        LOOKALIKE_MAP.put((int) '\u0432', 'b');
        LOOKALIKE_MAP.put((int) '\u0441', 'c');
        LOOKALIKE_MAP.put((int) '\u0435', 'e');
        LOOKALIKE_MAP.put((int) '\u0454', 'e');
        LOOKALIKE_MAP.put((int) '\u043D', 'h');
        LOOKALIKE_MAP.put((int) '\u0456', 'i');
        LOOKALIKE_MAP.put((int) '\u043A', 'k');
        LOOKALIKE_MAP.put((int) '\u043C', 'm');
        LOOKALIKE_MAP.put((int) '\u043E', 'o');
        LOOKALIKE_MAP.put((int) '\u0440', 'p');
        LOOKALIKE_MAP.put((int) '\u0442', 't');
        LOOKALIKE_MAP.put((int) '\u0443', 'y');
        LOOKALIKE_MAP.put((int) '\u0445', 'x');
        LOOKALIKE_MAP.put((int) '\u0410', 'A');
        LOOKALIKE_MAP.put((int) '\u0412', 'B');
        LOOKALIKE_MAP.put((int) '\u0421', 'C');
        LOOKALIKE_MAP.put((int) '\u0415', 'E');
        LOOKALIKE_MAP.put((int) '\u041D', 'H');
        LOOKALIKE_MAP.put((int) '\u0406', 'I');
        LOOKALIKE_MAP.put((int) '\u041A', 'K');
        LOOKALIKE_MAP.put((int) '\u041C', 'M');
        LOOKALIKE_MAP.put((int) '\u041E', 'O');
        LOOKALIKE_MAP.put((int) '\u0420', 'P');
        LOOKALIKE_MAP.put((int) '\u0422', 'T');
        LOOKALIKE_MAP.put((int) '\u0425', 'X');
    }

    public static final class MappedResult {
        public final String text;
        public final int[] offsetMap;

        MappedResult(String text, int[] offsetMap) {
            this.text = text;
            this.offsetMap = offsetMap;
        }
    }

    private PlainFontsNormalizer() {
    }

    public static String normalizeName(String text) {
        return normalizeName(text, false);
    }

    public static String normalizeName(String text, boolean isChannel) {
        if (TextUtils.isEmpty(text)) {
            return text;
        }
        if (isChannel && VayuConfig.getPlainFontsScope() == VayuConfig.PLAIN_FONTS_SCOPE_CHAT_TAB_ONLY) {
            return text;
        }
        boolean doFonts = VayuConfig.isPlainFontsNamesEnabled();
        boolean doEmoji = VayuConfig.isStripNameEmojisEnabled();
        boolean doSpaces = VayuConfig.isStripNameExtraSpacesEnabled();
        boolean doSigns = VayuConfig.isStripNameExtraSignsEnabled();
        if (!doFonts && !doEmoji && !doSpaces && !doSigns) {
            return text;
        }
        boolean doAgg = VayuConfig.isAggressiveLookalikeFilterEnabled();
        String cacheKey = (doFonts ? "F" : "") + (doEmoji ? "E" : "") + (doSpaces ? "S" : "") + (doSigns ? "G" : "") + (doAgg ? "A" : "") + ":" + text;
        String cached = NAME_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        try {
            String result = text;
            if (doFonts) {
                result = normalizeWithMap(result, doAgg).text;
            }
            if (doEmoji) {
                result = stripEmojis(result);
            }
            if (doSigns) {
                result = stripExtraSigns(result);
            }
            if (doSpaces) {
                result = stripExtraSpacesAndPadding(result);
            }
            String out = TextUtils.isEmpty(result) ? text : result;
            NAME_CACHE.put(cacheKey, out);
            return out;
        } catch (Throwable ignored) {
            return text;
        }
    }

    public static CharSequence normalizeName(CharSequence text) {
        return normalizeName(text, false);
    }

    public static CharSequence normalizeName(CharSequence text, boolean isChannel) {
        if (TextUtils.isEmpty(text)) {
            return text;
        }
        if (isChannel && VayuConfig.getPlainFontsScope() == VayuConfig.PLAIN_FONTS_SCOPE_CHAT_TAB_ONLY) {
            return text;
        }
        boolean doFonts = VayuConfig.isPlainFontsNamesEnabled();
        boolean doEmoji = VayuConfig.isStripNameEmojisEnabled();
        boolean doSpaces = VayuConfig.isStripNameExtraSpacesEnabled();
        boolean doSigns = VayuConfig.isStripNameExtraSignsEnabled();
        if (!doFonts && !doEmoji && !doSpaces && !doSigns) {
            return text;
        }
        try {
            if (text instanceof Spannable && !doEmoji && !doSigns && !doSpaces) {
                return normalizeSpannable((Spannable) text, VayuConfig.isAggressiveLookalikeFilterEnabled());
            }
            String res = normalizeName(text.toString(), isChannel);
            return TextUtils.isEmpty(res) ? text : res;
        } catch (Throwable ignored) {
            return text;
        }
    }

    public static String normalizeMessage(String text) {
        return normalizeMessage(text, false);
    }

    public static String normalizeMessage(String text, boolean isChannel) {
        if (!VayuConfig.isPlainFontsMessagesEnabled() || TextUtils.isEmpty(text)) {
            return text;
        }
        if (isChannel && VayuConfig.getPlainFontsScope() == VayuConfig.PLAIN_FONTS_SCOPE_CHAT_TAB_ONLY) {
            return text;
        }
        boolean doAgg = VayuConfig.isAggressiveLookalikeFilterEnabled();
        String cacheKey = (doAgg ? "A:" : "N:") + text;
        String cached = MESSAGE_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        try {
            String out = normalizeWithMap(text, doAgg).text;
            MESSAGE_CACHE.put(cacheKey, out);
            return out;
        } catch (Throwable ignored) {
            return text;
        }
    }

    public static CharSequence normalizeMessage(CharSequence text) {
        return normalizeMessage(text, false);
    }

    public static CharSequence normalizeMessage(CharSequence text, boolean isChannel) {
        if (!VayuConfig.isPlainFontsMessagesEnabled() || TextUtils.isEmpty(text)) {
            return text;
        }
        if (isChannel && VayuConfig.getPlainFontsScope() == VayuConfig.PLAIN_FONTS_SCOPE_CHAT_TAB_ONLY) {
            return text;
        }
        try {
            if (text instanceof Spannable) {
                return normalizeSpannable((Spannable) text, VayuConfig.isAggressiveLookalikeFilterEnabled());
            }
            return normalizeWithMap(text.toString(), VayuConfig.isAggressiveLookalikeFilterEnabled()).text;
        } catch (Throwable ignored) {
            return text;
        }
    }

    public static String normalizeMessageAndRemapEntities(String text, ArrayList<TLRPC.MessageEntity> entities) {
        if (!VayuConfig.isPlainFontsMessagesEnabled() || TextUtils.isEmpty(text)) {
            return text;
        }
        try {
            MappedResult res = normalizeWithMap(text, VayuConfig.isAggressiveLookalikeFilterEnabled());
            if (entities != null && !entities.isEmpty() && !res.text.equals(text)) {
                int origLen = text.length();
                int newLen = res.text.length();
                int mapLen = res.offsetMap.length;
                for (int i = entities.size() - 1; i >= 0; i--) {
                    TLRPC.MessageEntity e = entities.get(i);
                    if (e == null) {
                        entities.remove(i);
                        continue;
                    }
                    int s = Math.max(0, Math.min(origLen, e.offset));
                    int end = Math.max(s, Math.min(origLen, e.offset + e.length));
                    int si = Math.max(0, Math.min(mapLen - 1, s));
                    int ei = Math.max(si, Math.min(mapLen - 1, end));
                    int newStart = Math.max(0, Math.min(newLen, res.offsetMap[si]));
                    int newEnd = Math.max(newStart, Math.min(newLen, res.offsetMap[ei]));
                    newStart = clampToCodePointBoundary(res.text, newStart);
                    newEnd = clampToCodePointBoundary(res.text, newEnd);
                    if (newEnd < newStart) {
                        newEnd = newStart;
                    }
                    if (newEnd == newStart && e.length > 0) {
                        entities.remove(i);
                    } else {
                        e.offset = newStart;
                        e.length = newEnd - newStart;
                    }
                }
            }
            return res.text;
        } catch (Throwable ignored) {
            return text;
        }
    }

    private static int clampToCodePointBoundary(String s, int index) {
        if (index <= 0) {
            return 0;
        }
        if (index >= s.length()) {
            return s.length();
        }
        if (Character.isLowSurrogate(s.charAt(index)) && Character.isHighSurrogate(s.charAt(index - 1))) {
            return index - 1;
        }
        return index;
    }

    private static CharSequence normalizeSpannable(Spannable src, boolean aggressiveLookalike) {
        String raw = src.toString();
        MappedResult res = normalizeWithMap(raw, aggressiveLookalike);
        if (res.text == null || res.text.equals(raw)) {
            return src;
        }
        SpannableStringBuilder out = new SpannableStringBuilder(res.text);
        Object[] spans = src.getSpans(0, src.length(), Object.class);
        int origLen = raw.length();
        int newLen = res.text.length();
        int mapLen = res.offsetMap.length;
        for (Object span : spans) {
            if (span == null) {
                continue;
            }
            try {
                int rawStart = src.getSpanStart(span);
                int rawEnd = src.getSpanEnd(span);
                if (rawStart < 0 || rawEnd < 0) {
                    continue;
                }
                int s = Math.max(0, Math.min(origLen, rawStart));
                int e = Math.max(s, Math.min(origLen, rawEnd));
                int si = Math.max(0, Math.min(mapLen - 1, s));
                int ei = Math.max(si, Math.min(mapLen - 1, e));
                int ns = clampToCodePointBoundary(res.text, Math.max(0, Math.min(newLen, res.offsetMap[si])));
                int ne = clampToCodePointBoundary(res.text, Math.max(ns, Math.min(newLen, res.offsetMap[ei])));
                if (ne < ns) {
                    ne = ns;
                }
                if (ns < ne || rawStart == rawEnd) {
                    out.setSpan(span, ns, ne, src.getSpanFlags(span));
                }
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    public static MappedResult normalizeWithMap(String input) {
        return normalizeWithMap(input, false);
    }

    public static MappedResult normalizeWithMap(String input, boolean aggressiveLookalike) {
        if (input == null || input.isEmpty()) {
            return new MappedResult(input, new int[]{0});
        }
        boolean hasCandidate = false;
        int len = input.length();
        for (int i = 0; i < len; ) {
            int cp = input.codePointAt(i);
            if (isDecorativeCodePoint(cp) || isZalgoMark(cp) || SMALL_CAPS_MAP.containsKey(cp)
                    || (aggressiveLookalike && isAggressiveLookalike(cp))) {
                hasCandidate = true;
                break;
            }
            i += Character.charCount(cp);
        }
        boolean hasMixedStylized = hasMixedScriptStylizedTokens(input);
        if (!hasCandidate && !hasMixedStylized) {
            int[] identity = new int[len + 1];
            for (int i = 0; i <= len; i++) {
                identity[i] = i;
            }
            return new MappedResult(input, identity);
        }

        StringBuilder out = new StringBuilder(len);
        int[] map = new int[len + 1];
        int i = 0;
        while (i < len) {
            int tokenStart = i;
            boolean isWs = Character.isWhitespace(input.codePointAt(i));
            while (i < len && Character.isWhitespace(input.codePointAt(i)) == isWs) {
                i += Character.charCount(input.codePointAt(i));
            }
            boolean applyLookalikes = !isWs && (aggressiveLookalike || shouldApplyLookalikesToToken(input, tokenStart, i));
            int p = tokenStart;
            int zalgoStreak = 0;
            while (p < i) {
                int cp = input.codePointAt(p);
                int cc = Character.charCount(cp);
                int mappedStart = out.length();
                if (isZalgoMark(cp)) {
                    zalgoStreak++;
                    if (zalgoStreak <= 1 && !hasCandidate) {
                        out.appendCodePoint(cp);
                    }
                } else {
                    zalgoStreak = 0;
                    String rep = mapCodePoint(cp, applyLookalikes, aggressiveLookalike);
                    out.append(rep);
                }
                for (int k = 0; k < cc; k++) {
                    map[p + k] = mappedStart;
                }
                p += cc;
            }
        }
        map[len] = out.length();
        return new MappedResult(out.toString(), map);
    }

    private static String mapCodePoint(int cp, boolean applyLookalikes, boolean aggressiveLookalike) {
        if (aggressiveLookalike) {
            String agg = mapAggressiveLookalike(cp);
            if (agg != null) {
                return agg;
            }
        }
        Character small = SMALL_CAPS_MAP.get(cp);
        if (small != null) {
            return String.valueOf(small);
        }
        if (applyLookalikes) {
            Character look = LOOKALIKE_MAP.get(cp);
            if (look != null) {
                return String.valueOf(look);
            }
        }
        if (isDecorativeCodePoint(cp)) {
            if (cp == 0x3000) {
                return " ";
            }
            if (cp >= 0xFF01 && cp <= 0xFF5E) {
                return String.valueOf((char) (cp - 0xFEE0));
            }
            if (cp >= 0x24B6 && cp <= 0x24CF) {
                return String.valueOf((char) ('A' + (cp - 0x24B6)));
            }
            if (cp >= 0x24D0 && cp <= 0x24E9) {
                return String.valueOf((char) ('a' + (cp - 0x24D0)));
            }
            if (cp >= 0x1F130 && cp <= 0x1F149) {
                return String.valueOf((char) ('A' + (cp - 0x1F130)));
            }
            if (cp >= 0x1F150 && cp <= 0x1F169) {
                return String.valueOf((char) ('A' + (cp - 0x1F150)));
            }
            if (cp >= 0x1F170 && cp <= 0x1F189) {
                return String.valueOf((char) ('A' + (cp - 0x1F170)));
            }
            String s = new String(Character.toChars(cp));
            String nfkc = Normalizer.normalize(s, Normalizer.Form.NFKC);
            return nfkc.isEmpty() ? s : nfkc;
        }
        return new String(Character.toChars(cp));
    }

    private static boolean isAggressiveLookalike(int cp) {
        return mapAggressiveLookalike(cp) != null;
    }

    private static String mapAggressiveLookalike(int cp) {
        switch (cp) {
            case 0x5344: return "A";
            case 0x4E47: return "N";
            case 0x533A: return "U";
            case 0x4E3F: return "L";
            case 0x3116: return "M";
            case 0x3112: return "T";
            case 0x311A: return "Y";
            case 0x3120: return "O";
            case 0x3122: return "K";
            case 0x3125: return "Z";
            case 0x5F61: return "";
            case 0x30C4: return "t";
            case 0x30B7: return "s";
            case 0x30E0: return "L";
            case 0x30EA: return "y";
            case 0x30CE: return "n";
            case 0x30FC: return "-";
            case 0x05D0: return "N";
            case 0x0E04: return "n";
            case 0x0E22: return "u";
            case 0x0E27: return "c";
            default: return null;
        }
    }

    private static String stripEmojis(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        int len = text.length();
        for (int i = 0; i < len; ) {
            int cp = text.codePointAt(i);
            int cc = Character.charCount(cp);
            if (!isEmojiCodePoint(cp)) {
                sb.appendCodePoint(cp);
            }
            i += cc;
        }
        return sb.toString();
    }

    private static boolean isEmojiCodePoint(int cp) {
        return (cp >= 0x1F300 && cp <= 0x1FAFF)
                || (cp >= 0x1F1E6 && cp <= 0x1F1FF)
                || (cp >= 0x2600 && cp <= 0x27BF)
                || (cp >= 0xFE00 && cp <= 0xFE0F)
                || cp == 0x200D
                || cp == 0x20E3
                || (cp >= 0xE0020 && cp <= 0xE007F);
    }

    private static String stripExtraSpacesAndPadding(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        boolean lastWasSpace = true;
        int len = text.length();
        for (int i = 0; i < len; ) {
            int cp = text.codePointAt(i);
            int cc = Character.charCount(cp);
            if (isInvisiblePadding(cp)) {
                i += cc;
                continue;
            }
            if (Character.isWhitespace(cp) || cp == 0x00A0 || cp == 0x2000 || cp == 0x2001 || cp == 0x2002
                    || cp == 0x2003 || cp == 0x2007 || cp == 0x2008 || cp == 0x2009 || cp == 0x200A
                    || cp == 0x202F || cp == 0x205F || cp == 0x3000) {
                if (!lastWasSpace) {
                    sb.append(' ');
                    lastWasSpace = true;
                }
            } else {
                sb.appendCodePoint(cp);
                lastWasSpace = false;
            }
            i += cc;
        }
        int end = sb.length();
        while (end > 0 && sb.charAt(end - 1) == ' ') {
            end--;
        }
        return sb.substring(0, end);
    }

    private static boolean isInvisiblePadding(int cp) {
        return cp == 0x200B || cp == 0x200C || cp == 0x200D || cp == 0x2060 || cp == 0xFEFF
                || cp == 0x2800 || cp == 0x3164 || cp == 0x115F || cp == 0x1160 || cp == 0xFFA0
                || cp == 0x00AD || cp == 0x034F || cp == 0x180E || (cp >= 0x2061 && cp <= 0x2064);
    }

    private static String stripExtraSigns(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        int len = text.length();
        for (int i = 0; i < len; ) {
            int cp = text.codePointAt(i);
            int cc = Character.charCount(cp);
            if (Character.isLetterOrDigit(cp) || Character.isWhitespace(cp)
                    || cp == '.' || cp == '-' || cp == '\'' || cp == '\u2019' || cp == '_'
                    || isProtectedRealScript(cp) || Character.getType(cp) == Character.NON_SPACING_MARK) {
                sb.appendCodePoint(cp);
            }
            i += cc;
        }
        return sb.toString();
    }

    private static boolean hasMixedScriptStylizedTokens(String input) {
        int i = 0;
        int len = input.length();
        while (i < len) {
            int start = i;
            boolean ws = Character.isWhitespace(input.codePointAt(i));
            while (i < len && Character.isWhitespace(input.codePointAt(i)) == ws) {
                i += Character.charCount(input.codePointAt(i));
            }
            if (!ws && shouldApplyLookalikesToToken(input, start, i)) {
                return true;
            }
        }
        return false;
    }

    private static boolean shouldApplyLookalikesToToken(String text, int start, int end) {
        boolean hasLatin = false;
        boolean hasStylized = false;
        boolean hasProtectedScript = false;
        boolean hasGreek = false;
        boolean hasCyrillic = false;
        int lookalikeCount = 0;
        int i = start;
        while (i < end) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if ((cp >= 'A' && cp <= 'Z') || (cp >= 'a' && cp <= 'z')) {
                hasLatin = true;
            } else if (isDecorativeCodePoint(cp) || SMALL_CAPS_MAP.containsKey(cp)) {
                hasStylized = true;
            } else if (isProtectedRealScript(cp)) {
                hasProtectedScript = true;
            } else if (cp > 0x7F && Character.isLetter(cp)) {
                if ((cp >= 0x0370 && cp <= 0x03FF) || (cp >= 0x1F00 && cp <= 0x1FFF)) {
                    hasGreek = true;
                } else if (cp >= 0x0400 && cp <= 0x052F) {
                    hasCyrillic = true;
                }
                if (LOOKALIKE_MAP.containsKey(cp)) {
                    lookalikeCount++;
                }
            }
        }
        if (hasProtectedScript || lookalikeCount == 0) {
            return false;
        }
        return hasLatin || hasStylized || (hasGreek && hasCyrillic);
    }

    private static boolean isProtectedRealScript(int cp) {
        return (cp >= 0x0900 && cp <= 0x097F)
                || (cp >= 0x0600 && cp <= 0x06FF)
                || (cp >= 0x0590 && cp <= 0x05FF)
                || (cp >= 0x4E00 && cp <= 0x9FFF)
                || (cp >= 0x3040 && cp <= 0x30FF)
                || (cp >= 0xAC00 && cp <= 0xD7AF);
    }

    private static boolean isDecorativeCodePoint(int cp) {
        return (cp >= 0x1D400 && cp <= 0x1D7FF)
                || (cp >= 0xFF01 && cp <= 0xFF5E)
                || cp == 0x3000
                || (cp >= 0x24B6 && cp <= 0x24E9)
                || (cp >= 0x1F130 && cp <= 0x1F189)
                || cp == 0x2102 || cp == 0x210D || cp == 0x2115 || cp == 0x2119
                || cp == 0x211A || cp == 0x211D || cp == 0x2124
                || (cp >= 0x2100 && cp <= 0x214F);
    }

    private static boolean isZalgoMark(int cp) {
        if (cp < 0x0300) {
            return false;
        }
        int type = Character.getType(cp);
        if (type != Character.NON_SPACING_MARK && type != Character.ENCLOSING_MARK) {
            return false;
        }
        return (cp >= 0x0300 && cp <= 0x036F)
                || (cp >= 0x1AB0 && cp <= 0x1AFF)
                || (cp >= 0x1DC0 && cp <= 0x1DFF)
                || (cp >= 0x20D0 && cp <= 0x20FF)
                || (cp >= 0xFE20 && cp <= 0xFE2F);
    }
}
