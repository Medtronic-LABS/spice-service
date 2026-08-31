package com.mdtlabs.coreplatform.spiceservice.followup.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.RxBuddyService;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.MobileCallRegisterDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CallRegisterDetailDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CallRegisterDto;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import org.apache.commons.lang3.StringUtils;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.CallRegisterUtil;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.FieldConstants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpCriteria;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDetailDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;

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

    private static final List<AppointmentType> SCREENED_REFERRED_CALL_TYPES =
            List.of(AppointmentType.REFERRED, AppointmentType.SCREENED);

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final UserServiceApiInterface userServiceApiInterface;

    private final AdminServiceApiInterface adminServiceApiInterface;

    private final CallRegisterRepository callRegisterRepository;

    private final PatientStatusService patientStatusService;

    private final CallRegisterDetailRepository callRegisterDetailRepository;

    private final ModelMapper modelMapper;

    private final RxBuddyService rxBuddyService;

    @Value("${app.successful-call-attempts}")
    private int successfulCallAttempts;

    @Value("${app.unsuccessful-call-attempts}")
    private int unsuccessfulCallAttempts;

    @Value("${app.informed-call-attempts}")
    private int informedCallAttempts;

    @Value("${app.not-informed-call-attempts}")
    private int notInformedCallAttempts;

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

    @Value("${app.followup-call-attempts:5}")
    private int followUpCallAttempts;

    @Value("${app.screening-followup-remaining-days}")
    private int screeningFollowupRemainingDays;

    @Value("${app.assessment-followup-remaining-days}")
    private int assessmentFollowupRemainingDays;

    @Value("${app.medical-review-followup-remaining-days}")
    private int medicalReviewFollowupRemainingDays;

    @Value("${app.lost-to-followup-remaining-days}")
    private int lostToFollowupRemainingDays;

    @Value("${app.followup-immunisation-in-days}")
    private int immunisationCriteria;

    @Value("${app.followup.retry-attempts.screening:3}")
    private int screeningRetryAttempts;

    @Value("${app.followup.retry-attempts.missed-visit:3}")
    private int missedVisitRetryAttempts;

    @Value("${app.followup.retry-attempts.overdue:3}")
    private int overdueRetryAttempts;

    @Value("${app.followup.retry-attempts.lost-to:3}")
    private int lostToRetryAttempts;

    @Value("${app.followup.retry-attempts.red-risk:3}")
    private int redRiskRetryAttempts;

    public FollowUpServiceImpl(FhirServiceApiInterface fhirServiceApiInterface,
                               UserServiceApiInterface userServiceApiInterface,
                               AdminServiceApiInterface adminServiceApiInterface,
                               CallRegisterRepository callRegisterRepository,
                               CallRegisterDetailRepository callRegisterDetailRepository,
                               PatientStatusService patientStatusService, ModelMapper modelMapper,
                               @Lazy RxBuddyService rxBuddyService) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.userServiceApiInterface = userServiceApiInterface;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.callRegisterRepository = callRegisterRepository;
        this.callRegisterDetailRepository = callRegisterDetailRepository;
        this.modelMapper = modelMapper;
        this.patientStatusService = patientStatusService;
        this.rxBuddyService = rxBuddyService;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public FollowUpDTO addCallRegister(CallRegister callRegister, boolean updateOldCallRegister) {
        List<CallRegister> oldCallRegisters
                = callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                callRegister.getMemberId(), callRegister.getType());
        AtomicReference<String> villageId = new AtomicReference<>();
        callRegister.setIsInitiated(updateOldCallRegister ? Constants.BOOLEAN_FALSE : Constants.BOOLEAN_TRUE);
        if (!oldCallRegisters.isEmpty() && updateOldCallRegister) {
            oldCallRegisters.forEach(oldCallRegister -> {
                oldCallRegister.setDeleted(Boolean.TRUE);
                oldCallRegister.setIsCompleted(Boolean.TRUE);
                villageId.set(oldCallRegister.getVillageId());
                if (Objects.isNull(callRegister.getNextBPAssessmentDate())) {
                    callRegister.setNextBPAssessmentDate(oldCallRegister.getNextBPAssessmentDate());
                }

                if (Objects.isNull(callRegister.getNextBGAssessmentTime())) {
                    callRegister.setNextBGAssessmentTime(oldCallRegister.getNextBGAssessmentTime());
                }});
            callRegisterRepository.saveAll(oldCallRegisters);
        }

        if (Boolean.TRUE.equals(updateOldCallRegister)) {
            callRegister.setIsCompleted(Constants.BOOLEAN_FALSE);
            if(Objects.nonNull(villageId.get())) {
                callRegister.setVillageId(villageId.get());
            }
        } else {
            if (followUpCallAttempts == callRegister.getAttempts()) {
                throw new DataNotAcceptableException(23105);
            }
            if (Constants.BOOLEAN_TRUE.equals(callRegister.getIsInitiated())) {
                throw new DataConflictException(23103);
            }
        }
        if (AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW.equals(callRegister.getType())
                || AppointmentType.ASSESSMENT.equals(callRegister.getType())) {
            addLostToFollowup(callRegister);
        }
        return modelMapper.map(callRegisterRepository.save(callRegister), FollowUpDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public FollowUpDTO createFollowUp(FollowUpDTO followUp) {
        if (Constants.NON_COMMUNITY.equals(followUp.getAppType())) {
            return createNcdFollowUp(followUp, Constants.BOOLEAN_TRUE);
        } else {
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
                List<CallRegisterDetail> callRegisterDetails = followUp.getFollowUpDetails().stream()
                        .map(followUpDetail -> {
                            CallRegisterDetail callRegisterDetail = mapper.map(followUpDetail, CallRegisterDetail.class);
                            callRegisterDetail.setCallRegisterId(finalCallRegister.getId());
                            callRegisterDetail.setCreatedBy(followUp.getProvenance().getSpiceUserId());
                            callRegisterDetail.setUpdatedBy(followUp.getProvenance().getSpiceUserId());
                            return callRegisterDetail;
                        }).toList();
                callRegisterDetailRepository.saveAll(callRegisterDetails);
            }
            return mapper.map(callRegister, FollowUpDTO.class);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public FollowUpDTO createNcdFollowUp(FollowUpDTO followUpDTO, boolean updateOldCallRegister) {
        ModelMapper modelMapper = new ModelMapper();
        CallRegister callRegister = modelMapper.map(followUpDTO, CallRegister.class);
        List<CallRegister> oldCallRegisters
                = callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                callRegister.getMemberId(), callRegister.getType());
        callRegister.setIsInitiated(updateOldCallRegister ? Constants.BOOLEAN_FALSE : Constants.BOOLEAN_TRUE);
        if (!oldCallRegisters.isEmpty() && updateOldCallRegister) {
            oldCallRegisters.forEach(oldCallRegister -> oldCallRegister.setIsCompleted(Constants.BOOLEAN_TRUE));
            callRegisterRepository.saveAll(oldCallRegisters);
        }
        if (Boolean.TRUE.equals(updateOldCallRegister)) {
            callRegister.setIsCompleted(Constants.BOOLEAN_FALSE);
        } else {
            if (followUpCallAttempts == callRegister.getAttempts()) {
                throw new DataNotAcceptableException(23105);
            }
            if (Constants.BOOLEAN_TRUE.equals(callRegister.getIsInitiated())) {
                throw new DataConflictException(23103);
            }
        }
        return modelMapper.map(callRegisterRepository.save(callRegister), FollowUpDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public FollowUpDTO updateFollowUp(FollowUpDTO followUp) {
        if (Constants.NON_COMMUNITY.equals(followUp.getAppType())) {
            return updateNcdOfflineFollowup(followUp);
        } else {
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
                List<CallRegisterDetail> callRegisterDetails = followUp.getFollowUpDetails().stream()
                        .map(followUpDetail -> {
                            CallRegisterDetail callRegisterDetail = mapper.map(followUpDetail, CallRegisterDetail.class);
                            callRegisterDetail.setCallRegisterId(finalCallRegister.getId());
                            if (Objects.isNull(callRegisterDetail.getId())) {
                                callRegisterDetail.setCreatedBy(followUp.getProvenance().getSpiceUserId());
                            }
                            callRegisterDetail.setUpdatedBy(followUp.getProvenance().getSpiceUserId());
                            return callRegisterDetail;
                        }).toList();
                callRegisterDetailRepository.saveAll(callRegisterDetails);
            }
            return mapper.map(callRegister, FollowUpDTO.class);
        }
    }

    /**
     * Update ncd followup based on offline
     *
     * @param followUp offline follow up detail
     * @return {@link FollowUpDTO}
     */
    private FollowUpDTO updateNcdOfflineFollowup(FollowUpDTO followUp) {
        ModelMapper modelMapper = new ModelMapper();
        if (Objects.isNull(followUp.getId())) {
            throw new BadRequestException(23101);
        }
        CallRegister oldCallRegister = null;
        try {
            oldCallRegister = callRegisterRepository.findById(followUp.getId()).get();
        } catch (IllegalArgumentException exception) {
            return followUp;
        }
        if (Objects.nonNull(followUp.getFollowUpDetails()) && !followUp.getFollowUpDetails().isEmpty()) {
            followUp.getFollowUpDetails().sort(Comparator.comparing(FollowUpDetailDTO::getAttempts));
            List<CallRegisterDetail> callRegisterDetails = new ArrayList<>();
            for (FollowUpDetailDTO followUpDetail : followUp.getFollowUpDetails()) {
                // call register
                String status = followUpDetail.getStatus().name();
                if (!(status.equals(Constants.SUCCESSFUL) || status.equals(Constants.UN_SUCCESSFUL) ||
                        status.equals(Constants.UN_ANSWERED) || status.equals(Constants.WRONG_NUMBER))) {
                    continue;
                }
                int currentAttempts = (0 == oldCallRegister.getAttempts())
                        ? Constants.ONE : oldCallRegister.getAttempts() + Constants.ONE;
                if (followUpCallAttempts <= currentAttempts) {
                    oldCallRegister.setIsCompleted(Constants.BOOLEAN_TRUE);
                    oldCallRegister.setDeleted(Boolean.TRUE);
                }
                String reason = followUpDetail.getReason();
                if (Constants.WRONG_NUMBER.equals(reason)) {
                    oldCallRegister.setIsCompleted(Constants.BOOLEAN_TRUE);
                    oldCallRegister.setIsWrongNumber(Boolean.TRUE);
                    oldCallRegister.setDeleted(Boolean.TRUE);
                }
                oldCallRegister.setIsInitiated(followUp.getIsInitiated());
                oldCallRegister.setUpdatedBy(UserContextHolder.getUserDto().getId());
                modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
                oldCallRegister.setAttempts(currentAttempts);

                // call register detail
                CallRegisterDetail callRegisterDetail = modelMapper.map(followUpDetail, CallRegisterDetail.class);
                callRegisterDetail.setCreatedBy(UserContextHolder.getUserDto().getId());
                callRegisterDetail.setUpdatedBy(UserContextHolder.getUserDto().getId());
                callRegisterDetail.setAttempts(currentAttempts);
                callRegisterDetail.setCallRegisterId(oldCallRegister.getId());
                callRegisterDetails.add(callRegisterDetail);
            }
            oldCallRegister = callRegisterRepository.save(oldCallRegister);
            callRegisterDetailRepository.saveAll(callRegisterDetails);
        }
        return modelMapper.map(oldCallRegister, FollowUpDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public FollowUpDTO updateNcdFollowUp(FollowUpDTO followUp) {
        ModelMapper modelMapper = new ModelMapper();
        if (Objects.isNull(followUp.getId())) {
            throw new BadRequestException(23101);
        }
        CallRegister oldCallRegister = callRegisterRepository.findByIdAndIsDeletedFalseAndIsCompletedFalse(
                followUp.getId());
        if (Objects.isNull(oldCallRegister)) {
            throw new DataNotFoundException(23102);
        }
        oldCallRegister.setIsInitiated(followUp.getIsInitiated());
        oldCallRegister.setUpdatedAt(new Date());
        oldCallRegister.setUpdatedBy(followUp.getProvenance().getSpiceUserId());
        oldCallRegister.setUserId(followUp.getProvenance().getSpiceUserId());
        oldCallRegister = callRegisterRepository.save(oldCallRegister);
        List<FollowUpDetailDTO> followUpDetailsDTO = new ArrayList<>();
        if (Objects.nonNull(followUp.getFollowUpDetails()) && !followUp.getFollowUpDetails().isEmpty()) {
            List<CallRegisterDetail> callRegisterDetails = new ArrayList<>();
            for (FollowUpDetailDTO followUpDetail : followUp.getFollowUpDetails()) {
                String status = followUpDetail.getStatus().name();
                if (!(status.equals(Constants.SUCCESSFUL) || status.equals(Constants.UN_SUCCESSFUL) ||
                        status.equals(Constants.UN_ANSWERED) || status.equals(Constants.WRONG_NUMBER))) {
                    throw new BadRequestException(23107);
                }
                if (Boolean.TRUE.equals(oldCallRegister.getIsCompleted())) {
                    throw new DataNotFoundException(23103);
                }
                int currentAttempts = (0 == oldCallRegister.getAttempts())
                        ? Constants.ONE : oldCallRegister.getAttempts() + Constants.ONE;
                String reason = followUpDetail.getReason();
                if (followUpCallAttempts <= currentAttempts) {
                    oldCallRegister.setIsCompleted(Constants.BOOLEAN_TRUE);
                    oldCallRegister.setDeleted(Boolean.TRUE);
                }
                if (Constants.WRONG_NUMBER.equals(reason)) {
                    oldCallRegister.setIsCompleted(Constants.BOOLEAN_TRUE);
                    oldCallRegister.setIsWrongNumber(Boolean.TRUE);
                    oldCallRegister.setDeleted(Boolean.TRUE);
                }
                oldCallRegister.setIsInitiated(followUp.getIsInitiated());
                oldCallRegister.setUpdatedBy(UserContextHolder.getUserDto().getId());
                modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
                CallRegisterDetail callRegisterDetail = modelMapper.map(followUpDetail, CallRegisterDetail.class);
                if (Boolean.FALSE.equals(followUpDetail.isInitiated())) {
                    oldCallRegister.setAttempts(currentAttempts);
                }
                if (Objects.isNull(callRegisterDetail.getId())) {
                    callRegisterDetail.setCreatedBy(followUp.getProvenance().getSpiceUserId());
                }
                callRegisterDetail.setAttempts(currentAttempts);
                callRegisterDetail.setUpdatedBy(followUp.getProvenance().getSpiceUserId());
                callRegisterDetail.setCallRegisterId(oldCallRegister.getId());
                callRegisterDetails.add(callRegisterDetail);
            }
            oldCallRegister = callRegisterRepository.save(oldCallRegister);
            if (Boolean.FALSE.equals(followUp.getIsInitiated())) {
                // Map from the persisted entities, not the inputs - for details that already carry an id
                // saveAll() merges and returns a different managed instance, so the generated/audit
                // columns only exist on the returned copy.
                callRegisterDetails = callRegisterDetailRepository.saveAll(callRegisterDetails);
            }
            callRegisterDetails.forEach(callRegisterDetail ->
                    followUpDetailsDTO.add(modelMapper.map(callRegisterDetail, FollowUpDetailDTO.class)));
        }
        FollowUpDTO followUpDTO = modelMapper.map(oldCallRegister, FollowUpDTO.class);
        followUpDTO.setFollowUpDetails(followUpDetailsDTO);
        followUpDTO.setIsInitiated(followUp.getIsInitiated());
        followUpDTO.setPhoneNumber(followUp.getPhoneNumber());
        return followUpDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public CallRegisterDetailDTO updateCallRegister(CallRegisterDetailDTO callRegisterDetailDTO) {
        if (Objects.isNull(callRegisterDetailDTO.getCallRegisterId())) {
            throw new BadRequestException(23101);
        }
        String status = callRegisterDetailDTO.getStatus();
        validateCallRegisterStatus(status);
        applyMobileReasonAliases(callRegisterDetailDTO);
        boolean isDiedReason = isDiedCallReason(callRegisterDetailDTO.getReason());
        boolean isMigratedReason = isMigratedCallReason(callRegisterDetailDTO.getReason());
        CallRegister callRegister =
                callRegisterRepository.findByIdAndIsDeletedFalse(callRegisterDetailDTO.getCallRegisterId());
        if (Objects.isNull(callRegister)) {
            throw new DataNotFoundException(23102);
        }
        if (!Constants.BOOLEAN_TRUE.equals(callRegister.getIsInitiated())
                && Objects.isNull(callRegisterDetailDTO.getReferenceId())) {
            throw new DataNotAcceptableException(23104);
        }
        Long currentAttempts = callRegister.getAttempts() == 0
                ? Constants.LONG_ONE : (long) callRegister.getAttempts() + Constants.ONE;
        callRegister.setAttempts(currentAttempts.intValue());
        Long attempts = resolveMaxRetryAttempts(callRegister);
        if (Objects.equals(attempts, currentAttempts)) {
            callRegister.setIsCompleted(Constants.BOOLEAN_TRUE);
        }
        callRegister.setIsInitiated(Constants.BOOLEAN_FALSE);
        boolean isWrongNumber = callRegisterDetailDTO.isWrongNumber()
                || Constants.WRONG_NUMBER.equals(status);
        if (isWrongNumber || isDiedReason || isMigratedReason) {
            callRegister.setIsCompleted(Constants.BOOLEAN_TRUE);
        }
        applyCallResultInteractionMode(callRegister, isDiedReason, isMigratedReason);
        callRegister.setCalledAt(System.currentTimeMillis());
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        CallRegisterDetail callRegisterDetail = modelMapper.map(callRegisterDetailDTO, CallRegisterDetail.class);
        if (Objects.isNull(callRegisterDetail.getCallDate())) {
            callRegisterDetail.setCallDate(DateUtil.getCurrentDay());
        }
        callRegisterDetail.setAttempts(currentAttempts.intValue());
        callRegisterDetail.setStatus(mapCallStatus(status));
        callRegisterDetail.setIsWrongNumber(isWrongNumber);
        applyCallRegisterDetailAuditFields(callRegisterDetail, callRegisterDetailDTO.getSpiceUserId());
        callRegister = callRegisterRepository.save(callRegister);
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        callRegisterDetail = callRegisterDetailRepository.save(callRegisterDetail);
        handleDiedOrMigratedCallResult(callRegister, callRegisterDetailDTO, isDiedReason, isMigratedReason);
        callRegisterDetailDTO = modelMapper.map(callRegisterDetail, CallRegisterDetailDTO.class);
        callRegisterDetailDTO.setCallRegisterId(callRegister.getId());
        return callRegisterDetailDTO;
    }

    private void validateCallRegisterStatus(String status) {
        if (!(status.equals(Constants.SUCCESSFUL) || status.equals(Constants.UN_SUCCESSFUL) ||
                status.equals(Constants.UN_ANSWERED) || status.equals(Constants.WRONG_NUMBER))) {
            throw new BadRequestException(23107);
        }
    }

    private void applyCallResultInteractionMode(CallRegister callRegister, boolean isDiedReason,
            boolean isMigratedReason) {
        if (isDiedReason) {
            callRegister.setLastInteractionMode(InteractionMode.MEMBER_DECEASED);
        } else if (isMigratedReason) {
            callRegister.setLastInteractionMode(InteractionMode.MEMBER_MIGRATED);
        }
    }

    private void handleDiedOrMigratedCallResult(CallRegister callRegister,
            CallRegisterDetailDTO callRegisterDetailDTO, boolean isDiedReason, boolean isMigratedReason) {
        if (isDiedReason) {
            handleDiedCallResult(callRegister, callRegisterDetailDTO);
        } else if (isMigratedReason) {
            handleMigratedCallResult(callRegister, callRegisterDetailDTO);
        }
    }

    /**
     * True when call result reason indicates the patient died (Tele Support visit-reject path).
     */
    private boolean isDiedCallReason(String reason) {
        return Constants.DIED.equalsIgnoreCase(StringUtils.trimToEmpty(reason));
    }

    /**
     * True when call result reason indicates the patient migrated or is treated elsewhere
     * (Tele Support visit-reject path that should leave OVERDUE / MISSED / LTF immediately).
     */
    private boolean isMigratedCallReason(String reason) {
        return CallRegisterUtil.isPatientMigratedOrOtherFacilityReason(reason);
    }

    /**
     * Completes remaining open call registers for the member, marks the patient deceased in FHIR,
     * and closes open patient-status rows so they leave Tele Support Overdue/Missed/LTF lists.
     */
    private void handleDiedCallResult(CallRegister callRegister, CallRegisterDetailDTO callRegisterDetailDTO) {
        if (StringUtils.isBlank(callRegister.getMemberId())) {
            return;
        }
        closeOpenCallRegistersForMember(callRegister.getMemberId(), callRegister.getId(),
                InteractionMode.MEMBER_DECEASED);

        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setId(callRegister.getMemberId());
        householdMemberDTO.setPatientId(callRegister.getPatientId());
        householdMemberDTO.setDeceasedReason(Constants.DIED);
        householdMemberDTO.setProvenance(buildProvenanceForCallResult(callRegisterDetailDTO));
        fhirServiceApiInterface.updatePatientDeceased(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), householdMemberDTO);

        closeTeleSupportPatientStatuses(callRegister.getMemberId(), callRegisterDetailDTO.getSpiceUserId());
    }

    /**
     * Completes remaining open call registers for the member and closes open patient-status rows
     * so they leave Tele Support Overdue/Missed/LTF lists. Does not mark the patient deceased.
     */
    private void handleMigratedCallResult(CallRegister callRegister, CallRegisterDetailDTO callRegisterDetailDTO) {
        if (StringUtils.isBlank(callRegister.getMemberId())) {
            return;
        }
        closeOpenCallRegistersForMember(callRegister.getMemberId(), callRegister.getId(),
                InteractionMode.MEMBER_MIGRATED);
        closeTeleSupportPatientStatuses(callRegister.getMemberId(), callRegisterDetailDTO.getSpiceUserId());
    }

    private void closeTeleSupportPatientStatuses(String memberId, Long spiceUserId) {
        patientStatusService.closePatientStatus(memberId, spiceUserId,
                List.of(Constants.ICCM, Constants.RMNCH, Constants.CHILDHOOD_VISIT, Constants.TB,
                        Constants.FAMILY_PLANNING, Constants.NCD, Constants.HIV, Constants.CBS),
                List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
    }

    private void closeOpenCallRegistersForMember(String memberId, Long currentRegisterId,
            InteractionMode lastInteractionMode) {
        List<CallRegister> openRegisters = callRegisterRepository
                .findByMemberIdAndIsCompletedAndIsDeletedFalse(memberId, Boolean.FALSE);
        List<CallRegister> registersToClose = openRegisters.stream()
                .filter(register -> !Objects.equals(register.getId(), currentRegisterId))
                .toList();
        if (registersToClose.isEmpty()) {
            return;
        }
        registersToClose.forEach(register -> {
            register.setIsCompleted(Boolean.TRUE);
            if (Objects.nonNull(lastInteractionMode)) {
                register.setLastInteractionMode(lastInteractionMode);
            }
        });
        callRegisterRepository.saveAll(registersToClose);
    }

    /**
     * Builds FHIR Provenance for deceased updates.
     * {@code userId} must be the Practitioner FHIR id; {@code organizationId} must be the
     * HealthFacility FHIR Organization id (not spice tenant id).
     */
    private ProvenanceDTO buildProvenanceForCallResult(CallRegisterDetailDTO callRegisterDetailDTO) {
        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setModifiedDate(new Date());
        UserContextDTO user = UserContextHolder.getUserDto();
        if (Objects.nonNull(user)) {
            provenance.setUserId(user.getFhirId());
            provenance.setSpiceUserId(user.getId());
        }
        if (Objects.nonNull(callRegisterDetailDTO.getSpiceUserId())) {
            provenance.setSpiceUserId(callRegisterDetailDTO.getSpiceUserId());
        }
        provenance.setOrganizationId(resolveOrganizationFhirId(user));
        return provenance;
    }

    /**
     * Resolves the logged-in facility's FHIR Organization id for Provenance.onBehalfOf.
     */
    private String resolveOrganizationFhirId(UserContextDTO user) {
        Long tenantId = UserSelectedTenantContextHolder.get();
        if (Objects.isNull(tenantId) && Objects.nonNull(user) && user.getTenantId() > 0) {
            tenantId = user.getTenantId();
        }
        if (Objects.isNull(tenantId)) {
            return null;
        }
        try {
            HealthFacility healthFacility = adminServiceApiInterface.getHealthFacilitiy(
                    CommonUtil.getAuthToken(), tenantId, tenantId);
            if (Objects.nonNull(healthFacility) && StringUtils.isNotBlank(healthFacility.getFhirId())) {
                return healthFacility.getFhirId().trim();
            }
        } catch (Exception exception) {
            Logger.logError(StringUtil.concatString(
                    "Failed to resolve facility FHIR id for provenance tenantId=", String.valueOf(tenantId),
                    ": ", exception.getMessage()));
        }
        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MobileCallRegisterDTO initiateCallRegister(MobileCallRegisterDTO callRegisterDTO) {
        if (Objects.isNull(callRegisterDTO.getPatientTrackId()) || StringUtils.isBlank(callRegisterDTO.getCallType())) {
            throw new BadRequestException(3000);
        }
        AppointmentType appointmentType = resolveMobileCallType(callRegisterDTO.getCallType());
        String memberId = String.valueOf(callRegisterDTO.getPatientTrackId());
        String encounterId = StringUtils.trimToNull(callRegisterDTO.getEncounterId());

        CallRegister callRegister = findExistingRegisterForInitiate(memberId, appointmentType, encounterId);
        if (Objects.isNull(callRegister)) {
            callRegister = createCallRegisterForInitiate(memberId, appointmentType);
        } else {
            Long maxAttempts = resolveMaxRetryAttempts(callRegister);
            if (Objects.equals(maxAttempts, (long) callRegister.getAttempts())) {
                throw new DataNotAcceptableException(23105);
            }
            if (Constants.BOOLEAN_TRUE.equals(callRegister.getIsInitiated())) {
                throw new DataConflictException(23103);
            }
        }

        callRegister.setUserId(UserContextHolder.getUserDto().getId());
        callRegister.setIsInitiated(Constants.BOOLEAN_TRUE);
        callRegister.setCallType(normalizeMobileCallType(callRegisterDTO.getCallType()));
        if (Objects.nonNull(encounterId)) {
            callRegister.setEncounterId(encounterId);
        }
        callRegister = callRegisterRepository.save(callRegister);
        return toMobileCallRegisterDTO(callRegister, resolveResponseCallType(callRegister));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MobileCallRegisterDTO getActiveCallRegister() {
        Long userId = UserContextHolder.getUserDto().getId();
        List<CallRegister> callRegisters =
                callRegisterRepository.findByUserIdAndIsInitiatedTrueAndIsDeletedFalse(userId);
        if (callRegisters.isEmpty()) {
            return null;
        }
        CallRegister active = callRegisters.getFirst();
        return toMobileCallRegisterDTO(active, resolveResponseCallType(active));
    }

    private CallRegister findExistingRegisterForInitiate(String memberId, AppointmentType appointmentType,
            String encounterId) {
        if (Objects.nonNull(encounterId)) {
            List<AppointmentType> lookupTypes = resolveEncounterLookupTypes(appointmentType);
            List<CallRegister> byEncounter = callRegisterRepository
                    .findByEncounterIdInAndTypeInAndIsDeletedFalse(List.of(encounterId), lookupTypes);
            CallRegister openByEncounter = byEncounter.stream()
                    .filter(register -> !Boolean.TRUE.equals(register.getIsCompleted()))
                    .findFirst()
                    .orElse(null);
            if (Objects.nonNull(openByEncounter)) {
                return openByEncounter;
            }
        }
        List<CallRegister> byMember = findOpenRegistersByMemberForInitiate(memberId, appointmentType);
        return byMember.isEmpty() ? null : byMember.getFirst();
    }

    private List<CallRegister> findOpenRegistersByMemberForInitiate(String memberId,
            AppointmentType appointmentType) {
        if (AppointmentType.SCREENED.equals(appointmentType) || AppointmentType.REFERRED.equals(appointmentType)) {
            return callRegisterRepository.findByMemberIdAndTypeInAndIsDeletedFalseAndIsCompletedFalse(
                    memberId, SCREENED_REFERRED_CALL_TYPES);
        }
        return callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                memberId, appointmentType);
    }

    private List<AppointmentType> resolveEncounterLookupTypes(AppointmentType appointmentType) {
        if (AppointmentType.SCREENED.equals(appointmentType) || AppointmentType.REFERRED.equals(appointmentType)) {
            return SCREENED_REFERRED_CALL_TYPES;
        }
        return List.of(appointmentType);
    }

    private CallRegister createCallRegisterForInitiate(String memberId, AppointmentType appointmentType) {
        HouseholdMemberDTO member = fetchHouseholdMember(memberId);
        CallRegister callRegister = new CallRegister();
        callRegister.setMemberId(memberId);
        callRegister.setPatientId(resolvePatientId(member));
        callRegister.setType(appointmentType);
        callRegister.setIsCompleted(Constants.BOOLEAN_FALSE);
        callRegister.setIsWrongNumber(Constants.BOOLEAN_FALSE);
        callRegister.setIsInitiated(Constants.BOOLEAN_FALSE);
        callRegister.setAttempts(Constants.ZERO);
        // call_register.village_id stores sub-village; member.villageId is the parent union.
        if (Objects.nonNull(member.getSubVillageId())) {
            callRegister.setVillageId(String.valueOf(member.getSubVillageId()));
        }
        return callRegister;
    }

    private MobileCallRegisterDTO toMobileCallRegisterDTO(CallRegister callRegister, String callType) {
        MobileCallRegisterDTO dto = new MobileCallRegisterDTO();
        dto.setId(callRegister.getId());
        dto.setCallType(callType);
        if (StringUtils.isNotBlank(callRegister.getMemberId())) {
            try {
                dto.setPatientTrackId(Long.valueOf(callRegister.getMemberId()));
            } catch (NumberFormatException exception) {
                Logger.logError(StringUtil.concatString(
                        "Unable to map memberId to patientTrackId: ", callRegister.getMemberId()));
            }
        }

        String authToken = CommonUtil.getAuthToken();
        String client = CommonUtil.getClient();
        PatientDetailsDTO patientDetails = fetchPatientDetailsForCallRegister(callRegister.getMemberId(), authToken,
                client);
        HouseholdMemberDTO member = null;
        if (Objects.isNull(patientDetails) || StringUtils.isBlank(patientDetails.getFirstName())) {
            try {
                member = fetchHouseholdMember(callRegister.getMemberId());
            } catch (DataNotFoundException exception) {
                Logger.logError(StringUtil.concatString(
                        "Household member not found while enriching call register: ", callRegister.getMemberId()));
            }
        }
        applyPatientNameAndPhone(dto, patientDetails, member);
        dto.setUnionId(resolveUnionId(callRegister, member, patientDetails, authToken, client));
        dto.setEncounterId(callRegister.getEncounterId());
        return dto;
    }

    private void applyPatientNameAndPhone(MobileCallRegisterDTO dto, PatientDetailsDTO patientDetails,
            HouseholdMemberDTO member) {
        if (Objects.nonNull(patientDetails)) {
            dto.setFirstName(patientDetails.getFirstName());
            dto.setLastName(patientDetails.getLastName());
            dto.setPhoneNumber(patientDetails.getPhoneNumber());
            if (StringUtils.isBlank(dto.getFirstName()) && StringUtils.isNotBlank(patientDetails.getName())) {
                applyNameFromFullName(dto, patientDetails.getName());
            }
        }
        if (Objects.nonNull(member)) {
            if (StringUtils.isBlank(dto.getFirstName()) && StringUtils.isNotBlank(member.getName())) {
                applyNameFromFullName(dto, member.getName());
            }
            if (StringUtils.isBlank(dto.getPhoneNumber())) {
                dto.setPhoneNumber(member.getPhoneNumber());
            }
        }
    }

    private void applyNameFromFullName(MobileCallRegisterDTO dto, String fullName) {
        if (StringUtils.isBlank(fullName)) {
            return;
        }
        String trimmed = fullName.trim();
        int spaceIndex = trimmed.indexOf(' ');
        if (spaceIndex < 0) {
            dto.setFirstName(trimmed);
            return;
        }
        dto.setFirstName(trimmed.substring(Constants.ZERO, spaceIndex));
        dto.setLastName(trimmed.substring(spaceIndex + 1).trim());
    }

    private Long resolveUnionId(CallRegister callRegister, HouseholdMemberDTO member,
            PatientDetailsDTO patientDetails, String authToken, String client) {
        Long villageId = parseLongSafely(callRegister.getVillageId());
        if (Objects.isNull(villageId) && Objects.nonNull(member)) {
            villageId = parseLongSafely(member.getVillageId());
        }
        if (Objects.isNull(villageId) && Objects.nonNull(patientDetails)) {
            villageId = parseLongSafely(patientDetails.getVillageId());
        }
        if (Objects.isNull(villageId)) {
            return null;
        }
        try {
            List<VillageDTO> villages = adminServiceApiInterface.getVillageByIds(authToken, client, List.of(villageId));
            if (Objects.isNull(villages) || villages.isEmpty()) {
                return null;
            }
            // In UHIS BD geography, chiefdom maps to union.
            return villages.get(Constants.ZERO).getChiefdomId();
        } catch (Exception exception) {
            Logger.logError(StringUtil.concatString(
                    "Failed to resolve unionId for call register villageId=", String.valueOf(villageId),
                    ": ", exception.getMessage()));
            return null;
        }
    }

    private PatientDetailsDTO fetchPatientDetailsForCallRegister(String memberId, String authToken, String client) {
        if (StringUtils.isBlank(memberId)) {
            return null;
        }
        try {
            PatientDTO patientDTO = new PatientDTO();
            patientDTO.setId(memberId);
            patientDTO.setType(Constants.ASSESSMENT);
            return fhirServiceApiInterface.searchPatientDetails(authToken, client, patientDTO);
        } catch (Exception exception) {
            Logger.logError(StringUtil.concatString(
                    "Failed to fetch patient details for call register memberId=", memberId,
                    ": ", exception.getMessage()));
            return null;
        }
    }

    private HouseholdMemberDTO fetchHouseholdMember(String memberId) {
        if (StringUtils.isBlank(memberId)) {
            throw new DataNotFoundException(1007);
        }
        RequestDTO memberRequest = new RequestDTO();
        memberRequest.setMemberId(memberId);
        HouseholdMemberDTO member = fhirServiceApiInterface.getHouseholdMemberById(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), memberRequest);
        if (Objects.isNull(member)) {
            throw new DataNotFoundException(1007);
        }
        return member;
    }

    private String resolvePatientId(HouseholdMemberDTO member) {
        if (StringUtils.isNotBlank(member.getPatientId())) {
            return member.getPatientId();
        }
        return member.getPatientReference();
    }

    private AppointmentType resolveMobileCallType(String callType) {
        if (Constants.OVERDUE.equalsIgnoreCase(callType)
                || Constants.MISSED_VISIT.equalsIgnoreCase(callType)
                || Constants.LTF.equalsIgnoreCase(callType)) {
            return AppointmentType.MEDICAL_REVIEW;
        }
        if (Constants.SCREENED.equalsIgnoreCase(callType)) {
            return AppointmentType.SCREENED;
        }
        if (Constants.REFERRED.equalsIgnoreCase(callType)
                || AppointmentType.REFERRED.name().equalsIgnoreCase(callType)) {
            return AppointmentType.REFERRED;
        }
        try {
            return AppointmentType.valueOf(callType);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException(23106);
        }
    }

    /**
     * Canonical mobile callType for responses. Prefers the value stored at initiate time so
     * OVERDUE / MISSED_VISIT / LTF are not collapsed to AppointmentType.MEDICAL_REVIEW.
     */
    private String resolveResponseCallType(CallRegister callRegister) {
        if (StringUtils.isNotBlank(callRegister.getCallType())) {
            return callRegister.getCallType();
        }
        return mapAppointmentTypeToMobileCallType(callRegister.getType());
    }

    private String normalizeMobileCallType(String callType) {
        if (Constants.OVERDUE.equalsIgnoreCase(callType)) {
            return Constants.OVERDUE;
        }
        if (Constants.MISSED_VISIT.equalsIgnoreCase(callType)) {
            return Constants.MISSED_VISIT;
        }
        if (Constants.LTF.equalsIgnoreCase(callType)) {
            return Constants.LTF;
        }
        if (Constants.SCREENED.equalsIgnoreCase(callType)) {
            return Constants.SCREENED;
        }
        if (Constants.REFERRED.equalsIgnoreCase(callType)
                || AppointmentType.REFERRED.name().equalsIgnoreCase(callType)) {
            return AppointmentType.REFERRED.name();
        }
        return callType;
    }

    private String mapAppointmentTypeToMobileCallType(AppointmentType type) {
        if (Objects.isNull(type)) {
            return null;
        }
        return switch (type) {
            case MEDICAL_REVIEW, NON_COMMUNITY_MEDICAL_REVIEW -> Constants.OVERDUE;
            case LOST_TO_FOLLOW_UP -> Constants.LTF;
            case SCREENED -> Constants.SCREENED;
            case REFERRED -> AppointmentType.REFERRED.name();
            default -> type.name();
        };
    }

    private Long parseLongSafely(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private CallStatus mapCallStatus(String status) {
        if (Constants.SUCCESSFUL.equals(status)) {
            return CallStatus.SUCCESSFUL;
        }
        return CallStatus.UNSUCCESSFUL;
    }

    /**
     * Maps mobile list-field aliases into the persisted {@code reason}/{@code otherReason} fields.
     * Prefer an explicit {@code reason} when both are present.
     */
    private void applyMobileReasonAliases(CallRegisterDetailDTO callRegisterDetailDTO) {
        if (StringUtils.isBlank(callRegisterDetailDTO.getReason())) {
            if (StringUtils.isNotBlank(callRegisterDetailDTO.getVisitRejectReason())) {
                callRegisterDetailDTO.setReason(callRegisterDetailDTO.getVisitRejectReason());
            } else if (StringUtils.isNotBlank(callRegisterDetailDTO.getUnSuccessfulCallReason())) {
                callRegisterDetailDTO.setReason(callRegisterDetailDTO.getUnSuccessfulCallReason());
            }
        }
        if (StringUtils.isBlank(callRegisterDetailDTO.getOtherReason())
                && StringUtils.isNotBlank(callRegisterDetailDTO.getOtherVisitRejectReason())) {
            callRegisterDetailDTO.setOtherReason(callRegisterDetailDTO.getOtherVisitRejectReason());
        }
    }

    private void applyCallRegisterDetailAuditFields(CallRegisterDetail callRegisterDetail, Long spiceUserId) {
        if (Objects.isNull(spiceUserId)) {
            return;
        }
        if (Objects.isNull(callRegisterDetail.getId())) {
            callRegisterDetail.setCreatedBy(spiceUserId);
        }
        callRegisterDetail.setUpdatedBy(spiceUserId);
    }

    /**
     * Resolves max call retries. Prefers {@code call_type} (mobile classification such as
     * SCREENED / OVERDUE / MISSED_VISIT / LTF) so completion matches list/mobile remaining-attempt
     * logic when {@code type} is REFERRED but {@code call_type} is SCREENED. Falls back to
     * {@code type} when {@code call_type} is blank (legacy rows).
     */
    private Long resolveMaxRetryAttempts(CallRegister callRegister) {
        if (StringUtils.isNotBlank(callRegister.getCallType())) {
            return (long) resolveMaxRetryAttemptsForCallType(callRegister.getCallType());
        }
        if (Objects.isNull(callRegister.getType())) {
            return (long) followUpCallAttempts;
        }
        return switch (callRegister.getType()) {
            case SCREENED -> (long) screeningRetryAttempts;
            case ASSESSMENT -> (long) overdueRetryAttempts;
            case LOST_TO_FOLLOW_UP -> (long) lostToRetryAttempts;
            case NON_COMMUNITY_MEDICAL_REVIEW -> (long) redRiskRetryAttempts;
            case MEDICAL_REVIEW -> (long) missedVisitRetryAttempts;
            default -> (long) followUpCallAttempts;
        };
    }

    private int resolveMaxRetryAttemptsForCallType(String callType) {
        if (Constants.SCREENED.equalsIgnoreCase(callType)) {
            return screeningRetryAttempts;
        }
        if (Constants.OVERDUE.equalsIgnoreCase(callType)) {
            return overdueRetryAttempts;
        }
        if (Constants.MISSED_VISIT.equalsIgnoreCase(callType)) {
            return missedVisitRetryAttempts;
        }
        if (Constants.LTF.equalsIgnoreCase(callType)) {
            return lostToRetryAttempts;
        }
        return followUpCallAttempts;
    }

    /**
     * {@inheritDoc}
     */
    public List<FollowUpDTO> getFollowUpList(RequestDTO request) {
        if (Objects.isNull(request)) {
            return new ArrayList<>();
        }
        // HH_VISIT: show from 2 days before nextVisitDate (nextVisitDate < today+2).
        // REFERRED: show when encounterDate is more than 5 complete days ago (encounterDate <= today-6).
        Date householdVisitDate = DateUtil.addDaysToCurrentDate(Constants.TWO);
        Date referralDate = DateUtil.addDaysToCurrentDate(-(Constants.REFERRED_FOLLOWUP_MIN_DAYS + Constants.ONE));
        Date medicalReviewDate = DateUtil.addDaysToCurrentDate(Constants.SEVEN);
        List<String> encounterTypes = resolveEncounterTypesForFollowUpList(request);
        Boolean isCompleted = Objects.isNull(request.getLastSyncTime()) ? Boolean.FALSE : null;
        List<CallRegister> callRegisters = resolveOfflineCallRegisters(request, householdVisitDate, referralDate,
                medicalReviewDate, isCompleted);
        if (callRegisters.isEmpty()) {
            return new ArrayList<>();
        }
        List<CallRegister> eligibleCallRegisters = callRegisters.stream()
                .filter(callRegister -> matchesEncounterTypeFilter(callRegister, encounterTypes))
                .filter(this::isEligibleOfflineFollowUp)
                .toList();
        return mapCallRegistersToFollowUps(eligibleCallRegisters);
    }

    /**
     * V2 variant of {@link #getFollowUpList}: identical logic today, but reads through
     * {@link #resolveOfflineCallRegistersV2} (which hits {@code findByVillageIdsV2}/
     * {@code findByCreatedByV2}) so this path can evolve independently — e.g. indexing or
     * incremental-window changes — without touching {@link #getFollowUpList}, which still backs
     * {@code /fetch-synced-data}. Used only by the {@code /offline-sync/follow-ups} endpoint.
     */
    public List<FollowUpDTO> getFollowUpListV2(RequestDTO request) {
        if (Objects.isNull(request)) {
            return new ArrayList<>();
        }
        Date householdVisitDate = DateUtil.addDaysToCurrentDate(Constants.TWO);
        Date referralDate = DateUtil.addDaysToCurrentDate(-(Constants.REFERRED_FOLLOWUP_MIN_DAYS + Constants.ONE));
        Date medicalReviewDate = DateUtil.addDaysToCurrentDate(Constants.SEVEN);
        List<String> encounterTypes = resolveEncounterTypesForFollowUpList(request);
        Boolean isCompleted = Objects.isNull(request.getLastSyncTime()) ? Boolean.FALSE : null;
        List<CallRegister> callRegisters = resolveOfflineCallRegistersV2(request, householdVisitDate, referralDate,
                medicalReviewDate, isCompleted);
        if (callRegisters.isEmpty()) {
            return new ArrayList<>();
        }
        List<CallRegister> eligibleCallRegisters = callRegisters.stream()
                .filter(callRegister -> matchesEncounterTypeFilter(callRegister, encounterTypes))
                .filter(this::isEligibleOfflineFollowUp)
                .toList();
        return mapCallRegistersToFollowUps(eligibleCallRegisters);
    }

    /**
     * CHCP offline sync is scoped to call registers created by the logged-in user.
     * Other roles continue to use village-scoped follow-ups (SK My Patient / community sync).
     */
    private List<CallRegister> resolveOfflineCallRegisters(RequestDTO request, Date householdVisitDate,
            Date referralDate, Date medicalReviewDate, Boolean isCompleted) {
        if (isChcpUserScopedFollowUpRequest(request)) {
            return callRegisterRepository.findByCreatedBy(request.getUserId(), householdVisitDate, referralDate,
                    medicalReviewDate, request.getLastSyncTime(), request.getCurrentSyncTime(), isCompleted);
        }
        if (Objects.isNull(request.getVillageIds()) || request.getVillageIds().isEmpty()) {
            return Collections.emptyList();
        }
        return callRegisterRepository.findByVillageIds(request.getVillageIds(), householdVisitDate, referralDate,
                medicalReviewDate, request.getLastSyncTime(), request.getCurrentSyncTime(), isCompleted);
    }

    /**
     * V2 variant of {@link #resolveOfflineCallRegisters}, reading through
     * {@code findByVillageIdsV2}/{@code findByCreatedByV2}.
     */
    private List<CallRegister> resolveOfflineCallRegistersV2(RequestDTO request, Date householdVisitDate,
            Date referralDate, Date medicalReviewDate, Boolean isCompleted) {
        if (isChcpUserScopedFollowUpRequest(request)) {
            return callRegisterRepository.findByCreatedByV2(request.getUserId(), householdVisitDate, referralDate,
                    medicalReviewDate, request.getLastSyncTime(), request.getCurrentSyncTime(), isCompleted);
        }
        if (Objects.isNull(request.getVillageIds()) || request.getVillageIds().isEmpty()) {
            return Collections.emptyList();
        }
        return callRegisterRepository.findByVillageIdsV2(request.getVillageIds(), householdVisitDate, referralDate,
                medicalReviewDate, request.getLastSyncTime(), request.getCurrentSyncTime(), isCompleted);
    }

    private boolean isChcpUserScopedFollowUpRequest(RequestDTO request) {
        return Objects.nonNull(request.getUserId())
                && com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP.equals(request.getRoleName());
    }

    /**
     * Optional explicit encounterType filter from the request.
     * Role-based filtering is not applied — HH_VISIT (ANC/PNC) and REFERRED (NCD) are selected
     * via {@link #isEligibleOfflineFollowUp(CallRegister)}.
     */
    private List<String> resolveEncounterTypesForFollowUpList(RequestDTO request) {
        if (StringUtils.isNotBlank(request.getEncounterType())) {
            return List.of(request.getEncounterType());
        }
        return Collections.emptyList();
    }

    private boolean matchesEncounterTypeFilter(CallRegister callRegister, List<String> encounterTypes) {
        return encounterTypes.isEmpty() || encounterTypes.contains(callRegister.getEncounterType());
    }

    /**
     * Offline My Patient / sync follow-ups:
     * - HH_VISIT with ANC or PNC encounter names
     * - REFERRED with NCD encounter name/type and encounterDate more than 5 complete days ago
     */
    private boolean isEligibleOfflineFollowUp(CallRegister callRegister) {
        if (Objects.isNull(callRegister) || Objects.isNull(callRegister.getType())) {
            return false;
        }
        if (AppointmentType.HH_VISIT.equals(callRegister.getType())) {
            return isAncOrPncEncounterName(callRegister.getEncounterName());
        }
        if (AppointmentType.REFERRED.equals(callRegister.getType())) {
            return isEligibleNcdReferredFollowUp(callRegister);
        }
        return false;
    }

    private boolean isEligibleNcdReferredFollowUp(CallRegister callRegister) {
        boolean isNcd = Constants.NCD.equalsIgnoreCase(callRegister.getEncounterName())
                || Constants.NCD.equalsIgnoreCase(callRegister.getEncounterType());
        if (!isNcd) {
            return false;
        }
        if (Objects.isNull(callRegister.getEncounterDate())) {
            return false;
        }
        return DateUtil.daysSincePast(callRegister.getEncounterDate()) > Constants.REFERRED_FOLLOWUP_MIN_DAYS;
    }

    private boolean isAncOrPncEncounterName(String encounterName) {
        if (StringUtils.isBlank(encounterName)) {
            return false;
        }
        return Constants.ANC.equalsIgnoreCase(encounterName)
                || Constants.PNC.equalsIgnoreCase(encounterName)
                || Constants.PNC_MOTHER.equalsIgnoreCase(encounterName)
                || Constants.PNC_NEONATE.equalsIgnoreCase(encounterName);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<FollowUpDTO> getFollowUpsByMemberId(String memberId) {
        if (Objects.isNull(memberId) || memberId.isBlank()) {
            return new ArrayList<>();
        }
        return mapCallRegistersToFollowUps(callRegisterRepository.findByMemberIdAndIsDeletedFalse(memberId));
    }

    private List<FollowUpDTO> mapCallRegistersToFollowUps(List<CallRegister> callRegisters) {
        if (callRegisters.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> callRegisterIds = callRegisters.stream()
                .map(CallRegister::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, List<CallRegisterDetail>> detailsByCallRegisterId = callRegisterDetailRepository
                .findByCallRegisterIdInAndIsDeletedFalse(callRegisterIds).stream()
                .collect(Collectors.groupingBy(CallRegisterDetail::getCallRegisterId));
        Map<Long, UserResponseDTO> usersById = resolveUsersForCallRegisterDetails(detailsByCallRegisterId);

        List<FollowUpDTO> followUpList = new ArrayList<>();
        for (CallRegister callRegister : callRegisters) {
            FollowUpDTO followUp = modelMapper.map(callRegister, FollowUpDTO.class);
            List<CallRegisterDetail> details = detailsByCallRegisterId.getOrDefault(
                    callRegister.getId(), Collections.emptyList());
            if (!details.isEmpty()) {
                followUp.setSuccessfulAttempts(details.stream()
                        .filter(detail -> CallStatus.SUCCESSFUL.equals(detail.getStatus())).count());
                followUp.setUnsuccessfulAttempts(details.stream()
                        .filter(detail -> CallStatus.UNSUCCESSFUL.equals(detail.getStatus())).count());
                followUp.setFollowUpDetails(details.stream()
                        .sorted(Comparator.comparingInt(CallRegisterDetail::getAttempts))
                        .map(detail -> toFollowUpDetailDTO(detail, usersById))
                        .toList());
            }
            followUpList.add(followUp);
        }
        enrichReferralFacilityTypes(followUpList);
        return followUpList;
    }

    private FollowUpDetailDTO toFollowUpDetailDTO(CallRegisterDetail detail, Map<Long, UserResponseDTO> usersById) {
        FollowUpDetailDTO followUpDetailDTO = modelMapper.map(detail, FollowUpDetailDTO.class);
        if (Objects.nonNull(detail.getCreatedBy())) {
            followUpDetailDTO.setCalledByUserId(String.valueOf(detail.getCreatedBy()));
        }
        enrichCalledByUser(followUpDetailDTO, usersById.get(detail.getCreatedBy()));
        return followUpDetailDTO;
    }

    private Map<Long, UserResponseDTO> resolveUsersForCallRegisterDetails(
            Map<Long, List<CallRegisterDetail>> detailsByCallRegisterId) {
        List<Long> userIds = detailsByCallRegisterId.values().stream()
                .flatMap(List::stream)
                .map(CallRegisterDetail::getCreatedBy)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, UserResponseDTO> usersById = new HashMap<>();
        try {
            List<UserResponseDTO> users = userServiceApiInterface.getUsersByIds(
                    CommonUtil.getAuthToken(), CommonUtil.getClient(), userIds).getBody();
            if (Objects.nonNull(users)) {
                for (UserResponseDTO user : users) {
                    if (Objects.nonNull(user) && Objects.nonNull(user.getId())) {
                        usersById.put(user.getId(), user);
                    }
                }
            }
        } catch (Exception exception) {
            Logger.logError(StringUtil.concatString("Failed to resolve users for call register details: ",
                    exception.getMessage()));
        }
        return usersById;
    }

    private void enrichCalledByUser(FollowUpDetailDTO followUpDetailDTO, UserResponseDTO user) {
        if (Objects.isNull(user)) {
            return;
        }
        followUpDetailDTO.setCalledByUserFullName(resolveCalledByUserFullName(user));
        followUpDetailDTO.setCalledByUserRole(resolveCalledByUserRole(user));
    }

    private String resolveCalledByUserRole(UserResponseDTO user) {
        String roleName = user.getDefaultRoleName();
        if (StringUtils.isNotBlank(roleName)) {
            return roleName;
        }
        List<String> roleNames = extractRoleNames(user);
        if (roleNames.isEmpty()) {
            return null;
        }
        return roleNames.stream()
                .filter(com.mdtlabs.coreplatform.commonservice.common.Constants.MOBILE_APP_ROLES::contains)
                .findFirst()
                .orElse(roleNames.getFirst());
    }

    private List<String> extractRoleNames(UserResponseDTO user) {
        if (Objects.isNull(user.getRoles()) || user.getRoles().isEmpty()) {
            return List.of();
        }
        return user.getRoles().stream()
                .map(role -> role.getName())
                .filter(StringUtils::isNotBlank)
                .toList();
    }

    private String resolveCalledByUserFullName(UserResponseDTO user) {
        String fullName = java.util.stream.Stream.of(user.getFirstName(), user.getLastName())
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(" "));
        return StringUtils.isNotBlank(fullName) ? fullName : null;
    }

    private void enrichReferralFacilityTypes(List<FollowUpDTO> followUpList) {
        List<String> encounterIds = followUpList.stream()
                .map(FollowUpDTO::getEncounterId)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        if (encounterIds.isEmpty()) {
            return;
        }
        try {
            Map<String, String> referralFacilityTypesByEncounter = fhirServiceApiInterface
                    .getReferralFacilityTypesByEncounterIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                            encounterIds);
            if (referralFacilityTypesByEncounter == null || referralFacilityTypesByEncounter.isEmpty()) {
                return;
            }
            followUpList.forEach(followUp -> {
                if (StringUtils.isNotBlank(followUp.getEncounterId())) {
                    String referralFacilityType = referralFacilityTypesByEncounter.get(followUp.getEncounterId());
                    if (StringUtils.isNotBlank(referralFacilityType)) {
                        followUp.setReferralFacilityType(referralFacilityType);
                    }
                }
            });
        } catch (Exception exception) {
            Logger.logError(StringUtil.concatString("Failed to enrich referral facility types for follow-ups: ",
                    exception.getMessage()));
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public CallRegisterDto getPendingCallRegister() {
        Long userId = UserContextHolder.getUserDto().getId();
        List<CallRegister> callRegisters =
                callRegisterRepository.findByUserIdAndIsInitiatedTrueAndIsDeletedFalse(userId);
        if (!callRegisters.isEmpty()) {
            PatientRequestDTO patientRequestDTO = new PatientRequestDTO();
            patientRequestDTO.setId(callRegisters.stream().map(CallRegister::getPatientId).collect(
                    Collectors.joining(Constants.COMMA)));
            Map<String, PatientDetailsDTO> patientDetailsDTO = fhirServiceApiInterface.getPatientNcdListBySearchText(
                    CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
            PatientDetailsDTO patientDetail = patientDetailsDTO.get(callRegisters.getFirst().getPatientId());
            CallRegisterDto callRegisterDto = modelMapper.map(callRegisters.getFirst(), CallRegisterDto.class);
            if (Objects.nonNull(patientDetail)) {
                callRegisterDto.setName(patientDetail.getName());
                callRegisterDto.setPhoneNumber(patientDetail.getPhoneNumber());
            }
            callRegisterDto.setType(callRegisters.getFirst().getType().name());
            return callRegisterDto;
        }
        return null;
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
        String category = getTicketCategoryHHVisit(callRegister.getEncounterType());
        if (Constants.RECOVERED.equals(followUp.getCurrentPatientStatus())) {
            closeFollowUps(callRegister, List.of(callRegister.getEncounterType()), List.of(AppointmentType.HH_VISIT), callRegister.getReason());
            closeReferralTicket(followUp, callRegister, Constants.RECOVERED, callRegister.getReason(), category, Constants.FOLLOW_UP);
        } else if (Constants.REFERRED.equals(followUp.getCurrentPatientStatus()) || autoRefer) {
            closeFollowUps(callRegister, List.of(callRegister.getEncounterType()), List.of(AppointmentType.HH_VISIT), callRegister.getReason());
            closeReferralTicket(followUp, callRegister, Constants.REFERRED, callRegister.getReason(), category, Constants.FOLLOW_UP);
            createFollowUp(constructReferralFollowUpDetails(followUp, callRegister));
            createReferralTicket(followUp, callRegister, Constants.REFERRED, autoRefer);
            patientStatusService.savePatientStatus(followUp, callRegister);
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
            closeFollowUpsForMedicalReview(callRegister);
            String category = getTicketCategory(callRegister.getEncounterType());
            closeReferralTicket(followUp, callRegister, Constants.RECOVERED, null, category, Constants.FOLLOW_UP);
            if (Constants.TB.equals(followUp.getEncounterType())) {
                closeTBFollowUps(followUp,callRegister);
            }
        }
    }

    /**
     * close followup for Tb recovered patient
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     */
    private void closeTBFollowUps(FollowUpDTO followUp, CallRegister callRegister) {
        fhirServiceApiInterface.updatePatientTbStatus(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), followUp);
        closeFollowUps(callRegister, List.of(Constants.TB, Constants.RX_BUDDY),
                List.of(AppointmentType.MEDICAL_REVIEW, AppointmentType.HH_VISIT, AppointmentType.REFERRED), null);
        patientStatusService.closePatientStatus(followUp.getMemberId(), null,
                List.of(Constants.TB), List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        rxBuddyService.closeRxBuddy(followUp.getMemberId());
    }

    /**
     * get ticket category based on ticket Type
     *
     * @param category category
     * @return category
     */
    private String getTicketCategory(String category) {
        if (Constants.RMNCH.equals(category)) {
            category = StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.RMNCH_VISIT);
        } else if (Constants.ICCM.equals(category)) {
            category = StringUtil.concatString(Constants.ICCM);
        } else if (Constants.CHILDHOOD_VISIT.equals(category)) {
            category = StringUtil.concatString(Constants.CHILDHOOD_VISIT, Constants.COMMA, Constants.CHILD_VISIT);
        }
        return category;
    }

    /**
     * get ticket category based on ticket Type
     *
     * @param category category
     * @return category
     */
    private String getTicketCategoryHHVisit(String category) {
        if (Constants.RMNCH.equals(category)) {
            category = StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.RMNCH_VISIT);
        } else if (Constants.CHILDHOOD_VISIT.equals(category)) {
            category = StringUtil.concatString(Constants.CHILDHOOD_VISIT, Constants.COMMA, Constants.CHILD_VISIT);
        }
        return category;
    }

    /**
     * Close followups based on category
     *
     * @param callRegister callRegister Details
     */
    private void closeFollowUpsForMedicalReview(CallRegister callRegister) {
        closeFollowUps(callRegister, List.of(callRegister.getEncounterType()), List.of(AppointmentType.REFERRED,
                AppointmentType.MEDICAL_REVIEW), null);
        patientStatusService.closePatientStatus(callRegister.getMemberId(), callRegister.getUpdatedBy(), List.of(callRegister.getEncounterType()),
                List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
    }

    /**
     * Process followup data for Medical review
     *
     * @param followUp     followup Details
     * @param callRegister callRegister Details
     */
    private void processMedicalReviewFollowUpData(FollowUpDTO followUp, CallRegister callRegister) {
        String category = getTicketCategory(callRegister.getEncounterType());
        if (Constants.RECOVERED.equals(followUp.getCurrentPatientStatus())) {
            closeFollowUpsForMedicalReview(callRegister);
            closeReferralTicket(followUp, callRegister, Constants.RECOVERED, null, category, Constants.FOLLOW_UP);
            if (Constants.TB.equals(followUp.getEncounterType())) {
                closeTBFollowUps(followUp,callRegister);
            }
        } else if (Constants.REFERRED.equals(followUp.getCurrentPatientStatus())) {
            closeFollowUpsForMedicalReview(callRegister);
            closeReferralTicket(followUp, callRegister, Constants.REFERRED, null, category, Constants.FOLLOW_UP);
            createFollowUp(constructReferralFollowUpDetails(followUp, callRegister));
            createReferralTicket(followUp, callRegister, Constants.REFERRED, null);
            patientStatusService.savePatientStatus(followUp, callRegister);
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
        if (Constants.NON_COMMUNITY.equalsIgnoreCase(request.getAppType())) {
            followUpCriteria.setFollowupAttempts(followUpCallAttempts);
            followUpCriteria.setScreeningFollowupRemainingDays(screeningFollowupRemainingDays);
            followUpCriteria.setAssessmentFollowupRemainingDays(assessmentFollowupRemainingDays);
            followUpCriteria.setMedicalReviewFollowupRemainingDays(medicalReviewFollowupRemainingDays);
            followUpCriteria.setLostToFollowupRemainingDays(lostToFollowupRemainingDays);
        } else {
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
            followUpCriteria.setInformedCallAttempts(informedCallAttempts);
            followUpCriteria.setNotInformedCallAttempts(notInformedCallAttempts);
            followUpCriteria.setImmunisation(immunisationCriteria);
            followUpCriteria.setScreeningRetryAttempts(screeningRetryAttempts);
            followUpCriteria.setMissedVisitRetryAttempts(missedVisitRetryAttempts);
            followUpCriteria.setOverdueRetryAttempts(overdueRetryAttempts);
            followUpCriteria.setLostToRetryAttempts(lostToRetryAttempts);
            followUpCriteria.setRedRiskRetryAttempts(redRiskRetryAttempts);
        }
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
        });
        callRegisterRepository.saveAll(callRegisters);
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
        });
        callRegisterRepository.saveAll(callRegisters);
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
        });
        callRegisterRepository.saveAll(callRegisters);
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

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseListDTO<FollowUpDTO> getFollowUpPatients(PatientRequestDTO patientRequestDTO) {
        ResponseListDTO<FollowUpDTO> response = new ResponseListDTO<>();
        if (AppointmentType.SCREENED.name().equalsIgnoreCase(patientRequestDTO.getType())) {
            response = getScreeningFollowUpPatients(patientRequestDTO);
        } else if (AppointmentType.ASSESSMENT.name().equalsIgnoreCase(patientRequestDTO.getType())) {
            response = getAssessmentFollowUpPatients(patientRequestDTO);
        } else if (AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW.name().equalsIgnoreCase(patientRequestDTO.getType())) {
            response = getMedicalReviewFollowUpPatients(patientRequestDTO);
        } else if (AppointmentType.LOST_TO_FOLLOW_UP.name().equalsIgnoreCase(patientRequestDTO.getType())) {
            response = getLostToFollowUpPatients(patientRequestDTO);
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<FollowUpDTO> getAllCallRegistersByVillages(PatientRequestDTO patientRequestDTO, String type) {
        Pageable pageable = Pagination.setPagination(patientRequestDTO.getSkip(), patientRequestDTO.getLimit());
        Page<Map<String, Object>> callRegisters = callRegisterRepository.getAllCallRegisters(
                patientRequestDTO.getType(), patientRequestDTO.getLastSyncTime(),
                patientRequestDTO.getCurrentSyncTime(), Objects.isNull(patientRequestDTO.getVillageIds())
                        ? null : patientRequestDTO.getVillageIds().stream().map(
                                String::valueOf).collect(Collectors.toList()), pageable);
        Map<String, PatientDetailsDTO> patientDetails = new HashMap<>();
        if (!callRegisters.getContent().isEmpty()) {
            PatientRequestDTO patientRequest = new PatientRequestDTO();
            patientRequest.setLimit(patientRequestDTO.getLimit());
            patientRequest.setId(callRegisters.getContent().stream().map(
                    callRegister -> callRegister.get(FieldConstants.PATIENT_ID).toString())
                    .collect(Collectors.joining(Constants.COMMA)));
            if (Constants.SCREENED.equals(patientRequestDTO.getType())) {
                patientRequest.setReferredReasonsRequired(true);
            }
            patientDetails = fhirServiceApiInterface.getPatientNcdListBySearchText(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), patientRequest);
        }
        List<FollowUpDTO> followUpList = constructFollowUpList(callRegisters.getContent(), patientDetails, type);
        return new ArrayList<>(followUpList);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseListDTO<FollowUpDTO> getScreeningFollowUpPatients(PatientRequestDTO patientRequestDTO) {

        // date filter and sort
        Map<String, String> dateFilter = getFollowupDateFilter(patientRequestDTO);
        List<Sort.Order> sorts = new ArrayList<>();
        addSorting(sorts, patientRequestDTO, Constants.SCREENED);
        Pageable pageable = Pagination.setPagination(patientRequestDTO.getSkip(), patientRequestDTO.getLimit(), sorts);

        // remaining attempts
        List<Integer> remainingAttempts = patientRequestDTO.getRemainingAttempts();
        int callRegisterCount = Constants.ONE;
        if (!Objects.isNull(remainingAttempts)) {
            for (int index = 0; index < remainingAttempts.size(); index++) {
                remainingAttempts.set(index, followUpCallAttempts - remainingAttempts.get(index));
                callRegisterCount = remainingAttempts.get(index) == Constants.ZERO ? Constants.ZERO : Constants.ONE;
            }
        }

        Map<String, PatientDetailsDTO> patientDetails = new HashMap<>();
        if (Objects.nonNull(patientRequestDTO.getSearchText())
                && !(patientRequestDTO.getSearchText().isEmpty() || patientRequestDTO.getSearchText().isBlank())) {
            List<Map<String, Object>> callRegisters = new ArrayList<>();
            List<Map<String, Object>> callRegisterPatientIds = callRegisterRepository.getScreeningCallRegisterPatientIds(
                patientRequestDTO.getSiteId(), AppointmentType.SCREENED.name(), false,
                (Objects.isNull(remainingAttempts) ? new ArrayList<>() : remainingAttempts),
                callRegisterCount, dateFilter.get(Constants.START_DATE), dateFilter.get(Constants.END_DATE));
            if (Objects.nonNull(callRegisterPatientIds) && !callRegisterPatientIds.isEmpty()) {
                patientRequestDTO.setId(callRegisterPatientIds.stream().map(
                        callRegisterPatientId -> callRegisterPatientId.get(FieldConstants.PATIENT_ID).toString())
                        .collect(Collectors.joining(Constants.COMMA)));
                patientRequestDTO.setReferredReasonsRequired(true);
                patientDetails = fhirServiceApiInterface.getPatientNcdListBySearchText(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), patientRequestDTO);
            }
            if (!patientDetails.isEmpty()) {
                callRegisters = callRegisterRepository.getCallRegisterByPatientIds(patientRequestDTO.getSiteId(),
                        AppointmentType.SCREENED.name(), false, patientDetails.keySet());
            }
            List<FollowUpDTO> followUpList = constructFollowUpList(callRegisters, patientDetails, Constants.SCREENED);
            return new ResponseListDTO<>(followUpList, null);
        } else {
            Page<Map<String, Object>> callRegisters = callRegisterRepository.getScreeningCallRegister(
                    patientRequestDTO.getSiteId(), AppointmentType.SCREENED.name(), false,
                    (Objects.isNull(remainingAttempts) ? new ArrayList<>() : remainingAttempts),
                    callRegisterCount, dateFilter.get(Constants.START_DATE), dateFilter.get(Constants.END_DATE),
                    pageable);
            if (!callRegisters.getContent().isEmpty()) {
                PatientRequestDTO patientRequest = new PatientRequestDTO();
                patientRequest.setId(callRegisters.getContent().stream().map(
                                callRegister -> callRegister.get(FieldConstants.PATIENT_ID).toString())
                        .collect(Collectors.joining(Constants.COMMA)));
                patientRequest.setReferredReasonsRequired(true);
                patientDetails = fhirServiceApiInterface.getPatientNcdListBySearchText(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), patientRequest);
            }
            List<FollowUpDTO> followUpList = constructFollowUpList(callRegisters.getContent(), patientDetails,
                    Constants.SCREENED);
            return new ResponseListDTO<>(followUpList, callRegisters.getTotalElements());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseListDTO<FollowUpDTO> getAssessmentFollowUpPatients(PatientRequestDTO patientRequestDTO) {

        // date filter and sort
        Map<String, String> dateFilter = getFollowupDateFilter(patientRequestDTO);
        List<Sort.Order> sorts = new ArrayList<>();
        addSorting(sorts, patientRequestDTO, Constants.ASSESSMENT);
        Pageable pageable = Pagination.setPagination(patientRequestDTO.getSkip(), patientRequestDTO.getLimit(), sorts);

        // remaining attempts
        List<Integer> remainingAttempts = patientRequestDTO.getRemainingAttempts();
        int callRegisterCount = Constants.ONE;
        if (!Objects.isNull(remainingAttempts)) {
            for (int index = 0; index < remainingAttempts.size(); index++) {
                remainingAttempts.set(index, followUpCallAttempts - remainingAttempts.get(index));
                callRegisterCount = remainingAttempts.get(index) == Constants.ZERO ? Constants.ZERO : Constants.ONE;
            }
        }

        Map<String, PatientDetailsDTO> patientDetails = new HashMap<>();
        if (Objects.nonNull(patientRequestDTO.getSearchText())
                && !(patientRequestDTO.getSearchText().isEmpty() || patientRequestDTO.getSearchText().isBlank())) {
            List<Map<String, Object>> callRegisters = new ArrayList<>();
            List<Map<String, Object>> callRegisterPatientIds = callRegisterRepository.getAssessmentCallRegisterPatientIds(
                    patientRequestDTO.getSiteId(), AppointmentType.ASSESSMENT.name(), false,
                    (Objects.isNull(remainingAttempts) ? new ArrayList<>() : remainingAttempts), callRegisterCount,
                    dateFilter.get(Constants.START_DATE), dateFilter.get(Constants.END_DATE));
            if (Objects.nonNull(callRegisterPatientIds) && !callRegisterPatientIds.isEmpty()) {
                patientRequestDTO.setId(callRegisterPatientIds.stream().map(
                                callRegisterPatientId -> callRegisterPatientId.get(FieldConstants.PATIENT_ID).toString())
                        .collect(Collectors.joining(Constants.COMMA)));
                patientDetails = fhirServiceApiInterface.getPatientNcdListBySearchText(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), patientRequestDTO);
            }
            if (!patientDetails.isEmpty()) {
                callRegisters = callRegisterRepository.getCallRegisterByPatientIds(patientRequestDTO.getSiteId(),
                        AppointmentType.ASSESSMENT.name(), false, patientDetails.keySet());
            }
            List<FollowUpDTO> followUpList = constructFollowUpList(callRegisters, patientDetails, Constants.ASSESSMENT);
            return new ResponseListDTO<>(followUpList, null);
        } else {
            Page<Map<String, Object>> callRegisters = callRegisterRepository.getAssessmentCallRegister(
                    patientRequestDTO.getSiteId(), AppointmentType.ASSESSMENT.name(), false,
                    (Objects.isNull(remainingAttempts) ? new ArrayList<>() : remainingAttempts), callRegisterCount,
                    dateFilter.get(Constants.START_DATE), dateFilter.get(Constants.END_DATE), pageable);
            if (!callRegisters.getContent().isEmpty()) {
                PatientRequestDTO patientRequest = new PatientRequestDTO();
                patientRequest.setId(callRegisters.getContent().stream().map(
                                callRegister -> callRegister.get(FieldConstants.PATIENT_ID).toString())
                        .collect(Collectors.joining(Constants.COMMA)));
                patientDetails = fhirServiceApiInterface.getPatientNcdListBySearchText(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), patientRequest);
            }
            List<FollowUpDTO> followUpList = constructFollowUpList(callRegisters.getContent(), patientDetails,
                    Constants.ASSESSMENT);
            return new ResponseListDTO<>(followUpList, callRegisters.getTotalElements());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseListDTO<FollowUpDTO> getLostToFollowUpPatients(PatientRequestDTO patientRequestDTO) {

        // date filter and sort
        Map<String, String> dateFilter = getFollowupDateFilter(patientRequestDTO);
        List<Sort.Order> sorts = new ArrayList<>();
        addSorting(sorts, patientRequestDTO, Constants.LOST_TO_FOLLOW_UP);
        Pageable pageable = Pagination.setPagination(patientRequestDTO.getSkip(), patientRequestDTO.getLimit(), sorts);

        // remaining attempts
        List<Integer> remainingAttempts = patientRequestDTO.getRemainingAttempts();
        int callRegisterCount = Constants.ONE;
        if (!Objects.isNull(remainingAttempts)) {
            for (int index = 0; index < remainingAttempts.size(); index++) {
                remainingAttempts.set(index, followUpCallAttempts - remainingAttempts.get(index));
                callRegisterCount = remainingAttempts.get(index) == Constants.ZERO ? Constants.ZERO : Constants.ONE;
            }
        }

        Map<String, PatientDetailsDTO> patientDetails = new HashMap<>();
        if (Objects.nonNull(patientRequestDTO.getSearchText())
                && !(patientRequestDTO.getSearchText().isEmpty() || patientRequestDTO.getSearchText().isBlank())) {
            List<Map<String, Object>> callRegisters = new ArrayList<>();
            List<Map<String, Object>> callRegisterPatientIds = callRegisterRepository.getLostToFollowUpCallRegisterPatientIds(
                    AppointmentType.LOST_TO_FOLLOW_UP.name(), patientRequestDTO.getSiteId(), false,
                    (Objects.isNull(remainingAttempts) ? new ArrayList<>() : remainingAttempts),
                    callRegisterCount, dateFilter.get(Constants.START_DATE), dateFilter.get(Constants.END_DATE));
            if (Objects.nonNull(callRegisterPatientIds) && !callRegisterPatientIds.isEmpty()) {
                patientRequestDTO.setId(callRegisterPatientIds.stream().map(
                                callRegisterPatientId -> callRegisterPatientId.get(FieldConstants.PATIENT_ID).toString())
                        .collect(Collectors.joining(Constants.COMMA)));
                patientDetails = fhirServiceApiInterface.getPatientNcdListBySearchText(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), patientRequestDTO);
            }
            if (!patientDetails.isEmpty()) {
                callRegisters = callRegisterRepository.getCallRegisterByPatientIds(patientRequestDTO.getSiteId(),
                        AppointmentType.LOST_TO_FOLLOW_UP.name(), false, patientDetails.keySet());
            }
            List<FollowUpDTO> followUpList = constructFollowUpList(callRegisters, patientDetails, Constants.LOST_TO_FOLLOW_UP);
            return new ResponseListDTO<>(followUpList, null);
        } else {
            Page<Map<String, Object>> callRegisters = callRegisterRepository.getLostToFollowUpCallRegister(
                    AppointmentType.LOST_TO_FOLLOW_UP.name(), patientRequestDTO.getSiteId(), false,
                    (Objects.isNull(remainingAttempts) ? new ArrayList<>() : remainingAttempts),
                    callRegisterCount, dateFilter.get(Constants.START_DATE), dateFilter.get(Constants.END_DATE),
                    pageable);
            if (!callRegisters.getContent().isEmpty()) {
                PatientRequestDTO patientRequest = new PatientRequestDTO();
                patientRequest.setId(callRegisters.getContent().stream().map(
                        callRegister -> callRegister.get(FieldConstants.PATIENT_ID).toString())
                        .collect(Collectors.joining(Constants.COMMA)));
                patientDetails = fhirServiceApiInterface.getPatientNcdListBySearchText(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), patientRequest);
            }
            List<FollowUpDTO> followUpList = constructFollowUpList(callRegisters.getContent(), patientDetails,
                    Constants.LOST_TO_FOLLOW_UP);
            return new ResponseListDTO<>(followUpList, callRegisters.getTotalElements());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseListDTO<FollowUpDTO> getMedicalReviewFollowUpPatients(PatientRequestDTO patientRequestDTO) {

        // date filter and sort
        Map<String, String> dateFilter = getFollowupDateFilter(patientRequestDTO);
        List<Sort.Order> sorts = new ArrayList<>();
        addSorting(sorts, patientRequestDTO, Constants.MEDICAL_REVIEW);
        Pageable pageable = Pagination.setPagination(patientRequestDTO.getSkip(), patientRequestDTO.getLimit(), sorts);

        // remaining attempts
        List<Integer> remainingAttempts = patientRequestDTO.getRemainingAttempts();
        int callRegisterCount = Constants.ONE;
        if (!Objects.isNull(remainingAttempts)) {
            for (int index = 0; index < remainingAttempts.size(); index++) {
                remainingAttempts.set(index, followUpCallAttempts - remainingAttempts.get(index));
                callRegisterCount = remainingAttempts.get(index) == Constants.ZERO ? Constants.ZERO : Constants.ONE;
            }
        }

        Map<String, PatientDetailsDTO> patientDetails = new HashMap<>();
        if (Objects.nonNull(patientRequestDTO.getSearchText())
                && !(patientRequestDTO.getSearchText().isEmpty() || patientRequestDTO.getSearchText().isBlank())) {
            List<Map<String, Object>> callRegisters = new ArrayList<>();
            List<Map<String, Object>> callRegisterPatientIds =
                    callRegisterRepository.getMedicalReviewFollowUpCallRegisterPatientIds(
                    patientRequestDTO.getSiteId(), AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW.name(), false,
                    (Objects.isNull(remainingAttempts) ? new ArrayList<>() : remainingAttempts), callRegisterCount,
                    dateFilter.get(Constants.START_DATE), dateFilter.get(Constants.END_DATE));
            if (Objects.nonNull(callRegisterPatientIds) && !callRegisterPatientIds.isEmpty()) {
                patientRequestDTO.setId(callRegisterPatientIds.stream().map(
                                callRegisterPatientId -> callRegisterPatientId.get(FieldConstants.PATIENT_ID).toString())
                        .collect(Collectors.joining(Constants.COMMA)));
                patientDetails = fhirServiceApiInterface.getPatientNcdListBySearchText(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), patientRequestDTO);
            }
            if (!patientDetails.isEmpty()) {
                callRegisters = callRegisterRepository.getCallRegisterByPatientIds(patientRequestDTO.getSiteId(),
                        AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW.name(), false, patientDetails.keySet());
            }
            List<FollowUpDTO> followUpList = constructFollowUpList(callRegisters, patientDetails,
                    Constants.MEDICAL_REVIEW);
            return new ResponseListDTO<>(followUpList, null);
        } else {
            Page<Map<String, Object>> callRegisters = callRegisterRepository.getMedicalReviewFollowUpCallRegister(
                    patientRequestDTO.getSiteId(), AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW.name(), false,
                    (Objects.isNull(remainingAttempts) ? new ArrayList<>() : remainingAttempts), callRegisterCount,
                    dateFilter.get(Constants.START_DATE), dateFilter.get(Constants.END_DATE),
                    pageable);
            if (!callRegisters.getContent().isEmpty()) {
                PatientRequestDTO patientRequest = new PatientRequestDTO();
                patientRequest.setId(callRegisters.getContent().stream().map(
                                callRegister -> callRegister.get(FieldConstants.PATIENT_ID).toString())
                        .collect(Collectors.joining(Constants.COMMA)));
                patientDetails = fhirServiceApiInterface.getPatientNcdListBySearchText(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), patientRequest);
            }
            List<FollowUpDTO> followUpList = constructFollowUpList(callRegisters.getContent(), patientDetails,
                    Constants.MEDICAL_REVIEW);
            return new ResponseListDTO<>(followUpList, callRegisters.getTotalElements());
        }
    }

    /**
     * <p>
     *  Method to calculate date filter for followup based on date range.
     * </p>
     * @param patientRequestDTO - Contains data about a patient request.
     * @return - Returns map contains start and end date.
     */
    private Map<String, String> getFollowupDateFilter(PatientRequestDTO patientRequestDTO) {
        Map<String, String> dateFilter = new HashMap<>();
        String userTimezone = UserContextHolder.getUserDto().getTimezone().getOffset();
        if (!Objects.isNull(patientRequestDTO.getDateRange())) {
            if (Constants.FOLLOWUP_DAILY.equals(patientRequestDTO.getDateRange())) {
                dateFilter.put(Constants.START_DATE,
                        DateUtil.getUserTimezoneTime(userTimezone, Constants.ZERO, Constants.BOOLEAN_FALSE));
                dateFilter.put(Constants.END_DATE,
                        DateUtil.getUserTimezoneTime(userTimezone, Constants.ZERO, Constants.BOOLEAN_TRUE));
            } else if (Constants.DASHBOARD_YESTERDAY.equals(patientRequestDTO.getDateRange())) {
                dateFilter.put(Constants.START_DATE,
                        DateUtil.getUserTimezoneTime(userTimezone, Constants.ONE, Constants.BOOLEAN_FALSE));
                dateFilter.put(Constants.END_DATE,
                        DateUtil.getUserTimezoneTime(userTimezone, Constants.ONE,  Constants.BOOLEAN_TRUE));
            } else if (Constants.FOLLOWUP_WEEKLY.equals(patientRequestDTO.getDateRange())) {
                String startDate = DateUtil.getStartDayOfWeekByUserTimeZone(userTimezone);
                String endDate = DateUtil.convertDateToString(
                        DateUtil.addDateWithTimezone(DateUtil.formatDate(startDate,
                                Constants.DATE_FORMAT_WITHOUT_MILLISECOND), Constants.SEVEN, userTimezone));
                dateFilter.put(Constants.START_DATE, startDate);
                dateFilter.put(Constants.END_DATE, endDate);
            } else if (Constants.FOLLOWUP_MONTHLY.equals(patientRequestDTO.getDateRange())) {
                dateFilter.put(Constants.START_DATE, DateUtil.getStartDayOfMonthByUserTimeZone(userTimezone));
                dateFilter.put(Constants.END_DATE, DateUtil.getUserTimezoneTime(userTimezone,
                        Constants.ZERO,  Constants.BOOLEAN_TRUE));
            } else if (!Objects.isNull(patientRequestDTO.getCustomDate())
                            && !Objects.isNull(patientRequestDTO.getCustomDate().get(Constants.START_DATE))
                            && !Objects.isNull(patientRequestDTO.getCustomDate().get(Constants.END_DATE))) {
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(patientRequestDTO.getCustomDate().get(Constants.START_DATE));
                dateFilter.put(Constants.START_DATE, DateUtil.getISOString(calendar));
                calendar.setTime(patientRequestDTO.getCustomDate().get(Constants.END_DATE));
                dateFilter.put(Constants.END_DATE, DateUtil.getISOString(calendar));
            }
        }
        return dateFilter;
    }

    /**
     * Construct the followup list
     *
     * @param callRegisters the call register details as a page object
     * @param patientDetails patient details of the call register
     * @param type appointment type
     * @return the followup list
     */
    private List<FollowUpDTO> constructFollowUpList(List<Map<String, Object>> callRegisters,
                                                    Map<String, PatientDetailsDTO> patientDetails, String type) {
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        List<FollowUpDTO> followUpList = callRegisters.stream().map(callRegister -> {
            PatientDetailsDTO patientDetail = patientDetails.get(callRegister.get(FieldConstants.PATIENT_ID).toString());
            if (Objects.nonNull(patientDetail)) {
                FollowUpDTO followUpDetail = mapper.map(patientDetail, FollowUpDTO.class);
                followUpDetail.setVillageName(patientDetail.getVillage());
                setFollowupBasicDetails(followUpDetail, callRegister);
                switch (type) {
                    case (Constants.SCREENED) -> {
                        long dateDiff = 0L;
                        if (Objects.nonNull(callRegister.get(FieldConstants.SCREENING_DATE_TIME))) {
                            dateDiff = DateUtil.daysSincePast(Date.from(
                                    Instant.parse(callRegister.get(FieldConstants.SCREENING_DATE_TIME).toString())));
                            if (screeningFollowupRemainingDays < dateDiff) {
                                followUpDetail.setReferredDateSince(dateDiff - screeningFollowupRemainingDays);
                            }
                            followUpDetail.setDueDate(DateUtil.formatDate(
                                    callRegister.get(FieldConstants.SCREENING_DATE_TIME).toString()));
                        }
                    }
                    case (Constants.ASSESSMENT) -> {
                        long dateDiff = 0L;
                        if (Objects.nonNull(callRegister.get(FieldConstants.ASSESSMENT_DATE))) {
                            dateDiff = DateUtil.daysSincePast(Date.from(
                                    Instant.parse(callRegister.get(FieldConstants.ASSESSMENT_DATE).toString())));
                            if (assessmentFollowupRemainingDays < dateDiff) {
                                followUpDetail.setReferredDateSince(dateDiff - assessmentFollowupRemainingDays);
                            }
                            followUpDetail.setDueDate(DateUtil.formatDate(
                                    callRegister.get(FieldConstants.ASSESSMENT_DATE).toString()));
                        }
                    }
                    case (Constants.LOST_TO_FOLLOW_UP) -> {
                        List<String> overDueCategories = new ArrayList<>();
                        Date currentDate = DateUtil.formatDate(DateUtil.getISOStringWithoutMillisecond(
                                Calendar.getInstance()), Constants.DATE_FORMAT_WITHOUT_MILLISECOND);
                        String nextBpAssessmentDate =
                                Objects.isNull(callRegister.get(FieldConstants.NEXT_BP_ASSESSMENT_DATE))
                                        ? null : callRegister.get(FieldConstants.NEXT_BP_ASSESSMENT_DATE).toString();
                        String nextBgAssessmentDate =
                                Objects.isNull(callRegister.get(FieldConstants.NEXT_BG_ASSESSMENT_DATE))
                                        ? null : callRegister.get(FieldConstants.NEXT_BG_ASSESSMENT_DATE).toString();
                        String medicalReviewDate =
                                Objects.isNull(callRegister.get(FieldConstants.MEDICAL_REVIEW_DATE))
                                        ? null : callRegister.get(FieldConstants.MEDICAL_REVIEW_DATE).toString();
                        String dueDate = Objects.isNull(callRegister.get(FieldConstants.DUE_DATE))
                                ? null : callRegister.get(FieldConstants.DUE_DATE).toString();
                        if (Objects.nonNull(currentDate) && ((Objects.nonNull(nextBpAssessmentDate)
                                && (DateUtil.getCalendarDiff(DateUtil.formatDate(nextBpAssessmentDate,
                                        Constants.DATE_FORMAT), currentDate) >= lostToFollowupRemainingDays))
                                || (Objects.nonNull(nextBgAssessmentDate)
                                && (DateUtil.getCalendarDiff(DateUtil.formatDate(nextBgAssessmentDate,
                                        Constants.DATE_FORMAT), currentDate) >= lostToFollowupRemainingDays)))) {
                            overDueCategories.add(Constants.WORKFLOW_ASSESSMENT);
                        }
                        if (Objects.nonNull(medicalReviewDate) && Objects.nonNull(currentDate)
                                && (DateUtil.getCalendarDiff(DateUtil.formatDate(medicalReviewDate,
                                        Constants.DATE_FORMAT),
                                currentDate))
                                >= lostToFollowupRemainingDays) {
                            overDueCategories.add(Constants.MEDICAL_REVIEW_CATEGORY);
                        }
                        followUpDetail.setOverDueCategories(overDueCategories);
                        if (Objects.nonNull(dueDate)) {
                            followUpDetail.setDueDate(DateUtil.formatDate(dueDate, Constants.DATE_FORMAT));
                        }
                        if (Objects.nonNull(followUpDetail.getDueDate()) && Objects.nonNull(currentDate)) {
                            followUpDetail.setReferredDateSince(DateUtil.getCalendarDiff(
                                    DateUtil.formatDate(dueDate, Constants.DATE_FORMAT), currentDate));
                        }
                    }
                    case (Constants.MEDICAL_REVIEW) -> {
                        String nextMedicalReviewDate =
                                Objects.isNull(callRegister.get(FieldConstants.NEXT_MEDICAL_REVIEW_DATE))
                                        ? null : callRegister.get(FieldConstants.NEXT_MEDICAL_REVIEW_DATE).toString();
                        long dateDiff = DateUtil.daysSincePast(DateUtil.formatDate(nextMedicalReviewDate,
                                Constants.MEDICAL_REVIEW_DATE_FORMAT));
                        if (medicalReviewFollowupRemainingDays < dateDiff) {
                            followUpDetail.setReferredDateSince(dateDiff - medicalReviewFollowupRemainingDays);
                        }
                        if (Objects.nonNull(nextMedicalReviewDate)) {
                            followUpDetail.setDueDate(DateUtil.formatDate(nextMedicalReviewDate,
                                    Constants.MEDICAL_REVIEW_DATE_FORMAT));
                        }
                    }
                    default -> {
                        // No specific sorting rules for other types - using default sort order
                    }
                }
                return followUpDetail;
            }
            return null;
        }).filter(Objects::nonNull).toList();
        return followUpList != null ? followUpList : Collections.emptyList();
    }

    /**
     * Set the followup basic details
     *
     * @param followUpDetail basic followup details
     * @param callRegister call register to get the details
     */
    private void setFollowupBasicDetails(FollowUpDTO followUpDetail, Map<String, Object> callRegister) {
        followUpDetail.setId(Objects.nonNull(callRegister.get(Constants.CALL_REGISTER_ID)) ?
            Long.parseLong(String.valueOf(callRegister.get(Constants.CALL_REGISTER_ID))) :
            Long.parseLong(String.valueOf(callRegister.get(Constants.ID))));
        followUpDetail.setRetryAttempts(Objects.nonNull(callRegister.get(FieldConstants.ATTEMPTS))
                ? followUpCallAttempts - Integer.parseInt(callRegister.get(FieldConstants.ATTEMPTS).toString())
                : followUpCallAttempts);
        followUpDetail.setType(AppointmentType.valueOf(String.valueOf(callRegister.get(FieldConstants.TYPE))));
        if (Objects.nonNull(callRegister.get(FieldConstants.IS_INITIATED))) {
            followUpDetail.setIsInitiated(Boolean.valueOf(callRegister.get(FieldConstants.IS_INITIATED).toString()));
        }
        if (Objects.nonNull(callRegister.get(FieldConstants.IS_COMPLETED))) {
            followUpDetail.setIsCompleted(Boolean.valueOf(callRegister.get(FieldConstants.IS_COMPLETED).toString()));
        }
        followUpDetail.setMemberId(String.valueOf(callRegister.get(FieldConstants.MEMBER_ID)));
        followUpDetail.setReferredSiteId(String.valueOf(callRegister.get(FieldConstants.REFERRED_SITE_ID)));
        followUpDetail.setCreatedAt(DateUtil.convertToTimestamp(callRegister.get(FieldConstants.CREATED_AT).toString()));
        followUpDetail.setUpdatedAt(DateUtil.convertToTimestamp(callRegister.get(FieldConstants.UPDATED_AT).toString()));
        followUpDetail.setDeleted(Boolean.parseBoolean(callRegister.get(FieldConstants.IS_DELETED).toString()));
        followUpDetail.setActive(Boolean.parseBoolean(callRegister.get(FieldConstants.IS_ACTIVE).toString()));
        followUpDetail.setCountyName(Objects.isNull(callRegister.get(FieldConstants.DISTRICT_NAME))
                ? null : callRegister.get(FieldConstants.DISTRICT_NAME).toString());
        followUpDetail.setSubCountyName(Objects.isNull(callRegister.get(FieldConstants.CHIEFDOM_NAME))
                ? null : callRegister.get(FieldConstants.CHIEFDOM_NAME).toString());
        followUpDetail.setCommunityHealthUnitName(
                Objects.isNull(callRegister.get(FieldConstants.HEALTH_FACILITY_NAME))
                        ? null : callRegister.get(FieldConstants.HEALTH_FACILITY_NAME).toString());
        followUpDetail.setMemberId(Objects.isNull(callRegister.get(FieldConstants.MEMBER_ID))
                ? null : callRegister.get(FieldConstants.MEMBER_ID).toString());
        followUpDetail.setPatientId(Objects.isNull(callRegister.get(FieldConstants.PATIENT_ID))
                ? null : callRegister.get(FieldConstants.PATIENT_ID).toString());
        if (Objects.isNull(followUpDetail.getVillageId())) {
            followUpDetail.setVillageId(Objects.isNull(callRegister.get(FieldConstants.VILLAGE_ID))
                    ? null : callRegister.get(FieldConstants.VILLAGE_ID).toString());
        }
        if (Objects.isNull(followUpDetail.getVillageName())) {
            followUpDetail.setVillageName(Objects.isNull(callRegister.get(FieldConstants.VILLAGE_NAME))
                    ? null : callRegister.get(FieldConstants.VILLAGE_NAME).toString());
        }
        followUpDetail.setIsWrongNumber(Objects.isNull(callRegister.get(FieldConstants.IS_WRONG_NUMBER))
                ? null : Boolean.parseBoolean(callRegister.get(FieldConstants.IS_WRONG_NUMBER).toString()));
    }

    /**
     * Create the sort list based on the screening date, attempts and patient id.
     *
     * @param sorts             the sort list to add sort fields
     * @param patientRequestDTO patientRequestDTO to get sort fields conditions.
     * @param type the sort type
     */
    private void addSorting(List<Sort.Order> sorts, PatientRequestDTO patientRequestDTO, String type) {
        switch (type) {
            case (Constants.SCREENED) -> {
                if (!Objects.isNull(patientRequestDTO.getSort())
                        && Boolean.TRUE.equals(patientRequestDTO.getSort().getIsScreeningDueDate())) {
                    sorts.add(new Sort.Order(Sort.Direction.DESC, FieldConstants.SCREENING_DATE_TIME));
                } else if (!Objects.isNull(patientRequestDTO.getSort()) &&
                        Boolean.FALSE.equals(patientRequestDTO.getSort().getIsScreeningDueDate())) {
                    sorts.add(new Sort.Order(Sort.Direction.ASC, FieldConstants.SCREENING_DATE_TIME));
                } else {
                    sorts.add(new Sort.Order(Sort.Direction.ASC, FieldConstants.ATTEMPTS));
                    sorts.add(new Sort.Order(Sort.Direction.ASC, FieldConstants.SCREENING_DATE_TIME));
                }
                sorts.add(new Sort.Order(Sort.Direction.DESC, FieldConstants.PATIENT_ID));
            }
            case (Constants.ASSESSMENT) -> {
                if (!Objects.isNull(patientRequestDTO.getSort())
                        && Boolean.TRUE.equals(patientRequestDTO.getSort().getIsAssessmentDueDate())) {
                    sorts.add(Sort.Order.asc(FieldConstants.ASSESSMENT_DATE));
                } else {
                    sorts.add(new Sort.Order(Sort.Direction.ASC, FieldConstants.ATTEMPTS));
                    sorts.add(Sort.Order.asc(FieldConstants.ASSESSMENT_DATE));
                }
                sorts.add(new Sort.Order(Sort.Direction.DESC, FieldConstants.PATIENT_ID));
            }
            case (Constants.LOST_TO_FOLLOW_UP) -> {
                if (Objects.nonNull(patientRequestDTO.getSort())
                        && Boolean.TRUE.equals(patientRequestDTO.getSort().getIsMedicalReviewDueDate())) {
                    sorts.add(new Sort.Order(Sort.Direction.DESC, FieldConstants.NEXT_MEDICAL_REVIEW_DATE));
                } else if (Objects.nonNull(patientRequestDTO.getSort())
                        && Boolean.TRUE.equals(patientRequestDTO.getSort().getIsAssessmentDueDate())) {
                    sorts.add(new Sort.Order(Sort.Direction.DESC, FieldConstants.ASSESSMENT_DATE));
                } else {
                    sorts.add(new Sort.Order(Sort.Direction.ASC, FieldConstants.ATTEMPTS));
                    sorts.add(new Sort.Order(Sort.Direction.DESC, FieldConstants.NEXT_MEDICAL_REVIEW_DATE));
                }
                sorts.add(new Sort.Order(Sort.Direction.DESC, FieldConstants.PATIENT_ID));
            }
            case (Constants.MEDICAL_REVIEW) -> {
                if(!Objects.isNull(patientRequestDTO.getSort()) &&
                        Boolean.TRUE.equals(patientRequestDTO.getSort().getIsMedicalReviewDueDate())) {
                    sorts.add(new Sort.Order(Sort.Direction.DESC, FieldConstants.NEXT_MEDICAL_REVIEW_DATE));
                } else {
                    sorts.add(new Sort.Order(Sort.Direction.ASC, FieldConstants.ATTEMPTS));
                    sorts.add(new Sort.Order(Sort.Direction.ASC, FieldConstants.NEXT_MEDICAL_REVIEW_DATE));
                }
                sorts.add(new Sort.Order(Sort.Direction.DESC, FieldConstants.PATIENT_ID));
            }
            default -> {
                // No specific sorting rules for other types - using default sort order
            }
        }
    }

    /**
     * <p>
     * This function Creates and updates lost to followup type patients registers for the patient
     * </p>
     *
     * @param callRegister {@link CallRegister} request that contains the patient related details
     */
    private void addLostToFollowup(CallRegister callRegister) {
        CallRegister lostToFollowupRegister = constructLostToFollowupRegister(callRegister);
        List<CallRegister> lostToFollowupRegisters
                = callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                lostToFollowupRegister.getMemberId(), AppointmentType.LOST_TO_FOLLOW_UP);

        if (!lostToFollowupRegisters.isEmpty()) {
            lostToFollowupRegisters.forEach(lostCallRegister ->
            {
                lostCallRegister.setIsCompleted(Boolean.TRUE);
                lostCallRegister.setDeleted(Boolean.TRUE);
                if (Objects.isNull(lostToFollowupRegister.getNextMedicalReviewDate())) {
                    lostToFollowupRegister.setNextMedicalReviewDate(lostCallRegister.getNextMedicalReviewDate());
                }

                if (Objects.isNull(lostToFollowupRegister.getNextBPAssessmentDate())) {
                    lostToFollowupRegister.setNextBPAssessmentDate(lostCallRegister.getNextBPAssessmentDate());
                }

                if (Objects.isNull(lostToFollowupRegister.getNextBGAssessmentTime())) {
                    lostToFollowupRegister.setNextBGAssessmentTime(lostCallRegister.getNextBGAssessmentTime());
                }
            });
            callRegisterRepository.saveAll(lostToFollowupRegisters);
        }
        callRegisterRepository.save(lostToFollowupRegister);
    }

    /**
     * <p>
     * This function maps the call register to create lost to followup
     * </p>
     *
     * @param callRegister {@link CallRegister} request that contains the call register details of the patient
     */
    private CallRegister constructLostToFollowupRegister(CallRegister callRegister) {
        CallRegister lostToFollowupRegister = new CallRegister();
        lostToFollowupRegister.setMemberId(callRegister.getMemberId());
        lostToFollowupRegister.setPatientId(callRegister.getPatientId());
        lostToFollowupRegister.setIsInitiated(callRegister.getIsInitiated());
        lostToFollowupRegister.setType(AppointmentType.LOST_TO_FOLLOW_UP);
        lostToFollowupRegister.setIsWrongNumber(callRegister.getIsWrongNumber());
        lostToFollowupRegister.setVillageId(callRegister.getVillageId());
        lostToFollowupRegister.setNextMedicalReviewDate(callRegister.getNextMedicalReviewDate());
        lostToFollowupRegister.setNextBGAssessmentTime(callRegister.getNextBGAssessmentTime());
        lostToFollowupRegister.setNextBPAssessmentDate(callRegister.getNextBPAssessmentDate());
        lostToFollowupRegister.setIsCompleted(callRegister.getIsCompleted());
        lostToFollowupRegister.setReferredSiteId(callRegister.getReferredSiteId());
        return lostToFollowupRegister;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deleteNcdCallRegister(FollowUpDTO followUpDTO) {
        if (Objects.nonNull(followUpDTO.getMemberId())) {
            List<CallRegister> callRegisters
                    = callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                            followUpDTO.getMemberId(), followUpDTO.getType());
            if (!callRegisters.isEmpty()) {
                // Mark completed only (not deleted) so incremental fetch-synced-data sync still
                // returns the record with isCompleted=true instead of hiding it entirely.
                callRegisters.forEach(callRegister -> callRegister.setIsCompleted(Boolean.TRUE));
                callRegisterRepository.saveAll(callRegisters);
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void completeReferredCallRegisters(String memberId) {
        if (Objects.isNull(memberId) || memberId.isBlank()) {
            return;
        }
        List<CallRegister> callRegisters = callRegisterRepository
                .findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(memberId, AppointmentType.REFERRED);
        if (callRegisters.isEmpty()) {
            return;
        }
        callRegisters.forEach(callRegister -> callRegister.setIsCompleted(Boolean.TRUE));
        callRegisterRepository.saveAll(callRegisters);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void transferCallRegisters(String patientReference, String siteReference) {
        if (Objects.nonNull(patientReference) && Objects.nonNull(siteReference)) {
            List<CallRegister> callRegisters
                    = callRegisterRepository.findByPatientIdAndIsDeletedFalse(patientReference);
            if (!callRegisters.isEmpty()) {
                callRegisters.forEach(callRegister -> {
                    callRegister.setReferredSiteId(siteReference);
                });
                callRegisterRepository.saveAll(callRegisters);
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    public void createFollowUps(List<FollowUpDTO> followUpDTOS) {
        ModelMapper mapper = new ModelMapper();
        List<CallRegister> callRegisters = new ArrayList<>();

        for (FollowUpDTO followUp: followUpDTOS) {
            CallRegister callRegister = mapper.map(followUp, CallRegister.class);
            callRegister.setIsCompleted(Boolean.FALSE);
            callRegister.setIsWrongNumber(Boolean.FALSE);
            callRegister.setAttempts(Constants.ZERO);
            callRegister.setVisits(Constants.ZERO);
            callRegister.setCreatedBy(followUp.getProvenance().getSpiceUserId());
            callRegister.setUpdatedBy(followUp.getProvenance().getSpiceUserId());
            callRegisters.add(callRegister);

        }
        callRegisterRepository.saveAll(callRegisters);
    }
}
