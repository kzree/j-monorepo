package ee.ttja.mtr.testsupport.architecture.fixture;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

/**
 * Breaks the OpenAPI rules: one endpoint has no @Operation, the other has no summary.
 */
public class UndocumentedController {

  @PostMapping("/undocumented")
  public String create() {
    return "ok";
  }

  @Operation(description = "No summary")
  @PutMapping("/undocumented")
  public String update() {
    return "ok";
  }
}
