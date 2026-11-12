package com.launch.learningservice.service.text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Streaming helper. The model writes the answer, then a line "---FOLLOW-UPS---", then follow-up questions.
 * Everything before the marker is forwarded to the sink as it arrives; everything after is collected.
 * The last (marker length - 1) characters are held back so a marker split across chunks is never leaked. Pure Java.
 */
public final class FollowUpSplitter {

    public static final String MARKER = "---FOLLOW-UPS---";

    private final Consumer<String> sink;
    private final StringBuilder pending = new StringBuilder();
    private final StringBuilder follow = new StringBuilder();
    private boolean inFollow;

    public FollowUpSplitter(Consumer<String> sink) {
        this.sink = sink;
    }

    public void accept(String chunk) {
        if (chunk == null || chunk.isEmpty()) {
            return;
        }
        if (inFollow) {
            follow.append(chunk);
            return;
        }
        pending.append(chunk);
        int i = pending.indexOf(MARKER);
        if (i >= 0) {
            emit(pending.substring(0, i));
            follow.append(pending.substring(i + MARKER.length()));
            pending.setLength(0);
            inFollow = true;
            return;
        }
        int keep = MARKER.length() - 1;
        if (pending.length() > keep) {
            int cut = pending.length() - keep;
            emit(pending.substring(0, cut));
            pending.delete(0, cut);
        }
    }

    /** Call once after the last chunk. */
    public void finish() {
        if (!inFollow && pending.length() > 0) {
            emit(pending.toString());
            pending.setLength(0);
        }
    }

    public List<String> followUps() {
        List<String> out = new ArrayList<>();
        for (String line : follow.toString().split("\n")) {
            String q = line.trim().replaceFirst("^[-*\u2022\\d.)\\s]+", "").trim();
            if (!q.isEmpty()) {
                out.add(q);
            }
            if (out.size() == 3) {
                break;
            }
        }
        return out;
    }

    private void emit(String s) {
        if (!s.isEmpty()) {
            sink.accept(s);
        }
    }
}
