package com.mdtlabs.coreplatform.spiceservice.common.mapper;

import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.common.model.dto.spice.BioDataDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.DiagnosisDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientDetailDTO;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.model.entity.spice.BpLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.Patient;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientDiagnosis;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.repository.PatientTrackerRepository;

/**
 * This class is an mapper to map Entity and POJO used for Patient level
 * operations.
 *
 * @author Niraimathi S created on Feb 07, 2023
 *
 */
@Component
public class PatientMapper {

    @Autowired
    private PatientTrackerRepository patientTrackerRepository;

    /**
     * This method constructs Patient object data to enroll a new patient.
     *
     * @param bioData BioData DTO with patient bio data info
     * @param data    Request data with necessary data
     * @return Patient entity
     */
    public Patient setPatient(BioDataDTO bioData, EnrollmentRequestDTO data) {
        Patient patient = new Patient();
        if (!Objects.isNull(bioData)) {
            patient.setNationalId(bioData.getNationalId().toUpperCase());
            patient.setFirstName(bioData.getFirstName().toUpperCase());
            patient.setMiddleName(null == bioData.getMiddleName() ?
            		bioData.getMiddleName() : bioData.getMiddleName().toUpperCase());
            patient.setLastName(bioData.getLastName().toUpperCase());
            patient.setGender(data.getGender());
            patient.setPhoneNumber(bioData.getPhoneNumber());
            patient.setPhoneNumberCategory(bioData.getPhoneNumberCategory());
            patient.setCountryId(bioData.getCountry());
            patient.setCountyId(bioData.getCounty());
            patient.setSubCountyId(bioData.getSubCounty());
            patient.setLandmark(bioData.getLandmark());
            patient.setOccupation(bioData.getOccupation());
            patient.setLevelOfEducation(bioData.getLevelOfEducation());
            patient.setInsuranceStatus(bioData.getInsuranceStatus());
            patient.setInsuranceType(bioData.getInsuranceType());
            patient.setInsuranceId(bioData.getInsuranceId());
            patient.setOtherInsurance(bioData.getOtherInsurance());
            patient.setProgramId(bioData.getProgramId());
            patient.setInitial(bioData.getInitial());
        }
        if (!Objects.isNull(data.getBioMetrics())) {
            patient.setAge(data.getBioMetrics().getAge());
            patient.setGender(data.getBioMetrics().getGender());
            patient.setIsRegularSmoker(data.getBioMetrics().getIsRegularSmoker());
            patient.setIsPregnant(data.getBioMetrics().getIsPregnant());
        }
        patient.setSiteId(data.getSiteId());
        patient.setTenantId(data.getTenantId());
        patient.setDateOfBirth(data.getDateOfBirth());
        if (Objects.nonNull(data.getQrCode())) {
        	patient.setQrCode(data.getQrCode());
        }
        return patient;
    }

    /**
     * Sets the BpLog values from enrollment data.
     *
     * @param data - enrollment request Data
     * @param bpLog - BPLog data
     * @return BpLog - BpLog entity
     */
    public BpLog setBpLog(EnrollmentRequestDTO data, BpLog bpLog) {
        if (!Objects.isNull(bpLog.getId())) {
            bpLog.setUpdatedFromEnrollment(Constants.BOOLEAN_TRUE);
        } else {
            bpLog.setType(Constants.ENROLLMENT);
        }
        bpLog.setTenantId(data.getTenantId());
        bpLog.setCvdRiskLevel(data.getCvdRiskLevel());
        bpLog.setCvdRiskScore(data.getCvdRiskScore());
        bpLog.setIsRegularSmoker(data.getIsRegularSmoker());
        bpLog.setLatest(Constants.BOOLEAN_TRUE);
        return bpLog;
    }

    /**
     * This method maps the patientTracker object from enrolled patient Data.
     *
     * @param enrolledPatient - Enrolled Patient Details
     * @param requestData     - Enrollment request details
     * @param patientTracker  - patient tracker details
     * @return PatientTracker - PatientTracker Entity
     */
    public PatientTracker setPatientTracker(Patient enrolledPatient, EnrollmentRequestDTO requestData,
        PatientTracker patientTracker, Site site) {
        patientTracker.setNationalId(enrolledPatient.getNationalId().toUpperCase());
        patientTracker.setFirstName(enrolledPatient.getFirstName().toUpperCase());
        patientTracker.setLastName(enrolledPatient.getLastName().toUpperCase());
        patientTracker.setAge(enrolledPatient.getAge());
        patientTracker.setGender(enrolledPatient.getGender());
        patientTracker.setIsRegularSmoker(enrolledPatient.getIsRegularSmoker());
        patientTracker.setPhoneNumber(enrolledPatient.getPhoneNumber());
        patientTracker.setPatientId(enrolledPatient.getId());
        patientTracker.setPatientStatus(Constants.ENROLLED);
        patientTracker.setProgramId(enrolledPatient.getProgramId());
        patientTracker.setCountryId(enrolledPatient.getCountryId());
        patientTracker.setSiteId(enrolledPatient.getSiteId());
        patientTracker.setTenantId(enrolledPatient.getTenantId());
        patientTracker.setEnrollmentAt(new Date());
        patientTracker.setIsPregnant(enrolledPatient.getIsPregnant());
        patientTracker.setDateOfBirth(enrolledPatient.getDateOfBirth());
        patientTracker.setHeight(requestData.getBpLog().getHeight());
        patientTracker.setWeight(requestData.getBpLog().getWeight());
        patientTracker.setAvgSystolic(requestData.getBpLog().getAvgSystolic());
        patientTracker.setAvgDiastolic(requestData.getBpLog().getAvgDiastolic());
        patientTracker.setAvgPulse(requestData.getBpLog().getAvgPulse());
        patientTracker.setBmi(requestData.getBpLog().getBmi());
        patientTracker.setCvdRiskLevel(requestData.getCvdRiskLevel());
        patientTracker.setCvdRiskScore(requestData.getCvdRiskScore());
        patientTracker.setIsScreening(!Objects.isNull(patientTracker.getScreeningLogId()));
        patientTracker.setAccountId(site.getAccountId());
        patientTracker.setOperatingUnitId(site.getOperatingUnit().getId());
        if (Boolean.TRUE.equals(enrolledPatient.getIsPregnant()) ) {
        	if ((Objects.isNull(patientTracker.getIsPregnancyRisk()) || Boolean.FALSE.equals(patientTracker.getIsPregnancyRisk())) && 
        			(enrolledPatient.getAge() < 18 || enrolledPatient.getAge() > 35)) {
        		patientTracker.setIsPregnancyRisk(Constants.BOOLEAN_TRUE);
        	}
        } 
        
        if(enrolledPatient.getGender().equalsIgnoreCase(Constants.GENDER_MALE)){
        	patientTracker.setIsPregnancyRisk(null);
        }
        if (!StringUtils.isEmpty(requestData.getVillage())) {
            patientTracker.setVillage(requestData.getVillage());
        }
        if (Objects.nonNull(requestData.getQrCode())) {
            List<PatientTracker> patientTrackerWithQR = patientTrackerRepository.findByQrCode(requestData.getQrCode());
            if (!patientTrackerWithQR.isEmpty()) {
                throw new DataConflictException(1257);
            }
            patientTracker.setQrCode(requestData.getQrCode());
        }
        if (!Objects.isNull(requestData.getGlucoseLog())) {
            patientTracker.setGlucoseValue(requestData.getGlucoseLog().getGlucoseValue());
            patientTracker.setGlucoseUnit(requestData.getGlucoseLog().getGlucoseUnit());
            patientTracker.setGlucoseType(requestData.getGlucoseLog().getGlucoseType());
        }
        if (!Objects.isNull(requestData.getProvisionalDiagnosis())
            && !requestData.getProvisionalDiagnosis().isEmpty()) {
            patientTracker.setProvisionalDiagnosis(requestData.getProvisionalDiagnosis());

        }
        return patientTracker;
    }

    /**
     * Sets glucoseLog values for the patient enrollment response.
     *
     * @param data - Enrollment request data
     * @param glucoseLog - GlucoseLog data
     * @return GlucoseLog - GlucoseLog entity
     */
    public GlucoseLog setGlucoseLog(EnrollmentRequestDTO data, GlucoseLog glucoseLog) {
        if (!Objects.isNull(glucoseLog.getId())) {
            glucoseLog.setUpdatedFromEnrollment(Constants.BOOLEAN_TRUE);
        } else {
            glucoseLog.setType(Constants.ENROLLMENT);
        }
        glucoseLog.setTenantId(data.getTenantId());
        glucoseLog.setLatest(Constants.BOOLEAN_TRUE);
        return glucoseLog;
    }

    /**
     * Maps the patientDetailDTO from patient object.
     *
     * @param patient   - Patient details
     * @param virtualId - virtual Id
     * @return PatientDetailDTO - PatientDetailDTO details
     */
    public PatientDetailDTO setPatientDetailDto(Patient patient, Long virtualId) {
        PatientDetailDTO patientDetailDto = new PatientDetailDTO();
        patientDetailDto.setFirstName(patient.getFirstName().toUpperCase());
        patientDetailDto.setMiddleName(null == patient.getMiddleName() ?
        		patient.getMiddleName() : patient.getMiddleName().toUpperCase());
        patientDetailDto.setId(patient.getId());
        patientDetailDto.setGender(patient.getGender());
        patientDetailDto.setAge(patient.getAge());
        patientDetailDto.setLastName(patient.getLastName().toUpperCase());
        patientDetailDto.setNationalId(patient.getNationalId().toUpperCase());
        patientDetailDto.setEnrollmentDate(patient.getCreatedAt());
        patientDetailDto.setProgramId(patient.getProgramId());
        patientDetailDto.setVirtualId(virtualId);
        return patientDetailDto;
    }
    
    /**
     * <p>
     * Maps the Patient Diagnosis from diagnosis DTO.
     * </p>
     *
     * @param diagnosisDto
     * @return PatientDiagnosis
     */
    public PatientDiagnosis setPatientDiagnosis(DiagnosisDTO diagnosisDto) {
        PatientDiagnosis patientDiagnosis = new PatientDiagnosis();
        patientDiagnosis.setDiabetesDiagControlledType(diagnosisDto.getDiabetesDiagControlledType());
        patientDiagnosis.setDiabetesDiagnosis(diagnosisDto.getDiabetesDiagnosis());
        patientDiagnosis.setDiabetesPatientType(diagnosisDto.getDiabetesPatientType());
        patientDiagnosis.setDiabetesYearOfDiagnosis(diagnosisDto.getDiabetesYearOfDiagnosis());
        patientDiagnosis.setHtnPatientType(diagnosisDto.getHtnPatientType());
        patientDiagnosis.setHtnYearOfDiagnosis(diagnosisDto.getHtnYearOfDiagnosis());
        patientDiagnosis.setIsDiabetesDiagnosis(diagnosisDto.getIsDiabetesDiagnosis());
        patientDiagnosis.setIsHtnDiagnosis(diagnosisDto.getIsHtnDiagnosis());
        patientDiagnosis.setSubstanceDisorderDiagnosis(diagnosisDto.getSubstanceDisorderDiagnosis());
        patientDiagnosis.setMentalHealthDiagnosis(diagnosisDto.getMentalHealthDiagnosis());
        return patientDiagnosis;
    }
}
