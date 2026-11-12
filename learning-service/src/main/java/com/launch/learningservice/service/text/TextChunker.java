package com.launch.learningservice.service.text;

import java.util.ArrayList;
import java.util.List;

/** Splits text into overlapping chunks that end on paragraph / sentence / word boundaries. Pure Java. */
public final class TextChunker {

    private TextChunker() {
    }

    /**
     * @param joinLines true for PDF text, where single line breaks are layout, not meaning
     */
    public static String normalize(String text, boolean joinLines) {
        if (text == null) {
            return "";
        }
        String t = text.replace("\r\n", "\n").replace('\r', '\n').replace('\u00A0', ' ');
        // PostgreSQL rejects NUL and other control characters in text columns.
        t = t.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]", "");
        if (joinLines) {
            t = t.replaceAll("(?<!\\n)\\n(?!\\n)", " ");
        }
        t = t.replaceAll("[ \\t\\f]+", " ");
        t = t.replaceAll(" ?\\n ?", "\n");
        t = t.replaceAll("\\n{3,}", "\n\n");
        return t.trim();
    }

    public static List<String> split(String text, boolean joinLines, int maxChars, int overlap) {
        if (maxChars < 200) {
            throw new IllegalArgumentException("maxChars must be at least 200");
        }
        String t = normalize(text, joinLines);
        List<String> out = new ArrayList<>();
        int n = t.length();
        int start = 0;
        while (start < n) {
            int end = Math.min(n, start + maxChars);
            if (end < n) {
                int cut = lastBoundary(t, start + (int) (maxChars * 0.6), end);
                if (cut > start) {
                    end = cut;
                }
            }
            String piece = t.substring(start, end).trim();
            if (!piece.isEmpty()) {
                out.add(piece);
            }
            if (end >= n) {
                break;
            }
            int next = end - Math.max(0, overlap);
            if (next <= start) {
                next = end;
            }
            while (next < end && !Character.isWhitespace(t.charAt(next))) {
                next++;
            }
            start = next;
        }
        return out;
    }

    /** Returns the index just after the best boundary in [from, to), or -1. */
    private static int lastBoundary(String t, int from, int to) {
        for (int i = to - 1; i >= from; i--) {
            if (t.charAt(i) == '\n') {
                return i + 1;
            }
        }
        for (int i = to - 2; i >= from; i--) {
            char c = t.charAt(i);
            if ((c == '.' || c == '?' || c == '!') && Character.isWhitespace(t.charAt(i + 1))) {
                return i + 2;
            }
        }
        for (int i = to - 1; i >= from; i--) {
            if (Character.isWhitespace(t.charAt(i))) {
                return i + 1;
            }
        }
        return -1;
    }
}
