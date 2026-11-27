package kz.iitu.springlab.bank;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.UnexpectedRollbackException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@DisplayName("Task B - Transaction propagation")
class PropagationTest extends AbstractBankTest {

    private static final Logger log = LoggerFactory.getLogger(PropagationTest.class);
    private static final BigDecimal AMOUNT = new BigDecimal("50.00");

    @Autowired
    private PropagationDemoService propagationDemoService;

    @Autowired
    private AuditLogService auditLogService;

    @Test
    @DisplayName("B1: REQUIRED, outer succeeds -> withdrawal and audit record are both committed")
    void requiredOuterSucceeds() {
        propagationDemoService.withdrawWithRequiredAudit(aliceId, AMOUNT, false);

        logState("B1");
        assertThat(auditRecordRepository.count()).isEqualTo(1);
        assertThat(balanceOf(aliceId)).isEqualByComparingTo("950.00");
    }

    @Test
    @DisplayName("B2: REQUIRED, outer fails after inner returned -> audit record is rolled back too")
    void requiredOuterFails() {
        Throwable thrown = catchThrowable(
                () -> propagationDemoService.withdrawWithRequiredAudit(aliceId, AMOUNT, true));

        log.info("[TASK B2] Exception: {}", thrown.getMessage());
        logState("B2");
        assertThat(thrown).isInstanceOf(IllegalStateException.class);
        assertThat(auditRecordRepository.count()).isZero();
        assertThat(balanceOf(aliceId)).isEqualByComparingTo(ALICE_START);
    }

    @Test
    @DisplayName("B3: REQUIRES_NEW, outer fails after inner returned -> audit record REMAINS")
    void requiresNewOuterFails() {
        Throwable thrown = catchThrowable(
                () -> propagationDemoService.withdrawWithRequiresNewAudit(aliceId, AMOUNT, true));

        log.info("[TASK B3] Exception: {}", thrown.getMessage());
        logState("B3");
        assertThat(thrown).isInstanceOf(IllegalStateException.class);
        assertThat(auditRecordRepository.countByPropagation("REQUIRES_NEW")).isEqualTo(1);
        assertThat(balanceOf(aliceId)).isEqualByComparingTo(ALICE_START);
    }

    @Test
    @DisplayName("B4: REQUIRED inner fails, outer catches it -> UnexpectedRollbackException on commit")
    void requiredInnerFailureMarksRollbackOnly() {
        Throwable thrown = catchThrowable(
                () -> propagationDemoService.withdrawAndSwallowInnerFailure(aliceId, AMOUNT));

        log.info("[TASK B4] Exception on commit: {}: {}", thrown.getClass().getSimpleName(), thrown.getMessage());
        logState("B4");
        assertThat(thrown).isInstanceOf(UnexpectedRollbackException.class);
        assertThat(auditRecordRepository.count()).isZero();
        assertThat(balanceOf(aliceId)).isEqualByComparingTo(ALICE_START);
    }

    @Test
    @DisplayName("B5 (extension): MANDATORY without an active transaction -> IllegalTransactionStateException")
    void mandatoryWithoutTransactionFails() {
        Throwable thrown = catchThrowable(() -> auditLogService.logMandatory("CHECK", "called without a transaction"));

        log.info("[TASK B5] Exception: {}: {}", thrown.getClass().getSimpleName(), thrown.getMessage());
        assertThat(thrown).isInstanceOf(IllegalTransactionStateException.class);
        assertThat(auditRecordRepository.count()).isZero();
    }

    private void logState(String testCase) {
        log.info("[TASK {}] Audit records in DB: {} -> {}", testCase, auditRecordRepository.count(),
                auditRecordRepository.findAll());
        log.info("[TASK {}] Alice balance in DB: {}", testCase, balanceOf(aliceId));
    }
}
