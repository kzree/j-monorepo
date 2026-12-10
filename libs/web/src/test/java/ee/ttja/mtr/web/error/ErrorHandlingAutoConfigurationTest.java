package ee.ttja.mtr.web.error;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

class ErrorHandlingAutoConfigurationTest {

  private final WebApplicationContextRunner webContext = new WebApplicationContextRunner()
    .withConfiguration(AutoConfigurations.of(ErrorHandlingAutoConfiguration.class));

  @Test
  void handlers_whenWebApplicationHasJpa_thenBothAreRegistered() {
    webContext.run(context -> assertThat(context)
      .hasSingleBean(GlobalExceptionHandler.class)
      .hasSingleBean(PersistenceExceptionHandler.class));
  }

  @Test
  void handlers_whenJpaIsMissing_thenOnlyGlobalIsRegistered() {
    webContext.withClassLoader(new FilteredClassLoader(EntityNotFoundException.class))
      .run(context -> assertThat(context)
        .hasSingleBean(GlobalExceptionHandler.class)
        .doesNotHaveBean(PersistenceExceptionHandler.class));
  }

  @Test
  void handlers_whenNotWebApplication_thenNoneAreRegistered() {
    new ApplicationContextRunner()
      .withConfiguration(AutoConfigurations.of(ErrorHandlingAutoConfiguration.class))
      .run(context -> assertThat(context).doesNotHaveBean(GlobalExceptionHandler.class));
  }
}
