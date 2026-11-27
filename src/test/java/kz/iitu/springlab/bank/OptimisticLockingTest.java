package kz.iitu.springlab.bank;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@DisplayName("Task D - Optimistic locking with @Version")
class OptimisticLockingTest extends AbstractBankTest {

    private static final Logger log = LoggerFactory.getLogger(OptimisticLockingTest.class);

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate tx;
    private TransactionTemplate newTx;

    @BeforeEach
    void setUpTemplates() {
        tx = new TransactionTemplate(transactionManager);
        newTx = new TransactionTemplate(transactionManager);
        newTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Test
    @DisplayName("D1: two copies loaded in two transactions - the stale copy cannot overwrite the first update")
    void staleDetachedCopyIsRejected() {
        // 1. Load the same account in two independent transactions / persistence contexts
        Account first = tx.execute(status -> accountRepository.findById(aliceId).orElseThrow());
        Account second = tx.execute(status -> accountRepository.findById(aliceId).orElseThrow());
        log.info("[TASK D1] Loaded two copies: first.version = {}, second.version = {}",
                first.getVersion(), second.getVersion());

        // 2. Update and commit the first copy
        tx.executeWithoutResult(status -> {
            first.credit(new BigDecimal("100.00"));
            accountRepository.save(first);
        });
        Account afterFirst = reload(aliceId);
        log.info("[TASK D1] First copy committed: balance = {}, version = {}",
                afterFirst.getBalance(), afterFirst.getVersion());

        // 3. Try to update and commit the stale second copy (it still has version 0)
        Throwable thrown = catchThrowable(() -> tx.executeWithoutResult(status -> {
            second.debit(new BigDecimal("50.00"));
            accountRepository.save(second);
        }));

        // 4. Observe the conflict
        log.info("[TASK D1] Stale copy rejected: {}: {}", thrown.getClass().getSimpleName(), thrown.getMessage());
        Account finalState = reload(aliceId);
        log.info("[TASK D1] Final state: balance = {}, version = {} (first update kept)",
                finalState.getBalance(), finalState.getVersion());
        assertThat(thrown).isInstanceOf(OptimisticLockingFailureException.class);
        assertThat(finalState.getBalance()).isEqualByComparingTo("1100.00");
        assertThat(finalState.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("D2: two open transactions - UPDATE ... WHERE version = ? matches 0 rows for the late one")
    void concurrentOpenTransactionsConflict() {
        Throwable thrown = catchThrowable(() -> tx.executeWithoutResult(outer -> {
            Account stale = accountRepository.findById(aliceId).orElseThrow();
            log.info("[TASK D2] Transaction 1 loaded Alice: balance = {}, version = {}",
                    stale.getBalance(), stale.getVersion());

            newTx.executeWithoutResult(inner -> {
                Account fresh = accountRepository.findById(aliceId).orElseThrow();
                fresh.credit(new BigDecimal("100.00"));
                log.info("[TASK D2] Transaction 2 loaded the same row and credits 100.00, then commits");
            });
            log.info("[TASK D2] Transaction 2 committed. Transaction 1 now debits its stale copy (version {})",
                    stale.getVersion());

            stale.debit(new BigDecimal("50.00"));
        }));

        log.info("[TASK D2] Commit of transaction 1 failed: {}: {}",
                thrown.getClass().getSimpleName(), thrown.getMessage());
        Account finalState = reload(aliceId);
        log.info("[TASK D2] Final state: balance = {}, version = {}", finalState.getBalance(), finalState.getVersion());
        assertThat(thrown).isInstanceOf(OptimisticLockingFailureException.class);
        assertThat(finalState.getBalance()).isEqualByComparingTo("1100.00");
        assertThat(finalState.getVersion()).isEqualTo(1L);
    }
}
