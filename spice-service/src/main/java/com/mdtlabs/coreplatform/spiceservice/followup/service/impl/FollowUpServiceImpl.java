package com.mdtlabs.coreplatform.spiceservice.followup.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpCriteria;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * This class is a service class to perform operation on follow up
 * operations.
 * </p>
 *
 * @author Maria Antony Created on April 29, 2024.
 */
@Service
public class FollowUpServiceImpl implements FollowUpService {

    @Autowired
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Autowired
    private CallRegisterRepository callRegisterRepository;

    @Autowired
    private CallRegisterDetailRepository callRegisterDetailRepository;

    @Value("${app.successful-call-attempts}")
    private int successfulCallAttempts;

    @Value("${app.unsuccessful-call-attempts}")
    private int unsuccessfulCallAttempts;

    @Value("${app.followup-malaria-in-days}")
    private int malariaCriteria;

    @Value("${app.followup-pneumonia-in-days}")
    private int pneumoniaCriteria;

    @Value("${app.followup-diarrhea-in-days}")
    private int diarrheaCriteria;

    @Value("${app.followup-escalation-limit-in-days}")
    private int escalationCriteria;

    @Value("${app.followup-referral-in-days}")
    private int referralCriteria;

    @Value("${app.followup-muac-in-days}")
    private int muacCriteria;

    @Value("${app.followup-anc-visit-in-days}")
    private int ancVisitCriteria;

    @Value("${app.followup-pnc-visit-in-days}")
    private int pncVisitCriteria;

    @Value("${app.followup-child-visit-in-days}")
    private int childVisitCriteria;

    /**
     * {@inheritDoc}
     */
    public FollowUpDTO createFollowUp(FollowUpDTO followUp) {
        ModelMapper mapper = new ModelMapper();
        CallRegister callRegister = mapper.map(followUp, CallRegister.class);
        callRegister.setIsCompleted(Boolean.FALSE);
        callRegister.setIsWrongNumber(Boolean.FALSE);
        callRegister.setAttempts(Constants.ZERO);
        callRegister.setVisits(Constants.ZERO);
        callRegister.setCreatedBy(followUp.getProvenance().getSpiceUserId());
        callRegister.setUpdatedBy(followUp.getProvenance().getSpiceUserId());
        callRegister = callRegisterRepository.save(callRegister);
        if (Objects.nonNull(followUp.getFollowUpDetails())) {
            CallRegister finalCallRegister = callRegister;
            followUp.getFollowUpDetails().forEach(followUpDetail -> {
                CallRegisterDetail callRegisterDetail = mapper.map(followUpDetail, CallRegisterDetail.class);
                callRegisterDetail.setCallRegisterId(finalCallRegister.getId());
                callRegisterDetail.setCreatedBy(followUp.getProvenance().getSpiceUserId());
                callRegisterDetail.setUpdatedBy(followUp.getProvenance().getSpiceUserId());
                callRegisterDetailRepository.save(callRegisterDetail);
            });
        }
        return mapper.map(callRegister, FollowUpDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public FollowUpDTO updateFollowUp(FollowUpDTO followUp) {
        if (Objects.isNull(followUp.getId())) {
            throw new DataNotAcceptableException(1010);
        }
        CallRegister callRegister = callRegisterRepository.findByIdAndIsDeletedFalse(followUp.getId());
        if (Objects.isNull(callRegister)) {
            throw new DataNotFoundException(1011);
        }
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration().setPropertyCondition(Conditions.isNotNull());
        mapper.map(followUp, callRegister);
        callRegister.setUpdatedBy(followUp.getProvenance().getSpiceUserId());
        processFollowUpUpdate(followUp, callRegister);
        callRegister = callRegisterRepository.save(callRegister);
        if (Objects.nonNull(followUp.getFollowUpDetails())) {
            CallRegister finalCallRegister = callRegister;
            followUp.getFollowUpDetails().forEach(followUpDetail -> {
                CallRegisterDetail callRegisterDetail = mapper.map(followUpDetail, CallRegisterDetail.class);
                callRegisterDetail.setCallRegisterId(finalCallRegister.getId());
                if (Objects.isNull(callRegisterDetail.getId())) {
                    callRegisterDetail.setCreatedBy(followUp.getProvenance().getSpiceUserId());
                }
                callRegisterDetail.setUpdatedBy(followUp.getProvenance().getSpiceUserId());
                callRegisterDetailRepository.save(callRegisterDetail);
            });
        }
        return mapper.map(callRegister, FollowUpDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public List<FollowUpDTO> getFollowUpList(RequestDTO request) {
        ModelMapper mapper = new ModelMapper();
        List<FollowUpDTO> followUpList = new ArrayList<>();
        Date householdVisitDate = DateUtil.addDaysToCurrentDate(Constants.SEVEN);
        Date referralDate = DateUtil.addDaysToCurrentDate(Constants.TWO);
        Date medicalReviewDate = DateUtil.addDaysToCurrentDate(Constants.SEVEN);
        List<CallRegister> callRegisters = callRegisterRepository.findByVillageIds(request.getVillageIds(),
                householdVisitDate, referralDate, medicalReviewDate, request.getLastSyncTime(),
                request.getCurrentSyncTime(), Objects.isNull(request.getLastSyncTime()) ? Boolean.FALSE : null);
        callRegisters.forEach(callRegister -> {
            FollowUpDTO followUp = mapper.map(callRegister, FollowUpDTO.class);
            followUp.setSuccessfulAttempts(callRegister.getCallRegisterDetail().stream()
                    .filter(callRegisterDetail -> callRegisterDetail.getStatus().equals(CallStatus.SUCCESSFUL)).count());
            followUp.setUnsuccessfulAttempts(callRegister.getCallRegisterDetail().stream()
                    .filter(callRegisterDetail -> callRegisterDetail.getStatus().equals(CallStatus.UNSUCCESSFUL)).count());
            followUpList.add(followUp);
        });
        return followUpList;
    }

    /**
     * Process data for followup update
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     */
    private void processFollowUpUpdate(FollowUpDTO followUp, CallRegister callRegister) {
        if (Objects.nonNull(followUp.getCalledAt())) {
            updateCalledAtTime(callRegister);
        }
        if (Boolean.TRUE.equals(followUp.getIsWrongNumber())) {
            updateWrongNumber(callRegister);
        }
        if (Objects.nonNull(followUp.getCurrentPatientStatus())) {
            switch (callRegister.getType()) {
                case HH_VISIT:
                    processHouseholdVisitFollowUpData(followUp, callRegister);
                    break;
                case REFERRED:
                    processReferralFollowUpData(followUp, callRegister);
                    break;
                case MEDICAL_REVIEW:
                    processMedicalReviewFollowUpData(followUp, callRegister);
                    break;
                default:
                    break;
            }
        }
    }

    /**
     * Process followup data for Household visit
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     */
    private void processHouseholdVisitFollowUpData(FollowUpDTO followUp, CallRegister callRegister) {
        boolean autoRefer = Constants.ON_TREATMENT.equals(followUp.getCurrentPatientStatus()) &&
                followUp.getSuccessfulAttempts() >= successfulCallAttempts;
        String category = Constants.RMNCH.equals(callRegister.getEncounterType()) ?
                StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.RMNCH_VISIT) :
                callRegister.getEncounterType();
        if (Constants.RECOVERED.equals(followUp.getCurrentPatientStatus())) {
            closeFollowUps(callRegister, List.of(callRegister.getEncounterType()), List.of(AppointmentType.HH_VISIT), callRegister.getReason());
            closeReferralTicket(followUp, callRegister, Constants.RECOVERED, callRegister.getReason(), category, Constants.FOLLOW_UP);
        } else if (Constants.REFERRED.equals(followUp.getCurrentPatientStatus()) || autoRefer) {
            closeFollowUps(callRegister, List.of(callRegister.getEncounterType()), List.of(AppointmentType.HH_VISIT), callRegister.getReason());
            closeReferralTicket(followUp, callRegister, Constants.REFERRED, callRegister.getReason(), category, Constants.FOLLOW_UP);
            createFollowUp(constructReferralFollowUpDetails(followUp, callRegister));
            createReferralTicket(followUp, callRegister, Constants.REFERRED, autoRefer);
        }
    }

    /**
     * Process followup data for Household visit
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     */
    private void processReferralFollowUpData(FollowUpDTO followUp, CallRegister callRegister) {
        if (Constants.RECOVERED.equals(followUp.getCurrentPatientStatus())) {
            closeFollowUps(callRegister, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                    List.of(AppointmentType.REFERRED), null);
            if (Constants.ICCM.equals(callRegister.getEncounterType())) {
                closeFollowUps(callRegister, List.of(Constants.ICCM, Constants.CHILDHOOD_VISIT),
                        List.of(AppointmentType.MEDICAL_REVIEW), null);
            } else if (Constants.RMNCH.equals(callRegister.getEncounterType()) ||
                    Constants.CHILDHOOD_VISIT.equals(callRegister.getEncounterType())) {
                closeFollowUps(callRegister, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                        List.of(AppointmentType.MEDICAL_REVIEW), null);
            }
            String category = Constants.RMNCH.equals(callRegister.getEncounterType()) ?
                    StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.ICCM, Constants.COMMA,
                            Constants.CHILDHOOD_VISIT, Constants.COMMA, Constants.RMNCH_VISIT) :
                    StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.ICCM, Constants.COMMA,
                            Constants.CHILDHOOD_VISIT);
            closeReferralTicket(followUp, callRegister, Constants.RECOVERED, null, category, Constants.FOLLOW_UP);
        }
    }

    /**
     * Process followup data for Medical review
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     */
    private void processMedicalReviewFollowUpData(FollowUpDTO followUp, CallRegister callRegister) {
        String category = Constants.RMNCH.equals(callRegister.getEncounterType()) ?
                StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.ICCM, Constants.COMMA,
                        Constants.CHILDHOOD_VISIT, Constants.COMMA, Constants.RMNCH_VISIT) :
                StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.ICCM, Constants.COMMA,
                        Constants.CHILDHOOD_VISIT);
        if (Constants.RECOVERED.equals(followUp.getCurrentPatientStatus())) {
            closeFollowUps(callRegister, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                    List.of(AppointmentType.REFERRED), null);
            if (Constants.ICCM.equals(callRegister.getEncounterType())) {
                closeFollowUps(callRegister, List.of(Constants.ICCM, Constants.CHILDHOOD_VISIT),
                        List.of(AppointmentType.MEDICAL_REVIEW), null);
            } else if (Constants.RMNCH.equals(callRegister.getEncounterType()) ||
                    Constants.CHILDHOOD_VISIT.equals(callRegister.getEncounterType())) {
                closeFollowUps(callRegister, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                        List.of(AppointmentType.MEDICAL_REVIEW), null);
            }
            closeReferralTicket(followUp, callRegister, Constants.RECOVERED, null, category, Constants.FOLLOW_UP);
        } else if (Constants.REFERRED.equals(followUp.getCurrentPatientStatus())) {
            closeFollowUps(callRegister, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                    List.of(AppointmentType.REFERRED), null);
            if (Constants.ICCM.equals(callRegister.getEncounterType())) {
                closeFollowUps(callRegister, List.of(Constants.ICCM, Constants.CHILDHOOD_VISIT),
                        List.of(AppointmentType.MEDICAL_REVIEW), null);
            } else if (Constants.RMNCH.equals(callRegister.getEncounterType()) ||
                    Constants.CHILDHOOD_VISIT.equals(callRegister.getEncounterType())) {
                closeFollowUps(callRegister, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                        List.of(AppointmentType.MEDICAL_REVIEW), null);
            }
            closeReferralTicket(followUp, callRegister, Constants.REFERRED, null, category, Constants.FOLLOW_UP);
            createFollowUp(constructReferralFollowUpDetails(followUp, callRegister));
            createReferralTicket(followUp, callRegister, Constants.REFERRED, null);
        }
    }

    /**
     * This method is used to close referral ticket
     *
     * @param followUp      followup Details
     * @param callRegister  callRegister Details
     * @param patientStatus patient status
     * @param reason        reason
     */
    private void closeReferralTicket(FollowUpDTO followUp, CallRegister callRegister, String patientStatus, String reason, String category, String closedReason) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientStatus(patientStatus);
        requestDTO.setTicketType(AppointmentType.HH_VISIT.equals(callRegister.getType()) ?
                Constants.ASSESSMENT : Constants.MEDICAL_REVIEW);
        requestDTO.setCategory(category);
        requestDTO.setReason(reason);
        requestDTO.setMemberId(callRegister.getMemberId());
        requestDTO.setCloseReferralTicket(Boolean.TRUE);
        requestDTO.setEncounterId(callRegister.getEncounterId());
        requestDTO.setProvenance(followUp.getProvenance());
        requestDTO.setClosedEncounterType(callRegister.getEncounterName());
        requestDTO.setClosedReason(closedReason);
        fhirServiceApiInterface.updateReferralTicketByMemberId(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * This method is used to create referral ticket
     *
     * @param followUp             followup Details
     * @param callRegister         callRegister Details
     * @param currentPatientStatus current patient status
     * @param autoRefer            auto refer
     */
    private void createReferralTicket(FollowUpDTO followUp, CallRegister callRegister, String currentPatientStatus, Boolean autoRefer) {
        ReferralDetailsDTO referralDetailsDTO = new ReferralDetailsDTO();
        referralDetailsDTO.setPatientStatus(currentPatientStatus);
        referralDetailsDTO.setAutoReferral(Boolean.TRUE.equals(autoRefer));
        referralDetailsDTO.setReferredReason(callRegister.getReason());
        referralDetailsDTO.setMemberId(callRegister.getMemberId());
        referralDetailsDTO.setCurrentPatientStatus(currentPatientStatus);
        referralDetailsDTO.setProvenance(followUp.getProvenance());
        referralDetailsDTO.setCategory(callRegister.getEncounterType());
        referralDetailsDTO.setPatientId(callRegister.getPatientId());
        referralDetailsDTO.setReferred(Boolean.TRUE);
        referralDetailsDTO.setReferredSiteId(followUp.getProvenance().getOrganizationId());
        referralDetailsDTO.setType(Constants.MEDICAL_REVIEW);
        fhirServiceApiInterface.createReferralTicket(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), referralDetailsDTO);
    }

    /**
     * {@inheritDoc}
     */
    public FollowUpCriteria getFollowUpCriteria(RequestDTO request) {
        FollowUpCriteria followUpCriteria = new FollowUpCriteria();
        followUpCriteria.setMalaria(malariaCriteria);
        followUpCriteria.setDiarrhea(diarrheaCriteria);
        followUpCriteria.setPneumonia(pneumoniaCriteria);
        followUpCriteria.setMuac(muacCriteria);
        followUpCriteria.setEscalation(escalationCriteria);
        followUpCriteria.setReferral(referralCriteria);
        followUpCriteria.setAncVisit(ancVisitCriteria);
        followUpCriteria.setPncVisit(pncVisitCriteria);
        followUpCriteria.setChildVisit(childVisitCriteria);
        followUpCriteria.setSuccessfulAttempts(successfulCallAttempts);
        followUpCriteria.setUnsuccessfulAttempts(unsuccessfulCallAttempts);
        return followUpCriteria;
    }

    /**
     * Close followups
     *
     * @param callRegisterEntity callRegister Details
     * @param appointmentTypes   - list of appointment types
     * @param encounterTypes - list of encounter types
     * @param reason             - reason
     */
    private void closeFollowUps(CallRegister callRegisterEntity, List<String> encounterTypes,
                                List<AppointmentType> appointmentTypes, String reason) {
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                callRegisterEntity.getMemberId(), encounterTypes, appointmentTypes, Boolean.FALSE);
        if (Objects.nonNull(reason)) {
            List<String> reasons = Arrays.stream(reason.split(Constants.COMMA)).map(String::trim).sorted().toList();
            callRegisters = callRegisters.stream().filter(callRegister -> Objects.nonNull(callRegister.getReason()))
                    .filter(callRegister -> reasons.equals(
                            Arrays.stream(callRegister.getReason().split(Constants.COMMA)).map(String::trim).sorted()
                                    .toList())).toList();
        }
        callRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setUpdatedBy(callRegisterEntity.getUpdatedBy());
            callRegister.setLastInteractionMode(InteractionMode.FOLLOW_UP);
            callRegisterRepository.save(callRegister);
        });
    }

    /**
     * Update called at time for members
     *
     * @param callRegisterEntity callRegister Details
     */
    private void updateCalledAtTime(CallRegister callRegisterEntity) {
        List<AppointmentType> appointmentTypes = AppointmentType.HH_VISIT.equals(callRegisterEntity.getType()) ?
                List.of(AppointmentType.HH_VISIT) : List.of(AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW);
        String reason = AppointmentType.HH_VISIT.equals(callRegisterEntity.getType()) ? callRegisterEntity.getReason() : null;
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                callRegisterEntity.getMemberId(), List.of(callRegisterEntity.getEncounterType()), appointmentTypes, Boolean.FALSE);
        if (Objects.nonNull(reason)) {
            List<String> reasons = Arrays.stream(reason.split(Constants.COMMA))
                    .map(String::trim).sorted().toList();
            callRegisters = callRegisters.stream().filter(callRegister -> Objects.nonNull(callRegister.getReason()))
                    .filter(callRegister -> reasons.equals(Arrays.stream(callRegister.getReason().split(Constants.COMMA))
                            .map(String::trim).sorted().toList())).toList();
        }
        callRegisters.forEach(callRegister -> {
            callRegister.setCalledAt(callRegisterEntity.getCalledAt());
            callRegister.setUpdatedBy(callRegisterEntity.getUpdatedBy());
            callRegister.setLastInteractionMode(InteractionMode.FOLLOW_UP);
            callRegisterRepository.save(callRegister);
        });
    }

    /**
     * Update wrong number for members
     *
     * @param callRegisterEntity callRegister Details
     */
    private void updateWrongNumber(CallRegister callRegisterEntity) {
        List<CallRegister> callRegisters = callRegisterRepository
                .findByMemberIdAndIsCompletedAndIsDeletedFalse(callRegisterEntity.getMemberId(), Boolean.FALSE);
        callRegisters.forEach(callRegister -> {
            if (!AppointmentType.HH_VISIT.equals(callRegister.getType())) {
                callRegister.setIsCompleted(Boolean.TRUE);
            }
            callRegister.setIsWrongNumber(Boolean.TRUE);
            callRegister.setUpdatedBy(callRegisterEntity.getUpdatedBy());
            callRegister.setLastInteractionMode(InteractionMode.FOLLOW_UP);
            callRegisterRepository.save(callRegister);
        });
    }

    /**
     * Construct Referral followup details
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     * @return FollowUpDTO
     */
    private FollowUpDTO constructReferralFollowUpDetails(FollowUpDTO followUp, CallRegister callRegister) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setPatientId(callRegister.getPatientId());
        followUpDTO.setEncounterType(callRegister.getEncounterType());
        followUpDTO.setReason(callRegister.getReason());
        followUpDTO.setReferredSiteId(followUp.getProvenance().getOrganizationId());
        followUpDTO.setEncounterName(callRegister.getEncounterName());
        followUpDTO.setPatientStatus(Constants.REFERRED);
        followUpDTO.setHouseholdId(callRegister.getHouseholdId());
        followUpDTO.setEncounterDate(followUp.getProvenance().getModifiedDate());
        followUpDTO.setMemberId(callRegister.getMemberId());
        followUpDTO.setType(AppointmentType.REFERRED);
        followUpDTO.setVillageId(callRegister.getVillageId());
        followUpDTO.setFirstInteractionMode(InteractionMode.FOLLOW_UP);
        followUpDTO.setProvenance(followUp.getProvenance());
        return followUpDTO;
    }
}
