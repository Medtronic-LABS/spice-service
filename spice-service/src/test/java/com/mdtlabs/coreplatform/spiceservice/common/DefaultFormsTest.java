package com.mdtlabs.coreplatform.spiceservice.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * UHIS-3406: forms that belong to no clinical workflow are sent to every handset by form type. The registration forms
 * and the community patient-edit form are the ones the app reads from the server.
 */
class DefaultFormsTest {

    @Test
    void theDefaultFormsAreTheRegistrationFormsAndThePatientEditForm() {
        assertEquals(Constants.DEFAULT_FORMS, List.of("household_registration", "household_member_registration",
                "external_member_registration", "registration"));
    }
}
