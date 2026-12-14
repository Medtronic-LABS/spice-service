package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * <p>
 * A district backfill run: the scope from the request, its status, and the counters fhir-server's backfill job keeps.
 * </p>
 *
 * @param status REQUESTED (waiting for fhir-server), RUNNING, COMPLETED or FAILED ({@code last_error} says why)
 * @author UHIS Team
 * @since Nov 30, 2026
 */
public record SimpleAppBackfillRunResponse(
        @JsonProperty("run_id") long runId,
        @JsonProperty("partition_id") Integer partitionId,
        @JsonProperty("resource_types") List<String> resourceTypes,
        @JsonProperty("status") String status,
        @JsonProperty("batch_size") int batchSize,
        @JsonProperty("max_batches") int maxBatches,
        @JsonProperty("actor") String actor,
        @JsonProperty("reason") String reason,
        @JsonProperty("scanned") long scanned,
        @JsonProperty("created_rows") long createdRows,
        @JsonProperty("advanced_rows") long advancedRows,
        @JsonProperty("unchanged_rows") long unchangedRows,
        @JsonProperty("skipped_deleted") long skippedDeleted,
        @JsonProperty("skipped_invalid") long skippedInvalid,
        @JsonProperty("held_by_district") long heldByDistrict,
        @JsonProperty("mapping_unresolved") long mappingUnresolved,
        @JsonProperty("skipped_baseline") long skippedBaseline,
        @JsonProperty("skipped_no_cutoff") long skippedNoCutoff,
        @JsonProperty("batches") long batches,
        @JsonProperty("last_error") String lastError,
        @JsonProperty("started_at") String startedAt,
        @JsonProperty("updated_at") String updatedAt,
        @JsonProperty("finished_at") String finishedAt) {
}
