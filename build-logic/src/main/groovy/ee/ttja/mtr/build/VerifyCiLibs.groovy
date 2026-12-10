package ee.ttja.mtr.build

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Checks the CI setup of every service and lib:
 * <ul>
 *   <li>.gitlab-ci.yml has its trigger (ci/trigger-service.yml or ci/trigger-lib.yml), and the trigger's lib_paths list
 *   every lib the project uses. CI only reruns a project when a listed lib changes, so a missing entry would silently
 *   skip its tests.</li>
 *   <li>The project has its own .gitlab-ci.yml including ci/service.yml or ci/lib.yml with its name, and a service with
 *   database/changelog.xml also includes ci/service-database.yml.</li>
 * </ul>
 */
abstract class VerifyCiLibs extends DefaultTask {

  private static final Map<String, String> TRIGGER_FOLDERS = ['ci/trigger-service.yml': 'services', 'ci/trigger-lib.yml': 'libs']
  private static final Map<String, String> CHILD_FOLDERS = ['ci/service.yml': 'services', 'ci/lib.yml': 'libs']
  private static final Map<String, String> DATABASE_FOLDERS = ['ci/service-database.yml': 'services']

  @InputFile
  @PathSensitive(PathSensitivity.RELATIVE)
  abstract RegularFileProperty getCiFile()

  /** Project folder, e.g. services/register, to the names of the libs it uses, also through other libs. */
  @Input
  abstract MapProperty<String, List<String>> getExpectedLibs()

  @TaskAction
  void verify() {
    File rootDir = ciFile.get().asFile.parentFile
    Map<String, List<String>> declared = parseIncludes(ciFile.get().asFile.text, TRIGGER_FOLDERS)
    Map<String, List<String>> expected = expectedLibs.get()
    List<String> errors = []

    expected.each { folder, libs ->
      def service = folder.startsWith('services/')
      def name = folder.split('/')[1]
      if (!declared.containsKey(folder)) {
        errors << "${folder}: no include of ${service ? 'ci/trigger-service.yml' : 'ci/trigger-lib.yml'} with name: ${name}"
      } else {
        (libs - declared[folder]).each { errors << "${folder}: uses libs/${it} but lib_paths misses 'libs/${it}/**/*'" }
        (declared[folder] - libs).each { errors << "${folder}: lib_paths lists libs/${it}, which it does not use" }
      }
      errors.addAll(childPipelineErrors(rootDir, folder, name, service))
    }
    (declared.keySet() - expected.keySet()).each { errors << "${it}: triggered in .gitlab-ci.yml but there is no such Gradle project" }

    if (errors) {
      throw new GradleException("The CI setup is out of sync with the Gradle projects:\n  - ${errors.join('\n  - ')}")
    }
    logger.lifecycle("CI pipelines match the Gradle projects: ${expected.keySet().sort().join(', ')}")
  }

  protected static List<String> childPipelineErrors(File rootDir, String folder, String name, boolean service) {
    def childFile = new File(rootDir, "${folder}/.gitlab-ci.yml")
    def template = service ? 'ci/service.yml' : 'ci/lib.yml'
    if (!childFile.isFile()) {
      return ["${folder}: no ${folder}/.gitlab-ci.yml (include ${template} with name: ${name})".toString()]
    }
    List<String> errors = []
    def childText = childFile.text
    if (!parseIncludes(childText, CHILD_FOLDERS).containsKey(folder)) {
      errors << "${folder}/.gitlab-ci.yml: no include of ${template} with name: ${name}".toString()
    }
    def hasChangelog = new File(rootDir, "${folder}/database/changelog.xml").isFile()
    if (service && hasChangelog && !parseIncludes(childText, DATABASE_FOLDERS).containsKey(folder)) {
      errors << "${folder}/.gitlab-ci.yml: has database/changelog.xml but no include of ci/service-database.yml".toString()
    }
    return errors
  }

  /** Reads `- local:` includes of the given templates: their name input and the libs in their lib_paths. */
  protected static Map<String, List<String>> parseIncludes(String ciYaml, Map<String, String> templateFolders) {
    // Drops comment lines and trailing comments (a # after whitespace), e.g. - local: 'ci/service.yml'  # or ci/lib.yml
    def withoutComments = ciYaml.readLines()
      .findAll { !it.trim().startsWith('#') }
      .collect { it.replaceAll(/\s+#.*$/, '') }
      .join('\n')
    Map<String, List<String>> result = [:]
    withoutComments.split(/(?m)^\s*- local:\s*/).drop(1).each { block ->
      def template = block.readLines().first().trim().replaceAll(/['"]/, '')
      def folder = templateFolders[template]
      def name = (block =~ /(?m)^\s*name:\s*['"]?([\w-]+)/)
      if (folder && name.find()) {
        def libs = (block =~ /libs\/([A-Za-z0-9][\w-]*)\//).collect { it[1] }.unique().sort()
        result["${folder}/${name.group(1)}".toString()] = libs
      }
    }
    return result
  }
}
