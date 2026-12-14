package com.mdtlabs.coreplatform.adminservice.controller;

import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceFacilityConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppSpiceFacilityService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppRequestBodies;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;

/**
 * <p>
 * SPICE facility link API and export of the UHIS facilities without a SimpleApp facility mapping (nginx:
 * {@code /admin-service/simpleapp-integration/...}). Everything an upload needs is in the JSON request body.
 * </p>
 * <ul>
 *   <li>{@code POST /simpleapp-integration/spice-facilities}: upload the migration team's facility records for one district,
 *       matched at once → 200 with the report ({@code dry_run: true} stores nothing)</li>
 *   <li>{@code GET /simpleapp-integration/spice-facilities/{partitionId}?status=&error_code=&offset=&limit=}: the district's SPICE
 *       sites as the facility identity map holds them, and its last live upload</li>
 *   <li>{@code GET /simpleapp-integration/facilities/unmapped?partition_id=}: CSV of active UHIS facilities with no active
 *       SimpleApp facility mapping (read-only)</li>
 * </ul>
 * <p>
 * Security: {@code api_role_permission} (SUPER_ADMIN, user-service {@code V2026_12_01_001}) plus an explicit SUPER_ADMIN check in
 * the service.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
@RestController
@RequestMapping(SimpleAppSpiceFacilityConstants.BASE_PATH)
public class SimpleAppSpiceFacilityController {

    private final SimpleAppSpiceFacilityService facilityService;
    private final int maxRequestBytes;

    public SimpleAppSpiceFacilityController(SimpleAppSpiceFacilityService facilityService,
            @Value(SimpleAppSpiceLinkConstants.PROP_MAX_REQUEST_BYTES) int maxRequestBytes) {
        this.facilityService = facilityService;
        this.maxRequestBytes = maxRequestBytes;
    }

    @PostMapping(SimpleAppSpiceFacilityConstants.UPLOAD_PATH)
    public ResponseEntity<SimpleAppSpiceUploadResponse> upload(HttpServletRequest request) {
        // Refused before the body is read: a non-SUPER_ADMIN token must not make the service buffer up to the body limit.
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON)
                .body(facilityService.upload(SimpleAppRequestBodies.readJson(request, maxRequestBytes)));
    }

    @GetMapping(SimpleAppSpiceFacilityConstants.REPORT_PATH)
    public ResponseEntity<SimpleAppSpiceReportResponse> getReport(
            @PathVariable(SimpleAppSpiceLinkConstants.PATH_PARTITION_ID) String partitionId,
            @RequestParam(name = SimpleAppSpiceLinkConstants.PARAM_STATUS, required = false) String status,
            @RequestParam(name = SimpleAppSpiceLinkConstants.PARAM_ERROR_CODE, required = false) String errorCode,
            @RequestParam(name = SimpleAppSpiceLinkConstants.PARAM_OFFSET, required = false) Integer offset,
            @RequestParam(name = SimpleAppSpiceLinkConstants.PARAM_LIMIT, required = false) Integer limit) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON)
                .body(facilityService.getReport(partitionId, status, errorCode, offset, limit));
    }

    @GetMapping(SimpleAppSpiceFacilityConstants.EXPORT_PATH)
    public ResponseEntity<byte[]> exportUnmapped(
            @RequestParam(name = SimpleAppSpiceFacilityConstants.PARAM_PARTITION_ID, required = false) String partitionId) {
        Integer partition = partitionId == null || partitionId.isBlank() ? null : parsePartition(partitionId.trim());
        byte[] csv = facilityService.exportUnmappedFacilitiesCsv(partition).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.parseMediaType(SimpleAppSpiceFacilityConstants.CSV_MEDIA_TYPE), StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(SimpleAppSpiceFacilityConstants.CSV_FILE_NAME).build().toString())
                .body(csv);
    }

    private static Integer parsePartition(String partitionId) {
        if (partitionId.length() > String.valueOf(Integer.MAX_VALUE).length()
                || !SimpleAppSpiceLinkConstants.DIGITS.matcher(partitionId).matches()) {
            throw SimpleAppRequestBodies.invalid("partition_id must be the district's code (its FHIR partition id), a positive number");
        }
        long value = Long.parseLong(partitionId);
        if (value < 1 || value > Integer.MAX_VALUE) {
            throw SimpleAppRequestBodies.invalid("partition_id must be the district's code (its FHIR partition id), a positive number");
        }
        return (int) value;
    }
}
