package ee.ttja.mtr.web.error;

import static ee.ttja.mtr.web.error.ErrorResponses.error;
import static ee.ttja.mtr.web.error.ErrorResponses.validationError;

import ee.ttja.mtr.web.error.response.ErrorResponse;
import ee.ttja.mtr.web.error.response.FieldError;
import ee.ttja.mtr.web.error.response.ValidationErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.core.JacksonException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Turns every exception a controller throws into {@link ErrorResponse} or {@link ValidationErrorResponse} JSON.
 * Registered by {@link ErrorHandlingAutoConfiguration}.
 *
 * <p>It has the lowest precedence and handles {@link Exception}, so a service's own {@code @RestControllerAdvice}
 * needs a higher precedence, e.g. {@code @Order(0)}, to be used.
 */
@Slf4j
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler {

  private static final String TYPE_MISMATCH_CODE = "typeMismatch";
  private static final String CODE_MESSAGE_PREFIX = "error.";

  /** Invalid @Valid request body or bound parameters: 422 with one entry per field. */
  @ExceptionHandler(BindException.class)
  public ResponseEntity<ValidationErrorResponse> handleBindException(BindException ex) {
    log.debug("Validation error", ex);
    List<FieldError> fieldErrors = ex.getFieldErrors().stream().map(GlobalExceptionHandler::toFieldError).toList();
    ObjectError globalError = ex.getBindingResult().getGlobalError();
    String errorCode = fieldErrors.isEmpty() && globalError != null ? errorCode(globalError) : ErrorCodes.VALIDATION_FAILED;

    return validationError(HttpStatus.UNPROCESSABLE_CONTENT, errorCode, fieldErrors);
  }

  /** Body missing or not valid JSON for the target type: 422, naming the field when known. */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ValidationErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
    log.debug("Unreadable request body", ex);
    if (ex.getCause() == null) {
      return validationError(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCodes.REQUIRED, List.of());
    }
    return unreadableField(ex.getCause())
      .map(field -> validationError(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCodes.VALIDATION_FAILED,
        List.of(new FieldError(field, ErrorCodes.INVALID_FORMAT, Map.of()))))
      .orElseGet(() -> validationError(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCodes.INVALID_FORMAT, List.of()));
  }

  /** Path or query parameter of the wrong type, e.g. text for a number: 422. */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ValidationErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
    log.debug("Parameter type mismatch", ex);
    return validationError(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCodes.VALIDATION_FAILED,
      List.of(new FieldError(ex.getName(), ErrorCodes.INVALID_FORMAT, Map.of())));
  }

  /**
   * A constraint on a controller method parameter failed, e.g. @Min on a @RequestParam: 422 with one entry per
   * parameter, or per field for a @Valid body. Spring raises this instead of a {@link BindException} when the method
   * has any constraint on its parameters, so a @Valid body is reported the same way in both cases.
   */
  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ValidationErrorResponse> handleMethodValidation(HandlerMethodValidationException ex) {
    log.debug("Method validation error", ex);
    List<FieldError> fieldErrors = new ArrayList<>();
    for (ParameterValidationResult result : ex.getParameterValidationResults()) {
      if (result instanceof ParameterErrors errors) {
        errors.getFieldErrors().forEach(fieldError -> fieldErrors.add(toFieldError(fieldError)));
        errors.getGlobalErrors().forEach(globalError -> fieldErrors.add(toFieldError(parameterName(result), globalError)));
      } else {
        result.getResolvableErrors().forEach(error -> fieldErrors.add(toFieldError(parameterName(result), error)));
      }
    }
    return validationError(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCodes.VALIDATION_FAILED, fieldErrors);
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
    log.debug("Missing required parameter: {}", ex.getParameterName());
    return error(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_FAILED);
  }

  @ExceptionHandler(MissingRequestHeaderException.class)
  public ResponseEntity<ErrorResponse> handleMissingHeader(MissingRequestHeaderException ex) {
    log.debug("Missing required header: {}", ex.getHeaderName());
    return error(HttpStatus.BAD_REQUEST, ErrorCodes.MISSING_HEADER_PREFIX + ex.getHeaderName());
  }

  @ExceptionHandler(BusinessValidationException.class)
  public ResponseEntity<ErrorResponse> handleBusinessValidation(BusinessValidationException ex) {
    log.debug("Business validation error", ex);
    return error(HttpStatus.BAD_REQUEST, ex.getErrorCode());
  }

  @ExceptionHandler(BusinessConflictException.class)
  public ResponseEntity<ErrorResponse> handleBusinessConflict(BusinessConflictException ex) {
    log.debug("Business conflict", ex);
    return error(HttpStatus.CONFLICT, ex.getErrorCode());
  }

  /**
   * Everything else. Spring's own web errors (unknown path, wrong method, ResponseStatusException, ...) keep their
   * status and headers (e.g. Allow on a 405) as error.http.&lt;status&gt;. Anything else is a 500 error.internal.
   * Server errors are logged as errors.
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleOther(Exception ex) {
    if (ex instanceof org.springframework.web.ErrorResponse springError) {
      HttpStatusCode status = springError.getStatusCode();
      if (status.is5xxServerError()) {
        log.error("Request failed with {}", status, ex);
      } else {
        log.debug("Request failed with {}", status, ex);
      }
      return error(status, springError.getHeaders(), ErrorCodes.HTTP_PREFIX + status.value());
    }
    log.error("Unexpected error", ex);
    return error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCodes.INTERNAL);
  }

  private static Optional<String> unreadableField(Throwable cause) {
    if (!(cause instanceof JacksonException jacksonException)) {
      return Optional.empty();
    }
    String path = jacksonException.getPath().stream().map(GlobalExceptionHandler::pathSegment).collect(Collectors.joining());
    return Optional.of(path).filter(p -> !p.isEmpty()).map(p -> p.startsWith(".") ? p.substring(1) : p);
  }

  private static String pathSegment(JacksonException.Reference reference) {
    if (reference.getPropertyName() != null) {
      return "." + reference.getPropertyName();
    }
    return reference.getIndex() < 0 ? "" : "[" + reference.getIndex() + "]";
  }

  private static FieldError toFieldError(org.springframework.validation.FieldError fieldError) {
    return toFieldError(fieldError.getField(), fieldError);
  }

  private static FieldError toFieldError(String field, MessageSourceResolvable error) {
    return new FieldError(field, errorCode(error), arguments(error));
  }

  /** Java name of the parameter, e.g. "id" for @PathVariable Long id; with an index for an element of a list. */
  private static String parameterName(ParameterValidationResult result) {
    String name = result.getMethodParameter().getParameterName();
    return result.getContainerIndex() == null ? name : name + "[" + result.getContainerIndex() + "]";
  }

  /**
   * A message starting with "error." is used as the code, e.g. @NotBlank(message = "error.permit.name_required").
   * Otherwise the constraint name, e.g. NotBlank.
   */
  private static String errorCode(MessageSourceResolvable error) {
    String message = error.getDefaultMessage();
    if (message != null && message.startsWith(CODE_MESSAGE_PREFIX)) {
      return message;
    }
    String[] codes = error.getCodes();
    // The last code is the plain one, e.g. NotBlank after NotBlank.body.name and NotBlank.name.
    String code = codes == null || codes.length == 0 ? null : codes[codes.length - 1];
    return code == null || TYPE_MISMATCH_CODE.equals(code) ? ErrorCodes.INVALID_FORMAT : code;
  }

  /** Custom validators can pass message arguments as a single Map argument. Null values are kept. */
  private static Map<String, Object> arguments(MessageSourceResolvable error) {
    Object[] arguments = error.getArguments();
    Map<String, Object> result = new LinkedHashMap<>();
    if (arguments != null && arguments.length == 1 && arguments[0] instanceof Map<?, ?> map) {
      map.forEach((key, value) -> {
        if (key instanceof String name) {
          result.put(name, value);
        }
      });
    }
    return result;
  }
}
