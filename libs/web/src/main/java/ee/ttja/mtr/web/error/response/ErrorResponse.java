package ee.ttja.mtr.web.error.response;

import java.time.Instant;

/**
 * Body of every error response.
 *
 * @param traceId trace id of the request, to find its logs
 * @param timestamp when the error happened
 * @param error error code, e.g. error.internal; see ee.ttja.mtr.web.error.ErrorCodes
 */
public record ErrorResponse(
  String traceId,
  Instant timestamp,
  String error
) {
}
