package io.github.oneofwolvesbilly.orcaconsumer;

import io.github.oneofwolvesbilly.orca.auth.api.EnableOrcaEmbeddedAuth;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ConsumerRuntimeFailureTest {
    @TestConfiguration(proxyBeanMethods=false)
    @EnableAutoConfiguration
    @EnableOrcaEmbeddedAuth
    static class Host {}

    private Exception failure(Class<?> config, Map<String,Object> overrides) {
        SpringApplication app=new SpringApplication(config);
        app.setWebApplicationType(WebApplicationType.SERVLET);
        // Negative cases must not inherit the positive MariaDB test credentials.
        var environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        app.setEnvironment(environment);
        var properties=new HashMap<String,Object>();
        properties.put("server.port", "0");
        properties.put("spring.main.banner-mode", "off");
        properties.put("spring.main.allow-bean-definition-overriding", "false");
        properties.put("spring.datasource.embedded-database-connection", "none");
        properties.put("spring.datasource.driver-class-name", "org.mariadb.jdbc.Driver");
        properties.put("logging.level.root", "OFF");
        properties.putAll(overrides);
        environment.getPropertySources().addFirst(new MapPropertySource("negative-fixture", properties));
        return assertThrows(Exception.class, () -> { try (var context=app.run()) {
            fail("Invalid configuration must not start the embedded host");
        }});
    }
    private void assertDatasourceFailure(Exception error) {
        boolean datasource = false;
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            String message = String.valueOf(cause.getMessage()).toLowerCase();
            datasource |= message.contains("datasource") || message.contains("jdbcurl")
                    || message.contains("jdbc url");
        }
        assertTrue(datasource, "Failure must identify the invalid datasource boundary");
    }
    @Test void missing_required_datasource_url_prevents_startup() {
        assertDatasourceFailure(failure(Host.class,Map.of()));
    }
    @Test void blank_malformed_and_literal_null_urls_prevent_startup() {
        for (String value : new String[]{"", " ", "not-a-jdbc-url", "null"})
            assertDatasourceFailure(failure(Host.class,Map.of("spring.datasource.url",value)));
    }
    @Test void null_datasource_provider_prevents_startup() {
        assertDatasourceFailure(failure(NullDatasource.class,Map.of()));
    }
    @Test void duplicate_datasource_definitions_prevent_startup() {
        Exception error=failure(DuplicateDatasource.class,Map.of());
        boolean duplicate=false;
        for (Throwable cause=error;cause!=null;cause=cause.getCause())
            duplicate |= cause.getClass().getSimpleName().equals("BeanDefinitionOverrideException");
        assertTrue(duplicate,"Failure must identify conflicting bean definitions");
    }
    @TestConfiguration(proxyBeanMethods=false)
    @Import(Host.class)
    static class NullDatasource { @Bean DataSource dataSource() { return null; } }
    @TestConfiguration(proxyBeanMethods=false)
    @Import({Host.class,First.class,Second.class})
    static class DuplicateDatasource {}
    @TestConfiguration(proxyBeanMethods=false)
    static class First { @Bean DataSource dataSource() { return null; } }
    @TestConfiguration(proxyBeanMethods=false)
    static class Second { @Bean DataSource dataSource() { return null; } }
}
