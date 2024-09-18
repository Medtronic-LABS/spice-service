package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.ArrayList;
import java.util.List;

/**
 * This class is a Data Transfer object for NCD medical review response.
 * 
 * @author Karthick M
 *
 */
@Data
public class NcdMedicalReviewResponse {

   
    private Boolean isSigned;

    private String medicalReviewFrequency;

    private Boolean isPregnant;

    private Boolean isInitialPregnancyReview;

    private Date lastMenstrualPeriodDate;

    private Date estimatedDeliveryDate;

    private List<String> physicalExams = new ArrayList<>();

    private List<String> complaints = new ArrayList<>();

    private String physicalExamComments;

    private String compliantComments;

    private Date reviewedAt;

    private String clinicalNote;  

    private List<String> comorbities = new ArrayList<>();

    private List<String> complications = new ArrayList<>();
    
}
