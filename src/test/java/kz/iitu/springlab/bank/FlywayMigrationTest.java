package kz.iitu.springlab.bank;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Task E - Schema versioning with Flyway")
class FlywayMigrationTest {

    private static final Logger log = LoggerFactory.getLogger(FlywayMigrationTest.class);

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("E1: V1, V2 and V3 are applied on an empty database")
    void migrationsAreApplied() {
        MigrationInfo[] applied = flyway.info().applied();
        for (MigrationInfo m : applied) {
            log.info("[TASK E1] version = {}, description = '{}', script = {}, state = {}",
                    m.getVersion(), m.getDescription(), m.getScript(), m.getState());
        }
        List<String> versions = Arrays.stream(applied).map(m -> m.getVersion().getVersion()).toList();
        assertThat(versions).contains("1", "2", "3");
        assertThat(applied).allMatch(m -> m.getState().isApplied());
    }

    @Test
    @DisplayName("E2: running migrate() again executes no migration")
    void alreadyAppliedMigrationsAreNotExecutedAgain() {
        MigrateResult result = flyway.migrate();

        log.info("[TASK E2] Second migrate(): migrationsExecuted = {}, current schema version = {}",
                result.migrationsExecuted, flyway.info().current().getVersion());
        assertThat(result.migrationsExecuted).isZero();
    }

    @Test
    @DisplayName("E3: V2 added the status column with default ACTIVE")
    void statusColumnHasDefault() {
        List<String> statuses = jdbcTemplate.queryForList("SELECT DISTINCT status FROM accounts", String.class);

        log.info("[TASK E3] Distinct account statuses: {}", statuses);
        assertThat(statuses).containsExactly("ACTIVE");
    }
}
