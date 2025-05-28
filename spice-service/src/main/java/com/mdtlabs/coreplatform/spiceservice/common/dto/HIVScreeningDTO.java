package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

@Data
public class HIVScreeningDTO {

    private String id;

    private List<String> historyList;

    private List<String> populationTypeList;

    private String otherPopulationType;

    private String isHIVTestedBefore;

    private String hivTestDuration;

    private String hivSyphilisDuoTest;

    private String hbsAGTest;

    private String a1TestResult;

    private String a2TestResult;

    private String a3TestResult;

    private String entryPoint;

    private Double height;

    private Double weight;

    private Double bmi;

    private String cvdRisk;

    private EncounterDetailsDTO encounter;

    private String screeningType;

    private Date lastMenstrualPeriod;

    private Integer gestationalInWeeks;

    private Date expectedDateOfDelivery;

    private String clinicalNotes;

    private String otherEntryPoint;

    private Boolean isConsentGiven;

}
