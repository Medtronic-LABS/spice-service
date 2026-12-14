package com.mdtlabs.coreplatform.adminservice.constants;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The district gate literals that must stay equal to what fhir-server writes and reads.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
class SimpleAppDistrictGateConstantsTest {

    @Test
    void theMarker_isTheOneFhirServerWritesForAParkedRow() {
        assertThat(SimpleAppDistrictGateConstants.marker(47)).isEqualTo("(partition:47)");
        assertThat(SimpleAppDistrictGateConstants.cutoffMarker(47)).as("fhir-server DistrictCutoffConstants.marker").isEqualTo("(cutoff:47)");
    }

    @Test
    void theModesAndFields_areTheAgreedOnes() {
        assertThat(SimpleAppDistrictGateConstants.MODES).containsExactlyInAnyOrder("LIVE", "HOLD");
        assertThat(SimpleAppDistrictGateConstants.REQUEST_FIELDS).containsExactlyInAnyOrder("district_code", "mode", "migration_cutoff", "reason");
        assertThat(SimpleAppDistrictGateConstants.CREATE_FIELDS).containsExactlyInAnyOrder("partition_id", "district_code", "mode", "migration_cutoff",
                "reason");
        assertThat(SimpleAppDistrictGateConstants.ERR_GATE_EXISTS).isEqualTo("GATE_EXISTS");
        assertThat(SimpleAppDistrictGateConstants.GATE_TABLE).isEqualTo("simple_app_district");
        assertThat(SimpleAppDistrictGateConstants.OUTBOX_TABLE).isEqualTo("simple_app_integration_outbox");
    }

    @Test
    void theGatePath_isBuiltFromThePathVariable() {
        assertThat(SimpleAppDistrictGateConstants.GATE_PATH).isEqualTo("/{partitionId}");
    }

    @Test
    void theLimits_matchTheColumns() {
        assertThat(SimpleAppDistrictGateConstants.MAX_DISTRICT_CODE_LENGTH).isEqualTo(50);
        assertThat(SimpleAppDistrictGateConstants.MAX_ACTOR_LENGTH).isEqualTo(200);
        assertThat(SimpleAppDistrictGateConstants.MAX_REASON_LENGTH).isEqualTo(4000);
    }
}
