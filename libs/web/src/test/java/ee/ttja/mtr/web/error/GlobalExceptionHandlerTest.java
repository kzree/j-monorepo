package ee.ttja.mtr.web.error;

import static org.assertj.core.api.Assertions.assertThat;

import ee.ttja.mtr.web.error.response.FieldError;
import ee.ttja.mtr.web.error.response.ValidationErrorResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;

import java.util.HashMap;
import java.util.Map;

/**
 * Cases that are awkward to trigger through a request.
 */
class GlobalExceptionHandlerTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  @AfterEach
  void clearTraceId() {
    MDC.clear();
  }

  @Test
  void handleBindException_whenOnlyObjectErrorExists_thenUsesItsCode() {
    BindException ex = bindException();
    ex.reject("error.test.dates_in_wrong_order");

    ValidationErrorResponse body = handler.handleBindException(ex).getBody();

    assertThat(body.error()).isEqualTo("error.test.dates_in_wrong_order");
    assertThat(body.errors()).isEmpty();
  }

  @Test
  void handleBindException_whenObjectErrorMessageIsErrorCode_thenUsesMessage() {
    BindException ex = bindException();
    ex.reject("ValidDateRange", "error.test.dates_in_wrong_order");

    assertThat(handler.handleBindException(ex).getBody().error()).isEqualTo("error.test.dates_in_wrong_order");
  }

  @Test
  void handleBindException_whenNoErrorDetailsExist_thenReturnsValidationFailed() {
    assertThat(handler.handleBindException(bindException()).getBody().error()).isEqualTo(ErrorCodes.VALIDATION_FAILED);
  }

  @Test
  void handleBindException_whenValidatorPassesMapArgument_thenReturnsStringKeyedArguments() {
    Map<Object, Object> arguments = new HashMap<>();
    arguments.put("max", 3);
    arguments.put(1, "dropped");
    BindException ex = bindException();
    ex.rejectValue("name", "Size", new Object[] {arguments}, "too long");

    FieldError fieldError = handler.handleBindException(ex).getBody().errors().getFirst();

    assertThat(fieldError.error()).isEqualTo("Size");
    assertThat(fieldError.arguments()).containsExactly(Map.entry("max", 3));
  }

  @Test
  void handleBindException_whenArgumentValueIsNull_thenKeepsIt() {
    Map<String, Object> arguments = new HashMap<>();
    arguments.put("max", null);
    BindException ex = bindException();
    ex.rejectValue("name", "Custom", new Object[] {arguments}, null);

    assertThat(handler.handleBindException(ex).getBody().errors().getFirst().arguments()).containsEntry("max", null);
  }

  @Test
  void handleBindException_whenFieldHasTypeMismatch_thenReturnsInvalidFormat() {
    BindException ex = bindException();
    ex.rejectValue("name", "typeMismatch", new Object[] {"a", "b"}, null);

    FieldError fieldError = handler.handleBindException(ex).getBody().errors().getFirst();

    assertThat(fieldError.error()).isEqualTo(ErrorCodes.INVALID_FORMAT);
    assertThat(fieldError.arguments()).isEmpty();
  }

  @Test
  void handleUnreadableBody_whenCauseIsNotJson_thenReturnsInvalidFormat() {
    HttpMessageNotReadableException ex = new HttpMessageNotReadableException(
      "unreadable", new IllegalStateException("stream closed"), new MockHttpInputMessage(new byte[0]));

    assertThat(handler.handleUnreadableBody(ex).getBody().error()).isEqualTo(ErrorCodes.INVALID_FORMAT);
  }

  @Test
  void errorResponse_whenTraceIdIsInLogContext_thenReturnsIt() {
    MDC.put(ErrorResponses.TRACE_ID_KEY, "4bf92f3577b34da6a3ce929d0e0e4736");

    assertThat(handler.handleOther(new IllegalStateException("boom")).getBody().traceId())
      .isEqualTo("4bf92f3577b34da6a3ce929d0e0e4736");
  }

  private static BindException bindException() {
    return new BindException(new BeanPropertyBindingResult(new Target(), "target"));
  }

  @SuppressWarnings("unused")
  static class Target {

    private String name;

    public String getName() {
      return name;
    }

    public void setName(final String name) {
      this.name = name;
    }
  }
}
