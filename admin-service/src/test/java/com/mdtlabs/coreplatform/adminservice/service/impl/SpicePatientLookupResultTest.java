package com.mdtlabs.coreplatform.adminservice.service.impl;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;

import static org.assertj.core.api.Assertions.assertThat;

class SpicePatientLookupResultTest {

    @Test
    void onlyAFoundPatientHasNoOutcome_everyOtherResultSaysWhy() {
        for (SpicePatientLookupResult result : SpicePatientLookupResult.values()) {
            boolean found = result == SpicePatientLookupResult.FHIR_MATCH || result == SpicePatientLookupResult.FHIR_MULTIPLE_MATCHES
                    || result == SpicePatientLookupResult.OFFLINE_SYNC_MATCH;
            assertThat(result.outcome() == null).as(result.name()).isEqualTo(found);
            assertThat(result.reason() == null).as(result.name()).isEqualTo(found);
            if (!found) {
                assertThat(result.reason()).startsWith(SimpleAppSpiceLinkConstants.REASON_NO_UHIS_PATIENT + "; ");
                assertThat(result.outcome()).isNotEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_LINKED);
            }
        }
    }

    @Test
    void anUndecidableMemberIsAMultipleMatch_andAnotherBaseEntityIdAConflict() {
        assertThat(SpicePatientLookupResult.OFFLINE_SYNC_AMBIGUOUS.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES);
        assertThat(SpicePatientLookupResult.MEMBER_WITH_SEVERAL_PATIENTS.outcome())
                .isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES);
        assertThat(SpicePatientLookupResult.MEMBER_ID_CONFLICT.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT);
        assertThat(SpicePatientLookupResult.OFFLINE_SYNC_DISABLED.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT);
    }
}
