package com.mdtlabs.coreplatform.adminservice.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * <p>
 * Literals of the SimpleApp integration's rows in the shared {@code audit_log} table. The SimpleApp integration has no audit
 * tables of its own: operator decisions are written to {@code audit_log} with the same entity names and change keys as
 * fhir-server's {@code AuditLogConstants}, so one query shows a district's or a facility's whole history, whichever service
 * changed it.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 02, 2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SimpleAppAuditConstants {

    // ---- entity (entity_id is its key) ------------------------------------------------------------------------------------

    /** A district's go-live gate or migration cutoff; entity_id = the FHIR partition id (district code). */
    public static final String ENTITY_DISTRICT = "SimpleAppDistrict";
    /** A facility identity mapping row; entity_id = its mapping_id. */
    public static final String ENTITY_FACILITY_MAPPING = "SimpleAppFacilityIdentityMap";

    // ---- action ---------------------------------------------------------------------------------------------------------------

    public static final String ACTION_CREATE = "CREATE";
    public static final String ACTION_UPDATE = "UPDATE";

    // ---- keys inside changes -------------------------------------------------------------------------------------------------

    public static final String OLD = "old";
    public static final String NEW = "new";
    public static final String FIELD_EVENT = "event";
    public static final String FIELD_ACTOR = "actor";
    public static final String FIELD_REASON = "reason";
    public static final String FIELD_RELEASED_ROWS = "released_rows";
    public static final String FIELD_DISTRICT_CODE = "district_code";
    public static final String FIELD_MODE = "mode";
    public static final String FIELD_MIGRATION_CUTOFF = "migration_cutoff";
    public static final String FIELD_MAPPING_STATUS = "mapping_status";
    public static final String FIELD_SIMPLEAPP_FACILITY_ID = "simpleapp_facility_id";
    public static final String FIELD_SPICE_LEGACY_FHIR_ID = "spice_legacy_fhir_id";
    public static final String FIELD_REGISTRATION_STATUS = "simpleapp_registration_status";
    /** A live SPICE patient upload: its records, the mappings it validated and the rows it stored INVALID. */
    public static final String FIELD_RECORD_COUNT = "record_count";
    public static final String FIELD_VALIDATED = "validated";
    public static final String FIELD_INVALID = "invalid";

    /** The event of a facility registration row (pending or operator), as fhir-server names a new mapping. */
    public static final String EVENT_REGISTERED = "REGISTERED";
    /** A live SPICE patient upload of a district completed. */
    public static final String EVENT_SPICE_LINK_LOADED = "SPICE_LINK_LOADED";
    /** A live SPICE facility upload of a district completed. */
    public static final String EVENT_SPICE_FACILITY_LOADED = "SPICE_FACILITY_LOADED";
    public static final String EVENT_VALIDATED = "VALIDATED";
    public static final String EVENT_INVALIDATED = "INVALIDATED";
    public static final String EVENT_SUPERSEDED = "SUPERSEDED";
}
