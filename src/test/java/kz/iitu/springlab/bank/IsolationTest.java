package kz.iitu.springlab.bank;

import kz.iitu.springlab.bank.IsolationDemoService.ReadResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.ConnectionCallback;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Task C - Isolation and concurrent access")
class IsolationTest extends AbstractBankTest {

    private static final Logger log = LoggerFactory.getLogger(IsolationTest.class);
    private static final BigDecimal DEPOSIT = new BigDecimal("250.00");

    @Autowired
    private IsolationDemoService isolationDemoService;

    @Autowired
    private AccountService accountService;

    /** The writer transaction runs in its own thread, on its own connection. */
    private final ExecutorService writerThread = Executors.newSingleThreadExecutor();

    @AfterEach
    void stopWriter() {
        writerThread.shutdownNow();
    }

    @Test
    @DisplayName("C0: database used for the experiment")
    void describeDatabase() {
        String info = jdbcTemplate.execute((ConnectionCallback<String>) con ->
                con.getMetaData().getDatabaseProductName() + " " + con.getMetaData().getDatabaseProductVersion()
                        + ", default isolation = " + isolationName(con.getTransactionIsolation()));
        log.info("[TASK C0] Database: {}", info);
        assertThat(info).startsWith("H2");
    }

    @Test
    @DisplayName("C1: READ_COMMITTED - second read SEES the committed change (non-repeatable read)")
    void readCommittedSeesCommittedChange() {
        ReadResult result = isolationDemoService.readTwiceReadCommitted(aliceId, concurrentDeposit());

        log.info("[TASK C1] {}: first = {}, second = {}, changed = {}",
                result.isolationLevel(), result.firstRead(), result.secondRead(), result.sawChange());
        assertThat(result.firstRead()).isEqualByComparingTo("1000.00");
        assertThat(result.secondRead()).isEqualByComparingTo("1250.00");
    }

    @Test
    @DisplayName("C2: REPEATABLE_READ - second read returns the SAME value")
    void repeatableReadKeepsTheSameValue() {
        ReadResult result = isolationDemoService.readTwiceRepeatableRead(aliceId, concurrentDeposit());

        log.info("[TASK C2] {}: first = {}, second = {}, changed = {}",
                result.isolationLevel(), result.firstRead(), result.secondRead(), result.sawChange());
        log.info("[TASK C2] After the reader committed, the database contains {}", balanceOf(aliceId));
        assertThat(result.firstRead()).isEqualByComparingTo("1000.00");
        assertThat(result.secondRead()).isEqualByComparingTo("1000.00");
        assertThat(balanceOf(aliceId)).isEqualByComparingTo("1250.00");
    }

    /** Runs between the two reads: another transaction deposits 250.00 and COMMITS. */
    private Runnable concurrentDeposit() {
        return () -> {
            Future<?> writer = writerThread.submit(() -> accountService.deposit(aliceId, DEPOSIT));
            try {
                writer.get(10, TimeUnit.SECONDS);
            } catch (Exception ex) {
                throw new IllegalStateException("Writer transaction failed", ex);
            }
            log.info("[TASK C] Writer transaction (other thread) committed +{} to Alice", DEPOSIT);
        };
    }

    private static String isolationName(int level) {
        return switch (level) {
            case Connection.TRANSACTION_READ_UNCOMMITTED -> "READ_UNCOMMITTED";
            case Connection.TRANSACTION_READ_COMMITTED -> "READ_COMMITTED";
            case Connection.TRANSACTION_REPEATABLE_READ -> "REPEATABLE_READ";
            case Connection.TRANSACTION_SERIALIZABLE -> "SERIALIZABLE";
            default -> "level " + level;
        };
    }
}
