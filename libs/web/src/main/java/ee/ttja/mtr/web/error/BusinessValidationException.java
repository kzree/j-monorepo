package ee.ttja.mtr.web.error;

import java.io.Serial;

/**
 * The request breaks a business rule, e.g. an end date before the start date. Answered with HTTP 400 and the given
 * error code.
 */
public class BusinessValidationException extends RuntimeException {

  @Serial
  private static final long serialVersionUID = 1L;

  private final String errorCode;

  public BusinessValidationException(final String errorCode) {
    super(errorCode);
    this.errorCode = errorCode;
  }

  public BusinessValidationException(final String errorCode, final Throwable cause) {
    super(errorCode, cause);
    this.errorCode = errorCode;
  }

  public String getErrorCode() {
    return errorCode;
  }
}
