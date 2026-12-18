package ee.ttja.mtr.web.error.response;

import java.time.Instant;
import java.util.List;

/**
 * Body of a 422 response: the request was understood but its content is invalid.
 *
 * @param traceId trace id of the request, to find its logs
 * @param timestamp when the error happened
 * @param error error code, usually error.validation.failed
 * @param errors one entry per invalid field
 */
public record ValidationErrorResponse(
  String traceId,
  Instant timestamp,
  String error,
  List<FieldError> errors
) {
}
