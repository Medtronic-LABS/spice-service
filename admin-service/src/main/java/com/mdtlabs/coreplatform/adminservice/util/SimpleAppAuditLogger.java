package com.mdtlabs.coreplatform.adminservice.util;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppAuditConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppFacilityRegistrationConstants;
import com.mdtlabs.coreplatform.commonservice.common.audit.AuditChangeset;
import com.mdtlabs.coreplatform.commonservice.common.audit.AuditLogWriter;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.AuditLog;

/**
 * <p>
 * Writes the SimpleApp operator decisions made in admin-service to the shared {@code audit_log} table through common-service's
 * {@link AuditLogWriter}: after the business transaction commits, and never able to fail it. {@code changed_by} is the
 * authenticated user's id (empty for a system action); {@code changes} holds the values that changed as
 * {@code {"field": {"old": ..., "new": ...}}}, plus who, why and how many parked outbox rows the change released.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 02, 2026
 */
@Component
public class SimpleAppAuditLogger {

    private final AuditLogWriter auditLogWriter;

    public SimpleAppAuditLogger(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = auditLogWriter;
    }

    /**
     * A district's gate set or changed.
     *
     * @param previousMode null when the district had no gate
     */
    public void districtGate(int partitionId, String districtCode, String previousMode, String newMode, String actor, String reason,
            int releasedRows) {
        Map<String, Map<String, Object>> changes = who(null, actor, reason);
        value(changes, SimpleAppAuditConstants.FIELD_DISTRICT_CODE, districtCode);
        change(changes, SimpleAppAuditConstants.FIELD_MODE, previousMode, newMode);
        value(changes, SimpleAppAuditConstants.FIELD_RELEASED_ROWS, releasedRows);
        write(SimpleAppAuditConstants.ENTITY_DISTRICT, partitionId, previousMode == null, changes);
    }

    /**
     * A district's migration cutoff set or moved.
     *
     * @param previousCutoff null when the district had no cutoff
     */
    public void districtCutoff(int partitionId, String districtCode, Instant previousCutoff, Instant newCutoff, String actor,
            String reason, int releasedRows) {
        Map<String, Map<String, Object>> changes = who(null, actor, reason);
        value(changes, SimpleAppAuditConstants.FIELD_DISTRICT_CODE, districtCode);
        change(changes, SimpleAppAuditConstants.FIELD_MIGRATION_CUTOFF, previousCutoff, newCutoff);
        value(changes, SimpleAppAuditConstants.FIELD_RELEASED_ROWS, releasedRows);
        write(SimpleAppAuditConstants.ENTITY_DISTRICT, partitionId, previousCutoff == null, changes);
    }

    /**
     * A new facility registration row (CANDIDATE): the pending FAILURE row of a new health facility, or an operator's registration
     * of a facility that had no open row.
     *
     * @param simpleAppFacilityId null for a pending row
     */
    public void facilityRowCreated(long mappingId, String registrationStatus, String simpleAppFacilityId, String actor, String reason) {
        Map<String, Map<String, Object>> changes = who(SimpleAppAuditConstants.EVENT_REGISTERED, actor, reason);
        change(changes, SimpleAppAuditConstants.FIELD_MAPPING_STATUS, null, SimpleAppFacilityRegistrationConstants.MAPPING_CANDIDATE);
        change(changes, SimpleAppAuditConstants.FIELD_REGISTRATION_STATUS, null, registrationStatus);
        change(changes, SimpleAppAuditConstants.FIELD_SIMPLEAPP_FACILITY_ID, null, simpleAppFacilityId);
        write(SimpleAppAuditConstants.ENTITY_FACILITY_MAPPING, mappingId, true, changes);
    }

    /**
     * A live SPICE patient upload completed: who ran it, its counts and the parked rows it released (entity: the district).
     */
    public void spiceLinkLoaded(int partitionId, String actor, int recordCount, long validated, long invalid, int releasedRows) {
        Map<String, Map<String, Object>> changes = who(SimpleAppAuditConstants.EVENT_SPICE_LINK_LOADED, actor, null);
        value(changes, SimpleAppAuditConstants.FIELD_RECORD_COUNT, recordCount);
        value(changes, SimpleAppAuditConstants.FIELD_VALIDATED, validated);
        value(changes, SimpleAppAuditConstants.FIELD_INVALID, invalid);
        value(changes, SimpleAppAuditConstants.FIELD_RELEASED_ROWS, releasedRows);
        write(SimpleAppAuditConstants.ENTITY_DISTRICT, partitionId, false, changes);
    }

    /**
     * A live SPICE facility upload completed: who ran it and its counts (entity: the district). Validating a facility mapping
     * releases the rows parked on it on its own.
     */
    public void spiceFacilityLoaded(int partitionId, String actor, int recordCount, long validated, long invalid) {
        Map<String, Map<String, Object>> changes = who(SimpleAppAuditConstants.EVENT_SPICE_FACILITY_LOADED, actor, null);
        value(changes, SimpleAppAuditConstants.FIELD_RECORD_COUNT, recordCount);
        value(changes, SimpleAppAuditConstants.FIELD_VALIDATED, validated);
        value(changes, SimpleAppAuditConstants.FIELD_INVALID, invalid);
        write(SimpleAppAuditConstants.ENTITY_DISTRICT, partitionId, false, changes);
    }

    /** The audited values of a facility identity-map row; {@link #NONE} before a row is created. */
    public record FacilityRow(String status, String legacyId, String simpleAppFacilityId) {
        public static final FacilityRow NONE = new FacilityRow(null, null, null);
    }

    /**
     * One facility identity-map row written by a SPICE facility upload. A row with no previous status is a creation.
     */
    public void facilitySpiceRow(long mappingId, String event, String actor, String reason, FacilityRow before, FacilityRow after) {
        Map<String, Map<String, Object>> changes = who(event, actor, reason);
        change(changes, SimpleAppAuditConstants.FIELD_MAPPING_STATUS, before.status(), after.status());
        change(changes, SimpleAppAuditConstants.FIELD_SPICE_LEGACY_FHIR_ID, before.legacyId(), after.legacyId());
        change(changes, SimpleAppAuditConstants.FIELD_SIMPLEAPP_FACILITY_ID, before.simpleAppFacilityId(), after.simpleAppFacilityId());
        write(SimpleAppAuditConstants.ENTITY_FACILITY_MAPPING, mappingId, before.status() == null, changes);
    }

    /** An operator registered the facility of an open row in SimpleApp: the row got the SimpleApp facility id and SUCCESS. */
    public void facilityRegistered(long mappingId, String previousRegistrationStatus, String previousSimpleAppFacilityId,
            String simpleAppFacilityId, String actor, String reason) {
        Map<String, Map<String, Object>> changes = who(SimpleAppAuditConstants.EVENT_REGISTERED, actor, reason);
        change(changes, SimpleAppAuditConstants.FIELD_REGISTRATION_STATUS, previousRegistrationStatus,
                SimpleAppFacilityRegistrationConstants.STATUS_SUCCESS);
        change(changes, SimpleAppAuditConstants.FIELD_SIMPLEAPP_FACILITY_ID, previousSimpleAppFacilityId, simpleAppFacilityId);
        write(SimpleAppAuditConstants.ENTITY_FACILITY_MAPPING, mappingId, false, changes);
    }

    private void write(String entity, long entityId, boolean created, Map<String, Map<String, Object>> changes) {
        UserContextDTO user = UserContextHolder.getUserDto();
        AuditLog row = new AuditLog();
        row.setEntity(entity);
        row.setEntityId(entityId);
        row.setAction(created ? SimpleAppAuditConstants.ACTION_CREATE : SimpleAppAuditConstants.ACTION_UPDATE);
        row.setChangedBy(user == null ? null : user.getId());
        row.setChangesetId(AuditChangeset.currentId());
        row.setChanges(changes);
        auditLogWriter.submit(row);
    }

    private static Map<String, Map<String, Object>> who(String event, String actor, String reason) {
        Map<String, Map<String, Object>> changes = new LinkedHashMap<>();
        value(changes, SimpleAppAuditConstants.FIELD_EVENT, event);
        value(changes, SimpleAppAuditConstants.FIELD_ACTOR, actor);
        value(changes, SimpleAppAuditConstants.FIELD_REASON, reason);
        return changes;
    }

    /** Records {@code field} when its value changed. */
    private static void change(Map<String, Map<String, Object>> changes, String field, Object oldValue, Object newValue) {
        Object before = plain(oldValue);
        Object after = plain(newValue);
        if (!Objects.equals(before, after)) {
            Map<String, Object> change = new LinkedHashMap<>();
            change.put(SimpleAppAuditConstants.OLD, before);
            change.put(SimpleAppAuditConstants.NEW, after);
            changes.put(field, change);
        }
    }

    /** Records a value without a previous state; nothing when it is null. */
    private static void value(Map<String, Map<String, Object>> changes, String field, Object value) {
        if (value != null) {
            Map<String, Object> change = new LinkedHashMap<>();
            change.put(SimpleAppAuditConstants.NEW, plain(value));
            changes.put(field, change);
        }
    }

    private static Object plain(Object value) {
        return value instanceof Instant instant ? instant.toString() : value;
    }
}
