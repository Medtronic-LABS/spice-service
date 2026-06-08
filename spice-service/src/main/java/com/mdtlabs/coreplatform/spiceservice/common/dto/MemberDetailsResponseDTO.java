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

    // member/pregnancyInfos reference non-Serializable DTOs; this response is JSON-only
    // (never Java-serialized), so transient satisfies Serializable without a cascade.
    private transient HouseholdMemberDTO member;

    private List<FollowUpDTO> followUps;

    private transient List<PregnancyInfo> pregnancyInfos;

    private List<AssessmentHistoryItemDTO> assessmentHistory;
}
