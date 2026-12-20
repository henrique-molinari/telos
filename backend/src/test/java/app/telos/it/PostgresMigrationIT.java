package app.telos.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Migração V1 contra PostgreSQL real; a segunda execução não falha nem reaplica nada. */
@Tag("integration")
class PostgresMigrationIT {

    private Flyway flyway() {
        return Flyway.configure().dataSource(TestInfra.POSTGRES.getJdbcUrl(), TestInfra.POSTGRES.getUsername(),
                TestInfra.POSTGRES.getPassword()).schemas("migration_test").locations("classpath:db/migration")
                .placeholders(java.util.Map.of("app_password", TestInfra.APP_PASSWORD)).load();
    }

    @Test
    void migratesTwiceWithoutFailing() throws Exception {
        var first = flyway().migrate();
        assertThat(first.migrationsExecuted).isEqualTo(2);
        var second = flyway().migrate();
        assertThat(second.success).isTrue();
        assertThat(second.migrationsExecuted).isZero();

        List<String> columns = new ArrayList<>();
        try (Connection c = DriverManager.getConnection(TestInfra.POSTGRES.getJdbcUrl(), TestInfra.POSTGRES.getUsername(),
                TestInfra.POSTGRES.getPassword());
             ResultSet rs = c.createStatement().executeQuery("SELECT column_name || ':' || data_type FROM information_schema.columns "
                     + "WHERE table_schema = 'migration_test' AND table_name = 'simulation' ORDER BY ordinal_position")) {
            while (rs.next()) {
                columns.add(rs.getString(1));
            }
        }
        assertThat(columns).containsExactly("id:uuid", "created_at:timestamp with time zone", "engine_version:text",
                "request_json:text", "response_json:text", "assumptions_json:text", "simulated:boolean");
    }

    @Test
    void applicationRoleCanReadAndWriteButNeverAlterTheSchema() throws Exception {
        flyway().migrate();
        String url = TestInfra.POSTGRES.getJdbcUrl() + "&currentSchema=migration_test";
        try (Connection c = DriverManager.getConnection(url, "telos_app", TestInfra.APP_PASSWORD)) {
            c.createStatement().execute("SELECT count(*) FROM simulation");
            c.createStatement().execute("DELETE FROM simulation");
            for (String forbidden : new String[] {"DROP TABLE simulation", "TRUNCATE simulation",
                    "ALTER TABLE simulation ADD COLUMN x int", "CREATE TABLE migration_test.invasor (a int)",
                    "CREATE ROLE outro LOGIN"}) {
                assertThatThrownBy(() -> c.createStatement().execute(forbidden)).as(forbidden)
                        .isInstanceOf(java.sql.SQLException.class)
                        .message().matches("(?s).*(permission denied|must be owner|must have).*");
            }
            ResultSet rs = c.createStatement().executeQuery("SHOW statement_timeout");
            rs.next();
            assertThat(rs.getString(1)).isEqualTo("15s");
        }
    }

    @Test
    void weakApplicationPasswordStopsTheMigration() {
        var weak = Flyway.configure().dataSource(TestInfra.POSTGRES.getJdbcUrl(), TestInfra.POSTGRES.getUsername(),
                TestInfra.POSTGRES.getPassword()).schemas("migration_weak").locations("classpath:db/migration")
                .placeholders(java.util.Map.of("app_password", "curta")).load();
        assertThatThrownBy(weak::migrate).hasMessageContaining("16 caracteres");
    }
}
