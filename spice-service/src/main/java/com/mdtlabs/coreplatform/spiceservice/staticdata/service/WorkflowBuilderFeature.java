package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;

/**
 * Workflow Builder V1 is switched on with the Phase 1 switch {@code config.version.enabled} (env
 * {@code CONFIG_VERSION_ENABLED}), off by default, because a publish reaches running phones only by raising the config
 * version; one switch keeps the two from being set differently. Off: the builder APIs answer 404 and the Clinical Forms screen saves every form directly, as before
 * V1. On: a form of a catalog workflow is changed only through the builder draft, so versions and history apply.
 */
@Component
public class WorkflowBuilderFeature {

    private static final int NOT_ENABLED = 23200;

    private final boolean enabled;

    public WorkflowBuilderFeature(@Value("${config.version.enabled:false}") boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Refuses with 404 while the switch is off, so a builder API cannot be used before release. */
    public void requireEnabled() {
        if (!enabled) {
            throw new DataNotFoundException(NOT_ENABLED, "The Workflow Builder is not enabled");
        }
    }
}
