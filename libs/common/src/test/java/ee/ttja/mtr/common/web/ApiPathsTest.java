package ee.ttja.mtr.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ApiPathsTest {

  @Test
  void privateV1_whenGivenResource_thenPrefixesIt() {
    assertThat(ApiPaths.privateV1("permits")).isEqualTo("/private/api/v1/permits");
  }

  @Test
  void publicV1_whenResourceStartsWithSlash_thenIgnoresSlash() {
    assertThat(ApiPaths.publicV1("/permits")).isEqualTo("/public/api/v1/permits");
  }
}
