package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceReportRepository;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppRequestBodies;

/**
 * <p>
 * What the SPICE patient and facility upload APIs share: the district check and the district report read from the identity map
 * and the district row. Patient and facility linking do not call simple-app-service.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Component
public class SimpleAppSpiceUploadSupport {

    private final SimpleAppSpiceReportRepository reports;

    public SimpleAppSpiceUploadSupport(SimpleAppSpiceReportRepository reports) {
        this.reports = reports;
    }

    /** The district's name; 404 when no district has the code. */
    public String requireDistrict(int partitionId) {
        return reports.districtNameOf(partitionId).orElseThrow(() -> new SimpleAppIntegrationException(HttpStatus.NOT_FOUND,
                SimpleAppIntegrationConstants.ERR_NOT_FOUND, "No district has the code " + partitionId
                        + ": partition_id is the district's code (its FHIR partition id)"));
    }

    /** The district code of a path; 400 when it is not a positive number. */
    public static int requirePartitionId(String partitionId) {
        if (partitionId == null || !SimpleAppSpiceLinkConstants.DIGITS.matcher(partitionId).matches() || partitionId.length() > 9) {
            throw SimpleAppRequestBodies.invalid("The district code (partition id) must be a positive number");
        }
        return Integer.parseInt(partitionId);
    }

    /**
     * The district's rows of one upload kind in its identity map.
     *
     * @param status    optional mapping status filter (CANDIDATE, VALIDATED, CORRECTED, INVALID, SUPERSEDED)
     * @param errorCode optional error code filter (e.g. NO_MATCH)
     */
    public SimpleAppSpiceReportResponse report(SimpleAppSpiceReportRepository.Kind kind, int partitionId, String district, String status,
            String errorCode, Integer offset, Integer limit) {
        int from = offset == null ? 0 : offset;
        int size = limit == null ? SimpleAppSpiceLinkConstants.DEFAULT_ROW_LIMIT : limit;
        if (from < 0 || size < 1 || size > SimpleAppSpiceLinkConstants.MAX_ROW_LIMIT) {
            throw SimpleAppRequestBodies.invalid("offset must be 0 or more and limit 1-" + SimpleAppSpiceLinkConstants.MAX_ROW_LIMIT);
        }
        String statusFilter = status == null || status.isBlank() ? null : status.trim().toUpperCase(Locale.ROOT);
        if (statusFilter != null && !SimpleAppSpiceLinkConstants.MAPPING_STATUSES.contains(statusFilter)) {
            throw SimpleAppRequestBodies.invalid("status must be one of " + SimpleAppSpiceLinkConstants.MAPPING_STATUSES);
        }
        String errorFilter = errorCode == null || errorCode.isBlank() ? null : errorCode.trim().toUpperCase(Locale.ROOT);
        if (errorFilter != null && !SimpleAppSpiceLinkConstants.ERROR_CODE.matcher(errorFilter).matches()) {
            throw SimpleAppRequestBodies.invalid("error_code must be an upper-case code such as NO_MATCH");
        }
        return new SimpleAppSpiceReportResponse(partitionId, district,
                reports.statusCounts(kind, partitionId), statusFilter, errorFilter, from, size,
                reports.rows(kind, partitionId, statusFilter, errorFilter, from, size));
    }
}
