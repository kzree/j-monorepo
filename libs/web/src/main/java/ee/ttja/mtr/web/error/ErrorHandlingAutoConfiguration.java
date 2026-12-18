package ee.ttja.mtr.web.error;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

/**
 * Registers the shared exception handlers in every servlet web application that has libs/web.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class ErrorHandlingAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean
  GlobalExceptionHandler globalExceptionHandler() {
    return new GlobalExceptionHandler();
  }

  /** Only when the service has JPA. */
  @Configuration(proxyBeanMethods = false)
  @ConditionalOnClass({EntityNotFoundException.class, ObjectOptimisticLockingFailureException.class})
  static class PersistenceErrorHandling {

    @Bean
    @ConditionalOnMissingBean
    PersistenceExceptionHandler persistenceExceptionHandler() {
      return new PersistenceExceptionHandler();
    }
  }
}
