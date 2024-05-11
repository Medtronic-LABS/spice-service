package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * <p>
 * DTO class for Medical Review History Details.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since May 09, 2024
 */

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MedicalReviewHistoryDTO {

    private String encounterId;

    private String patientId;

    private String patientReference;

    private String patientStatus;

    private Date dateOfReview;

    private GeneralMedicalReviewSummaryDetailsDTO generalMedicalReviewSummaryDetails;

    private Map<String, Object> iccmSummary;

    private MedicalReviewPregnancySummaryDetailsDTO pregnancySummaryDetails;

    private PncMedicalReviewDTO pncMedicalReviewDTO;

    private List<Map<String, Object>> history;

    private Date nextVisitDate;

    private String type;

    private String visitNumber;

}
