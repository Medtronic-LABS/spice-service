package com.mdtlabs.coreplatform.spiceservice.common.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.audit.RestrictAudit;

/**
 * Call register rows are high-volume operational records written by offline sync; they are
 * excluded from audit (UHIS-1526).
 */
class CallRegisterAuditRestrictionTest {

    @Test
    void callRegisterIsRestrictedFromAudit() {
        assertTrue(CallRegister.class.isAnnotationPresent(RestrictAudit.class));
    }

    @Test
    void callRegisterDetailIsRestrictedFromAudit() {
        assertTrue(CallRegisterDetail.class.isAnnotationPresent(RestrictAudit.class));
    }
}
