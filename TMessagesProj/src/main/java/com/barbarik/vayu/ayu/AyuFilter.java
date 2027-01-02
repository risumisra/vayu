package com.barbarik.vayu.ayu;

import android.text.TextUtils;

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;

import org.telegram.messenger.MessageObject;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class AyuFilter {

    private static volatile List<Pattern> compiledPatterns;

    private AyuFilter() {
    }

    public static synchronized void rebuildCache() {
        List<String> raw = VayuDatabase.getInstance().getRegexFilters();
        int flags = Pattern.MULTILINE;
        if (VayuConfig.isRegexCaseInsensitive()) {
            flags |= Pattern.CASE_INSENSITIVE;
        }
        List<Pattern> list = new ArrayList<>();
        for (String expr : raw) {
            try {
                list.add(Pattern.compile(expr, flags));
            } catch (Exception ignored) {
            }
        }
        compiledPatterns = list;
    }

    public static boolean isTextFiltered(CharSequence text) {
        if (!VayuConfig.isRegexFiltersEnabled() || TextUtils.isEmpty(text)) {
            return false;
        }
        List<Pattern> patterns = compiledPatterns;
        if (patterns == null) {
            rebuildCache();
            patterns = compiledPatterns;
        }
        if (patterns == null || patterns.isEmpty()) {
            return false;
        }
        for (Pattern pattern : patterns) {
            if (pattern.matcher(text).find()) {
                return true;
            }
        }
        return false;
    }

    public static boolean isMessageFiltered(MessageObject msg) {
        if (msg == null || msg.messageOwner == null) {
            return false;
        }
        CharSequence text = msg.messageText;
        if (TextUtils.isEmpty(text)) {
            text = msg.messageOwner.message;
        }
        return isTextFiltered(text);
    }
}
