package ee.ttja.mtr.web.error;

import static ee.ttja.mtr.web.error.ErrorResponses.error;

import ee.ttja.mtr.web.error.response.ErrorResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.orm.ObjectRetrievalFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * JPA errors, for services with JPA. Runs before {@link GlobalExceptionHandler}, whose {@link Exception} handler would
 * otherwise take them. Registered by {@link ErrorHandlingAutoConfiguration}. A service's own
 * {@code @RestControllerAdvice} for these exceptions needs a higher precedence, e.g. {@code @Order(0)}.
 */
@Slf4j
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class PersistenceExceptionHandler {

  /**
   * Missing row. Thrown as is by service code, or translated to {@link ObjectRetrievalFailureException} when it comes
   * out of a Spring Data repository.
   */
  @ExceptionHandler({EntityNotFoundException.class, ObjectRetrievalFailureException.class})
  public ResponseEntity<ErrorResponse> handleNotFound(Exception ex) {
    log.debug("Not found: {}", ex.getMessage());
    return error(HttpStatus.NOT_FOUND, ErrorCodes.NOT_FOUND);
  }

  /** Someone else changed the row since it was read (@Version). */
  @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
  public ResponseEntity<ErrorResponse> handleConcurrentChange(ObjectOptimisticLockingFailureException ex) {
    log.debug("Optimistic locking conflict", ex);
    return error(HttpStatus.CONFLICT, ErrorCodes.CONCURRENT_CHANGE_DETECTED);
  }
}
