package ee.ttja.mtr.web.logging;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.filter.CommonsRequestLoggingFilter;

/**
 * Logs each request's method, path and query string, with the request's trace id. It logs at DEBUG, so it is off
 * until logging.level.org.springframework.web.filter.CommonsRequestLoggingFilter (LOGGING_LEVEL_REQUEST) is DEBUG.
 * Headers, payload and client info are left out: they can hold tokens and personal data. The query string is logged
 * (as in nba) and can hold personal data too, e.g. a personal code, so turn DEBUG on only while debugging.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(CommonsRequestLoggingFilter.class)
public class RequestLoggingAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean
  CommonsRequestLoggingFilter requestLoggingFilter() {
    CommonsRequestLoggingFilter filter = new CommonsRequestLoggingFilter();
    filter.setIncludeQueryString(true);
    filter.setIncludeClientInfo(false);
    filter.setIncludeHeaders(false);
    filter.setIncludePayload(false);
    return filter;
  }
}
