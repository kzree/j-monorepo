package ee.ttja.mtr.application;

import static org.assertj.core.api.Assertions.assertThat;

import ee.ttja.mtr.testsupport.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class DatabaseMigrationIT {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @Test
  void liquibase_whenAppStarts_thenChangelogTableIsInServiceSchema() {
    Integer changelogTables = jdbcTemplate.queryForObject(
      "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'application_service' AND table_name = 'databasechangelog'",
      Integer.class);

    assertThat(changelogTables).isEqualTo(1);
  }

  @Test
  void connection_whenOpened_thenUsesServiceSchema() {
    assertThat(jdbcTemplate.queryForObject("SELECT current_schema()", String.class)).isEqualTo("application_service");
  }
}
