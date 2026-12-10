package ee.ttja.mtr.web.openapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.swagger.v3.oas.annotations.Operation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The docs a service serves once springdoc.api-docs.enabled and springdoc.swagger-ui.enabled are true.
 */
@SpringBootTest(
  classes = OpenApiIT.TestApplication.class,
  properties = {
    "spring.application.name=register",
    "springdoc.api-docs.enabled=true",
    "springdoc.swagger-ui.enabled=true"})
@AutoConfigureMockMvc
class OpenApiIT {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void apiDocs_whenEnabled_thenDescribeServiceAndEndpoints() throws Exception {
    mockMvc.perform(get("/v3/api-docs"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.info.title").value("register"))
      .andExpect(jsonPath("$.paths['/ping'].get.summary").value("Answers pong"));
  }

  @Test
  void swaggerUi_whenEnabled_thenIsServed() throws Exception {
    mockMvc.perform(get("/swagger-ui/index.html"))
      .andExpect(status().isOk());
  }

  @SpringBootApplication
  static class TestApplication {

    @RestController
    static class PingController {

      @Operation(summary = "Answers pong")
      @GetMapping("/ping")
      String ping() {
        return "pong";
      }
    }
  }
}
