package ee.ttja.mtr.web.openapi;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import java.util.Properties;

class OpenApiAutoConfigurationTest {

  private final WebApplicationContextRunner webContext = new WebApplicationContextRunner()
    .withConfiguration(AutoConfigurations.of(OpenApiAutoConfiguration.class));

  @Test
  void openApi_whenBuildInfoExists_thenUsesAppNameAndReleaseVersion() {
    Properties build = new Properties();
    build.setProperty("version", "1.2.0");

    webContext.withPropertyValues("spring.application.name=register")
      .withBean(BuildProperties.class, () -> new BuildProperties(build))
      .run(context -> {
        OpenAPI openApi = context.getBean(OpenAPI.class);
        assertThat(openApi.getInfo().getTitle()).isEqualTo("register");
        assertThat(openApi.getInfo().getVersion()).isEqualTo("1.2.0");
      });
  }

  @Test
  void openApi_whenNameAndBuildInfoAreMissing_thenUsesDefaults() {
    webContext.run(context -> {
      OpenAPI openApi = context.getBean(OpenAPI.class);
      assertThat(openApi.getInfo().getTitle()).isEqualTo(OpenApiAutoConfiguration.DEFAULT_TITLE);
      assertThat(openApi.getInfo().getVersion()).isEqualTo(OpenApiAutoConfiguration.UNKNOWN_VERSION);
    });
  }

  @Test
  void openApi_whenApiDocsAreDisabled_thenIsNotCreated() {
    webContext.withPropertyValues("springdoc.api-docs.enabled=false")
      .run(context -> assertThat(context).doesNotHaveBean(OpenAPI.class));
  }
}
