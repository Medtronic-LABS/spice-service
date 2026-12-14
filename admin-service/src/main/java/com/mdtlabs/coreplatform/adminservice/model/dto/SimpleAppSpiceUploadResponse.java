package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * <p>
 * The answer to a SPICE patient or facility upload: the counts per outcome and per warning, and every line that did not link.
 * A dry run ({@code dry_run: true}) stored nothing; a live upload stored every line in the identity map ({@code mapping_id}):
 * matched = VALIDATED, not matched = INVALID with the outcome as its {@code error_code}; {@code released_rows} counts the held
 * outbox rows it released (empty for a dry run).
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public record SimpleAppSpiceUploadResponse(
        @JsonProperty("partition_id") int partitionId,
        @JsonProperty("district") String district,
        @JsonProperty("dry_run") boolean dryRun,
        @JsonProperty("record_count") int recordCount,
        @JsonProperty("outcome_counts") Map<String, Long> outcomeCounts,
        @JsonProperty("warning_counts") Map<String, Long> warningCounts,
        @JsonProperty("lines") List<Line> lines,
        @JsonProperty("released_rows") Integer releasedRows) {

    /** One line of the upload that did not link. */
    public record Line(
            @JsonProperty("line_number") int lineNumber,
            @JsonProperty("spice_id") String spiceId,
            @JsonProperty("uhis_id") String uhisId,
            @JsonProperty("outcome") String outcome,
            @JsonProperty("warning") String warning,
            @JsonProperty("reason") String reason,
            @JsonProperty("mapping_id") Long mappingId) {
    }

    /** The same answer, naming the district. */
    public SimpleAppSpiceUploadResponse withDistrict(String districtName) {
        return new SimpleAppSpiceUploadResponse(partitionId, districtName, dryRun, recordCount, outcomeCounts, warningCounts, lines,
                releasedRows);
    }
}
