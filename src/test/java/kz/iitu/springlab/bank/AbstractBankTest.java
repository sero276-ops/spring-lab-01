package kz.iitu.springlab.bank;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

/**
 * Common setup for the lab 06 tests.
 * The tests are NOT @Transactional on purpose: every service call must really commit
 * or roll back, otherwise we could not observe the transaction behaviour.
 */
@SpringBootTest
@ActiveProfiles("test")
abstract class AbstractBankTest {

    protected static final BigDecimal ALICE_START = new BigDecimal("1000.00");
    protected static final BigDecimal BOB_START = new BigDecimal("500.00");

    @Autowired
    protected AccountRepository accountRepository;

    @Autowired
    protected AuditRecordRepository auditRecordRepository;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    protected Long aliceId;
    protected Long bobId;

    @BeforeEach
    void resetData() {
        jdbcTemplate.update("DELETE FROM audit_log");
        jdbcTemplate.update("UPDATE accounts SET balance = ?, version = 0, status = 'ACTIVE' WHERE owner_name = 'Alice'",
                ALICE_START);
        jdbcTemplate.update("UPDATE accounts SET balance = ?, version = 0, status = 'ACTIVE' WHERE owner_name = 'Bob'",
                BOB_START);
        aliceId = accountRepository.findByOwnerName("Alice").orElseThrow().getId();
        bobId = accountRepository.findByOwnerName("Bob").orElseThrow().getId();
    }

    /** Reads the committed state in a fresh persistence context. */
    protected Account reload(Long id) {
        return accountRepository.findById(id).orElseThrow();
    }

    protected BigDecimal balanceOf(Long id) {
        return reload(id).getBalance();
    }
}
