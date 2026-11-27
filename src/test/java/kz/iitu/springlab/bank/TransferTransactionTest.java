package kz.iitu.springlab.bank;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@DisplayName("Task A - Declarative transactions and rollback")
class TransferTransactionTest extends AbstractBankTest {

    private static final Logger log = LoggerFactory.getLogger(TransferTransactionTest.class);

    @Autowired
    private AccountService accountService;

    @Test
    @DisplayName("A1: transfer 100.00 from Alice to Bob succeeds")
    void successfulTransfer() {
        accountService.transfer(aliceId, bobId, new BigDecimal("100.00"));

        log.info("[TASK A1] After transfer: Alice = {}, Bob = {}", balanceOf(aliceId), balanceOf(bobId));
        assertThat(balanceOf(aliceId)).isEqualByComparingTo("900.00");
        assertThat(balanceOf(bobId)).isEqualByComparingTo("600.00");
    }

    @Test
    @DisplayName("A2: transfer above Alice's balance fails, neither balance changes")
    void insufficientFundsChangesNothing() {
        Throwable thrown = catchThrowable(
                () -> accountService.transfer(aliceId, bobId, new BigDecimal("5000.00")));

        log.info("[TASK A2] Exception: {}: {}", thrown.getClass().getSimpleName(), thrown.getMessage());
        log.info("[TASK A2] After failed transfer: Alice = {}, Bob = {}", balanceOf(aliceId), balanceOf(bobId));
        assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessage("Insufficient funds");
        assertThat(balanceOf(aliceId)).isEqualByComparingTo(ALICE_START);
        assertThat(balanceOf(bobId)).isEqualByComparingTo(BOB_START);
    }

    @Test
    @DisplayName("A3: unchecked exception after the debit rolls the transaction back")
    void uncheckedExceptionRollsBack() {
        Throwable thrown = catchThrowable(
                () -> accountService.transferWithFailureAfterDebit(aliceId, bobId, new BigDecimal("100.00")));

        log.info("[TASK A3] Exception: {}: {}", thrown.getClass().getSimpleName(), thrown.getMessage());
        log.info("[TASK A3] After rollback: Alice = {}, Bob = {}", balanceOf(aliceId), balanceOf(bobId));
        assertThat(thrown).isInstanceOf(IllegalStateException.class);
        assertThat(balanceOf(aliceId)).isEqualByComparingTo(ALICE_START);
        assertThat(balanceOf(bobId)).isEqualByComparingTo(BOB_START);
    }

    @Test
    @DisplayName("A4a: checked exception does NOT roll back by default (the debit is committed)")
    void checkedExceptionCommitsByDefault() {
        Throwable thrown = catchThrowable(
                () -> accountService.transferWithCheckedException(aliceId, bobId, new BigDecimal("100.00")));

        log.info("[TASK A4a] Exception: {}: {}", thrown.getClass().getSimpleName(), thrown.getMessage());
        log.info("[TASK A4a] Without rollbackFor: Alice = {}, Bob = {} (100.00 disappeared!)",
                balanceOf(aliceId), balanceOf(bobId));
        assertThat(thrown).isInstanceOf(TransferException.class);
        assertThat(balanceOf(aliceId)).isEqualByComparingTo("900.00");
        assertThat(balanceOf(bobId)).isEqualByComparingTo(BOB_START);
    }

    @Test
    @DisplayName("A4b: rollbackFor = TransferException.class rolls back on the checked exception")
    void checkedExceptionWithRollbackForRollsBack() {
        Throwable thrown = catchThrowable(() -> accountService
                .transferWithCheckedExceptionAndRollbackFor(aliceId, bobId, new BigDecimal("100.00")));

        log.info("[TASK A4b] Exception: {}: {}", thrown.getClass().getSimpleName(), thrown.getMessage());
        log.info("[TASK A4b] With rollbackFor: Alice = {}, Bob = {}", balanceOf(aliceId), balanceOf(bobId));
        assertThat(thrown).isInstanceOf(TransferException.class);
        assertThat(balanceOf(aliceId)).isEqualByComparingTo(ALICE_START);
        assertThat(balanceOf(bobId)).isEqualByComparingTo(BOB_START);
    }

    @Test
    @DisplayName("A5: non-positive amount is rejected, nothing changes")
    void nonPositiveAmountIsRejected() {
        Throwable thrown = catchThrowable(
                () -> accountService.transfer(aliceId, bobId, new BigDecimal("-10.00")));

        log.info("[TASK A5] Exception: {}: {}", thrown.getClass().getSimpleName(), thrown.getMessage());
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class).hasMessage("Amount must be positive");
        assertThat(balanceOf(aliceId)).isEqualByComparingTo(ALICE_START);
        assertThat(balanceOf(bobId)).isEqualByComparingTo(BOB_START);
    }
}
