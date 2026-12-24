
package com.mfsfraudgraph;

import com.mfsfraudgraph.model.DetectionRule;
import com.mfsfraudgraph.repository.DetectionRuleRepository;
import com.mfsfraudgraph.service.RuleService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RuleServiceTest {

    private DetectionRuleRepository repository;
    private RuleService service;

    @BeforeEach
    void setUp() {
        repository = mock(DetectionRuleRepository.class);
        service = new RuleService(repository);
    }

    // TEST 1: Successfully create a detection rule
    @Test
    void shouldCreateDetectionRule() {

        when(repository.save(any(DetectionRule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DetectionRule result = service.createRule(
                "Fast Onward Transfer",
                "Detects rapid onward transfers",
                new BigDecimal("5000"),
                "admin"
        );

        assertEquals("Fast Onward Transfer", result.getName());
        assertEquals(new BigDecimal("5000"), result.getLimit());
        assertEquals(1, result.getCurrentVersion());
        assertTrue(result.isEnabled());
        assertTrue(result.getVersionHistory().isEmpty());
        assertNotNull(result.getCreatedAt());

        verify(repository).save(any(DetectionRule.class));
    }

    // TEST 2: Reject an empty rule name
    @Test
    void shouldRejectEmptyRuleName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createRule(
                        " ",
                        "Description",
                        new BigDecimal("5000"),
                        "admin"
                )
        );

        verify(repository, never()).save(any(DetectionRule.class));
    }

    // TEST 3: Reject zero or negative limits
    @Test
    void shouldRejectInvalidRuleLimit() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createRule(
                        "Test Rule",
                        "Description",
                        BigDecimal.ZERO,
                        "admin"
                )
        );

        verify(repository, never()).save(any(DetectionRule.class));
    }

    // TEST 4: Successfully update a rule
    @Test
    void shouldUpdateRuleAndIncrementVersion() {

        DetectionRule rule = createTestRule();

        when(repository.findById("RULE_001"))
                .thenReturn(Optional.of(rule));

        when(repository.save(any(DetectionRule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DetectionRule result = service.updateRule(
                "RULE_001",
                new BigDecimal("8000"),
                false,
                "Updated threshold",
                "admin"
        );

        assertEquals(new BigDecimal("8000"), result.getLimit());
        assertEquals(2, result.getCurrentVersion());
        assertFalse(result.isEnabled());

        verify(repository).save(rule);
    }

    // TEST 5: Preserve the previous version
    @Test
    void shouldPreservePreviousVersion() {

        DetectionRule rule = createTestRule();

        when(repository.findById("RULE_001"))
                .thenReturn(Optional.of(rule));

        when(repository.save(any(DetectionRule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.updateRule(
                "RULE_001",
                new BigDecimal("8000"),
                false,
                "Updated threshold",
                "admin"
        );

        assertEquals(1, rule.getVersionHistory().size());

        DetectionRule.RuleVersion oldVersion =
                rule.getVersionHistory().get(0);

        assertEquals(1, oldVersion.getVersion());
        assertEquals(new BigDecimal("5000"), oldVersion.getLimit());
        assertTrue(oldVersion.isEnabled());
        assertEquals("admin", oldVersion.getChangedBy());
        assertEquals("Updated threshold", oldVersion.getChangeNote());
        assertNotNull(oldVersion.getChangedAt());
    }

    // TEST 6: Do not create a version when nothing changes
    @Test
    void shouldNotCreateVersionForUnchangedRule() {

        DetectionRule rule = createTestRule();

        when(repository.findById("RULE_001"))
                .thenReturn(Optional.of(rule));

        service.updateRule(
                "RULE_001",
                new BigDecimal("5000"),
                true,
                "No actual change",
                "admin"
        );

        assertEquals(1, rule.getCurrentVersion());
        assertTrue(rule.getVersionHistory().isEmpty());

        verify(repository, never()).save(any(DetectionRule.class));
    }

    // TEST 7: Retrieve historical versions
    @Test
    void shouldRetrieveVersionHistory() {

        DetectionRule rule = createTestRule();

        when(repository.findById("RULE_001"))
                .thenReturn(Optional.of(rule));

        when(repository.save(any(DetectionRule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.updateRule(
                "RULE_001",
                new BigDecimal("8000"),
                false,
                "Updated threshold",
                "admin"
        );

        List<DetectionRule.RuleVersion> history =
                service.getVersionHistory("RULE_001");

        assertEquals(1, history.size());
        assertEquals(1, history.get(0).getVersion());
    }

    // TEST 8: Reject updating a nonexistent rule
    @Test
    void shouldRejectNonexistentRule() {

        when(repository.findById("UNKNOWN"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.updateRule(
                        "UNKNOWN",
                        new BigDecimal("8000"),
                        false,
                        "Test",
                        "admin"
                )
        );

        verify(repository, never()).save(any(DetectionRule.class));
    }

    @Test
    void rejectsDuplicateFeatureAliases() {
        DetectionRule existing = createTestRule();
        existing.setName("Time-Ordered Transfer Paths");
        when(repository.findAllByOrderByNameAsc()).thenReturn(List.of(existing));
        for (String alias : List.of("F11", " f11 time-ordered transfer paths ", "TIME-ORDERED TRANSFER PATHS")) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.createRule(alias, "", BigDecimal.TEN, "admin"));
        }
        verify(repository, never()).save(any(DetectionRule.class));
    }

    @Test
    void rejectsDuplicateCustomName() {
        when(repository.findAllByOrderByNameAsc()).thenReturn(List.of(createTestRule()));
        assertThrows(IllegalArgumentException.class, () -> service.createRule(
                " fast onward transfer ", "", BigDecimal.TEN, "admin"));
        verify(repository, never()).save(any(DetectionRule.class));
    }

    @Test
    void rejectsFractionalManagedLimit() {
        assertThrows(IllegalArgumentException.class, () -> service.createRule(
                "F12", "", new BigDecimal("2.5"), "admin"));
        verify(repository, never()).save(any(DetectionRule.class));
    }

    @Test
    void rejectsInvalidManagedUpdateWithoutChangingHistory() {
        DetectionRule rule = createTestRule();
        rule.setName("F12");
        when(repository.findById("RULE_001")).thenReturn(Optional.of(rule));
        assertThrows(IllegalArgumentException.class, () -> service.updateRule(
                "RULE_001", new BigDecimal("10081"), true, "", "admin"));
        assertEquals(1, rule.getCurrentVersion());
        assertTrue(rule.getVersionHistory().isEmpty());
        verify(repository, never()).save(any(DetectionRule.class));
    }

    // Helper method
    private DetectionRule createTestRule() {

        DetectionRule rule = new DetectionRule();

        rule.setId("RULE_001");
        rule.setName("Fast Onward Transfer");
        rule.setDescription("Detects rapid onward transfers");
        rule.setLimit(new BigDecimal("5000"));
        rule.setEnabled(true);
        rule.setCurrentVersion(1);
        rule.setVersionHistory(new java.util.ArrayList<>());

        return rule;
    }
}
