package com.mdtlabs.coreplatform.spiceservice.featureflag;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;

/**
 * Backend feature flags for the app ({@code app.features.*}).
 * <p>
 * A flag is a product on/off switch the backend sends to every user; the app reads it from the
 * {@code features} list of {@code POST /static-data/user-data}. Turning a flag on or off is a config change
 * here, with no app release. Names are UPPER_SNAKE_CASE with no {@code FEATURE_} prefix and match the app's
 * {@code FeatureFlag} enum.
 * </p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.features")
public class FeatureFlagProperties {

    /** Flags switched on in this environment (env {@code APP_FEATURES}, comma separated). */
    private List<String> enabled = new ArrayList<>();
}
