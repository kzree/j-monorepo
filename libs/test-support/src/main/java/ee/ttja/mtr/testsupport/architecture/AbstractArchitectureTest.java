package ee.ttja.mtr.testsupport.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.GeneralCodingRules.BE_ANNOTATED_WITH_AN_INJECTION_ANNOTATION;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Code rules every service follows. A service runs them with one class in its tests:
 *
 * <pre>
 * class ArchitectureTest extends AbstractArchitectureTest {
 *   ArchitectureTest() {
 *     super(RegisterServiceApplication.class);
 *   }
 * }
 * </pre>
 *
 * <p>The rules check the application class's package and below. Layers are packages named controller, service,
 * repository and scheduler; a service without one of them is fine.
 */
public abstract class AbstractArchitectureTest {

  private static final String TRANSACTIONAL = "org.springframework.transaction.annotation.Transactional";
  private static final String REQUEST_MAPPING = "org.springframework.web.bind.annotation.RequestMapping";
  private static final String TEST_NAME = "^[a-z][a-zA-Z0-9]+_when[A-Z][a-zA-Z0-9]+_then[A-Z][a-zA-Z0-9]+$";
  private static final String OPERATION = "io.swagger.v3.oas.annotations.Operation";
  private static final String MAPPING_PACKAGE = "org.springframework.web.bind.annotation.";
  private static final String JUNIT_PACKAGE = "org.junit.jupiter.";

  /** Test methods of every JUnit kind follow methodName_whenCondition_thenResult. */
  static final ArchRule TEST_METHODS_ARE_NAMED = methods()
    .that().areAnnotatedWith(JUNIT_PACKAGE + "api.Test")
    .or().areAnnotatedWith(JUNIT_PACKAGE + "params.ParameterizedTest")
    .or().areAnnotatedWith(JUNIT_PACKAGE + "api.RepeatedTest")
    .or().areAnnotatedWith(JUNIT_PACKAGE + "api.TestFactory")
    .or().areAnnotatedWith(JUNIT_PACKAGE + "api.TestTemplate")
    .should().haveNameMatching(TEST_NAME)
    .allowEmptyShould(true)
    .because("test names follow methodName_whenCondition_thenResult");

  /** Every endpoint is described in the OpenAPI docs. */
  static final ArchRule ENDPOINTS_HAVE_OPERATION = methods()
    .that().areAnnotatedWith(MAPPING_PACKAGE + "GetMapping")
    .or().areAnnotatedWith(MAPPING_PACKAGE + "PostMapping")
    .or().areAnnotatedWith(MAPPING_PACKAGE + "PutMapping")
    .or().areAnnotatedWith(MAPPING_PACKAGE + "PatchMapping")
    .or().areAnnotatedWith(MAPPING_PACKAGE + "DeleteMapping")
    .should().beAnnotatedWith(OPERATION)
    .allowEmptyShould(true)
    .because("every endpoint is described in the OpenAPI docs");

  /** The summary is the endpoint's one-line title in Swagger UI. */
  static final ArchRule OPERATIONS_HAVE_SUMMARY = methods()
    .that().areAnnotatedWith(OPERATION)
    .should(haveOperationSummary())
    .allowEmptyShould(true);

  /** JUnit creates an instance per test method; importing the classes once per package keeps that cheap. */
  private static final Map<String, JavaClasses> IMPORTED = new ConcurrentHashMap<>();

  private final Class<?> applicationClass;
  private final String basePackage;

  protected AbstractArchitectureTest(final Class<?> applicationClass) {
    this.applicationClass = applicationClass;
    this.basePackage = applicationClass.getPackageName();
  }

  /** Guards every other rule: they all pass when they find nothing to check. */
  @Test
  void classes_whenImported_thenIncludeApplicationClass() {
    assertThat(mainClasses().contain(applicationClass))
      .as("%s must be a main (not test) class, so the rules check its package %s", applicationClass.getName(), basePackage)
      .isTrue();
  }

  @Test
  void layers_whenAccessingOtherLayers_thenOnlyAllowedDirectionsAreUsed() {
    layeredArchitecture().consideringOnlyDependenciesInLayers()
      .withOptionalLayers(true)
      .layer("Controller").definedBy("..controller..")
      .layer("Service").definedBy("..service..")
      .layer("Repository").definedBy("..repository..")
      .layer("Scheduler").definedBy("..scheduler..")
      .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
      .whereLayer("Scheduler").mayNotBeAccessedByAnyLayer()
      .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service")
      .check(mainClasses());
  }

  @Test
  void standardStreams_whenUsedInCode_thenFail() {
    NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS.allowEmptyShould(true)
      .because("logs must go through the logger to get trace ids and the ECS format")
      .check(mainClasses());
  }

  @Test
  void genericExceptions_whenThrownInCode_thenFail() {
    NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS.allowEmptyShould(true).check(mainClasses());
  }

  @Test
  void javaUtilLogging_whenUsedInCode_thenFail() {
    NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING.allowEmptyShould(true).check(mainClasses());
  }

  @Test
  void fieldInjection_whenUsedInCode_thenFail() {
    noFields().should(BE_ANNOTATED_WITH_AN_INJECTION_ANNOTATION)
      .allowEmptyShould(true)
      .because("constructor injection makes dependencies explicit and classes testable without Spring")
      .check(mainClasses());
  }

  @Test
  void transactional_whenOnMethod_thenMethodIsPublic() {
    methods().that().areAnnotatedWith(TRANSACTIONAL)
      .should().bePublic()
      .allowEmptyShould(true)
      .because("@Transactional has no effect on non-public methods")
      .check(mainClasses());
  }

  @Test
  void requestMapping_whenOnMethod_thenFail() {
    methods().should().notBeAnnotatedWith(REQUEST_MAPPING)
      .allowEmptyShould(true)
      .because("@GetMapping, @PostMapping etc. show the HTTP method at a glance")
      .check(mainClasses());
  }

  @Test
  void testMethods_whenNamed_thenFollowMethodWhenThenConvention() {
    TEST_METHODS_ARE_NAMED.check(testClasses());
  }

  @Test
  void endpoints_whenMapped_thenHaveOperation() {
    ENDPOINTS_HAVE_OPERATION.check(mainClasses());
  }

  @Test
  void operations_whenDeclared_thenHaveSummary() {
    OPERATIONS_HAVE_SUMMARY.check(mainClasses());
  }

  private static ArchCondition<JavaMethod> haveOperationSummary() {
    return new ArchCondition<>("have @Operation with a summary") {
      @Override
      public void check(final JavaMethod method, final ConditionEvents events) {
        Object summary = method.getAnnotationOfType(OPERATION).get("summary").orElse("");
        boolean hasSummary = !summary.toString().isBlank();
        events.add(new SimpleConditionEvent(method, hasSummary, method.getFullName() + " has no @Operation summary"));
      }
    };
  }

  private JavaClasses mainClasses() {
    return IMPORTED.computeIfAbsent(basePackage + ":main", key -> importClasses(new ImportOption.DoNotIncludeTests()));
  }

  private JavaClasses testClasses() {
    return IMPORTED.computeIfAbsent(basePackage + ":test", key -> importClasses(new ImportOption.OnlyIncludeTests()));
  }

  private JavaClasses importClasses(final ImportOption option) {
    return new ClassFileImporter().withImportOption(option).importPackages(basePackage);
  }
}
