package com.mfsfraudgraph.importing.service;

import com.mfsfraudgraph.importing.domain.Transaction;
import com.mfsfraudgraph.importing.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** F3 tests. The repository is a Mockito fake, so MongoDB does not need to be running. */
@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock TransactionRepository transactionRepository;

    private AccountService service;

    @BeforeEach
    void setUp() {
        service = new AccountService(transactionRepository);
    }

    private static Transaction transfer(String id, String fromProvider, String fromId,
                                        String toProvider, String toId, String time) {
        Transaction t = new Transaction();
        t.setTransactionId(id);
        t.setSenderProvider(fromProvider);
        t.setSenderAccountId(fromId);
        t.setReceiverProvider(toProvider);
        t.setReceiverAccountId(toId);
        t.setAmount(new BigDecimal("100"));
        t.setOccurredAt(LocalDateTime.parse(time));
        return t;
    }

    @Test
    void sameSampleIdUnderTwoProvidersIsTwoSeparateAccounts() {
        when(transactionRepository.findBySnapshotIdAndSenderProviderAndSenderAccountId("s1", "BKASH", "A001"))
                .thenReturn(List.of(transfer("T1", "BKASH", "A001", "NAGAD", "B001", "2026-11-01T10:00:00")));
        when(transactionRepository.findBySnapshotIdAndSenderProviderAndSenderAccountId("s1", "NAGAD", "A001"))
                .thenReturn(List.of(transfer("T7", "NAGAD", "A001", "BKASH", "A004", "2026-11-02T09:30:00")));

        List<AccountTransfer> bkash = service.findTransfers("s1", "BKASH", "A001", "ALL", null, null);
        List<AccountTransfer> nagad = service.findTransfers("s1", "NAGAD", "A001", "ALL", null, null);

        assertEquals(1, bkash.size());
        assertEquals("T1", bkash.get(0).transaction().getTransactionId());
        assertEquals(1, nagad.size());
        assertEquals("T7", nagad.get(0).transaction().getTransactionId());
    }

    @Test
    void directionIsLabelledAndTransfersAreSortedOldestFirst() {
        when(transactionRepository.findBySnapshotIdAndSenderProviderAndSenderAccountId("s1", "BKASH", "A001"))
                .thenReturn(List.of(transfer("T2", "BKASH", "A001", "NAGAD", "B001", "2026-11-02T10:00:00")));
        when(transactionRepository.findBySnapshotIdAndReceiverProviderAndReceiverAccountId("s1", "BKASH", "A001"))
                .thenReturn(List.of(transfer("T1", "ROCKET", "C001", "BKASH", "A001", "2026-11-01T10:00:00")));

        List<AccountTransfer> result = service.findTransfers("s1", "BKASH", "A001", "ALL", null, null);

        assertEquals("INCOMING", result.get(0).direction());
        assertEquals("T1", result.get(0).transaction().getTransactionId());
        assertEquals("OUTGOING", result.get(1).direction());
        assertEquals("T2", result.get(1).transaction().getTransactionId());
    }

    @Test
    void incomingOnlyDoesNotLookAtSentTransfers() {
        when(transactionRepository.findBySnapshotIdAndReceiverProviderAndReceiverAccountId("s1", "BKASH", "A001"))
                .thenReturn(List.of(transfer("T1", "ROCKET", "C001", "BKASH", "A001", "2026-11-01T10:00:00")));

        List<AccountTransfer> result = service.findTransfers("s1", "BKASH", "A001", "INCOMING", null, null);

        assertEquals(1, result.size());
        assertEquals("INCOMING", result.get(0).direction());
        verify(transactionRepository, never())
                .findBySnapshotIdAndSenderProviderAndSenderAccountId(any(), any(), any());
    }

    @Test
    void dateFilterIncludesBothEndDaysAndProviderIsNormalised() {
        when(transactionRepository.findBySnapshotIdAndSenderProviderAndSenderAccountId("s1", "BKASH", "A001"))
                .thenReturn(List.of(
                        transfer("T1", "BKASH", "A001", "NAGAD", "B1", "2026-11-01T23:59:00"),
                        transfer("T2", "BKASH", "A001", "NAGAD", "B1", "2026-11-02T00:00:00"),
                        transfer("T3", "BKASH", "A001", "NAGAD", "B1", "2026-11-02T23:59:00"),
                        transfer("T4", "BKASH", "A001", "NAGAD", "B1", "2026-11-03T00:00:00")));

        // " bkash " and " A001 " are cleaned up before searching
        List<AccountTransfer> result = service.findTransfers("s1", " bkash ", " A001 ", "OUTGOING",
                LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 2));

        assertEquals(List.of("T2", "T3"),
                result.stream().map(item -> item.transaction().getTransactionId()).toList());
    }
}