package ee.ttja.mtr.application;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ee.ttja.mtr.testsupport.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class ApplicationServiceApplicationIT {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void health_whenDatabaseIsUp_thenReportsUp() throws Exception {
    mockMvc.perform(get("/actuator/health"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.status").value("UP"));
  }

  /** Shows libs/web's error handling is active: Spring's own 404 would have no error field. */
  @Test
  void unknownPath_whenRequested_thenReturnsErrorJson() throws Exception {
    mockMvc.perform(get("/unknown"))
      .andExpect(status().isNotFound())
      .andExpect(jsonPath("$.error").value("error.http.404"));
  }
}
