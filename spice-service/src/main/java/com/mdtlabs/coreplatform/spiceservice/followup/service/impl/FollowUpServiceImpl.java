package com.mdtlabs.coreplatform.spiceservice.followup.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpCriteria;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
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
        callRegister.setAttempts(Constants.ZERO);
        callRegister = callRegisterRepository.save(callRegister);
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
        callRegister = callRegisterRepository.save(callRegister);
        if (Objects.nonNull(followUp.getFollowUpDetails())) {
            CallRegister finalCallRegister = callRegister;
            followUp.getFollowUpDetails().forEach(followUpDetail -> {
                CallRegisterDetail callRegisterDetail = mapper.map(followUpDetail, CallRegisterDetail.class);
                callRegisterDetail.setCallRegisterId(finalCallRegister.getId());
                callRegisterDetailRepository.save(callRegisterDetail);
            });
        }
        processFollowUpData(followUp, callRegister);
        return mapper.map(callRegister, FollowUpDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public List<FollowUpDTO> getFollowUpList(RequestDTO request) {
        ModelMapper mapper = new ModelMapper();
        List<FollowUpDTO> followUpList = new ArrayList<>();
        List<CallRegister> callRegisters = callRegisterRepository.findByVillageIdInAndIsCompletedAndIsDeletedFalse(request.getVillageIds(),
                Boolean.FALSE);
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
     * Process followup data for service request modification
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     */
    private void processFollowUpData(FollowUpDTO followUp, CallRegister callRegister) {
        String currentPatientStatus = Objects.isNull(followUp.getCurrentPatientStatus()) ? Constants.EMPTY_STRING
                : followUp.getCurrentPatientStatus();
        switch (currentPatientStatus) {
            case Constants.RECOVERED:
                closeReferralTicket(followUp, callRegister);
                break;
            case Constants.REFERRED:
                createReferralTicket(followUp, callRegister, Constants.REFERRED);
                break;
            case Constants.ON_TREATMENT:
                createReferralTicket(followUp, callRegister, Constants.ON_TREATMENT);
                break;
            default:
                break;
        }
    }

    /**
     * This method is used to close referral ticket
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     */
    private void closeReferralTicket(FollowUpDTO followUp, CallRegister callRegister) {
        RequestDTO requestDTO = getReferralRequestDTO(followUp, callRegister, Constants.RECOVERED);
        fhirServiceApiInterface.updateReferralTicketByAssessmentId(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * This method is used to create referral ticket
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     */
    private void createReferralTicket(FollowUpDTO followUp, CallRegister callRegister, String currentPatientStatus) {
        RequestDTO requestDTO = getReferralRequestDTO(followUp, callRegister, currentPatientStatus);
        fhirServiceApiInterface.updateReferralTicketByAssessmentId(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
        ReferralDetailsDTO referralDetailsDTO = getReferralDetailsDTO(followUp, callRegister, currentPatientStatus);
        fhirServiceApiInterface.createReferralTicket(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), referralDetailsDTO);
    }

    /**
     * This method is used to populate referral details
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     * @return ReferralDetailsDTO
     */
    private ReferralDetailsDTO getReferralDetailsDTO(FollowUpDTO followUp, CallRegister callRegister, String currentPatientStatus) {
        ReferralDetailsDTO referralDetailsDTO = new ReferralDetailsDTO();
        referralDetailsDTO.setPatientStatus(currentPatientStatus);
        referralDetailsDTO.setReferredReason(callRegister.getReason());
        referralDetailsDTO.setMemberId(callRegister.getMemberId());
        referralDetailsDTO.setEncounterId(callRegister.getEncounterId());
        referralDetailsDTO.setCurrentPatientStatus(currentPatientStatus);
        referralDetailsDTO.setProvenance(followUp.getProvenance());
        if (Constants.REFERRED.equals(currentPatientStatus)) {
            referralDetailsDTO.setReferred(Boolean.TRUE);
            referralDetailsDTO.setReferredSiteId(followUp.getProvenance().getOrganizationId());
        }
        referralDetailsDTO.setType(Constants.REFERRED.equals(currentPatientStatus) ? Constants.MEDICAL_REVIEW : Constants.ASSESSMENT);
        return referralDetailsDTO;
    }

    /**
     * This method is used to populate referral request details
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     * @return RequestDTO
     */
    private RequestDTO getReferralRequestDTO(FollowUpDTO followUp, CallRegister callRegister, String patientStatus) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientStatus(patientStatus);
        requestDTO.setAssessmentId(callRegister.getEncounterId());
        requestDTO.setCloseReferralTicket(Boolean.TRUE);
        requestDTO.setProvenance(followUp.getProvenance());
        return requestDTO;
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

}
