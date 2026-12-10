package ee.ttja.mtr.web.error;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;

/**
 * Requests through Spring MVC to a test controller that fails in every way the handlers cover.
 */
class ExceptionHandlersTest {

  private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new FailingController())
    .setControllerAdvice(new GlobalExceptionHandler(), new PersistenceExceptionHandler())
    .build();

  @Test
  void validation_whenFieldIsBlank_thenReturns422WithFieldError() throws Exception {
    postBody("{\"name\": \"\", \"code\": \"x\"}")
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.error").value(ErrorCodes.VALIDATION_FAILED))
      .andExpect(jsonPath("$.errors[0].field").value("name"))
      .andExpect(jsonPath("$.errors[0].error").value("NotBlank"))
      .andExpect(jsonPath("$.errors[0].arguments").doesNotExist())
      .andExpect(jsonPath("$.traceId").value(ErrorResponses.NO_TRACE))
      .andExpect(jsonPath("$.timestamp", notNullValue()));
  }

  @Test
  void validation_whenMessageIsErrorCode_thenUsesItAsCode() throws Exception {
    postBody("{\"name\": \"ok\", \"code\": \"\"}")
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.errors[0].field").value("code"))
      .andExpect(jsonPath("$.errors[0].error").value("error.test.code_required"));
  }

  @Test
  void unreadableBody_whenBodyIsMissing_thenReturnsRequired() throws Exception {
    mockMvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON))
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.error").value(ErrorCodes.REQUIRED))
      .andExpect(jsonPath("$.errors").isEmpty());
  }

  @Test
  void unreadableBody_whenJsonIsBroken_thenReturnsInvalidFormatWithoutField() throws Exception {
    postBody("{")
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.error").value(ErrorCodes.INVALID_FORMAT))
      .andExpect(jsonPath("$.errors").isEmpty());
  }

  @Test
  void unreadableBody_whenFieldHasWrongType_thenNamesField() throws Exception {
    postBody("{\"name\": \"ok\", \"code\": \"x\", \"count\": \"many\"}")
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.error").value(ErrorCodes.VALIDATION_FAILED))
      .andExpect(jsonPath("$.errors[0].field").value("count"))
      .andExpect(jsonPath("$.errors[0].error").value(ErrorCodes.INVALID_FORMAT));
  }

  @Test
  void unreadableBody_whenNestedListFieldHasWrongType_thenNamesPath() throws Exception {
    postBody("{\"name\": \"ok\", \"code\": \"x\", \"items\": [{\"amount\": \"lots\"}]}")
      .andExpect(jsonPath("$.errors[0].field").value("items[0].amount"));
  }

  @Test
  void typeMismatch_whenPathVariableIsNotNumber_thenReturns422() throws Exception {
    mockMvc.perform(get("/numbers/abc"))
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.errors[0].field").value("id"))
      .andExpect(jsonPath("$.errors[0].error").value(ErrorCodes.INVALID_FORMAT));
  }

  @Test
  void badRequest_whenRequiredParameterIsMissing_thenReturns400() throws Exception {
    expectError(get("/minimum"), HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_FAILED);
  }

  @Test
  void methodValidation_whenParameterBreaksConstraint_thenReturns422NamingParameter() throws Exception {
    mockMvc.perform(get("/minimum").param("value", "0"))
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.error").value(ErrorCodes.VALIDATION_FAILED))
      .andExpect(jsonPath("$.errors[0].field").value("value"))
      .andExpect(jsonPath("$.errors[0].error").value("Min"));
  }

  @Test
  void methodValidation_whenListElementBreaksConstraint_thenNamesElement() throws Exception {
    mockMvc.perform(get("/minimums").param("values", "1", "0"))
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.errors[0].field").value("values[1]"));
  }

  @Test
  void methodValidation_whenBodyIsInvalidNextToConstrainedParameter_thenReturnsFieldErrorsLikePlainBody() throws Exception {
    mockMvc.perform(post("/body-with-param").param("value", "1").contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\": \"\", \"code\": \"\"}"))
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.error").value(ErrorCodes.VALIDATION_FAILED))
      .andExpect(jsonPath("$.errors[?(@.field == 'name')].error").value("NotBlank"))
      .andExpect(jsonPath("$.errors[?(@.field == 'code')].error").value("error.test.code_required"));
  }

  @Test
  void methodValidation_whenBodyBreaksClassConstraintNextToConstrainedParameter_thenNamesBodyParameter() throws Exception {
    mockMvc.perform(post("/range-with-param").param("value", "1").contentType(MediaType.APPLICATION_JSON)
        .content("{\"from\": 5, \"to\": 1}"))
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.errors[0].field").value("range"))
      .andExpect(jsonPath("$.errors[0].error").value("error.test.range_reversed"));
  }

  @Test
  void validation_whenClassConstraintMessageIsErrorCode_thenUsesItAsCode() throws Exception {
    mockMvc.perform(post("/range").contentType(MediaType.APPLICATION_JSON).content("{\"from\": 5, \"to\": 1}"))
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.error").value("error.test.range_reversed"))
      .andExpect(jsonPath("$.errors").isEmpty());
  }

  @Test
  void missingHeader_whenHeaderIsAbsent_thenNamesHeader() throws Exception {
    expectError(get("/header"), HttpStatus.BAD_REQUEST, ErrorCodes.MISSING_HEADER_PREFIX + "X-Test");
  }

  @Test
  void businessValidation_whenThrown_thenReturns400WithItsCode() throws Exception {
    expectError(get("/business-validation"), HttpStatus.BAD_REQUEST, "error.test.rule_broken");
  }

  @Test
  void businessConflict_whenThrown_thenReturns409WithItsCode() throws Exception {
    expectError(get("/business-conflict"), HttpStatus.CONFLICT, "error.test.already_exists");
  }

  @Test
  void springError_whenPathIsUnknown_thenKeeps404() throws Exception {
    expectError(get("/unknown"), HttpStatus.NOT_FOUND, ErrorCodes.HTTP_PREFIX + "404");
  }

  @Test
  void springError_whenMethodIsNotAllowed_thenKeeps405AndAllowHeader() throws Exception {
    expectError(post("/numbers/1"), HttpStatus.METHOD_NOT_ALLOWED, ErrorCodes.HTTP_PREFIX + "405");
    mockMvc.perform(post("/numbers/1")).andExpect(header().string(HttpHeaders.ALLOW, "GET"));
  }

  @Test
  void springError_whenServerErrorStatusIsThrown_thenKeepsStatus() throws Exception {
    expectError(get("/unavailable"), HttpStatus.SERVICE_UNAVAILABLE, ErrorCodes.HTTP_PREFIX + "503");
  }

  @Test
  void unexpected_whenAnyOtherExceptionIsThrown_thenReturns500() throws Exception {
    expectError(get("/unexpected"), HttpStatus.INTERNAL_SERVER_ERROR, ErrorCodes.INTERNAL);
  }

  @Test
  void persistence_whenEntityIsNotFound_thenReturns404() throws Exception {
    expectError(get("/entity-not-found"), HttpStatus.NOT_FOUND, ErrorCodes.NOT_FOUND);
  }

  @Test
  void persistence_whenRepositoryReportsMissingRow_thenReturns404() throws Exception {
    expectError(get("/repository-not-found"), HttpStatus.NOT_FOUND, ErrorCodes.NOT_FOUND);
  }

  @Test
  void persistence_whenRowChangedConcurrently_thenReturns409() throws Exception {
    expectError(get("/concurrent-change"), HttpStatus.CONFLICT, ErrorCodes.CONCURRENT_CHANGE_DETECTED);
  }

  private ResultActions postBody(final String json) throws Exception {
    return mockMvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON).content(json));
  }

  private void expectError(
    final org.springframework.test.web.servlet.RequestBuilder request,
    final HttpStatus expectedStatus,
    final String expectedCode
  ) throws Exception {
    mockMvc.perform(request)
      .andExpect(status().is(expectedStatus.value()))
      .andExpect(jsonPath("$.error").value(expectedCode))
      .andExpect(jsonPath("$.traceId").value(ErrorResponses.NO_TRACE));
  }

  record Item(Integer amount) {
  }

  @Target(ElementType.TYPE)
  @Retention(RetentionPolicy.RUNTIME)
  @Constraint(validatedBy = OrderedRangeValidator.class)
  @interface OrderedRange {
    String message() default "error.test.range_reversed";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
  }

  public static class OrderedRangeValidator implements ConstraintValidator<OrderedRange, Range> {
    @Override
    public boolean isValid(final Range range, final ConstraintValidatorContext context) {
      return range.from() <= range.to();
    }
  }

  @OrderedRange
  record Range(int from, int to) {
  }

  record Body(@NotBlank String name, @NotBlank(message = "error.test.code_required") String code, Integer count, List<Item> items) {
  }

  @RestController
  static class FailingController {

    @PostMapping("/body")
    String body(@Valid @RequestBody final Body body) {
      return "ok";
    }

    @GetMapping("/numbers/{id}")
    String number(@PathVariable final Long id) {
      return "ok";
    }

    @GetMapping("/minimum")
    String minimum(@RequestParam @Min(1) final Integer value) {
      return "ok";
    }

    @GetMapping("/minimums")
    String minimums(@RequestParam final List<@Min(1) Integer> values) {
      return "ok";
    }

    @PostMapping("/body-with-param")
    String bodyWithParam(@Valid @RequestBody final Body body, @RequestParam @Min(1) final Integer value) {
      return "ok";
    }

    @PostMapping("/range")
    String range(@Valid @RequestBody final Range range) {
      return "ok";
    }

    @PostMapping("/range-with-param")
    String rangeWithParam(@Valid @RequestBody final Range range, @RequestParam @Min(1) final Integer value) {
      return "ok";
    }

    @GetMapping("/header")
    String header(@RequestHeader("X-Test") final String value) {
      return "ok";
    }

    @GetMapping("/business-validation")
    String businessValidation() {
      throw new BusinessValidationException("error.test.rule_broken");
    }

    @GetMapping("/business-conflict")
    String businessConflict() {
      throw new BusinessConflictException("error.test.already_exists", new IllegalStateException("duplicate"));
    }

    @GetMapping("/unavailable")
    String unavailable() {
      throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @GetMapping("/unexpected")
    String unexpected() {
      throw new IllegalStateException("boom");
    }

    @GetMapping("/entity-not-found")
    String entityNotFound() {
      throw new EntityNotFoundException("Permit 1");
    }

    @GetMapping("/repository-not-found")
    String repositoryNotFound() {
      throw new JpaObjectRetrievalFailureException(new EntityNotFoundException("Permit 1"));
    }

    @GetMapping("/concurrent-change")
    String concurrentChange() {
      throw new ObjectOptimisticLockingFailureException(Object.class, 1L);
    }
  }
}
