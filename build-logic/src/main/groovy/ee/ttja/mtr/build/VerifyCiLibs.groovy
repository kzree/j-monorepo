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
 * Checks that .gitlab-ci.yml includes ci/service.yml or ci/lib.yml for every service and lib, and that its lib_paths
 * list every lib the project uses. CI only reruns a project when a listed lib changes, so a missing entry would
 * silently skip its tests.
 */
abstract class VerifyCiLibs extends DefaultTask {

  private static final Map<String, String> TEMPLATE_FOLDERS = ['ci/service.yml': 'services', 'ci/lib.yml': 'libs']

  @InputFile
  @PathSensitive(PathSensitivity.RELATIVE)
  abstract RegularFileProperty getCiFile()

  /** Project folder, e.g. services/permits, to the names of the libs it uses, also through other libs. */
  @Input
  abstract MapProperty<String, List<String>> getExpectedLibs()

  @TaskAction
  void verify() {
    Map<String, List<String>> declared = parseIncludes(ciFile.get().asFile.text)
    Map<String, List<String>> expected = expectedLibs.get()
    List<String> errors = []

    expected.each { folder, libs ->
      if (!declared.containsKey(folder)) {
        def template = folder.startsWith('services/') ? 'ci/service.yml' : 'ci/lib.yml'
        errors << "${folder}: no include of ${template} with name: ${folder.split('/')[1]}"
        return
      }
      (libs - declared[folder]).each { errors << "${folder}: uses libs/${it} but lib_paths misses 'libs/${it}/**/*'" }
      (declared[folder] - libs).each { errors << "${folder}: lib_paths lists libs/${it}, which it does not use" }
    }
    (declared.keySet() - expected.keySet()).each { errors << "${it}: included in .gitlab-ci.yml but there is no such Gradle project" }

    if (errors) {
      throw new GradleException(".gitlab-ci.yml is out of sync with the Gradle projects:\n  - ${errors.join('\n  - ')}")
    }
    logger.lifecycle("CI includes match the Gradle projects: ${expected.keySet().sort().join(', ')}")
  }

  /** Reads `- local: ci/service.yml` / `ci/lib.yml` includes: their name input and the libs in their lib_paths. */
  private static Map<String, List<String>> parseIncludes(String ciYaml) {
    // Drops comment lines and trailing comments (a # after whitespace), e.g. - local: 'ci/service.yml'  # or ci/lib.yml
    def withoutComments = ciYaml.readLines()
      .findAll { !it.trim().startsWith('#') }
      .collect { it.replaceAll(/\s+#.*$/, '') }
      .join('\n')
    Map<String, List<String>> result = [:]
    withoutComments.split(/(?m)^\s*- local:\s*/).drop(1).each { block ->
      def template = block.readLines().first().trim().replaceAll(/['"]/, '')
      def folder = TEMPLATE_FOLDERS[template]
      def name = (block =~ /(?m)^\s*name:\s*['"]?([\w-]+)/)
      if (folder && name.find()) {
        def libs = (block =~ /libs\/([A-Za-z0-9][\w-]*)\//).collect { it[1] }.unique().sort()
        result["${folder}/${name.group(1)}".toString()] = libs
      }
    }
    return result
  }
}
