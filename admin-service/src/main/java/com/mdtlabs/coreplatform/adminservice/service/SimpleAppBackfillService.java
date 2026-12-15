package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;

import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppBackfillRunResponse;

/**
 * <p>
 * The district backfill API: requests a backfill of one district (district, batch size, batch limit and reason in the request
 * body; the resource types from {@code SIMPLEAPP_BACKFILL_RESOURCE_TYPES}), and reports runs.
 * fhir-server's backfill job does the work. SUPER_ADMIN only.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
public interface SimpleAppBackfillService {

    /**
     * @param body JSON object: {@code partition_id}, {@code reason}, optional {@code batch_size} and {@code max_batches}; the
     *             resource types are configured ({@code SIMPLEAPP_BACKFILL_RESOURCE_TYPES}), never sent
     */
    SimpleAppBackfillRunResponse request(byte[] body);

    SimpleAppBackfillRunResponse getRun(String runId);

    /**
     * @param partitionId the district code to filter on, or null for every district
     */
    List<SimpleAppBackfillRunResponse> listRuns(String partitionId, Integer limit);
}
