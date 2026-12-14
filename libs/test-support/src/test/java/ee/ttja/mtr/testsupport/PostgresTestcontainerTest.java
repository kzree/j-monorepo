package ee.ttja.mtr.testsupport;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.testcontainers.postgresql.PostgreSQLContainer;

class PostgresTestcontainerTest {

  @Test
  void postgres_whenInitScriptIsOnClasspath_thenSharedContainerCopiesIt() {
    PostgreSQLContainer container = new PostgresTestcontainer().postgres();

    assertThat(container).isSameAs(new PostgresTestcontainer().postgres());
    assertThat(container.getDockerImageName()).isEqualTo(PostgresTestcontainer.IMAGE);
    assertThat(container.getCopyToFileContainerPathMap().values())
      .containsExactly("/docker-entrypoint-initdb.d/" + PostgresTestcontainer.INIT_SCRIPT);
  }

  @Test
  void postgres_whenInitScriptIsMissing_thenCopiesNothing() {
    PostgreSQLContainer container = PostgresTestcontainer.postgres("missing.sql");

    assertThat(container.getCopyToFileContainerPathMap()).isEmpty();
  }
}
