package com.mfsfraudgraph.importing.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.mfsfraudgraph.importing.domain.Transaction;

public interface TransactionRepository extends MongoRepository<Transaction, String> {
    List<Transaction> findBySnapshotId(String snapshotId);


    // F3: transfers the account SENT
    List<Transaction> findBySnapshotIdAndSenderProviderAndSenderAccountId(
            String snapshotId, String provider, String accountId);

    // F3: transfers the account RECEIVED
    List<Transaction> findBySnapshotIdAndReceiverProviderAndReceiverAccountId(
            String snapshotId, String provider, String accountId);

    // F4: newest transaction in a snapshot (default end date of the recent period)
    Optional<Transaction> findFirstBySnapshotIdOrderByOccurredAtDesc(String snapshotId);
}