package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * Slim projection of HealthFacilityDTO for the nearestHealthFacilities field in
 * the mobile user-data response. Contains only fields consumed by the Android client;
 * omits clinicalWorkflows, customizedWorkflows, coordinates, and locale fields.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NearestHealthFacilityDTO {

    private Long id;

    private String name;

    private String type;

    private Long tenantId;

    private String fhirId;

    private DistrictDTO district;

    private ChiefdomDTO chiefdom;

    private Long chiefdomId;

    private String phuFocalPersonNumber;

    private List<LinkedVillageDTO> linkedVillages;

    @Data
    public static class LinkedVillageDTO {
        private Long id;
    }

    @Data
    public static class DistrictDTO {
        private Long id;
    }

    @Data
    public static class ChiefdomDTO {
        private Long id;
    }
}
