package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * <p>
 * A district's SPICE patient link or SPICE facility mapping as it stands: the count of its identity map rows per status (an
 * INVALID row counted under {@code INVALID:<error_code>}) and one page of the rows (optionally only one status / error
 * code). Superseded rows (history) are left out.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public record SimpleAppSpiceReportResponse(
        @JsonProperty("partition_id") int partitionId,
        @JsonProperty("district") String district,
        @JsonProperty("status_counts") Map<String, Long> statusCounts,
        @JsonProperty("status") String status,
        @JsonProperty("error_code") String errorCode,
        @JsonProperty("offset") int offset,
        @JsonProperty("limit") int limit,
        @JsonProperty("rows") List<Row> rows) {

    /**
     * One identity map row of the district.
     *
     * @param spiceId     the SPICE legacy id (patient: SPICE FHIR Patient id; facility: SPICE organisation id)
     * @param uhisFhirId  {@code Patient/<id>} or {@code Organization/<id>}; empty when nothing in UHIS matched
     * @param simpleAppId the SimpleApp patient / facility id of a matched row
     */
    public record Row(
            @JsonProperty("mapping_id") long mappingId,
            @JsonProperty("spice_id") String spiceId,
            @JsonProperty("uhis_fhir_id") String uhisFhirId,
            @JsonProperty("simpleapp_id") String simpleAppId,
            @JsonProperty("mapping_status") String mappingStatus,
            @JsonProperty("error_code") String errorCode,
            @JsonProperty("error_message") String errorMessage,
            @JsonProperty("updated_at") String updatedAt) {
    }
}
