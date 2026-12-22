package com.mfsfraudgraph.importing.service;

import com.mfsfraudgraph.importing.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** F4: compare an account's transaction count and amount across two equal periods. */
@Service
public class ActivityService {

    private final AccountService accountService;
    private final TransactionRepository transactionRepository;

    public ActivityService(AccountService accountService, TransactionRepository transactionRepository) {
        this.accountService = accountService;
        this.transactionRepository = transactionRepository;
    }

    /** Date of the newest transaction in the snapshot (default end of the recent period). */
    public Optional<LocalDate> latestDate(String snapshotId) {
        return transactionRepository.findFirstBySnapshotIdOrderByOccurredAtDesc(snapshotId)
                .map(t -> t.getOccurredAt().toLocalDate());
    }

    public AccountActivity compare(String snapshotId, String provider, String accountId,
                                   int periodDays, LocalDate recentEnd) {
        // Two periods of the same length, one right after the other
        LocalDate recentStart = recentEnd.minusDays(periodDays - 1);
        LocalDate earlierEnd = recentStart.minusDays(1);
        LocalDate earlierStart = earlierEnd.minusDays(periodDays - 1);

        PeriodSummary earlier = summarise(snapshotId, provider, accountId, earlierStart, earlierEnd);
        PeriodSummary recent = summarise(snapshotId, provider, accountId, recentStart, recentEnd);

        // A percentage change divides by the earlier value, so the earlier period needs data
        if (earlier.count() == 0) {
            return new AccountActivity(earlier, recent, false,
                    "Insufficient data: the account has no transactions in the earlier period, "
                            + "so the two periods cannot be compared.");
        }

        String note = "Transactions: " + earlier.count() + " to " + recent.count()
                + " (" + percentChange(BigDecimal.valueOf(earlier.count()),
                                       BigDecimal.valueOf(recent.count())) + "). "
                + "Amount: " + earlier.totalAmount() + " to " + recent.totalAmount()
                + " (" + percentChange(earlier.totalAmount(), recent.totalAmount()) + ").";
        return new AccountActivity(earlier, recent, true, note);
    }

    private PeriodSummary summarise(String snapshotId, String provider, String accountId,
                                    LocalDate start, LocalDate end) {
        List<AccountTransfer> transfers =
                accountService.findTransfers(snapshotId, provider, accountId, "ALL", start, end);
        BigDecimal total = BigDecimal.ZERO;
        for (AccountTransfer item : transfers) {
            total = total.add(item.transaction().getAmount());
        }
        return new PeriodSummary(start, end, transfers.size(), total);
    }

    private static String percentChange(BigDecimal before, BigDecimal after) {
        BigDecimal percent = after.subtract(before)
                .multiply(BigDecimal.valueOf(100))
                .divide(before, 1, RoundingMode.HALF_UP);
        return (percent.signum() >= 0 ? "+" : "") + percent + "%";
    }
}