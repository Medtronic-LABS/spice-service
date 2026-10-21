package com.mdtlabs.coreplatform.cqlservice.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.io.ClassPathResource;

/**
 * <p>
 * Guards the explicit {@code spring.jpa.open-in-view} setting of application.yml: it must default to {@code false}
 * and stay overridable through the {@code JPA_OPEN_IN_VIEW} environment variable.
 * </p>
 */
class JpaOpenInViewConfigTest {

    private static final String APPLICATION_YML = "application.yml";
    private static final String OPEN_IN_VIEW = "spring.jpa.open-in-view";
    private static final String OPEN_IN_VIEW_ENV = "JPA_OPEN_IN_VIEW";

    @Test
    void openInViewDefaultsToFalse() {
        assertEquals("false", resolve(Map.of()));
    }

    @Test
    void openInViewCanBeOverriddenByEnvironmentVariable() {
        assertEquals("true", resolve(Map.of(OPEN_IN_VIEW_ENV, "true")));
    }

    private String resolve(Map<String, Object> environment) {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource(APPLICATION_YML));
        MutablePropertySources sources = new MutablePropertySources();
        sources.addFirst(new MapPropertySource("environment", environment));
        sources.addLast(new PropertiesPropertySource("application", yaml.getObject()));
        return new PropertySourcesPropertyResolver(sources).getProperty(OPEN_IN_VIEW);
    }
}
