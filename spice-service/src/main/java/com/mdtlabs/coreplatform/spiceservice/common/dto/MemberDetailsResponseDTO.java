package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * Aggregated member profile for a single household member (RelatedPerson FHIR id).
 */
@Data
public class MemberDetailsResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private HouseholdMemberDTO member;

    private List<FollowUpDTO> followUps;

    private List<PregnancyInfo> pregnancyInfos;

    private List<AssessmentHistoryItemDTO> assessmentHistory;
}
