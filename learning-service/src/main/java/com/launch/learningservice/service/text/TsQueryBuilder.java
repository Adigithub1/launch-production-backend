package com.launch.learningservice.service.text;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Turns a natural-language question into a safe PostgreSQL to_tsquery() string using OR semantics
 * ("what is a hashmap in java" -> "what | is | hashmap | in | java"; stop words are dropped by Postgres).
 * Only letters and digits are kept, so user input can never break the tsquery syntax. Pure Java.
 */
public final class TsQueryBuilder {

    private static final int MAX_TERMS = 12;

    private TsQueryBuilder() {
    }

    public static String build(String question) {
        if (question == null) {
            return "";
        }
        Set<String> terms = new LinkedHashSet<>();
        for (String raw : question.toLowerCase().split("[^\\p{L}\\p{N}]+")) {
            if (raw.isEmpty()) {
                continue;
            }
            if (raw.length() == 1 && !raw.equals("c") && !raw.equals("r")) {
                continue;
            }
            terms.add(raw);
            if (terms.size() >= MAX_TERMS) {
                break;
            }
        }
        return String.join(" | ", terms);
    }
}
