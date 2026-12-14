package ee.ttja.mtr.testsupport.architecture;

import ee.ttja.mtr.testsupport.PostgresTestcontainer;

/**
 * Runs the shared rules on this library itself.
 */
class LibraryArchitectureTest extends AbstractArchitectureTest {

  LibraryArchitectureTest() {
    super(PostgresTestcontainer.class);
  }
}
