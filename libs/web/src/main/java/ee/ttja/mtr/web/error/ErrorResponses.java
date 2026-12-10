package ee.ttja.mtr.web.error;

import ee.ttja.mtr.web.error.response.ErrorResponse;
import ee.ttja.mtr.web.error.response.FieldError;
import ee.ttja.mtr.web.error.response.ValidationErrorResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;

/**
 * Builds error responses with the current trace id.
 */
final class ErrorResponses {

  /** Trace id the tracing setup puts in the log context; see spring-boot-starter-opentelemetry. */
  static final String TRACE_ID_KEY = "traceId";
  static final String NO_TRACE = "no-trace";

  private ErrorResponses() {
  }

  static ResponseEntity<ErrorResponse> error(HttpStatusCode status, String errorCode) {
    return ResponseEntity.status(status).body(new ErrorResponse(traceId(), Instant.now(), errorCode));
  }

  static ResponseEntity<ErrorResponse> error(HttpStatusCode status, HttpHeaders headers, String errorCode) {
    return ResponseEntity.status(status).headers(headers).body(new ErrorResponse(traceId(), Instant.now(), errorCode));
  }

  static ResponseEntity<ValidationErrorResponse> validationError(HttpStatusCode status, String errorCode, List<FieldError> fieldErrors) {
    return ResponseEntity.status(status).body(new ValidationErrorResponse(traceId(), Instant.now(), errorCode, fieldErrors));
  }

  private static String traceId() {
    String traceId = MDC.get(TRACE_ID_KEY);
    return traceId == null ? NO_TRACE : traceId;
  }
}
