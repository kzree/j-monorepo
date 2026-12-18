package ee.ttja.mtr.web.logging;

import static org.assertj.core.api.Assertions.assertThat;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;

@SpringBootTest(
  classes = TracePropagationIT.TestApplication.class,
  webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
  properties = {
    "logging.level.org.springframework.web.filter.CommonsRequestLoggingFilter=DEBUG",
    // As in the services: no span export. Must not stop the caller's traceparent from being used.
    "management.tracing.export.otlp.enabled=false"})
@ExtendWith(OutputCaptureExtension.class)
class TracePropagationIT {

  private static final String TRACE_ID = "4bf92f3577b34da6a3ce929d0e0e4736";
  private static final String PARENT_SPAN_ID = "00f067aa0ba902b7";

  @LocalServerPort
  private int port;

  @Test
  void request_whenTraceparentIsSent_thenLogsCallersTraceId(CapturedOutput output) {
    RestClient.create().get()
      .uri("http://localhost:" + port + "/ping?source=test")
      .header("traceparent", "00-" + TRACE_ID + "-" + PARENT_SPAN_ID + "-01")
      .retrieve()
      .toBodilessEntity();

    assertThat(output.getAll())
      .containsPattern(TRACE_ID + ".*Handling ping")
      .containsPattern(TRACE_ID + ".*GET /ping\\?source=test");
  }

  @Test
  void unknownPath_whenTraceparentIsSent_thenErrorBodyHasCallersTraceId() {
    assertThat(errorBody("/missing")).contains("\"traceId\":\"" + TRACE_ID + "\"", "\"error\":\"error.http.404\"");
  }

  @Test
  void unexpectedError_whenTraceparentIsSent_thenErrorBodyHasCallersTraceId() {
    assertThat(errorBody("/fail")).contains("\"traceId\":\"" + TRACE_ID + "\"", "\"error\":\"error.internal\"");
  }

  @Test
  void unknownPath_whenTraceparentIsSent_thenLogsCallersTraceId(CapturedOutput output) {
    RestClient.create().get()
      .uri("http://localhost:" + port + "/missing")
      .header("traceparent", "00-" + TRACE_ID + "-" + PARENT_SPAN_ID + "-01")
      .exchange((request, response) -> response.getStatusCode());

    assertThat(output.getAll()).containsPattern(TRACE_ID + ".*Before request \\[GET /missing");
  }

  private String errorBody(final String path) {
    return RestClient.create().get()
      .uri("http://localhost:" + port + path)
      .header("traceparent", "00-" + TRACE_ID + "-" + PARENT_SPAN_ID + "-01")
      .exchange((request, response) -> new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8));
  }

  @SpringBootApplication
  static class TestApplication {

    @Slf4j
    @RestController
    static class PingController {

      @GetMapping("/ping")
      String ping() {
        log.info("Handling ping");
        return "pong";
      }

      @GetMapping("/fail")
      String fail() {
        throw new IllegalStateException("boom");
      }
    }
  }
}
