package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceReportRepository;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppSpiceLinkService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppRequestBodies;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * <p>
 * The SPICE patient link API. An upload is checked here (the operator, the request and every record: a record that fails is
 * passed on as INVALID with its reason, so the rest still counts; a malformed request as a whole is refused with 400) and then
 * matched against fhir-server while the caller waits. A dry run ({@code dry_run: true}) stores nothing and only answers the
 * report. A live upload stores every SPICE patient in the patient identity map: matched = VALIDATED at once, not matched =
 * INVALID with the reason in {@code error_code}; an active mapping is never changed. It is recorded on the district (who, when),
 * which releases the district's held migrated patients. simple-app-service is not called. The report reads the identity map and
 * the district row. The actor is the authenticated SUPER_ADMIN.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 27, 2026
 */
@Service
public class SimpleAppSpiceLinkServiceImpl implements SimpleAppSpiceLinkService {

    private static final int MAX_ECHOED_NAME_LENGTH = 40;
    private static final int MAX_STATUS_LENGTH = 20;

    /** One SPICE patient; {@code outcome} INVALID with its {@code reason} when refused here. */
    public record PatientLine(
            @JsonProperty("line_number") int lineNumber,
            @JsonProperty("patient_id") Long patientId,
            @JsonProperty("spice_legacy_fhir_id") String spiceLegacyFhirId,
            @JsonProperty("fhir_resource_type") String fhirResourceType,
            @JsonProperty("simple_app_status") String simpleAppStatus,
            @JsonProperty("national_id") String nationalId,
            @JsonProperty("outcome") String outcome,
            @JsonProperty("reason") String reason) {
    }

    private final SimpleAppSpiceUploadSupport uploads;
    private final SpicePatientLinkProcessor links;
    private final ObjectMapper objectMapper;
    private final int maxRecords;

    public SimpleAppSpiceLinkServiceImpl(SimpleAppSpiceUploadSupport uploads, SpicePatientLinkProcessor links, ObjectMapper objectMapper,
            @Value(SimpleAppSpiceLinkConstants.PROP_MAX_RECORDS) int maxRecords) {
        this.uploads = uploads;
        this.links = links;
        this.objectMapper = objectMapper;
        this.maxRecords = maxRecords;
    }

    @Override
    public SimpleAppSpiceUploadResponse upload(byte[] body) {
        String actor = SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        JsonNode request = SimpleAppRequestBodies.parseObject(objectMapper, body, SimpleAppSpiceLinkConstants.UPLOAD_FIELDS);
        int partition = SimpleAppRequestBodies.requirePartition(request);
        boolean dryRun = SimpleAppRequestBodies.optionalBoolean(request, SimpleAppSpiceLinkConstants.FIELD_DRY_RUN);
        JsonNode records = request.get(SimpleAppSpiceLinkConstants.FIELD_RECORDS);
        if (records == null || !records.isArray()) {
            throw new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppSpiceLinkConstants.ERR_NOT_AN_ARRAY,
                    "Field 'records' is required: a JSON array of {patient_id, spice_legacy_fhir_id, fhir_resource_type,"
                            + " simple_app_status, national_id} (it may be empty for a district without SPICE patients)");
        }
        if (records.size() > maxRecords) {
            throw new SimpleAppIntegrationException(HttpStatus.CONTENT_TOO_LARGE, SimpleAppSpiceLinkConstants.ERR_TOO_MANY_RECORDS,
                    "At most " + maxRecords + " records per upload; split the district into several uploads");
        }
        String district = uploads.requireDistrict(partition);
        List<PatientLine> lines = new ArrayList<>(records.size());
        Map<Long, Integer> firstLineOfPatient = new HashMap<>();
        int line = 0;
        for (JsonNode entry : records) {
            lines.add(toLine(++line, entry, firstLineOfPatient));
        }
        SimpleAppSpiceUploadResponse answer = links.link(partition, dryRun, actor, lines).withDistrict(district);
        Logger.logInfo("SPICE patient upload for partition " + partition + " by " + actor + " (dry run " + dryRun + "): "
                + answer.outcomeCounts() + ", patient lookup " + answer.lookupCounts());
        return answer;
    }

    @Override
    public SimpleAppSpiceReportResponse getReport(String partitionId, String status, String errorCode, Integer offset, Integer limit) {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        int partition = SimpleAppSpiceUploadSupport.requirePartitionId(partitionId);
        return uploads.report(SimpleAppSpiceReportRepository.Kind.PATIENT, partition, uploads.requireDistrict(partition), status, errorCode,
                offset, limit);
    }

    // ---- one record ---------------------------------------------------------------------------------------------------

    private static PatientLine toLine(int line, JsonNode entry, Map<Long, Integer> firstLineOfPatient) {
        if (entry == null || !entry.isObject()) {
            return invalidLine(line, null, null, null, null, null, "the entry is not a JSON object");
        }
        Long patientId = SimpleAppRequestBodies.positiveLong(entry.get(SimpleAppSpiceLinkConstants.FIELD_PATIENT_ID));
        String legacyId = SimpleAppRequestBodies.scalar(entry.get(SimpleAppSpiceLinkConstants.FIELD_SPICE_LEGACY_FHIR_ID));
        String type = SimpleAppRequestBodies.scalar(entry.get(SimpleAppSpiceLinkConstants.FIELD_FHIR_RESOURCE_TYPE));
        String status = SimpleAppRequestBodies.scalar(entry.get(SimpleAppSpiceLinkConstants.FIELD_SIMPLE_APP_STATUS));
        String nationalId = SimpleAppRequestBodies.scalar(entry.get(SimpleAppSpiceLinkConstants.FIELD_NATIONAL_ID));
        String problem = problemOf(entry, patientId, legacyId, type, status, nationalId);
        if (problem == null && firstLineOfPatient.containsKey(patientId)) {
            problem = "duplicate of entry " + firstLineOfPatient.get(patientId) + " (same patient_id)";
        }
        if (problem != null) {
            return invalidLine(line, patientId, legacyId, type, status, nationalId, problem);
        }
        firstLineOfPatient.put(patientId, line);
        return new PatientLine(line, patientId, legacyId, type, status.toUpperCase(Locale.ROOT), nationalId, null, null);
    }

    private static String problemOf(JsonNode entry, Long patientId, String legacyId, String type, String status, String nationalId) {
        for (Iterator<String> names = entry.propertyNames().iterator(); names.hasNext(); ) {
            String name = names.next();
            if (!SimpleAppSpiceLinkConstants.RECORD_FIELDS.contains(name)) {
                return "unknown field '" + SimpleAppRequestBodies.clip(name, MAX_ECHOED_NAME_LENGTH) + "'";
            }
        }
        if (patientId == null) {
            return "patient_id is required: the SPICE internal patient ID (a positive whole number)";
        }
        if (legacyId == null || legacyId.length() > SimpleAppSpiceLinkConstants.MAX_LEGACY_ID_LENGTH
                || !SimpleAppSpiceLinkConstants.DIGITS.matcher(legacyId).matches()) {
            return "spice_legacy_fhir_id is required: the SPICE FHIR Patient id (digits only)";
        }
        if (type == null || type.length() > SimpleAppSpiceLinkConstants.MAX_RESOURCE_TYPE_LENGTH) {
            return "fhir_resource_type is required (Patient)";
        }
        if (status == null || !SimpleAppSpiceLinkConstants.SIMPLE_APP_STATUSES.contains(status.toUpperCase(Locale.ROOT))) {
            return "simple_app_status is required: SUCCESS or FAILURE";
        }
        if (nationalId != null && nationalId.length() > SimpleAppSpiceLinkConstants.MAX_NATIONAL_ID_LENGTH) {
            return "national_id is longer than " + SimpleAppSpiceLinkConstants.MAX_NATIONAL_ID_LENGTH + " characters";
        }
        return null;
    }

    private static PatientLine invalidLine(int line, Long patientId, String legacyId, String type, String status, String nationalId,
            String reason) {
        return new PatientLine(line, patientId, SimpleAppRequestBodies.clip(legacyId, SimpleAppSpiceLinkConstants.MAX_LEGACY_ID_LENGTH),
                SimpleAppRequestBodies.clip(type, SimpleAppSpiceLinkConstants.MAX_RESOURCE_TYPE_LENGTH),
                SimpleAppRequestBodies.clip(status, MAX_STATUS_LENGTH),
                SimpleAppRequestBodies.clip(nationalId, SimpleAppSpiceLinkConstants.MAX_NATIONAL_ID_LENGTH),
                SimpleAppSpiceLinkConstants.OUTCOME_INVALID,
                SimpleAppRequestBodies.clip(reason, SimpleAppSpiceLinkConstants.MAX_ROW_REASON_LENGTH));
    }
}
