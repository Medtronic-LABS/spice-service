package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.*;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Program;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO.DistrictDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO.ChiefdomDTO;

import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import lombok.Data;

/**
 * This a DTO class for user static data.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StaticUserDataResponseDTO {
    
    /** UHIS-3199: current config:version; null (omitted) when config.version.enabled is off. */
    private Long configVersion;

    private List<NearestHealthFacilityDTO> nearestHealthFacilities;

    private List<VillageDTO> villages;

    private List<ShasthyaShebikaDTO> shasthyaShebikas;

    /**
     * For program/field organizers: Shasthya Kormis sharing allocated villages (user–village only), slim payload.
     */
    private List<ShasthyaKormiUserSummaryDTO> shasthyaKormis;

    private HealthFacilityDTO defaultHealthFacility;

    private Menu menu;

    private UserResponseDTO userProfile;

    private Set<ClinicalWorkflow> clinicalWorkflows;

    private Set<Long> workflowIds;

    private Map<String, String> consentForm;

    private List<HealthFacilityDTO> userHealthFacilities;

    private List<UserResponseDTO> mobileUsers;

    private List<HealthFacilityDTO> healthFacilities;

    private Boolean smartAncEnabled;

    private List<FrequencyDTO> frequency;

    private List<DistrictDTO> districts;

    private List<ChiefdomDTO> chiefdoms;

    private List<DivisionSummaryDTO> divisions;

    private List<Map<String, String>> identityTypes;

    private List<Program> programs;

    private List<Culture> cultures;

    private int remainingAttemptsCount;

    /**
     * Follow-up call retry limit per list type (SCREENED, OVERDUE, MISSED_VISIT, LTF),
     * from {@code app.followup.retry-attempts.*}.
     */
    private Map<String, Integer> remainingAttemptsCountByType;

    private List<String> medicationInstructions;

    private List<String> appTypes;

    private List<SubVillageDTO> subVillages;

    /**
     * Backend feature flags on for this user, e.g. {@code FOLLOW_UP_LIST_V2}. On means the name is listed;
     * off means it is missing. Known flags: {@code FeatureFlag}; see {@code FeatureFlagService}.
     */
    private List<String> features;

}
