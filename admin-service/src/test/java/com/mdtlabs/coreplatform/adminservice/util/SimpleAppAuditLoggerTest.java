package com.mdtlabs.coreplatform.adminservice.util;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppAuditConstants;
import com.mdtlabs.coreplatform.commonservice.common.audit.AuditLogWriter;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.AuditLog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * <p>
 * The SimpleApp operator decisions as {@code audit_log} rows: entity, key, action, the operator's user id, and the changes.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 02, 2026
 */
class SimpleAppAuditLoggerTest {

    private final AuditLogWriter writer = mock(AuditLogWriter.class);
    private final SimpleAppAuditLogger logger = new SimpleAppAuditLogger(writer);

    @BeforeEach
    void setUp() {
        UserContextDTO user = new UserContextDTO();
        user.setId(167L);
        user.setUsername("superuser@test.com");
        UserContextHolder.setUserDto(user);
    }

    @AfterEach
    void clearContext() {
        UserContextHolder.setUserDto(null);
    }

    private AuditLog written() {
        ArgumentCaptor<AuditLog> row = ArgumentCaptor.forClass(AuditLog.class);
        verify(writer).submit(row.capture());
        return row.getValue();
    }

    private static Map<String, Object> change(Object oldValue, Object newValue) {
        Map<String, Object> change = new LinkedHashMap<>();
        change.put(SimpleAppAuditConstants.OLD, oldValue);
        change.put(SimpleAppAuditConstants.NEW, newValue);
        return change;
    }

    @Test
    void aGateChange_isAnUpdateOfTheDistrict_byTheOperator() {
        logger.districtGate(27, "DINAJPUR", "HOLD", "LIVE", "superuser@test.com", "go live", 4);

        AuditLog row = written();
        assertThat(row.getEntity()).isEqualTo(SimpleAppAuditConstants.ENTITY_DISTRICT);
        assertThat(row.getEntityId()).isEqualTo(27L);
        assertThat(row.getAction()).isEqualTo(SimpleAppAuditConstants.ACTION_UPDATE);
        assertThat(row.getChangedBy()).isEqualTo(167L);
        assertThat(row.getTenantId()).isNull();
        assertThat(row.getChanges()).containsExactly(
                Map.entry("actor", Map.of("new", "superuser@test.com")),
                Map.entry("reason", Map.of("new", "go live")),
                Map.entry("district_code", Map.of("new", "DINAJPUR")),
                Map.entry("mode", change("HOLD", "LIVE")),
                Map.entry("released_rows", Map.of("new", 4)));
    }

    @Test
    void theFirstGate_isACreation() {
        logger.districtGate(27, "DINAJPUR", null, "HOLD", "superuser@test.com", "prepare", 0);

        AuditLog row = written();
        assertThat(row.getAction()).isEqualTo(SimpleAppAuditConstants.ACTION_CREATE);
        assertThat(row.getChanges()).containsEntry("mode", change(null, "HOLD"));
    }

    @Test
    void aCutoffChange_recordsBothInstantsAsText() {
        Instant before = Instant.parse("2026-12-01T06:45:00Z");
        Instant after = Instant.parse("2026-12-02T07:07:00Z");

        logger.districtCutoff(27, "DINAJPUR", before, after, "superuser@test.com", "end of migration", 0);

        AuditLog row = written();
        assertThat(row.getAction()).isEqualTo(SimpleAppAuditConstants.ACTION_UPDATE);
        assertThat(row.getChanges()).containsEntry("migration_cutoff", change("2026-12-01T06:45:00Z", "2026-12-02T07:07:00Z"));
    }

    @Test
    void theFirstCutoff_isACreation() {
        logger.districtCutoff(27, "DINAJPUR", null, Instant.parse("2026-12-02T07:07:00Z"), "superuser@test.com", "export", 2);

        assertThat(written().getAction()).isEqualTo(SimpleAppAuditConstants.ACTION_CREATE);
    }

    @Test
    void aSpiceLinkUpload_recordsWhoRanIt_andHowManyRowsItReleased_withoutALoadTimestamp() {
        logger.spiceLinkLoaded(49, "superuser@test.com", 4, 1L, 2L, 5);

        AuditLog row = written();
        assertThat(row.getEntity()).isEqualTo(SimpleAppAuditConstants.ENTITY_DISTRICT);
        assertThat(row.getEntityId()).isEqualTo(49L);
        assertThat(row.getAction()).isEqualTo(SimpleAppAuditConstants.ACTION_UPDATE);
        assertThat(row.getChanges()).containsEntry("event", Map.of("new", "SPICE_LINK_LOADED"))
                .doesNotContainKey("spice_link_loaded_at")
                .containsEntry("record_count", Map.of("new", 4))
                .containsEntry("validated", Map.of("new", 1L))
                .containsEntry("invalid", Map.of("new", 2L))
                .containsEntry("released_rows", Map.of("new", 5))
                .doesNotContainKey("reason");
    }

    @Test
    void aSpiceFacilityUpload_recordsWhoRanIt_andItsCounts() {
        logger.spiceFacilityLoaded(49, "superuser@test.com", 3, 2L, 1L);

        AuditLog row = written();
        assertThat(row.getEntity()).isEqualTo(SimpleAppAuditConstants.ENTITY_DISTRICT);
        assertThat(row.getAction()).isEqualTo(SimpleAppAuditConstants.ACTION_UPDATE);
        assertThat(row.getChanges()).containsEntry("event", Map.of("new", "SPICE_FACILITY_LOADED"))
                .containsEntry("record_count", Map.of("new", 3))
                .doesNotContainKey("spice_facility_loaded_at").doesNotContainKey("released_rows");
    }

    @Test
    void aPendingRowOfANewFacility_isACreation_withoutASimpleAppId_byTheSystemWhenNoUserIsKnown() {
        UserContextHolder.setUserDto(null);

        logger.facilityRowCreated(5, "FAILURE", null, "system:health-facility-create", "created in UHIS");

        AuditLog row = written();
        assertThat(row.getEntity()).isEqualTo(SimpleAppAuditConstants.ENTITY_FACILITY_MAPPING);
        assertThat(row.getEntityId()).isEqualTo(5L);
        assertThat(row.getAction()).isEqualTo(SimpleAppAuditConstants.ACTION_CREATE);
        assertThat(row.getChangedBy()).isNull();
        assertThat(row.getChanges()).containsOnlyKeys("event", "actor", "reason", "mapping_status", "simpleapp_registration_status")
                .containsEntry("event", Map.of("new", SimpleAppAuditConstants.EVENT_REGISTERED))
                .containsEntry("simpleapp_registration_status", change(null, "FAILURE"));
    }

    @Test
    void aSpiceFacilityRowWithoutAPreviousRow_isACreation() {
        logger.facilitySpiceRow(9, SimpleAppAuditConstants.EVENT_REGISTERED, "superuser@test.com", null, SimpleAppAuditLogger.FacilityRow.NONE,
                new SimpleAppAuditLogger.FacilityRow("CANDIDATE", "927002", "927002"));

        AuditLog row = written();
        assertThat(row.getAction()).isEqualTo(SimpleAppAuditConstants.ACTION_CREATE);
        assertThat(row.getChanges()).containsEntry("mapping_status", change(null, "CANDIDATE"))
                .containsEntry("simpleapp_facility_id", change(null, "927002"));
    }

    @Test
    void aSpiceFacilityRowWithAPreviousStatus_isAnUpdate_ofOnlyWhatChanged() {
        logger.facilitySpiceRow(9, SimpleAppAuditConstants.EVENT_VALIDATED, "superuser@test.com", null,
                new SimpleAppAuditLogger.FacilityRow("CANDIDATE", "927002", "927002"),
                new SimpleAppAuditLogger.FacilityRow("VALIDATED", "927002", "927002"));

        AuditLog update = written();
        assertThat(update.getAction()).isEqualTo(SimpleAppAuditConstants.ACTION_UPDATE);
        assertThat(update.getChanges()).containsEntry("mapping_status", change("CANDIDATE", "VALIDATED"))
                .doesNotContainKey("simpleapp_facility_id");
    }

    @Test
    void aRegistrationOnAnOpenRow_isAnUpdate_ofTheStatusAndTheId() {
        logger.facilityRegistered(3, "FAILURE", null, "927002", "superuser@test.com", "created in the dashboard");

        AuditLog row = written();
        assertThat(row.getAction()).isEqualTo(SimpleAppAuditConstants.ACTION_UPDATE);
        assertThat(row.getChanges()).containsEntry("simpleapp_registration_status", change("FAILURE", "SUCCESS"))
                .containsEntry("simpleapp_facility_id", change(null, "927002"))
                .doesNotContainKey("mapping_status");
    }

    @Test
    void anUnchangedValueIsLeftOut() {
        logger.facilityRegistered(3, "SUCCESS", "927009", "927002", "superuser@test.com", "replaced");

        assertThat(written().getChanges()).doesNotContainKey("simpleapp_registration_status").containsKey("simpleapp_facility_id");
    }
}
