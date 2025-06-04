package com.mdtlabs.coreplatform.spiceservice.hiv.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientService;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.ViralLoadDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVScreeningDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVScreeningSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.OpportunisticInfectionsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.hiv.service.HIVService;

@Service
public class HIVServiceImpl implements HIVService {

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final PatientStatusService patientStatusService;

    private final CallRegisterRepository callRegisterRepository;

    public HIVServiceImpl(FhirServiceApiInterface fhirServiceApiInterface, PatientStatusService patientStatusService, CallRegisterRepository callRegisterRepository) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.patientStatusService = patientStatusService;
        this.callRegisterRepository = callRegisterRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createScreening(HIVScreeningDTO hivScreeningDTO) {
        if (hivScreeningDTO.getPopulationTypeList().stream().anyMatch(Constants.META_VALUE_PREGNANT::equals)) {
            closeFollowUps(hivScreeningDTO.getEncounter().getMemberId(), List.of(Constants.RMNCH), List.of(AppointmentType.HH_VISIT,
                    AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), List.of(Constants.MOTHER_DELIVERY_REVIEW, Constants.PNC_MOTHER, Constants.PNC_MOTHER_REVIEW));
        }
        return fhirServiceApiInterface.createHIVScreening(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), hivScreeningDTO);
    }

    /**
     * Close followups
     *
     * @param memberId            - member Id
     * @param referralTicketTypes - referral ticket types
     * @param appointmentTypes    - appointment types
     * @param encounterName       - encounter name
     */
    private void closeFollowUps(String memberId, List<String> referralTicketTypes, List<AppointmentType> appointmentTypes, List<String> encounterName) {
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                memberId, referralTicketTypes, appointmentTypes, Boolean.FALSE);
        if (Objects.nonNull(encounterName)) {
            callRegisters = callRegisters.stream().filter(callRegister -> encounterName.contains(callRegister.getEncounterName())).toList();
        }
        callRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setLastInteractionMode(InteractionMode.MEDICAL_REVIEW);
            callRegisterRepository.save(callRegister);
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HIVScreeningSummaryDTO screeningDetail(RequestDTO requestDTO) {
        return fhirServiceApiInterface.screeningDetail(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ObservationDTO> getCD4Details(RequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getIsCD4()) && Objects.isNull(requestDTO.getIsCD4Percentage()))
            throw new DataNotAcceptableException(16009);
        return fhirServiceApiInterface.getCD4Details(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpportunisticInfectionsDTO getOpportunisticInfections(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getOpportunisticInfections(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createHIVMedicalReview(HIVMedicalReviewDTO hivMedicalReviewDTO) {
        return fhirServiceApiInterface.createHIVMedicalReview(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), hivMedicalReviewDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HIVMedicalReviewSummaryDTO getMedicalReviewDetails(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getMedicalReviewDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ViralLoadDTO> getViralLoads(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getViralLoads(CommonUtil.getAuthToken(), CommonUtil.getClient(),requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Boolean> isViralLoadTestRecommended(RequestDTO requestDTO) {
        return fhirServiceApiInterface.isViralLoadTestRecommended(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

}
