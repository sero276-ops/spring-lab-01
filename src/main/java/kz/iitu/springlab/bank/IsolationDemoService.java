package kz.iitu.springlab.bank;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Task C: a reader transaction reads the same balance twice.
 * Between the two reads another (writer) transaction updates and commits the row.
 */
@Service
public class IsolationDemoService {

    private static final Logger log = LoggerFactory.getLogger(IsolationDemoService.class);

    private final JdbcTemplate jdbcTemplate;

    public IsolationDemoService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReadResult readTwiceReadCommitted(Long accountId, Runnable betweenReads) {
        return readTwice("READ_COMMITTED", accountId, betweenReads);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public ReadResult readTwiceRepeatableRead(Long accountId, Runnable betweenReads) {
        return readTwice("REPEATABLE_READ", accountId, betweenReads);
    }

    private ReadResult readTwice(String level, Long accountId, Runnable betweenReads) {
        BigDecimal first = readBalance(accountId);
        log.info("[TASK C] {}: first read  = {}", level, first);

        betweenReads.run();

        BigDecimal second = readBalance(accountId);
        log.info("[TASK C] {}: second read = {}", level, second);
        return new ReadResult(level, first, second);
    }

    /**
     * Plain SQL on purpose: a second JPA findById() in the same transaction would be answered
     * from the persistence context (first-level cache) and would hide the database behaviour.
     */
    private BigDecimal readBalance(Long accountId) {
        return jdbcTemplate.queryForObject(
                "SELECT balance FROM accounts WHERE id = ?", BigDecimal.class, accountId);
    }

    public record ReadResult(String isolationLevel, BigDecimal firstRead, BigDecimal secondRead) {

        public boolean sawChange() {
            return firstRead.compareTo(secondRead) != 0;
        }
    }
}
