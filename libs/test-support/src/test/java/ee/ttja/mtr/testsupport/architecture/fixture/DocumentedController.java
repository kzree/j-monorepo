package ee.ttja.mtr.testsupport.architecture.fixture;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Follows the OpenAPI rules.
 */
public class DocumentedController {

  @Operation(summary = "Gets it")
  @GetMapping("/documented")
  public String get() {
    return "ok";
  }

  @Operation(summary = "Deletes it")
  @DeleteMapping("/documented")
  public void delete() {
    // Fixture only.
  }
}
