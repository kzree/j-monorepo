package ee.ttja.mtr.web.error;

import java.io.Serial;

/**
 * The request conflicts with the current state, e.g. creating something that already exists. Answered with HTTP 409
 * and the given error code.
 */
public class BusinessConflictException extends RuntimeException {

  @Serial
  private static final long serialVersionUID = 1L;

  private final String errorCode;

  public BusinessConflictException(final String errorCode) {
    super(errorCode);
    this.errorCode = errorCode;
  }

  public BusinessConflictException(final String errorCode, final Throwable cause) {
    super(errorCode, cause);
    this.errorCode = errorCode;
  }

  public String getErrorCode() {
    return errorCode;
  }
}
