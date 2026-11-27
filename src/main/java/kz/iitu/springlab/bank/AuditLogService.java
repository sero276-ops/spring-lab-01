package kz.iitu.springlab.bank;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Task B: the INNER service that writes audit records.
 * It is a separate bean on purpose: propagation settings work only when the call
 * goes through the Spring proxy (a self-invocation would bypass it, see lab 04).
 */
@Service
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);

    private final AuditRecordRepository repository;

    public AuditLogService(AuditRecordRepository repository) {
        this.repository = repository;
    }

    /** Joins the caller's transaction (or starts one if there is none). */
    @Transactional(propagation = Propagation.REQUIRED)
    public void logRequired(String action, String details) {
        save(action, "REQUIRED", details);
    }

    /** Always suspends the caller's transaction and runs in its own, independent one. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logRequiresNew(String action, String details) {
        save(action, "REQUIRES_NEW", details);
    }

    /** Optional extension: must be called inside an existing transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void logMandatory(String action, String details) {
        save(action, "MANDATORY", details);
    }

    /** Joins the caller's transaction and then fails: the shared transaction becomes rollback-only. */
    @Transactional(propagation = Propagation.REQUIRED)
    public void logRequiredAndFail(String action, String details) {
        save(action, "REQUIRED", details);
        throw new IllegalStateException("Inner REQUIRED method failed after writing the audit record");
    }

    private void save(String action, String propagation, String details) {
        AuditRecord saved = repository.save(new AuditRecord(action, propagation, details));
        log.info("[TASK B] Inner method ({}) saved {} in transaction '{}'",
                propagation, saved, TransactionSynchronizationManager.getCurrentTransactionName());
    }
}
