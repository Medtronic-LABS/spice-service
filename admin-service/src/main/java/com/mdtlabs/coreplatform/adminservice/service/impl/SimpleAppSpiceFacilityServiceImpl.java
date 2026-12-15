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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceFacilityConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceReportRepository;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppSpiceFacilityService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppRequestBodies;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * <p>
 * The SPICE facility mapping API. An upload is checked here (a record that fails is passed on as INVALID with its reason; a
 * malformed request as a whole is refused with 400) and matched by simple-app-service (same district, normalised name) while
 * the caller waits. A dry run stores nothing. A live upload stores every SPICE site in the facility identity map: matched =
 * VALIDATED at once (on the facility's pending registration row when it has one), not matched = INVALID with the reason in
 * {@code error_code}; an active mapping is never changed. Matching uses the district's UHIS facilities and fhir-server's
 * Organization API. It does not call simple-app-service. It is recorded on the district (who, when); there is no separate
 * approval. {@code simple_app_status} is passed on as received: FAILURE is never a rejection here.
 * </p>
 * <p>
 * The CSV export lists the active UHIS facilities with a FHIR Organization and no active (VALIDATED / CORRECTED) SimpleApp
 * facility mapping. It only reads: exporting a facility creates no mapping. Registering the exported facilities in SimpleApp
 * is a manual step in SimpleApp's dashboard.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
@Service
public class SimpleAppSpiceFacilityServiceImpl implements SimpleAppSpiceFacilityService {

    private static final int MAX_ECHOED_NAME_LENGTH = 40;
    private static final String CSV_SEPARATOR = ",";
    private static final String CSV_LINE_END = "\r\n";
    private static final String CSV_QUOTE = "\"";
    private static final String CSV_FORMULA_GUARD = "'";

    /** One SPICE site of the upload; {@code outcome} INVALID with its {@code reason} when refused here. */
    public record SiteLine(
            @JsonProperty("line_number") int lineNumber,
            @JsonProperty("spice_site_id") Long spiceSiteId,
            @JsonProperty("spice_site_name") String spiceSiteName,
            @JsonProperty("spice_organization_id") String spiceOrganizationId,
            @JsonProperty("simple_app_status") String simpleAppStatus,
            @JsonProperty("outcome") String outcome,
            @JsonProperty("reason") String reason) {
    }

    private final SimpleAppSpiceFacilityRepository repository;
    private final SimpleAppSpiceUploadSupport uploads;
    private final SpiceFacilityLinkProcessor links;
    private final ObjectMapper objectMapper;
    private final int maxRecords;

    public SimpleAppSpiceFacilityServiceImpl(SimpleAppSpiceFacilityRepository repository, SimpleAppSpiceUploadSupport uploads,
            SpiceFacilityLinkProcessor links, ObjectMapper objectMapper, @Value(SimpleAppSpiceLinkConstants.PROP_MAX_RECORDS) int maxRecords) {
        this.repository = repository;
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
                    "Field 'records' is required: a JSON array of {spice_site_id, spice_site_name, spice_organization_id,"
                            + " simple_app_status}");
        }
        if (records.size() > maxRecords) {
            throw new SimpleAppIntegrationException(HttpStatus.PAYLOAD_TOO_LARGE, SimpleAppSpiceLinkConstants.ERR_TOO_MANY_RECORDS,
                    "At most " + maxRecords + " records per upload; split the district into several uploads");
        }
        String district = uploads.requireDistrict(partition);
        List<SiteLine> lines = new ArrayList<>(records.size());
        Map<Long, Integer> firstLineOfSite = new HashMap<>();
        int line = 0;
        for (JsonNode entry : records) {
            lines.add(toLine(++line, entry, firstLineOfSite));
        }
        SimpleAppSpiceUploadResponse answer = links.link(partition, dryRun, actor, lines).withDistrict(district);
        Logger.logInfo("SPICE facility upload for partition " + partition + " by " + actor + " (dry run " + dryRun + "): "
                + answer.outcomeCounts());
        return answer;
    }

    @Override
    public SimpleAppSpiceReportResponse getReport(String partitionId, String status, String errorCode, Integer offset, Integer limit) {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        int partition = SimpleAppSpiceUploadSupport.requirePartitionId(partitionId);
        return uploads.report(SimpleAppSpiceReportRepository.Kind.FACILITY, partition, uploads.requireDistrict(partition), status, errorCode,
                offset, limit);
    }

    @Override
    public String exportUnmappedFacilitiesCsv(Integer partitionId) {
        String actor = SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        if (partitionId != null) {
            if (partitionId < 1) {
                throw SimpleAppRequestBodies.invalid("partition_id must be the district's code (its FHIR partition id), a positive number");
            }
            uploads.requireDistrict(partitionId);
        }
        List<SimpleAppSpiceFacilityRepository.UnmappedFacility> facilities = repository.unmappedFacilities(partitionId);
        StringBuilder csv = new StringBuilder();
        appendLine(csv, SimpleAppSpiceFacilityConstants.CSV_COLUMNS);
        facilities.forEach(facility -> appendLine(csv, facility.values()));
        Logger.logInfo("Unmapped UHIS facilities exported by " + actor + " (partition " + (partitionId == null ? "all" : partitionId)
                + "): " + facilities.size() + " facility(ies)");
        return csv.toString();
    }

    // ---- one record ---------------------------------------------------------------------------------------------------

    private static SiteLine toLine(int line, JsonNode entry, Map<Long, Integer> firstLineOfSite) {
        if (entry == null || !entry.isObject()) {
            return invalidRow(line, null, null, null, null, "the entry is not a JSON object");
        }
        Long siteId = SimpleAppRequestBodies.positiveLong(entry.get(SimpleAppSpiceFacilityConstants.FIELD_SPICE_SITE_ID));
        String siteName = SimpleAppRequestBodies.scalar(entry.get(SimpleAppSpiceFacilityConstants.FIELD_SPICE_SITE_NAME));
        String organizationId = SimpleAppRequestBodies.scalar(entry.get(SimpleAppSpiceFacilityConstants.FIELD_SPICE_ORGANIZATION_ID));
        String status = SimpleAppRequestBodies.scalar(entry.get(SimpleAppSpiceFacilityConstants.FIELD_SIMPLE_APP_STATUS));
        String problem = problemOf(entry, siteId, siteName, organizationId, status);
        if (problem == null && firstLineOfSite.containsKey(siteId)) {
            problem = "duplicate of entry " + firstLineOfSite.get(siteId) + " (same spice_site_id)";
        }
        if (problem != null) {
            return invalidRow(line, siteId, siteName, organizationId, status, problem);
        }
        firstLineOfSite.put(siteId, line);
        return new SiteLine(line, siteId, siteName, organizationId, status.toUpperCase(Locale.ROOT), null, null);
    }

    private static String problemOf(JsonNode entry, Long siteId, String siteName, String organizationId, String status) {
        for (Iterator<String> names = entry.fieldNames(); names.hasNext(); ) {
            String name = names.next();
            if (!SimpleAppSpiceFacilityConstants.RECORD_FIELDS.contains(name)) {
                return "unknown field '" + SimpleAppRequestBodies.clip(name, MAX_ECHOED_NAME_LENGTH) + "'";
            }
        }
        if (siteId == null) {
            return "spice_site_id is required: the SPICE site id (a positive whole number)";
        }
        if (siteName == null || siteName.length() > SimpleAppSpiceFacilityConstants.MAX_SITE_NAME_LENGTH) {
            return "spice_site_name is required (1-" + SimpleAppSpiceFacilityConstants.MAX_SITE_NAME_LENGTH + " characters)";
        }
        if (organizationId == null || organizationId.length() > SimpleAppSpiceFacilityConstants.MAX_ORGANIZATION_ID_LENGTH
                || organizationId.chars().anyMatch(Character::isWhitespace)) {
            return "spice_organization_id is required: the SimpleApp facility id SPICE used (1-"
                    + SimpleAppSpiceFacilityConstants.MAX_ORGANIZATION_ID_LENGTH + " characters, no spaces)";
        }
        if (!SimpleAppSpiceLinkConstants.SIMPLE_APP_STATUSES.contains(status == null ? null : status.toUpperCase(Locale.ROOT))) {
            return "simple_app_status is required: SUCCESS or FAILURE";
        }
        return null;
    }

    private static SiteLine invalidRow(int line, Long siteId, String siteName, String organizationId,
            String status, String reason) {
        return new SiteLine(line, siteId,
                SimpleAppRequestBodies.clip(siteName, SimpleAppSpiceFacilityConstants.MAX_SITE_NAME_LENGTH),
                SimpleAppRequestBodies.clip(organizationId, SimpleAppSpiceFacilityConstants.MAX_ORGANIZATION_ID_LENGTH),
                SimpleAppRequestBodies.clip(status, SimpleAppSpiceFacilityConstants.MAX_STATUS_LENGTH),
                SimpleAppSpiceLinkConstants.OUTCOME_INVALID,
                SimpleAppRequestBodies.clip(reason, SimpleAppSpiceLinkConstants.MAX_ROW_REASON_LENGTH));
    }

    // ---- CSV ----------------------------------------------------------------------------------------------------------

    private static void appendLine(StringBuilder csv, List<String> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                csv.append(CSV_SEPARATOR);
            }
            csv.append(csvCell(values.get(i)));
        }
        csv.append(CSV_LINE_END);
    }

    /** RFC 4180 quoting, plus an apostrophe before a value a spreadsheet would run as a formula. */
    static String csvCell(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String text = SimpleAppSpiceFacilityConstants.CSV_FORMULA_PREFIXES.contains(value.charAt(0)) ? CSV_FORMULA_GUARD + value : value;
        boolean quote = text.contains(CSV_SEPARATOR) || text.contains(CSV_QUOTE) || text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0;
        return quote ? CSV_QUOTE + text.replace(CSV_QUOTE, CSV_QUOTE + CSV_QUOTE) + CSV_QUOTE : text;
    }
}
