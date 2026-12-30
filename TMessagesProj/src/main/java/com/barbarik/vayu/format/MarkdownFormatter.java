package com.barbarik.vayu.format;

import com.barbarik.vayu.config.VayuConfig;

public final class MarkdownFormatter {

    private MarkdownFormatter() {
    }

    public static String formatIfEnabled(String input) {
        if (!VayuConfig.isRichMarkdownFormattingEnabled() || input == null || input.isEmpty()) {
            return input;
        }
        String[] lines = input.split("\n", -1);
        StringBuilder out = new StringBuilder(input.length() + 16);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.startsWith("### ")) {
                out.append(trimmed.substring(4).toUpperCase());
            } else if (trimmed.startsWith("## ")) {
                out.append(trimmed.substring(3).toUpperCase());
            } else if (trimmed.startsWith("# ")) {
                out.append("▪ ").append(trimmed.substring(2));
            } else if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                out.append("• ").append(trimmed.substring(2));
            } else if (trimmed.startsWith("|") && trimmed.endsWith("|") && !trimmed.contains("---")) {
                String row = trimmed.substring(1, trimmed.length() - 1).replace("|", " · ").trim();
                out.append(row);
            } else if (trimmed.startsWith("|") && trimmed.contains("---")) {
                continue;
            } else {
                out.append(line);
            }
            if (i < lines.length - 1) {
                out.append('\n');
            }
        }
        return out.toString();
    }
}
