package ee.ttja.mtr.archfixture;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

/**
 * Test methods for the naming rule. Abstract, so JUnit does not run them; outside ee.ttja.mtr.testsupport, so the
 * library's own ArchitectureTest does not check them.
 */
public abstract class TestNamingFixture {

  @Test
  void good_whenNamed_thenPasses() {
    // Fixture only.
  }

  @ParameterizedTest
  @ValueSource(ints = 1)
  void badParameterized(final int value) {
    // Fixture only.
  }

  @RepeatedTest(2)
  void badRepeated() {
    // Fixture only.
  }

  @TestFactory
  Stream<DynamicTest> badFactory() {
    return Stream.empty();
  }
}
