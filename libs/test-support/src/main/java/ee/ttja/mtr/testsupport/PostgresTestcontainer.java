package ee.ttja.mtr.testsupport;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * Postgres for integration tests. Spring connects to it through @ServiceConnection, so its database name and user
 * do not matter. If the service has local-init.sql on its test classpath (its database/ folder), it runs on first
 * start, e.g. to create the service's schema.
 *
 * <p>One container is shared by every Spring context in the test run; Testcontainers removes it when the JVM exits.
 * Spring does not stop it when a context closes, as other contexts still use it.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestcontainer {

  static final String IMAGE = "postgres:18";
  static final String INIT_SCRIPT = "local-init.sql";

  private static final PostgreSQLContainer SHARED = postgres(INIT_SCRIPT);

  /** Spring starts it on first use; starting it again in another context does nothing. */
  @Bean(destroyMethod = "")
  @ServiceConnection
  PostgreSQLContainer postgres() {
    return SHARED;
  }

  static PostgreSQLContainer postgres(String initScript) {
    PostgreSQLContainer container = new PostgreSQLContainer(IMAGE);
    if (new ClassPathResource(initScript).exists()) {
      container.withCopyFileToContainer(MountableFile.forClasspathResource(initScript), "/docker-entrypoint-initdb.d/" + initScript);
    }
    return container;
  }
}
