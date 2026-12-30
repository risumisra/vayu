package com.barbarik.vayu.format;

import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.tgnet.TLRPC;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public final class PlainFontsNormalizer {

    private static final Map<Integer, Character> SMALL_CAPS_MAP = new HashMap<>();
    private static final Map<Integer, Character> LOOKALIKE_MAP = new HashMap<>();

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
        if (!VayuConfig.isPlainFontsNamesEnabled() || TextUtils.isEmpty(text)) {
            return text;
        }
        return normalizeWithMap(text).text;
    }

    public static CharSequence normalizeName(CharSequence text) {
        if (!VayuConfig.isPlainFontsNamesEnabled() || TextUtils.isEmpty(text)) {
            return text;
        }
        if (text instanceof Spannable) {
            return normalizeSpannable((Spannable) text);
        }
        return normalizeWithMap(text.toString()).text;
    }

    public static String normalizeMessage(String text) {
        if (!VayuConfig.isPlainFontsMessagesEnabled() || TextUtils.isEmpty(text)) {
            return text;
        }
        return normalizeWithMap(text).text;
    }

    public static CharSequence normalizeMessage(CharSequence text) {
        if (!VayuConfig.isPlainFontsMessagesEnabled() || TextUtils.isEmpty(text)) {
            return text;
        }
        if (text instanceof Spannable) {
            return normalizeSpannable((Spannable) text);
        }
        return normalizeWithMap(text.toString()).text;
    }

    public static String normalizeMessageAndRemapEntities(String text, ArrayList<TLRPC.MessageEntity> entities) {
        if (!VayuConfig.isPlainFontsMessagesEnabled() || TextUtils.isEmpty(text)) {
            return text;
        }
        MappedResult res = normalizeWithMap(text);
        if (entities != null && !entities.isEmpty() && !res.text.equals(text)) {
            int origLen = text.length();
            int newLen = res.text.length();
            for (int i = 0; i < entities.size(); i++) {
                TLRPC.MessageEntity e = entities.get(i);
                if (e == null) {
                    continue;
                }
                int s = Math.max(0, Math.min(origLen, e.offset));
                int end = Math.max(s, Math.min(origLen, e.offset + e.length));
                int newStart = Math.max(0, Math.min(newLen, res.offsetMap[s]));
                int newEnd = Math.max(newStart, Math.min(newLen, res.offsetMap[end]));
                e.offset = newStart;
                e.length = newEnd - newStart;
            }
        }
        return res.text;
    }

    private static CharSequence normalizeSpannable(Spannable src) {
        String raw = src.toString();
        MappedResult res = normalizeWithMap(raw);
        if (res.text.equals(raw)) {
            return src;
        }
        SpannableStringBuilder out = new SpannableStringBuilder(res.text);
        Object[] spans = src.getSpans(0, src.length(), Object.class);
        int origLen = raw.length();
        int newLen = res.text.length();
        for (Object span : spans) {
            int s = Math.max(0, Math.min(origLen, src.getSpanStart(span)));
            int e = Math.max(s, Math.min(origLen, src.getSpanEnd(span)));
            int ns = Math.max(0, Math.min(newLen, res.offsetMap[s]));
            int ne = Math.max(ns, Math.min(newLen, res.offsetMap[e]));
            if (ns < ne || src.getSpanStart(span) == src.getSpanEnd(span)) {
                out.setSpan(span, ns, ne, src.getSpanFlags(span));
            }
        }
        return out;
    }

    public static MappedResult normalizeWithMap(String input) {
        if (input == null || input.isEmpty()) {
            return new MappedResult(input, new int[]{0});
        }
        boolean hasCandidate = false;
        int len = input.length();
        for (int i = 0; i < len; ) {
            int cp = input.codePointAt(i);
            if (isDecorativeCodePoint(cp) || isZalgoMark(cp) || SMALL_CAPS_MAP.containsKey(cp)) {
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
            boolean applyLookalikes = !isWs && shouldApplyLookalikesToToken(input, tokenStart, i);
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
                    String rep = mapCodePoint(cp, applyLookalikes);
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

    private static String mapCodePoint(int cp, boolean applyLookalikes) {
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
