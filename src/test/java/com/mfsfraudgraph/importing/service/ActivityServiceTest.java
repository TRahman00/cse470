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
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/** F4 tests. AccountService is a Mockito fake that returns prepared transfers. */
@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock AccountService accountService;
    @Mock TransactionRepository transactionRepository;

    private ActivityService service;

    @BeforeEach
    void setUp() {
        service = new ActivityService(accountService, transactionRepository);
    }

    /** n transfers of BDT 100 each. */
    private static List<AccountTransfer> transfers(int n) {
        List<AccountTransfer> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Transaction t = new Transaction();
            t.setAmount(new BigDecimal("100"));
            list.add(new AccountTransfer("OUTGOING", t));
        }
        return list;
    }

    private void givenPeriod(LocalDate start, LocalDate end, List<AccountTransfer> result) {
        when(accountService.findTransfers("s1", "BKASH", "A001", "ALL", start, end)).thenReturn(result);
    }

    @Test
    void periodsHaveTheSameLengthAndTouchEachOther() {
        givenPeriod(LocalDate.of(2026, 11, 7), LocalDate.of(2026, 11, 8), transfers(2));
        givenPeriod(LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 10), transfers(3));

        AccountActivity result = service.compare("s1", "BKASH", "A001", 2, LocalDate.of(2026, 11, 10));

        assertEquals(LocalDate.of(2026, 11, 7), result.earlier().start());
        assertEquals(LocalDate.of(2026, 11, 8), result.earlier().end());
        assertEquals(LocalDate.of(2026, 11, 9), result.recent().start());
        assertEquals(LocalDate.of(2026, 11, 10), result.recent().end());
        assertEquals(2, result.earlier().count());
        assertEquals(3, result.recent().count());
        assertTrue(result.enoughData());
        assertTrue(result.note().contains("+50.0%"));
    }

    @Test
    void missingEarlierHistoryIsReportedAsInsufficientData() {
        givenPeriod(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 3), List.of());
        givenPeriod(LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 4), transfers(2));

        AccountActivity result = service.compare("s1", "BKASH", "A001", 1, LocalDate.of(2026, 11, 4));

        assertFalse(result.enoughData());
        assertTrue(result.note().startsWith("Insufficient data"));
        assertEquals(0, result.earlier().count());
        assertEquals(2, result.recent().count());       // both periods are still shown
    }

    @Test
    void aDropIsShownAsANegativePercentage() {
        givenPeriod(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 3), transfers(4));
        givenPeriod(LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 4), transfers(1));

        AccountActivity result = service.compare("s1", "BKASH", "A001", 1, LocalDate.of(2026, 11, 4));

        assertTrue(result.enoughData());
        assertTrue(result.note().contains("-75.0%"));
    }
}