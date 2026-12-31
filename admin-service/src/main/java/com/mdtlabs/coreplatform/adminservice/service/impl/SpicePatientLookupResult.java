package com.mdtlabs.coreplatform.adminservice.service.impl;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;

/**
 * <p>
 * How the UHIS Patient of one SPICE patient was looked for, and what came of it: first in FHIR by {@code base-entity-id}, then,
 * only when that found no Patient, in the migration's offline-sync records. Reported per record and counted per upload. Each
 * result without a Patient names the link outcome it leads to and why.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 17, 2026
 */
public enum SpicePatientLookupResult {

    /** One Patient's member carries the SPICE id. The offline-sync records are not read. */
    FHIR_MATCH,
    /** Several do: a {@code MULTIPLE_MATCHES}, which the offline-sync records must not settle. */
    FHIR_MULTIPLE_MATCHES,
    /** The migration's offline-sync record names one usable member with one Patient. */
    OFFLINE_SYNC_MATCH,
    OFFLINE_SYNC_DISABLED(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT,
            "the offline-sync records were not searched: no migration device is configured"),
    OFFLINE_SYNC_NOT_FOUND(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT,
            "the migration's offline-sync records do not have it either"),
    OFFLINE_SYNC_DEVICE_NOT_ALLOWED(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT,
            "its only offline-sync records come from devices that are not migration devices, so they were ignored"),
    OFFLINE_SYNC_MEMBER_ID_MISSING(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT,
            "its offline-sync record has no fhir_id"),
    OFFLINE_SYNC_AMBIGUOUS(SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES,
            "the patient_id belongs to more than one UHIS member (RelatedPerson)"),
    MEMBER_NOT_FOUND(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT,
            "the member of its offline-sync record does not exist in the district"),
    MEMBER_INACTIVE(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT,
            "the member of its offline-sync record is inactive"),
    MEMBER_ID_CONFLICT(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT,
            "the member of its offline-sync record carries a different base-entity-id"),
    MEMBER_WITHOUT_PATIENT(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT,
            "the member of its offline-sync record has no active Patient"),
    MEMBER_WITH_SEVERAL_PATIENTS(SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES,
            "the member of its offline-sync record has several active Patients");

    private final String outcome;
    private final String detail;

    SpicePatientLookupResult() {
        this(null, null);
    }

    SpicePatientLookupResult(String outcome, String detail) {
        this.outcome = outcome;
        this.detail = detail;
    }

    /** The link outcome of a record whose lookup ended here; null when a Patient (or several) was found. */
    public String outcome() {
        return outcome;
    }

    /** The reason reported and stored with {@link #outcome()}; null when there is none. */
    public String reason() {
        return detail == null ? null : SimpleAppSpiceLinkConstants.REASON_NO_UHIS_PATIENT + "; " + detail;
    }
}
