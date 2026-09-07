package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Summary DTO.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class SummaryDTO {

    private String notes;

    private Date nextVisitDate;

    private String referredSite;

    private String referredSiteId;

    private String referralFacilityType;

    private Boolean isTakenToClinic;

    private String malnutritionCondition;

    private String coughCondition;

    private String feverCondition;

    private String diarrheaCondition;

    private List<String> matchedLogicIds;
}
