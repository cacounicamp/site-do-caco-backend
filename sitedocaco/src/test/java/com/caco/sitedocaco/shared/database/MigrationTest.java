package com.caco.sitedocaco.shared.database;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Um banco criado pelo Hibernate, antes do Flyway, precisa receber as migrações sem perder dados. */
@EnabledIfEnvironmentVariable(named = PostgresTestDatabase.ENABLED_BY, matches = ".+")
class MigrationTest {

    private static final String PERSON = "00000000-0000-0000-0000-000000000001";
    private static final String EVENT = "00000000-0000-0000-0000-000000000002";

    @Test
    void bancoAnteriorAoFlywayEhMigradoESoPerdeParticipacoesRepetidas() {
        try (PostgresTestDatabase database = new PostgresTestDatabase()) {
            flyway(database, "1").migrate();
            database.execute("DROP TABLE flyway_schema_history"); // agora é igual a um banco criado pelo Hibernate
            database.execute("INSERT INTO users (id, email, username, role, suspended) VALUES ('" + PERSON + "', 'a@b', 'A', 'STUDENT', false)");
            database.execute("INSERT INTO event (id, slug) VALUES ('" + EVENT + "', 'evento')");
            participation(database, "2026-01-01", "INTERESTED");
            participation(database, "2026-01-02", "GOING");

            flyway(database, "latest").migrate();

            assertThat(database.count("users")).isEqualTo(1);
            assertThat(database.count("user_event")).isEqualTo(1);
            assertThat(database.count("user_event WHERE status = 'GOING'")).as("fica a mais recente").isEqualTo(1);
            assertThatThrownBy(() -> participation(database, "2026-01-03", "GOING")).hasMessageContaining("uk_user_event_user_event");
        }
    }

    private static void participation(PostgresTestDatabase database, String day, String status) {
        database.execute("INSERT INTO user_event (id, user_id, event_id, saved_at, status) VALUES (gen_random_uuid(), '"
                + PERSON + "', '" + EVENT + "', '" + day + "', '" + status + "')");
    }

    private static Flyway flyway(PostgresTestDatabase database, String target) {
        return Flyway.configure()
                .dataSource(database.url(), PostgresTestDatabase.user(), PostgresTestDatabase.password())
                .baselineOnMigrate(true).baselineVersion("1").target(target).load();
    }
}
