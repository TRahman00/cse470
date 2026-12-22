package com.mfsfraudgraph.importing.service;

import com.mfsfraudgraph.importing.domain.Transaction;
import com.mfsfraudgraph.importing.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * F3: find an account by provider + sample ID and list its incoming/outgoing transfers.
 * An account is the PAIR (provider, sampleAccountId), so BKASH:A001 and NAGAD:A001
 * are two different accounts.
 */
@Service
public class AccountService {

    private final TransactionRepository transactionRepository;

    public AccountService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    /**
     * @param direction "INCOMING", "OUTGOING" or "ALL"
     * @param from      first day to include (null = no start limit)
     * @param to        last day to include (null = no end limit)
     */
    public List<AccountTransfer> findTransfers(String snapshotId, String provider, String accountId,
                                               String direction, LocalDate from, LocalDate to) {
        String providerCode = provider.trim().toUpperCase();
        String sampleId = accountId.trim();
        List<AccountTransfer> transfers = new ArrayList<>();

        // 1. transfers the account sent
        if (!direction.equals("INCOMING")) {
            for (Transaction t : transactionRepository
                    .findBySnapshotIdAndSenderProviderAndSenderAccountId(snapshotId, providerCode, sampleId)) {
                transfers.add(new AccountTransfer("OUTGOING", t));
            }
        }

        // 2. transfers the account received
        if (!direction.equals("OUTGOING")) {
            for (Transaction t : transactionRepository
                    .findBySnapshotIdAndReceiverProviderAndReceiverAccountId(snapshotId, providerCode, sampleId)) {
                transfers.add(new AccountTransfer("INCOMING", t));
            }
        }

        // 3. keep only the chosen dates (both end days included)
        transfers.removeIf(item -> {
            LocalDate day = item.transaction().getOccurredAt().toLocalDate();
            return (from != null && day.isBefore(from)) || (to != null && day.isAfter(to));
        });

        // 4. oldest first
        transfers.sort(Comparator.comparing(item -> item.transaction().getOccurredAt()));
        return transfers;
    }
}