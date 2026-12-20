package com.extremis.db;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "mission.tick-rate-ms=3600000",
        "spring.profiles.active=test-rapide",
        "spring.datasource.url=jdbc:h2:mem:migration-compteurs;DB_CLOSE_DELAY=-1"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SchemaMigratorCompteursTest {
    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SchemaMigrator migrator;

    @Test
    void laMigrationCreeLaTableDesCompteursEtResteIdempotente() {
        jdbc.execute("DROP TABLE execution_compteurs");
        assertThat(tableCompteursExiste()).isFalse();

        migrator.run(null);

        assertThat(tableCompteursExiste()).isTrue();
        assertThat(jdbc.queryForList(
                "SELECT id, execution_id, nom_compteur, valeur FROM execution_compteurs")).isEmpty();

        migrator.run(null);

        assertThat(tableCompteursExiste()).isTrue();
    }

    private boolean tableCompteursExiste() {
        Integer nombre = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE lower(table_name) = 'execution_compteurs'",
                Integer.class);
        return nombre != null && nombre > 0;
    }
}
