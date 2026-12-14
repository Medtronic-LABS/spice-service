package com.mdtlabs.coreplatform.adminservice.service;

import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;

/**
 * <p>
 * The SPICE facility mapping of a district (upload and report) and the export of the UHIS facilities that have no
 * SimpleApp facility mapping.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
public interface SimpleAppSpiceFacilityService {

    /** Checks and matches an upload; a real one is stored in the facility identity map, a dry run only reported. */
    SimpleAppSpiceUploadResponse upload(byte[] body);

    /** The district's SPICE sites as the facility identity map holds them, and its last live upload. */
    SimpleAppSpiceReportResponse getReport(String partitionId, String status, String errorCode, Integer offset, Integer limit);


    String exportUnmappedFacilitiesCsv(Integer partitionId);
}
