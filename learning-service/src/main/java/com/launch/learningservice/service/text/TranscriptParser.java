package com.launch.learningservice.service.text;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses WebVTT / SRT captions into timed passages. Pure Java. */
public final class TranscriptParser {

    public record Cue(int startSeconds, String text) {
    }

    public record Passage(int startSeconds, String text) {
    }

    private static final Pattern TIMING = Pattern
            .compile("^\\s*(?:(\\d+):)?(\\d{1,2}):(\\d{2})[.,]\\d{1,3}\\s*-->.*$");
    private static final Pattern TAGS = Pattern.compile("<[^>]+>");

    private TranscriptParser() {
    }

    public static boolean looksTimed(String raw) {
        return raw != null && raw.contains("-->");
    }

    public static List<Cue> parse(String raw) {
        List<Cue> cues = new ArrayList<>();
        if (raw == null) {
            return cues;
        }
        String text = raw.replace("\uFEFF", "").replace("\r\n", "\n").replace('\r', '\n');

        boolean inCue = false;
        int start = 0;
        StringBuilder current = new StringBuilder();
        String lastLine = "";

        for (String line : text.split("\n", -1)) {
            Matcher m = TIMING.matcher(line);
            if (m.matches()) {
                if (inCue) {
                    flush(cues, start, current);
                }
                int h = m.group(1) == null ? 0 : Integer.parseInt(m.group(1));
                start = h * 3600 + Integer.parseInt(m.group(2)) * 60 + Integer.parseInt(m.group(3));
                inCue = true;
                continue;
            }
            if (!inCue) {
                continue; // WEBVTT header, cue indexes, NOTE blocks
            }
            String clean = clean(line);
            if (line.trim().isEmpty()) {
                flush(cues, start, current);
                inCue = false;
                continue;
            }
            if (clean.isEmpty() || clean.equals(lastLine)) {
                continue; // auto-captions repeat the previous line
            }
            if (current.length() > 0) {
                current.append(' ');
            }
            current.append(clean);
            lastLine = clean;
        }
        if (inCue) {
            flush(cues, start, current);
        }
        return cues;
    }

    public static List<Passage> toPassages(List<Cue> cues, int maxChars) {
        List<Passage> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        int start = 0;
        for (Cue cue : cues) {
            if (sb.length() == 0) {
                start = cue.startSeconds();
            } else {
                sb.append(' ');
            }
            sb.append(cue.text());
            if (sb.length() >= maxChars) {
                out.add(new Passage(start, sb.toString()));
                sb.setLength(0);
            }
        }
        if (sb.length() > 0) {
            out.add(new Passage(start, sb.toString()));
        }
        return out;
    }

    private static void flush(List<Cue> cues, int start, StringBuilder current) {
        String t = current.toString().trim();
        if (!t.isEmpty()) {
            cues.add(new Cue(start, t));
        }
        current.setLength(0);
    }

    private static String clean(String line) {
        String s = TAGS.matcher(line).replaceAll("");
        s = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
                .replace("&quot;", "\"").replace("&#39;", "'");
        return s.trim();
    }
}
