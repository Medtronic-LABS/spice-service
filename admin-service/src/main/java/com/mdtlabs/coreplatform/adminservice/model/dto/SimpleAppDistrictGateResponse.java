package com.mdtlabs.coreplatform.adminservice.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * <p>
 * One district as the API returns it: its gate ({@code mode}, null with {@code configured=false} when only a cutoff is set)
 * and its migration cutoff ({@code migration_cutoff} and {@code cutoff_*}, absent when none is set). {@code changed} and
 * {@code released_rows} are only set in the answer to a change: {@code changed} is false when the district already had that
 * mode and cutoff (nothing was written), {@code released_rows} counts the outbox rows released (parked by the gate and
 * released by going LIVE, plus rows held for the missing cutoff and released by setting it).
 * </p>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SimpleAppDistrictGateResponse(
        @JsonProperty("partition_id") int partitionId,
        @JsonProperty("district_code") String districtCode,
        @JsonProperty("mode") String mode,
        @JsonProperty("configured") boolean configured,
        @JsonProperty("updated_by") String updatedBy,
        @JsonProperty("reason") String reason,
        @JsonProperty("updated_at") String updatedAt,
        @JsonProperty("migration_cutoff") String migrationCutoff,
        @JsonProperty("cutoff_updated_by") String cutoffUpdatedBy,
        @JsonProperty("cutoff_reason") String cutoffReason,
        @JsonProperty("cutoff_updated_at") String cutoffUpdatedAt,
        @JsonProperty("changed") Boolean changed,
        @JsonProperty("released_rows") Integer releasedRows) {
}
