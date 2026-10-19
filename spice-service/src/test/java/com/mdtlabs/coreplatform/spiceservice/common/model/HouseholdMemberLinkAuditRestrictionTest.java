package com.mdtlabs.coreplatform.spiceservice.common.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.audit.RestrictAudit;

/**
 * Household member links are a high-volume holding list written by offline sync; they are
 * excluded from audit (UHIS-2977).
 */
class HouseholdMemberLinkAuditRestrictionTest {

    @Test
    void householdMemberLinkIsRestrictedFromAudit() {
        assertTrue(HouseholdMemberLink.class.isAnnotationPresent(RestrictAudit.class));
    }
}
