package com.mdtlabs.coreplatform.adminservice.constants;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The audit literals that must stay equal to fhir-server's {@code AuditLogConstants}, so one {@code audit_log} query shows a
 * district's or a facility's history whichever service changed it.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 02, 2026
 */
class SimpleAppAuditConstantsTest {

    @Test
    void theEntitiesAndActionsAreFhirServersOnes() {
        assertThat(SimpleAppAuditConstants.ENTITY_DISTRICT).isEqualTo("SimpleAppDistrict");
        assertThat(SimpleAppAuditConstants.ENTITY_FACILITY_MAPPING).isEqualTo("SimpleAppFacilityIdentityMap");
        assertThat(SimpleAppAuditConstants.ACTION_CREATE).isEqualTo("CREATE");
        assertThat(SimpleAppAuditConstants.ACTION_UPDATE).isEqualTo("UPDATE");
        assertThat(SimpleAppAuditConstants.EVENT_REGISTERED).isEqualTo("REGISTERED");
    }

    @Test
    void theChangeKeysAreFhirServersOnes() {
        assertThat(new String[] {SimpleAppAuditConstants.OLD, SimpleAppAuditConstants.NEW, SimpleAppAuditConstants.FIELD_EVENT,
                SimpleAppAuditConstants.FIELD_ACTOR, SimpleAppAuditConstants.FIELD_REASON, SimpleAppAuditConstants.FIELD_RELEASED_ROWS,
                SimpleAppAuditConstants.FIELD_DISTRICT_CODE, SimpleAppAuditConstants.FIELD_MODE, SimpleAppAuditConstants.FIELD_MIGRATION_CUTOFF,
                SimpleAppAuditConstants.FIELD_MAPPING_STATUS, SimpleAppAuditConstants.FIELD_SIMPLEAPP_FACILITY_ID})
                .containsExactly("old", "new", "event", "actor", "reason", "released_rows", "district_code", "mode", "migration_cutoff",
                        "mapping_status", "simpleapp_facility_id");
        assertThat(SimpleAppAuditConstants.FIELD_REGISTRATION_STATUS).isEqualTo("simpleapp_registration_status");
        assertThat(SimpleAppAuditConstants.EVENT_SPICE_LINK_LOADED).isEqualTo("SPICE_LINK_LOADED");
        assertThat(SimpleAppAuditConstants.FIELD_RECORD_COUNT).isEqualTo("record_count");
        assertThat(SimpleAppAuditConstants.FIELD_VALIDATED).isEqualTo("validated");
        assertThat(SimpleAppAuditConstants.FIELD_INVALID).isEqualTo("invalid");
        assertThat(SimpleAppAuditConstants.EVENT_SPICE_FACILITY_LOADED).isEqualTo("SPICE_FACILITY_LOADED");
        assertThat(SimpleAppAuditConstants.FIELD_SPICE_LEGACY_FHIR_ID).isEqualTo("spice_legacy_fhir_id");
        assertThat(SimpleAppAuditConstants.EVENT_VALIDATED).isEqualTo("VALIDATED");
        assertThat(SimpleAppAuditConstants.EVENT_INVALIDATED).isEqualTo("INVALIDATED");
        assertThat(SimpleAppAuditConstants.EVENT_SUPERSEDED).isEqualTo("SUPERSEDED");
    }
}
