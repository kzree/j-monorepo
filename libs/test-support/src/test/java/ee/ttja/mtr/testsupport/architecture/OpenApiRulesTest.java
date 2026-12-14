package ee.ttja.mtr.testsupport.architecture;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import ee.ttja.mtr.testsupport.architecture.fixture.DocumentedController;
import ee.ttja.mtr.testsupport.architecture.fixture.UndocumentedController;
import org.junit.jupiter.api.Test;

/**
 * The OpenAPI rules on controllers that follow and break them; this library has no controllers of its own.
 */
class OpenApiRulesTest {

  private final JavaClasses documented = new ClassFileImporter().importClasses(DocumentedController.class);
  private final JavaClasses undocumented = new ClassFileImporter().importClasses(UndocumentedController.class);

  @Test
  void endpointsHaveOperation_whenAllAreDocumented_thenPasses() {
    assertThatCode(() -> AbstractArchitectureTest.ENDPOINTS_HAVE_OPERATION.check(documented)).doesNotThrowAnyException();
  }

  @Test
  void endpointsHaveOperation_whenOperationIsMissing_thenNamesMethod() {
    assertThatThrownBy(() -> AbstractArchitectureTest.ENDPOINTS_HAVE_OPERATION.check(undocumented))
      .hasMessageContaining("UndocumentedController.create()")
      .hasMessageNotContaining("UndocumentedController.update()");
  }

  @Test
  void operationsHaveSummary_whenAllHaveOne_thenPasses() {
    assertThatCode(() -> AbstractArchitectureTest.OPERATIONS_HAVE_SUMMARY.check(documented)).doesNotThrowAnyException();
  }

  @Test
  void operationsHaveSummary_whenSummaryIsMissing_thenNamesMethod() {
    assertThatThrownBy(() -> AbstractArchitectureTest.OPERATIONS_HAVE_SUMMARY.check(undocumented))
      .hasMessageContaining("UndocumentedController.update() has no @Operation summary");
  }
}
