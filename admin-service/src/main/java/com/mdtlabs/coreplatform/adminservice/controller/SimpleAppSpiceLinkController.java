package com.mdtlabs.coreplatform.adminservice.controller;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppSpiceLinkService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;

/**
 * <p>
 * SPICE patient link API (nginx: {@code /admin-service/simpleapp-integration/spice-patients}). Everything the call needs is in
 * the JSON request body; no custom header is read.
 * </p>
 * <ul>
 *   <li>{@code POST /simpleapp-integration/spice-patients}: upload the migration team's records for one district, matched at once →
 *       200 with the report ({@code dry_run: true} stores nothing; otherwise every SPICE patient is stored in the patient identity
 *       map)</li>
 *   <li>{@code GET /simpleapp-integration/spice-patients/{partitionId}?status=&error_code=&offset=&limit=}: the district's SPICE
 *       patients as the identity map holds them, and its last live upload</li>
 * </ul>
 * <p>
 * Security: {@code api_role_permission} (SUPER_ADMIN, user-service {@code V2026_12_01_001}) plus an explicit SUPER_ADMIN check in
 * the service.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 27, 2026
 */
@RestController
@RequestMapping(SimpleAppSpiceLinkConstants.BASE_PATH)
public class SimpleAppSpiceLinkController {

    private final SimpleAppSpiceLinkService spiceLinkService;
    private final int maxRequestBytes;

    public SimpleAppSpiceLinkController(SimpleAppSpiceLinkService spiceLinkService,
            @Value(SimpleAppSpiceLinkConstants.PROP_MAX_REQUEST_BYTES) int maxRequestBytes) {
        this.spiceLinkService = spiceLinkService;
        this.maxRequestBytes = maxRequestBytes;
    }

    @PostMapping
    public ResponseEntity<SimpleAppSpiceUploadResponse> upload(HttpServletRequest request) {
        // Refused before the body is read: a non-SUPER_ADMIN token must not make the service buffer up to the body limit.
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON)
                .body(spiceLinkService.upload(readJsonBody(request)));
    }

    @GetMapping(SimpleAppSpiceLinkConstants.REPORT_PATH)
    public ResponseEntity<SimpleAppSpiceReportResponse> getReport(
            @PathVariable(SimpleAppSpiceLinkConstants.PATH_PARTITION_ID) String partitionId,
            @RequestParam(name = SimpleAppSpiceLinkConstants.PARAM_STATUS, required = false) String status,
            @RequestParam(name = SimpleAppSpiceLinkConstants.PARAM_ERROR_CODE, required = false) String errorCode,
            @RequestParam(name = SimpleAppSpiceLinkConstants.PARAM_OFFSET, required = false) Integer offset,
            @RequestParam(name = SimpleAppSpiceLinkConstants.PARAM_LIMIT, required = false) Integer limit) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON)
                .body(spiceLinkService.getReport(partitionId, status, errorCode, offset, limit));
    }

    private byte[] readJsonBody(HttpServletRequest request) {
        if (!isJson(request.getContentType())) {
            throw new SimpleAppIntegrationException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, SimpleAppIntegrationConstants.ERR_UNSUPPORTED_MEDIA_TYPE,
                    "The request must be sent as " + MediaType.APPLICATION_JSON_VALUE + " (only JSON is accepted)");
        }
        if (request.getContentLengthLong() > maxRequestBytes) {
            throw tooLarge();
        }
        try {
            byte[] body = request.getInputStream().readNBytes(maxRequestBytes + 1);
            if (body.length > maxRequestBytes) {
                throw tooLarge();
            }
            return body;
        } catch (IOException _) {
            throw new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST,
                    "The request body could not be read");
        }
    }

    private static boolean isJson(String contentType) {
        if (contentType == null) {
            return false;
        }
        try {
            return MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(contentType));
        } catch (InvalidMediaTypeException _) {
            return false;
        }
    }

    private SimpleAppIntegrationException tooLarge() {
        return new SimpleAppIntegrationException(HttpStatus.CONTENT_TOO_LARGE, SimpleAppIntegrationConstants.ERR_BODY_TOO_LARGE,
                "The request body is larger than " + maxRequestBytes + " bytes");
    }
}
