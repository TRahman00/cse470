package com.mfsfraudgraph.importing.service;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One account's transfers in one period (both end days included). */
public record PeriodSummary(LocalDate start, LocalDate end, int count, BigDecimal totalAmount) {
}