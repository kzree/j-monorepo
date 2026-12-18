package ee.ttja.mtr.web.error;

/**
 * Error codes the shared handlers return. Services add their own codes through the business exceptions.
 */
public final class ErrorCodes {

  public static final String VALIDATION_FAILED = "error.validation.failed";
  public static final String REQUIRED = "error.validation.required";
  public static final String INVALID_FORMAT = "error.validation.invalid_format";
  public static final String CONCURRENT_CHANGE_DETECTED = "error.validation.concurrent_change_detected";
  public static final String NOT_FOUND = "error.not_found";
  public static final String INTERNAL = "error.internal";
  /** Followed by the HTTP status, e.g. error.http.405. */
  public static final String HTTP_PREFIX = "error.http.";
  /** Followed by the header name, e.g. error.missing.header.X-Request-Id. */
  public static final String MISSING_HEADER_PREFIX = "error.missing.header.";

  private ErrorCodes() {
  }
}
