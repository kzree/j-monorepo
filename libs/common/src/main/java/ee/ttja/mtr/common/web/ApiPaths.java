package ee.ttja.mtr.common.web;

/**
 * URL prefixes shared by TARVIK services.
 */
public final class ApiPaths {

  public static final String PRIVATE_API_V1 = "/private/api/v1";
  public static final String PUBLIC_API_V1 = "/public/api/v1";

  private ApiPaths() {
  }

  /**
   * Builds a versioned private API path for a resource, e.g. {@code privateV1("permits")} is {@code /private/api/v1/permits}.
   */
  public static String privateV1(String resource) {
    return PRIVATE_API_V1 + "/" + stripLeadingSlash(resource);
  }

  /**
   * Builds a versioned public API path for a resource, e.g. {@code publicV1("permits")} is {@code /public/api/v1/permits}.
   */
  public static String publicV1(String resource) {
    return PUBLIC_API_V1 + "/" + stripLeadingSlash(resource);
  }

  private static String stripLeadingSlash(String resource) {
    return resource.startsWith("/") ? resource.substring(1) : resource;
  }
}
