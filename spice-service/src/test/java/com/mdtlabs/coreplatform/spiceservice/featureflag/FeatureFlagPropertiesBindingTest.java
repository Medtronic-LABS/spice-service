package com.mdtlabs.coreplatform.spiceservice.featureflag;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.mock.env.MockPropertySource;

/**
 * Binds {@code app.features} written exactly as in application.yml, so the comma-separated env value is
 * known to bind.
 */
class FeatureFlagPropertiesBindingTest {

    private static final String YAML = """
            app:
               features:
                 enabled: ${APP_FEATURES:}
            """;

    @Test
    void defaultIsOff() throws Exception {
        assertEquals(List.of(), bind(Map.of()).getEnabled());
    }

    @Test
    void envValuesAreCommaSeparatedLists() throws Exception {
        FeatureFlagProperties properties = bind(Map.of("APP_FEATURES", "FOLLOW_UP_LIST_V2,OTHER"));

        assertEquals(List.of("FOLLOW_UP_LIST_V2", "OTHER"), properties.getEnabled());
    }

    private static FeatureFlagProperties bind(Map<String, Object> env) throws Exception {
        StandardEnvironment environment = new StandardEnvironment();
        MutablePropertySources sources = environment.getPropertySources();
        sources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        MockPropertySource envSource = new MockPropertySource("env");
        env.forEach(envSource::setProperty);
        sources.addFirst(envSource);
        for (PropertySource<?> source : new YamlPropertySourceLoader()
                .load("application.yml", new ByteArrayResource(YAML.getBytes()))) {
            sources.addLast(source);
        }
        ConfigurationPropertySources.attach(environment);
        return Binder.get(environment).bindOrCreate("app.features", FeatureFlagProperties.class);
    }
}
