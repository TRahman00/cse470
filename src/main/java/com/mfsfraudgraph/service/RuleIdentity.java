package com.mfsfraudgraph.service;

import java.util.Locale;
import java.util.Map;

public final class RuleIdentity {
    private RuleIdentity() {}

    private static final Map<String, String> NAMES = Map.of(
            "F11", "Time-Ordered Transfer Paths",
            "F12", "Time-Ordered Cycle Detection",
            "F13", "Rapid Onward Transfers",
            "F14", "Multiple Counterparties",
            "F15", "Repeated Equal-Value Transfers");

    public static String key(String name) {
        String value = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
        for (var entry : NAMES.entrySet()) {
            String feature = entry.getKey().toLowerCase(Locale.ROOT);
            String title = entry.getValue().toLowerCase(Locale.ROOT);
            if (value.equals(feature) || value.equals(title) || value.equals(feature + " " + title)) {
                return "feature:" + feature;
            }
        }
        return "name:" + value;
    }
}
