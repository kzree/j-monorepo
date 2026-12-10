package ee.ttja.mtr.testsupport;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Starts the whole application against a Postgres in Testcontainers, with the service's "test" profile
 * (src/test/resources/application-test.yml, which turns on Liquibase). MockMvc can be injected. Name the test class
 * *IT. Needs Docker.
 *
 * <p>Test classes that only use this annotation share one Spring context and one database. Adding other context
 * settings (@MockitoBean, @TestPropertySource, ...) starts another context, which is slower but reuses the database.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainer.class)
@ActiveProfiles("test")
public @interface IntegrationTest {
}
