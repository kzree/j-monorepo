package ee.ttja.mtr.web.openapi;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/**
 * Describes the service in its OpenAPI docs (/v3/api-docs, /swagger-ui.html): the title is spring.application.name,
 * the version is the release version, e.g. 1.2.0 from the tag register@1.2.0.
 *
 * <p>The docs are only served when springdoc.api-docs.enabled is true. A service can define its own {@link OpenAPI}
 * bean to replace this one.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnBooleanProperty(name = "springdoc.api-docs.enabled", matchIfMissing = true)
public class OpenApiAutoConfiguration {

  static final String DEFAULT_TITLE = "API";
  /** Without build info, e.g. in tests of a library. Services always have it. */
  static final String UNKNOWN_VERSION = "unknown";

  @Bean
  @ConditionalOnMissingBean
  OpenAPI openApi(final Environment environment, final ObjectProvider<BuildProperties> buildProperties) {
    BuildProperties build = buildProperties.getIfAvailable();
    return new OpenAPI().info(new Info()
      .title(environment.getProperty("spring.application.name", DEFAULT_TITLE))
      .version(build == null ? UNKNOWN_VERSION : build.getVersion()));
  }
}
