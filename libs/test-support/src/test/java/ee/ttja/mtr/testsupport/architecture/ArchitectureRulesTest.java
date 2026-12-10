package ee.ttja.mtr.testsupport.architecture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import ee.ttja.mtr.archfixture.TestNamingFixture;
import org.junit.jupiter.api.Test;

/**
 * Rules of AbstractArchitectureTest on code that breaks them.
 */
class ArchitectureRulesTest {

  @Test
  void testMethodsAreNamed_whenAnyJunitKindIsMisnamed_thenNamesEach() {
    assertThatThrownBy(() -> AbstractArchitectureTest.TEST_METHODS_ARE_NAMED.check(
      new ClassFileImporter().importClasses(TestNamingFixture.class)))
      .hasMessageContaining("badParameterized(int)")
      .hasMessageContaining("badRepeated()")
      .hasMessageContaining("badFactory()")
      .hasMessageNotContaining("good_whenNamed_thenPasses");
  }

  @Test
  void importGuard_whenApplicationClassIsNotMainCode_thenFails() {
    AbstractArchitectureTest misconfigured = new AbstractArchitectureTest(TestNamingFixture.class) {
    };

    assertThatThrownBy(misconfigured::classes_whenImported_thenIncludeApplicationClass)
      .hasMessageContaining("TestNamingFixture must be a main (not test) class");
  }
}
