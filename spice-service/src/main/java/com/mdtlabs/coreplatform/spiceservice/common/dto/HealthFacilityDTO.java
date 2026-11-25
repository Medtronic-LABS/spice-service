package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;

/**
 * This DTO class for healthfacility entity.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HealthFacilityDTO {

    private Long id;

    private String name;

    private String type;

    private ChiefdomDTO chiefdom;

    private DistrictDTO district;

    private String latitude;

    private String longitude;

    private String postalCode;

    private String language;

    private Long tenantId;

    private String fhirId;

    private List<ClinicalWorkflow> clinicalWorkflows;

    private List<ClinicalWorkflow> customizedWorkflows;

    private String phuFocalPersonNumber;

    private List<VillageDTO> linkedVillages;

    private String phuFocalPersonName;

    @Data
    public static class ChiefdomDTO {
        private Long id;

        private String name;

        private String code;

        private Long countryId;

        private Long districtId;

        private Boolean isDistrictChiefdom;

        /**
         * Set only on the Nurse's static-data upazila list: {@code true} for the Nurse's own upazila
         * (the default health facility's chiefdom), {@code false} for the other upazilas of the district.
         * Omitted from JSON when unset so every other chiefdom payload is unchanged.
         */
        @JsonInclude(JsonInclude.Include.NON_NULL)
        private Boolean isDefault;

    }

    @Data
    public static class DistrictDTO {
        private Long id;

        private String name;

        private String code;

        private Long countryId;

        private Long countyId;

        public void setDivisionId(Long divisionId) {
            this.countyId = divisionId;
        }

        @JsonProperty("divisionId")
        public Long getDivisionId() {
            return countyId;
        }
    }
}
