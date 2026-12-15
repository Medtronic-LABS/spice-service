package com.mdtlabs.coreplatform.adminservice.service;

import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;

/**
 * <p>
 * The SPICE patient link of a district: upload (dry run or live) and report.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 27, 2026
 */
public interface SimpleAppSpiceLinkService {

    /** Checks and matches an upload; a real one is stored in the patient identity map, a dry run only reported. */
    SimpleAppSpiceUploadResponse upload(byte[] body);

    /** The district's SPICE patients as the patient identity map holds them, and its last live upload. */
    SimpleAppSpiceReportResponse getReport(String partitionId, String status, String errorCode, Integer offset, Integer limit);

}
