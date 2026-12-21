package com.mfsfraudgraph.importing.service;

/** F4 result: the earlier period, the recent period, and what we can say about them. */
public record AccountActivity(PeriodSummary earlier, PeriodSummary recent, boolean enoughData, String note) {
}