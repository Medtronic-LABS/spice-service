package com.mdtlabs.coreplatform.spiceservice.featureflag;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

/**
 * Decides which backend feature flags go in the user-data {@code features} list.
 * <p>
 * On means the name is in the list; off means it is missing. Every enabled flag goes to every user. Flags are
 * read by the app at its next online login, so a change reaches a logged-in user only after they log in again.
 * The known flags are listed in {@link FeatureFlag}; names are passed through as configured, so a flag the app
 * knows can be switched on before the backend adds it to the enum.
 * </p>
 */
@Service
public class FeatureFlagService {

    private final FeatureFlagProperties properties;

    public FeatureFlagService(FeatureFlagProperties properties) {
        this.properties = properties;
    }

    /**
     * @param user the logged-in user; not used yet, kept so per-user rules can be added without changing callers
     * @return the enabled flags in UPPER_SNAKE_CASE, without duplicates; empty when none
     */
    public List<String> getEnabledFeatures(UserContextDTO user) {
        Set<String> features = new LinkedHashSet<>();
        for (String flag : Objects.requireNonNullElse(properties.getEnabled(), List.<String>of())) {
            String name = Objects.isNull(flag) ? "" : flag.trim().toUpperCase(Locale.ROOT);
            if (!name.isEmpty()) {
                features.add(name);
            }
        }
        return List.copyOf(features);
    }
}
