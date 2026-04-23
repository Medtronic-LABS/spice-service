package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * This DTO class for PNC mother observation.
 *
 * @author Karthick M created on Mar 11, 2024
 */
@Data
public class PncMotherDTO {

    private List<String> pncMotherSigns;

    private String otherSigns;

    private Date dateOfDelivery;

    private String noOfNeonates;

    private String neonatePatientId;

    private String neonatePatientReferenceId;

    private Boolean fatherPresent;

    private Boolean exclusivelyBreastfeeding;

    private List<DiagnosisDTO.DiseaseDTO> diagnosis;

    private Boolean sleepsUnderBedNet;

    private Boolean chlorhexidine;

    private long visitNo;

    private String neonateOutcome;

    /**
     * Raw illness block from request/response.
     * JSON path: assessmentDetails.pncMother.pncIllness
     */
    private Map<String, Object> pncIllness;

    /**
     * Raw risk block used by FHIR mapper.
     * Request JSON path: assessmentDetails.pncMother.motherRisks
     */
    @JsonIgnore
    private Map<String, Object> motherRisks;

    /**
     * Raw gaps list used by FHIR mapper.
     * Request JSON path: assessmentDetails.pncMother.pncGaps
     */
    @JsonIgnore
    private List<String> pncGaps;

    /**
     * Nested pregnancy history details for PNC mother flow.
     * Mirrors the incoming JSON: pncMother.pregnancyHistory.{gravida, parity, livingChildren}
     */
    private PregnancyHistory pregnancyHistory;

    /**
     * Nested maternal health assessment details for PNC mother flow.
     * Mirrors the incoming JSON: pncMother.maternalHealthAssessment.{...}
     */
    private MaternalHealthAssessment maternalHealthAssessment;

    /**
     * Nested postpartum contraception details for PNC mother flow.
     * Mirrors the incoming JSON: pncMother.postpartumContraception.familyPlanningMethods
     */
    private PostpartumContraception postpartumContraception;

    @JsonProperty("pncVisitNo")
    public long getPncVisitNo() {
        return visitNo;
    }

    @JsonProperty("pncVisitNo")
    public void setPncVisitNo(long pncVisitNo) {
        this.visitNo = pncVisitNo;
    }

    @JsonProperty("visitNo")
    public void setVisitNoAlias(long visitNo) {
        this.visitNo = visitNo;
    }

    @JsonProperty("highRiskMother")
    public Map<String, Object> getHighRiskMother() {
        return motherRisks;
    }

    @JsonProperty("highRiskMother")
    public void setHighRiskMother(Map<String, Object> highRiskMother) {
        this.motherRisks = highRiskMother;
    }

    @JsonProperty("motherRisks")
    public void setMotherRisksAlias(Map<String, Object> motherRisks) {
        this.motherRisks = motherRisks;
    }

    @JsonProperty("gapsInPnc")
    public List<String> getGapsInPnc() {
        return pncGaps;
    }

    @JsonProperty("gapsInPnc")
    public void setGapsInPnc(List<String> gapsInPnc) {
        this.pncGaps = gapsInPnc;
    }

    @JsonProperty("pncGaps")
    public void setPncGapsAlias(List<String> pncGaps) {
        this.pncGaps = pncGaps;
    }

    @JsonProperty("gravida")
    public Integer getGravida() {
        return pregnancyHistory != null ? pregnancyHistory.getGravida() : null;
    }

    @JsonProperty("gravida")
    public void setGravida(Integer gravida) {
        ensurePregnancyHistory().setGravida(gravida);
    }

    @JsonProperty("parity")
    public Integer getParity() {
        return pregnancyHistory != null ? pregnancyHistory.getParity() : null;
    }

    @JsonProperty("parity")
    public void setParity(Integer parity) {
        ensurePregnancyHistory().setParity(parity);
    }

    @JsonProperty("numberOfLivingChildren")
    public Integer getNumberOfLivingChildren() {
        return pregnancyHistory != null ? pregnancyHistory.getLivingChildren() : null;
    }

    @JsonProperty("numberOfLivingChildren")
    public void setNumberOfLivingChildren(Integer numberOfLivingChildren) {
        ensurePregnancyHistory().setLivingChildren(numberOfLivingChildren);
    }

    @JsonProperty("livingChildren")
    public void setLivingChildrenAlias(Integer livingChildren) {
        ensurePregnancyHistory().setLivingChildren(livingChildren);
    }

    private PregnancyHistory ensurePregnancyHistory() {
        if (pregnancyHistory == null) {
            pregnancyHistory = new PregnancyHistory();
        }
        return pregnancyHistory;
    }

    @Data
    public static class PregnancyHistory {

        private Integer gravida;

        private Integer parity;

        private Integer livingChildren;
    }

    @Data
    public static class MaternalHealthAssessment {

        private String gdmPatient;

        private String bloodSugar;

        private String edema;

        private String diastolicUnit;

        private List<String> postpartumDangerSigns;

        private String hemoglobinUnit;

        private Double hemoglobin;

        private String pulseUnit;

        private String systolicUnit;

        private Double randomBloodSugar;

        private String vitaminAConsumed;

        private String temperatureUnit;

        private String urinaryBilirubin;

        private Double temperature;

        private String dmPatient;

        private String onTreatmentHtnEclampsia;

        private Integer daysSinceDelivery;

        private String urinaryAlbumin;

        private String htnPatient;

        private String ifaTabletsProvided;

        private String calciumTabletsConsumed;

        private String fastingBloodSugarUnit;

        private Double weight;

        private String calciumTabletsProvided;

        private String systolic;

        private String diastolic;

        private String pulse;

        private String randomBloodSugarUnit;

        private String eclampsia;

        private String onTreatmentDmGdm;

        private String ifaTabletsConsumed;

        private String weightUnit;
    }

    @Data
    public static class PostpartumContraception {

        private String familyPlanningMethods;
    }
}
