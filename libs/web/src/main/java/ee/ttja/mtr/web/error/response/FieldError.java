package ee.ttja.mtr.web.error.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * One invalid field of a request.
 *
 * @param field path of the field, e.g. applicant.name or items[0].code
 * @param error error code, e.g. NotBlank or error.validation.invalid_format
 * @param arguments values for the error message, e.g. a maximum length; left out when empty
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record FieldError(
  String field,
  String error,
  Map<String, Object> arguments
) {
}
