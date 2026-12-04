package com.mdtlabs.coreplatform.spiceservice.assessment.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusBatch;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusBatchContextHolder;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.RedRiskNotification;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.InAppNotificationDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.OfflineSyncLogDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SmsDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SMSTemplate;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.NotificationApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.OfflineApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.RiskAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.RiskLevelAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.Repository.RedRiskNotificationRepository;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CBSDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MentalHealthDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RiskAlgorithmDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLog;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SymptomDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.pregnancy.PregnancySymptomDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import com.mdtlabs.coreplatform.spiceservice.common.MetaUtils;

/**
 * Implementation of the AssessmentService interface.
 * <p>
 * This class provides the business logic for assessment operations, including creating assessments
 * and managing follow-up actions based on the assessment outcomes.
 * </p>
 */
@Service
public class AssessmentServiceImpl implements AssessmentService {

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final FollowUpService followUpService;

    private final CallRegisterRepository callRegisterRepository;

    @Value("${app.successful-call-attempts}")
    private int successfulCallAttempts;
    private final RedRiskNotificationRepository redRiskNotificationRepository;

    @Value("${app.enable-red-risk-notification}")
    private boolean enableRedRiskNotification;

    private final UserServiceApiInterface userApiInterface;

    private final NotificationApiInterface notificationApiInterface;

    private final RiskAlgorithm riskAlgorithm;

    private final StaticDataService staticDataService;

    private final CustomizedModulesService customizedModulesService;

    private final RiskLevelAlgorithm riskLevelAlgorithm;

    private final ObjectMapper objectMapper;

    private final OfflineApiInterface offlineApiInterface;

    private final PatientStatusService patientStatusService;

    private final MetaUtils metaUtils;

    public AssessmentServiceImpl(FhirServiceApiInterface fhirServiceApiInterface, FollowUpService followUpService,
                                 CallRegisterRepository callRegisterRepository, RedRiskNotificationRepository redRiskNotificationRepository,
                                 UserServiceApiInterface userApiInterface, NotificationApiInterface notificationApiInterface,
                                 RiskAlgorithm riskAlgorithm, StaticDataService staticDataService, CustomizedModulesService customizedModulesService,
                                 RiskLevelAlgorithm riskLevelAlgorithm, OfflineApiInterface offlineApiInterface,
                                 ObjectMapper objectMapper, MetaUtils metaUtils, PatientStatusService patientStatusService) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.followUpService = followUpService;
        this.callRegisterRepository = callRegisterRepository;
        this.redRiskNotificationRepository = redRiskNotificationRepository;
        this.userApiInterface = userApiInterface;
        this.notificationApiInterface = notificationApiInterface;
        this.riskAlgorithm = riskAlgorithm;
        this.staticDataService = staticDataService;
        this.customizedModulesService = customizedModulesService;
        this.riskLevelAlgorithm = riskLevelAlgorithm;
        this.offlineApiInterface = offlineApiInterface;
        this.objectMapper = objectMapper;
        this.metaUtils = metaUtils;
        this.patientStatusService = patientStatusService;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public AssessmentDTO createAssessment(AssessmentDTO assessmentDTO) {
        if (Constants.NON_COMMUNITY.equals(assessmentDTO.getAssessmentType())) {
            assessmentDTO = createNcdAssessment(assessmentDTO);
        } else {
            // One patient_status load/save per assessment instead of one per branch that touches
            // it (UHIS-2713): every patientStatusService call below reads/writes this batch
            // instead of the DB directly.
            PatientStatusBatch patientStatusBatch = openPatientStatusBatch(assessmentDTO);
            try {
                setReferralTicketType(assessmentDTO);
                preAssessmentFollowUp(assessmentDTO);

                // For referred assessments, set encounter.patientId from member so fhir-mapper can resolve the member (avoids "Household Member not Found" 1007)
                if (Objects.nonNull(assessmentDTO.getEncounter()) && Boolean.TRUE.equals(assessmentDTO.getEncounter().isReferred())
                        && StringUtil.isBlank(assessmentDTO.getEncounter().getPatientId())
                        && StringUtil.isNotBlank(assessmentDTO.getEncounter().getMemberId())) {
                    HouseholdMemberDTO member = getHouseholdMemberById(assessmentDTO.getEncounter().getMemberId());
                    if (Objects.nonNull(member) && StringUtil.isNotBlank(member.getPatientId())) {
                        assessmentDTO.getEncounter().setPatientId(member.getPatientId());
                    }
                }
                AssessmentDTO patientAssessmentDTO = fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO);
                assessmentDTO.setId(patientAssessmentDTO.getId());
                assessmentDTO.setReferralTicketType(patientAssessmentDTO.getReferralTicketType());
                postAssessmentFollowUp(assessmentDTO);
                List<InAppNotificationDTO> inAppNotificationDTOS = savecbsNotifiableConditions(assessmentDTO);
                if (!inAppNotificationDTOS.isEmpty()) {
                    notificationApiInterface.createInappNotification(CommonUtil.getAuthToken(), CommonUtil.getTenantId(), inAppNotificationDTOS);
                }
            } finally {
                closePatientStatusBatch(patientStatusBatch);
            }
        }
        return assessmentDTO;
    }

    /**
     * Opens the per-request {@link PatientStatusBatch} (UHIS-2713) for this assessment's member
     * and makes it the ambient batch via {@link PatientStatusBatchContextHolder}. The batch itself
     * loads lazily on first actual use, so assessment types that never touch patient_status (e.g.
     * eye care, cataract) still make zero patient_status queries, exactly as before this change.
     *
     * @return the opened batch, or null if the assessment has no member to scope one to
     */
    private PatientStatusBatch openPatientStatusBatch(AssessmentDTO assessmentDTO) {
        String memberId = Objects.nonNull(assessmentDTO.getEncounter()) ? assessmentDTO.getEncounter().getMemberId() : null;
        if (StringUtil.isBlank(memberId)) {
            return null;
        }
        PatientStatusBatch patientStatusBatch = new PatientStatusBatch(memberId);
        PatientStatusBatchContextHolder.set(patientStatusBatch);
        return patientStatusBatch;
    }

    /**
     * Flushes and clears the batch opened by {@link #openPatientStatusBatch}. Nested try/finally
     * so a saveAll failure in flush() can never skip clear() - otherwise the stale batch would
     * stay on this pooled thread and silently swallow a later, unrelated request's patient_status
     * writes for the same member.
     */
    private void closePatientStatusBatch(PatientStatusBatch patientStatusBatch) {
        if (Objects.isNull(patientStatusBatch)) {
            return;
        }
        try {
            patientStatusService.flush(patientStatusBatch);
        } finally {
            PatientStatusBatchContextHolder.clear();
        }
    }

    /**
     * Saves notifiable conditions from an assessment into the CBSurveillance repository.
     *
     * @param assessmentDTO The assessment data transfer object containing notifiable conditions data.
     */
    public List<InAppNotificationDTO> savecbsNotifiableConditions(AssessmentDTO assessmentDTO) {
        return mapAssessmentToCBSurveillance(assessmentDTO);
    }

    /**
     * Maps data from AssessmentDTO to CBSurveillance entity.
     *
     * @param assessmentDTO The input assessment data transfer object.
     * @return A populated CBSurveillance entity.
     */
    private List<InAppNotificationDTO> mapAssessmentToCBSurveillance(AssessmentDTO assessmentDTO) {
        List<CBSDTO> cbsDetailsList = extractCBSDTOs(assessmentDTO).stream()
                .filter(this::hasNotifiableConditions)
                .toList();
        List<InAppNotificationDTO> inAppNotifications = new ArrayList<>();
        // Member details are only needed for a CBS notification. Skipping the lookup avoids an
        // empty member-id call that fhir-mapper turned into a full-partition COUNT (UHIS-3051).
        if (cbsDetailsList.isEmpty()) {
            return inAppNotifications;
        }

        List<String> memberIds = cbsDetailsList.stream()
                .map(cbsDetail -> assessmentDTO.getEncounter().getMemberId())
                .distinct()
                .toList();

        Map<String, HouseholdMemberDTO> memberDetailsMap = fetchMemberDetails(memberIds);
        // Same spiceUserId for every CBSDTO in this assessment - fetch once, not once per entry.
        UserResponseDTO chwUser = Objects.nonNull(assessmentDTO.getEncounter())
                ? userApiInterface.getUser(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                        assessmentDTO.getEncounter().getProvenance().getSpiceUserId()).getBody()
                : null;

        for (CBSDTO cbsDetail : cbsDetailsList) {
            InAppNotificationDTO inAppNotificationDTO = new InAppNotificationDTO();
            Map<String, Object> cbSurveillance = new HashMap<>();
            if(Objects.isNull(assessmentDTO.getPeerSupervisorId())) {
                throw new SpiceValidation(16015);
            }

            List<String> notifiableConditionsTexts = cbsDetail.getNotifiableConditions().stream()
                    .map(notification -> metaUtils.getText(notification))
                    .toList();

            cbSurveillance.put(Constants.NOTIFIABLE_CONDITIONS, notifiableConditionsTexts);

            if (StringUtil.isNotBlank(cbsDetail.getOtherNotifiableConditions())) {
                cbSurveillance.put(Constants.OTHER_NOTIFIABLE_CONDITIONS, cbsDetail.getOtherNotifiableConditions());
            }

            if (Objects.nonNull(assessmentDTO.getEncounter())) {
                cbSurveillance.put(Constants.MEMBER_NAME, memberDetailsMap.get(assessmentDTO.getEncounter().getMemberId()).getName());
                cbSurveillance.put(Constants.MEMBER_PHONENUMBER, memberDetailsMap.get(assessmentDTO.getEncounter().getMemberId()).getPhoneNumber());
                if (Objects.nonNull(chwUser)) {
                    cbSurveillance.put(Constants.CHW_NAME, StringUtil.constructString(
                            Objects.nonNull(chwUser.getFirstName()) ? chwUser.getFirstName() : Constants.EMPTY,
                            Objects.nonNull(chwUser.getMiddleName()) ? chwUser.getMiddleName() : Constants.EMPTY,
                            Objects.nonNull(chwUser.getLastName()) ? chwUser.getLastName() : Constants.EMPTY
                    ));
                    cbSurveillance.put(Constants.CHW_PHONENUMBER, chwUser.getPhoneNumber());
                    cbSurveillance.put(Constants.COUNTRY_CODE, chwUser.getCountryCode());
                }
            }

            cbSurveillance.put(Constants.ASSESSMENT_DATE, assessmentDTO.getEncounter().getProvenance().getModifiedDate());
            cbSurveillance.put(Constants.VILLAGE_NAME, memberDetailsMap.get(assessmentDTO.getEncounter().getMemberId()).getVillage());
            InAppNotificationDTO notificationData = covertToInAppNotification(inAppNotificationDTO, assessmentDTO, Constants.CBS, cbSurveillance, assessmentDTO.getEncounter().getMemberId());
            inAppNotifications.add(notificationData);
        }
        return inAppNotifications;
    }

    private boolean hasNotifiableConditions(CBSDTO cbsDetail) {
        return Objects.nonNull(cbsDetail.getNotifiableConditions()) && !cbsDetail.getNotifiableConditions().isEmpty();
    }

    private Map<String, HouseholdMemberDTO> fetchMemberDetails(List<String> memberIds) {
        if (Objects.isNull(memberIds) || memberIds.isEmpty()) {
            return new HashMap<>();
        }
        List<HouseholdMemberDTO> members = fhirServiceApiInterface.getMembers(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), memberIds).getBody();
        if (members == null) {
            return new HashMap<>();
        }
        return members.stream()
                .collect(Collectors.toMap(HouseholdMemberDTO::getId, Function.identity()));
    }

    private InAppNotificationDTO covertToInAppNotification(InAppNotificationDTO inAppNotificationDTO, AssessmentDTO assessmentDTO,
                                                        String formType, Map<String, Object> cbSurveillance, String memberId) {
        inAppNotificationDTO.setUserId(assessmentDTO.getPeerSupervisorId());
        inAppNotificationDTO.setFormType(formType);
        inAppNotificationDTO.setFormData(cbSurveillance);
        inAppNotificationDTO.setFormDataId(memberId);
        return inAppNotificationDTO;
    }
    /**
     * Extracts a list of CBSDTOs from the given AssessmentDTO.
     *
     * @param assessmentDTO The input assessment data transfer object.
     * @return A list of CBSDTOs extracted from the assessment.
     */
    private List<CBSDTO> extractCBSDTOs(AssessmentDTO assessmentDTO) {
        return Stream.of(
                        assessmentDTO.getAssessmentDetails().getPncNeonatal() != null ? assessmentDTO.getAssessmentDetails().getPncNeonatal().getCbs() : null,
                        assessmentDTO.getAssessmentDetails().getOtherSymptoms() != null && assessmentDTO.getAssessmentDetails().getOtherSymptoms().getFever() != null ? assessmentDTO.getAssessmentDetails().getOtherSymptoms().getFever().getCbs() : null,
                        assessmentDTO.getAssessmentDetails().getIccm() != null && assessmentDTO.getAssessmentDetails().getIccm().getDiarrhoea() != null ? assessmentDTO.getAssessmentDetails().getIccm().getDiarrhoea().getCbs() : null,
                        assessmentDTO.getAssessmentDetails().getIccm() != null && assessmentDTO.getAssessmentDetails().getIccm().getFever() != null ? assessmentDTO.getAssessmentDetails().getIccm().getFever().getCbs() : null,
                        null,
                        assessmentDTO.getAssessmentDetails().getCbs()
                )
                .filter(Objects::nonNull)
                .toList();

    }


    /**
     * Sets the referral ticket type for the assessment based on the assessment type.
     *
     * @param assessmentDTO The assessment DTO to update with the referral ticket type.
     */
    private void setReferralTicketType(AssessmentDTO assessmentDTO) {
        String assessmentType = assessmentDTO.getAssessmentType();
        if (Constants.ICCM.equals(assessmentType) || Constants.OTHER_SYMPTOMS.equals(assessmentType)) {
            assessmentDTO.setReferralTicketType(Constants.ICCM);
        } else if (Constants.ANC.equals(assessmentType) || Constants.PNC_MOTHER.equals(assessmentType) ||
                Constants.PNC_NEONATE.equals(assessmentType) || Constants.PREGNANCYOUTCOME.equals(assessmentType)) {
            assessmentDTO.setReferralTicketType(Constants.RMNCH);
        } else if (Constants.PWPROFILE.equals(assessmentType)) {
            assessmentDTO.setReferralTicketType(Constants.PWPROFILE);
        } else {
            assessmentDTO.setReferralTicketType(assessmentType);
        }
    }

    /**
     * Performs pre-assessment follow-up actions, such as closing follow-ups based on certain conditions.
     *
     * @param assessmentDTO The assessment DTO to use for pre-assessment follow-up actions.
     */
    private void preAssessmentFollowUp(AssessmentDTO assessmentDTO) {
        String assessmentType = assessmentDTO.getAssessmentType();
        if (Constants.PWPROFILE.equals(assessmentType)) {
            return;
        }
        boolean hasNextVisitDate = Objects.nonNull(assessmentDTO.getSummary()) && Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate());
        if (hasNextVisitDate) {
            createAutoReferralTicket(assessmentDTO);
        }
        if (Objects.nonNull(assessmentDTO.getFollowUpId())) {
            ModelMapper mapper = new ModelMapper();
            CallRegister callRegister = callRegisterRepository.findByIdAndIsDeletedFalse(assessmentDTO.getFollowUpId());
            assessmentDTO.setFollowUp(mapper.map(callRegister, FollowUpDTO.class));
        }
        if (Constants.ANC.equals(assessmentType) || Constants.PNC_MOTHER.equals(assessmentType)) {
            checkVisitAndClosePregnancy(assessmentDTO);
            boolean isMiscarriage = false;
            if (isMiscarriage) {
                closeFollowUps(assessmentDTO, List.of(assessmentDTO.getReferralTicketType()),
                        List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW),
                        null, null);
                patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                        assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(assessmentDTO.getReferralTicketType()),
                        List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
            }
        }
        if (Constants.CBS.equals(assessmentType) && Objects.nonNull(assessmentDTO.getAssessmentDetails().getCbs().getBirth())) {
            closeFollowUps(assessmentDTO, List.of(Constants.RMNCH),
                    List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null, null);
            patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                    assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(Constants.RMNCH),
                    List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        }
        if (Constants.PREGNANCYOUTCOME.equals(assessmentType)
                && Objects.nonNull(assessmentDTO.getAssessmentDetails().getPregnancyOutcome())
                && Objects.nonNull(assessmentDTO.getAssessmentDetails().getPregnancyOutcome().getDeliveryOutcomes())) {
            closeFollowUps(assessmentDTO, List.of(Constants.RMNCH),
                    List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null, null);
            patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                    assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(Constants.RMNCH),
                    List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        }
        if (Constants.ICCM.equals(assessmentDTO.getReferralTicketType())) {
            checkAndCloseRmnchDetails(assessmentDTO);
        }
        if (Constants.CHILDHOOD_VISIT.equals(assessmentDTO.getReferralTicketType())) {
            HouseholdMemberDTO householdMemberDTO = requireHouseholdMember(assessmentDTO.getEncounter().getMemberId());
            if (Objects.nonNull(householdMemberDTO.getDateOfBirth()) &&
                    Constants.PNC_VISIT_CLOSE_DAYS < DateUtil.daysSincePast(householdMemberDTO.getDateOfBirth())) {
                closeFollowUps(assessmentDTO, List.of(Constants.RMNCH), List.of(AppointmentType.HH_VISIT,
                        AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), Constants.PNC_NEONATE, null);
                patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                        assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(Constants.RMNCH),
                        List.of(Constants.REFERRED, Constants.ON_TREATMENT), Constants.PNC_NEONATE, null);
            }
        }
        if (Constants.TB.equals(assessmentType)) {
            closeFollowUps(assessmentDTO, List.of(Constants.CONTACT_TRACING), List.of(AppointmentType.HH_VISIT), null, null);
        }
    }

    /**
     * Executes post-assessment follow-up actions based on the referral ticket type.
     * <p>
     * This method determines the type of follow-up required after an assessment has been completed,
     * based on the referral ticket type specified in the assessment DTO. It supports follow-up actions
     * for both ICCM and RMNCH referral ticket types.
     * </p>
     *
     * @param assessmentDTO The assessment DTO containing information about the completed assessment,
     *                      including the referral ticket type.
     */
    private void postAssessmentFollowUp(AssessmentDTO assessmentDTO) {
        String referralTicketType = assessmentDTO.getReferralTicketType();
        if (Constants.PWPROFILE.equals(referralTicketType)) {
            return;
        }
        if (Constants.ICCM.equals(referralTicketType)) {
            createICCMFollowUp(assessmentDTO);
            if (!Objects.isNull(assessmentDTO.getAssessmentDetails().getIccm()) && !Objects.isNull(assessmentDTO.getAssessmentDetails().getIccm().getFollowUp())) {
                createCBSFollowUp(assessmentDTO, assessmentDTO.getAssessmentDetails().getIccm().getFollowUp());
            }
        } else if (Constants.RMNCH.equals(referralTicketType) || Constants.CHILDHOOD_VISIT.equals(referralTicketType)) {
            createRMNCHFollowUp(assessmentDTO);
            if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncMother())
                    && Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncMother().getDateOfDelivery())
                    && assessmentDTO.getEncounter().getVisitNumber() == Constants.ONE) {
                createFamilyPlanningFollowup(assessmentDTO);
            }
            if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getPncNeonatal()) && !Objects.isNull(assessmentDTO.getAssessmentDetails().getPncNeonatal().getCbs()) && !Objects.isNull(assessmentDTO.getAssessmentDetails().getPncNeonatal().getCbs().getFollowUp())) {
                createCBSFollowUp(assessmentDTO, assessmentDTO.getAssessmentDetails().getPncNeonatal().getCbs().getFollowUp());
            }
         }
        else if (Constants.COMMON_FOLLOW_UP_WORKFLOWS.contains(referralTicketType)) {
            createFollowUp(assessmentDTO);
        }

        if (Constants.CBS.equals(referralTicketType)) {
            boolean isMotherDead = Boolean.TRUE.equals(assessmentDTO.getAssessmentDetails().getCbs().getDeathOfMother());
            String birthDetails = assessmentDTO.getAssessmentDetails().getCbs().getBirth();
            if (Objects.nonNull(assessmentDTO.getAssessmentDetails().getCbs().getFollowUp())) {
                createCBSFollowUp(assessmentDTO, assessmentDTO.getAssessmentDetails().getCbs().getFollowUp());
            }
            if (isMotherDead) {
                handlePatientDeath(assessmentDTO);
            }
            if (Objects.nonNull(birthDetails) && !Constants.STILL_BIRTH.equals(birthDetails) && !isMotherDead) {
                createFamilyPlanningFollowup(assessmentDTO);
            }
        }
        if (Objects.nonNull(assessmentDTO.getFollowUp())) {
            CallRegister callRegister = callRegisterRepository.findByIdAndIsDeletedFalse(
                    assessmentDTO.getFollowUp().getId());
            callRegister.setVisits(callRegister.getVisits() + Constants.ONE);
            callRegisterRepository.save(callRegister);
        }
    }

    /**
     * Creates follow-up actions specific to ICCM assessments.
     * <p>
     * This method handles the creation of follow-up actions for assessments categorized under ICCM.
     * It checks if the patient is referred, has a next visit date, or if there's an existing follow-up
     * that matches the referral ticket type. Based on these conditions, it either closes existing follow-ups
     * or creates new follow-up actions.
     * </p>
     *
     * @param assessmentDTO The assessment DTO containing details about the patient, encounter, and assessment
     *                      outcomes that dictate the follow-up actions.
     */
    private void createICCMFollowUp(AssessmentDTO assessmentDTO) {
        boolean isReferred = assessmentDTO.getEncounter().isReferred();
        boolean isRecovered = Constants.RECOVERED.equals(assessmentDTO.getPatientStatus());
        String referralTicketType = assessmentDTO.getReferralTicketType();
        boolean hasNextVisitDate = Objects.nonNull(assessmentDTO.getSummary()) && Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate());
        if (isReferred) {
            closeFollowUps(assessmentDTO, List.of(assessmentDTO.getReferralTicketType()), List.of(AppointmentType.HH_VISIT), null, assessmentDTO.getReferredReasons());
            createFollowUp(assessmentDTO,
                    AppointmentType.REFERRED, assessmentDTO.getReferredReasons());
            patientStatusService.savePatientStatus(assessmentDTO);
        } else if (hasNextVisitDate) {
            createFollowUp(assessmentDTO,
                    AppointmentType.HH_VISIT, assessmentDTO.getReferredReasons());
        } else if (isRecovered) {
            closeFollowUps(assessmentDTO, List.of(assessmentDTO.getReferralTicketType()), List.of(AppointmentType.REFERRED), null, Constants.MUAC_UPPER_CASE);
            patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                    assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(assessmentDTO.getReferralTicketType()), List.of(Constants.REFERRED), null, Constants.MUAC_UPPER_CASE);
            if (Objects.nonNull(assessmentDTO.getFollowUp()) && assessmentDTO.getFollowUp().getEncounterType().equals(referralTicketType)) {
                closeFollowUps(assessmentDTO, List.of(assessmentDTO.getReferralTicketType()), List.of(AppointmentType.HH_VISIT,
                        AppointmentType.REFERRED), null, assessmentDTO.getFollowUp().getReason());
                patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                        assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(assessmentDTO.getReferralTicketType()), List.of(Constants.REFERRED),
                        null, assessmentDTO.getFollowUp().getReason());

            }
        }
    }

    /**
     * Creates follow-up actions for common workflows (NCD, TB, Family Planning).
     * <p>
     * When the patient is referred, creates a CallRegister only if no open
     * REFERRED/SCREENED entry already exists for the same member and referral ticket type.
     * Community referred NCD assessments keep type REFERRED but default callType to SCREENED;
     * other workflows keep REFERRED with no callType override.
     * Subsequent referred assessments reuse the existing open entry.
     * Once a member has already been enrolled by a nurse, referred assessments must not
     * recreate a REFERRED CallRegister or reset the patient status back to "Referred",
     * otherwise the patient would incorrectly reappear on the Referred tab.
     * </p>
     *
     * @param assessmentDTO The assessment DTO containing details about the patient, encounter, and assessment
     *                      outcomes that dictate the follow-up actions.
     */
    private void createFollowUp(AssessmentDTO assessmentDTO) {
        boolean isReferred = assessmentDTO.getEncounter().isReferred();
        if (!isReferred) {
            return;
        }
        if (isMemberEnrolled(assessmentDTO.getEncounter().getMemberId())) {
            return;
        }
        AppointmentType appointmentType = resolveReferredAssessmentAppointmentType();
        // Do not complete/recreate if an open REFERRED or SCREENED CallRegister already exists.
        List<CallRegister> existingReferred = callRegisterRepository
                .findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                        assessmentDTO.getEncounter().getMemberId(),
                        List.of(assessmentDTO.getReferralTicketType()),
                        List.of(AppointmentType.REFERRED, AppointmentType.SCREENED),
                        Boolean.FALSE);
        if (existingReferred.isEmpty()) {
            createFollowUp(assessmentDTO, appointmentType, assessmentDTO.getReferredReasons());
        }
        patientStatusService.savePatientStatus(assessmentDTO);
    }

    /**
     * Checks whether a member has already been enrolled (registered at a facility by a nurse).
     * <p>
     * Enrollment sets the "patient-registered" identifier to "true" on the member's FHIR
     * Patient/RelatedPerson resource (see RegistrationServiceImpl#registerPatientAndMember).
     * This is checked so that subsequent referred assessments for an already-enrolled member
     * do not recreate an open REFERRED CallRegister and cause the member to reappear on the
     * Referred tab.
     * </p>
     *
     * @param memberId The member id to check enrollment status for.
     * @return true if the member is already enrolled, false otherwise.
     */
    private boolean isMemberEnrolled(String memberId) {
        if (StringUtil.isBlank(memberId)) {
            return false;
        }
        PatientDTO patient = fhirServiceApiInterface.getPatientById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), new RequestDTO(memberId));
        return Objects.nonNull(patient) && Boolean.TRUE.equals(patient.getIsConfirmDiagnosis());
    }

    /**
     * Community referred NCD assessments use SCREENED as the mobile callType.
     */
    private AppointmentType resolveReferredAssessmentAppointmentType() {
        return AppointmentType.REFERRED;
    }

    private boolean isCommunityReferredNcdAssessment(AssessmentDTO assessmentDTO) {
        if (Constants.NON_COMMUNITY.equalsIgnoreCase(assessmentDTO.getAssessmentType())) {
            return false;
        }
        return Constants.NCD.equalsIgnoreCase(assessmentDTO.getAssessmentType())
                || Constants.NCD.equalsIgnoreCase(assessmentDTO.getReferralTicketType());
    }

    /**
     * Creates follow-up actions specific to RMNCH assessments.
     * <p>
     * This method orchestrates the creation of follow-up actions for assessments categorized under RMNCH (Reproductive, Maternal, Neonatal, and Child Health).
     * It evaluates various conditions such as whether the patient is referred, has a next visit date, experienced a miscarriage, or is at their first visit for ANC/PNC.
     * Based on these conditions, it appropriately closes existing follow-ups and creates new follow-up actions as needed.
     * Referred ANC/PNC assessments update patient status but do not create a REFERRED CallRegister (HH_VISIT is used when a next visit date exists).
     * </p>
     *
     * @param assessmentDTO The assessment DTO containing details about the patient, encounter, and assessment outcomes that dictate the follow-up actions.
     */
    private void createRMNCHFollowUp(AssessmentDTO assessmentDTO) {
        String assessmentType = assessmentDTO.getAssessmentType();
        boolean isReferred = assessmentDTO.getEncounter().isReferred();
        boolean isRecovered = Constants.RECOVERED.equals(assessmentDTO.getPatientStatus());
        boolean hasNextVisitDate = Objects.nonNull(assessmentDTO.getSummary()) &&
                Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate());
        boolean isPncNeonatalChildDead = Constants.PNC_NEONATE.equals(assessmentType) &&
                Boolean.TRUE.equals(assessmentDTO.getAssessmentDetails().getPncNeonatal().getDeathOfNewborn());
        if (isPncNeonatalChildDead) {
            handlePatientDeath(assessmentDTO);
            return;
        }
        closeFollowUps(assessmentDTO, List.of(assessmentDTO.getReferralTicketType()), List.of(AppointmentType.HH_VISIT), null,
                null);
        if (isRecovered) {
            closeFollowUps(assessmentDTO, List.of(assessmentDTO.getReferralTicketType()), List.of(AppointmentType.REFERRED), null,
                    null);
            patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                    assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(assessmentDTO.getReferralTicketType()),
                    List.of(Constants.REFERRED), null, null);

        }
        if (isReferred) {
            // ANC/PNC: do not create REFERRED CallRegister; HH_VISIT covers next-visit follow-up.
            patientStatusService.savePatientStatus(assessmentDTO);
        }
        if (hasNextVisitDate) {
            createFollowUp(assessmentDTO, AppointmentType.HH_VISIT,
                    String.format(Constants.RMNCH_VISIT_REASON, Constants.RMNCH_VISIT_MAPPING.get(assessmentType),
                            assessmentDTO.getEncounter().getVisitNumber()));
        }
    }

    /**
     * Closes existing follow-ups based on the referral ticket type and specific appointment types.
     * <p>
     * This method identifies and closes existing follow-ups for a given patient based on the referral ticket type and a list of appointment types.
     * It filters existing follow-ups that match the given criteria and marks them as completed. This is a preparatory step before creating new follow-up actions.
     * </p>
     *
     * @param assessmentDTO       The assessment DTO containing patient and encounter information.
     * @param referralTicketTypes A list of referral ticket type used to filter follow-ups.
     * @param appointmentTypes    A list of appointment types used to filter follow-ups.
     * @param encounterName       Encounter name
     * @param reason              An optional reason for closing the follow-ups, used for further filtering.
     */
    private void closeFollowUps(AssessmentDTO assessmentDTO, List<String> referralTicketTypes, List<AppointmentType> appointmentTypes,
                                String encounterName, String reason) {
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                assessmentDTO.getEncounter().getMemberId(), referralTicketTypes, appointmentTypes, Boolean.FALSE);
        if (Objects.nonNull(reason)) {
            List<String> reasons = Arrays.stream(reason.split(Constants.COMMA))
                    .map(String::trim).sorted().toList();
            callRegisters = callRegisters.stream().filter(callRegister -> Objects.nonNull(callRegister.getReason()))
                    .filter(callRegister -> reasons.equals(Arrays.stream(callRegister.getReason().split(Constants.COMMA))
                            .map(String::trim).sorted().toList())).toList();
        }
        if (Objects.nonNull(encounterName)) {
            callRegisters = callRegisters.stream().filter(callRegister -> encounterName.equals(callRegister.getEncounterName())).toList();
        }
        callRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setLastInteractionMode(InteractionMode.ASSESSMENT);
            callRegister.setUpdatedBy(assessmentDTO.getEncounter().getProvenance().getSpiceUserId());
        });
        callRegisterRepository.saveAll(callRegisters);
    }

    /**
     * Creates a new follow-up action based on the assessment outcomes.
     * <p>
     * This method constructs and creates a new follow-up action for a patient based on the outcomes of their assessment.
     * It determines the type of follow-up required (e.g., home visit, medical referral) and the reasons for the follow-up.
     * The new follow-up action is then persisted through the follow-up service.
     * </p>
     *
     * @param assessmentDTO   The assessment DTO containing patient and encounter information, and the basis for the follow-up action.
     * @param appointmentType The type of follow-up appointment to create.
     * @param reason          The reason for the follow-up, which may include referral reasons or visit reasons.
     */
    private void createFollowUp(AssessmentDTO assessmentDTO,
                                AppointmentType appointmentType, String reason) {
        FollowUpDTO followUpDTO = constructAssessmentFollowUpDetails(assessmentDTO, appointmentType, reason);
        if (AppointmentType.REFERRED.equals(appointmentType) && isCommunityReferredNcdAssessment(assessmentDTO)) {
            followUpDTO.setCallType(Constants.SCREENED);
            // Preserve referred clinical status when the encounter was a referral.
            if ((Objects.nonNull(assessmentDTO.getEncounter())
                    && Boolean.TRUE.equals(assessmentDTO.getEncounter().isReferred()))
                    || Constants.REFERRED.equalsIgnoreCase(assessmentDTO.getPatientStatus())) {
                followUpDTO.setPatientStatus(Constants.REFERRED);
            }
        }
        followUpService.createFollowUp(followUpDTO);
    }

    /**
     * Creates a new follow-up action based on the cbs assessment outcomes.
     *
     * @param assessmentDTO   The assessment DTO containing patient and encounter information, and the basis for the follow-up action.
     * @param followUp The type of follow-up details to create.
     */
    private void createCBSFollowUp(AssessmentDTO assessmentDTO, FollowUpDTO followUp) {
        FollowUpDTO followUpDTO = constructAssessmentFollowUpDetails(assessmentDTO, AppointmentType.CBS, followUp.getReason());
        followUpDTO.setFollowUpDetails(followUp.getFollowUpDetails());
        followUpService.createFollowUp(followUpDTO);
    }

    /**
     * Closes all follow-ups for died member.
     *
     * @param assessmentDTO The assessment DTO containing patient and encounter information.
     */

    private void handlePatientDeath(AssessmentDTO assessmentDTO) {
        closeFollowUps(assessmentDTO, List.of(Constants.ICCM, Constants.RMNCH, Constants.CHILDHOOD_VISIT,
                        Constants.FAMILY_PLANNING, Constants.CBS, Constants.TB, Constants.NCD),
                List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW),
                null, null);
        patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(Constants.ICCM, Constants.RMNCH,
                        Constants.CHILDHOOD_VISIT, Constants.TB, Constants.FAMILY_PLANNING, Constants.NCD),
                List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
    }

    /**
     * Constructs the details for a follow-up based on the assessment outcomes.
     * <p>
     * This method prepares a {@link FollowUpDTO} object with details derived from the assessment,
     * the type of follow-up appointment needed, and the reason for the follow-up. It sets various
     * properties on the {@link FollowUpDTO} such as patient ID, encounter type, and reason for the follow-up.
     * Additionally, it determines the patient status based on whether the appointment type is a referral or not,
     * and sets other relevant information like household ID, next visit date, and referred site ID if available.
     * </p>
     *
     * @param assessmentDTO   The {@link AssessmentDTO} containing information from the completed assessment.
     * @param appointmentType The type of follow-up appointment required, as an {@link AppointmentType} enum.
     * @param reason          The reason for the follow-up, which could include referral reasons or visit reasons.
     * @return A fully constructed {@link FollowUpDTO} object ready for use in creating a follow-up action.
     */
    private FollowUpDTO constructAssessmentFollowUpDetails(AssessmentDTO assessmentDTO,
                                                           AppointmentType appointmentType, String reason) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setPatientId(assessmentDTO.getEncounter().getPatientId());
        followUpDTO.setEncounterType(assessmentDTO.getReferralTicketType());
        followUpDTO.setReason(reason);
        if (!appointmentType.equals(AppointmentType.CBS)) {
            followUpDTO.setPatientStatus(AppointmentType.REFERRED.equals(appointmentType) ? Constants.REFERRED :
                    Constants.ON_TREATMENT);
        }
        followUpDTO.setHouseholdId(assessmentDTO.getEncounter().getHouseholdId());
        if (Objects.nonNull(assessmentDTO.getSummary())) {
            followUpDTO.setNextVisitDate(assessmentDTO.getSummary().getNextVisitDate());
            followUpDTO.setReferredSiteId(assessmentDTO.getSummary().getReferredSiteId());
        }
        followUpDTO.setEncounterName(assessmentDTO.getAssessmentType());
        followUpDTO.setEncounterDate(assessmentDTO.getEncounter().getProvenance().getModifiedDate());
        followUpDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        followUpDTO.setType(appointmentType);
        followUpDTO.setEncounterId(resolveAssessmentEncounterId(assessmentDTO));
        followUpDTO.setVillageId(assessmentDTO.getVillageId());
        followUpDTO.setFirstInteractionMode(InteractionMode.ASSESSMENT);
        followUpDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
        return followUpDTO;
    }

    private String resolveAssessmentEncounterId(AssessmentDTO assessmentDTO) {
        if (Objects.nonNull(assessmentDTO.getEncounter())
                && StringUtil.isNotBlank(assessmentDTO.getEncounter().getId())) {
            return assessmentDTO.getEncounter().getId();
        }
        return assessmentDTO.getId();
    }

    /**
     * Creates a new follow-up action based on the delivery date.
     *
     * @param assessmentDTO The assessment DTO containing patient and encounter information, and the basis for the follow-up action.
     */
    private void createFamilyPlanningFollowup(AssessmentDTO assessmentDTO) {
            FollowUpDTO followUpDTO = new FollowUpDTO();
            followUpDTO.setPatientId(assessmentDTO.getEncounter().getPatientId());
            followUpDTO.setEncounterType(Constants.FAMILY_PLANNING);
            followUpDTO.setEncounterName(Constants.FAMILY_PLANNING);
            followUpDTO.setPatientStatus(Constants.REFERRED);
            followUpDTO.setHouseholdId(assessmentDTO.getEncounter().getHouseholdId());
            followUpDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
            followUpDTO.setEncounterId(resolveAssessmentEncounterId(assessmentDTO));
            followUpDTO.setReferredSiteId(assessmentDTO.getEncounter().getProvenance().getOrganizationId());
            followUpDTO.setEncounterDate(assessmentDTO.getEncounter().getProvenance().getModifiedDate());
            followUpDTO.setType(AppointmentType.REFERRED);
            followUpDTO.setReason(Constants.FAMILY_PLANNING_CONSULT);
            followUpDTO.setVillageId(assessmentDTO.getVillageId());
            followUpDTO.setFirstInteractionMode(InteractionMode.ASSESSMENT);
            followUpDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
            followUpService.createFollowUp(followUpDTO);
    }

    /**
     * Get patient vitals information from member
     *
     * @param memberId - member Id
     * @return Pregnancy Info map
     */
    private PregnancyInfo getPatientVitals(String memberId) {
        RequestDTO request = new RequestDTO();
        request.setMemberId(memberId);
        return fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request);
    }

    /**
     * Create Auto Referral Ticket for continuous on treatment
     *
     * @param assessmentDTO - assessment object
     */
    private void createAutoReferralTicket(AssessmentDTO assessmentDTO) {
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                assessmentDTO.getEncounter().getMemberId(), List.of(assessmentDTO.getReferralTicketType()), List.of(AppointmentType.HH_VISIT), Boolean.FALSE);
        String reason = assessmentDTO.getReferredReasons();
        if (Objects.nonNull(reason)) {
            List<String> reasons = Arrays.stream(reason.split(Constants.COMMA))
                    .map(String::trim).sorted().toList();
            callRegisters = callRegisters.stream().filter(callRegister -> Objects.nonNull(callRegister.getReason()))
                    .filter(callRegister -> reasons.equals(Arrays.stream(callRegister.getReason().split(Constants.COMMA))
                            .map(String::trim).sorted().toList())).toList();
        }
        if (callRegisters.size() >= successfulCallAttempts) {
            closeFollowUps(assessmentDTO, List.of(assessmentDTO.getReferralTicketType()), List.of(AppointmentType.HH_VISIT), null, reason);
            assessmentDTO.setPatientStatus(Constants.REFERRED);
            assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
            assessmentDTO.getSummary().setReferredSiteId(assessmentDTO.getEncounter().getProvenance().getOrganizationId());
            assessmentDTO.getSummary().setNextVisitDate(null);
        }
    }

    /**
     * Check ANC/PNC visit for followup close
     *
     * @param assessmentDTO - assessment object
     */
    private void checkVisitAndClosePregnancy(AssessmentDTO assessmentDTO) {
        String assessmentType = assessmentDTO.getAssessmentType();
        PregnancyInfo pregnancyInfo = getPatientVitals(assessmentDTO.getEncounter().getMemberId());
        boolean isFirstVisit = assessmentDTO.getEncounter().getVisitNumber() == Constants.ONE;
        boolean isAncType = Constants.ANC.equals(assessmentType);
        boolean isPncMotherType = Constants.PNC_MOTHER.equals(assessmentType);
        if (isFirstVisit && ((isAncType && (Objects.nonNull(pregnancyInfo.getPncVisitNo()) || Objects.nonNull(pregnancyInfo.getPncMotherMedicalReviewVisitNo())))
                || (isPncMotherType && (Objects.nonNull(pregnancyInfo.getAncVisitNo()) || Objects.nonNull(pregnancyInfo.getAncMedicalReviewVisitNo()))))) {
            closeFollowUps(assessmentDTO, List.of(assessmentDTO.getReferralTicketType()),
                    List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null, null);
            patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                    assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(assessmentDTO.getReferralTicketType()),
                    List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        }
    }
    /**
     * To add red risk notification.
     *
     * @param patientId                - patient id
     * @param encounterId              - encounter id
     * @param memberId                 - member id
     */
    public void addRedRiskNotification(String patientId, String encounterId, String memberId) {
        Logger.logDebug("In AssessmentServiceImpl, adding red risk notification information");
        RedRiskNotification notification = createRedRiskNotification(patientId, encounterId, memberId);
        if (enableRedRiskNotification) {
            sendRedRiskSms(patientId, notification);
        }
    }

    /**
     * Check and close RMNCH details
     *
     * @param assessmentDTO Assessment Details
     */
    public void checkAndCloseRmnchDetails(AssessmentDTO assessmentDTO) {
        HouseholdMemberDTO householdMemberDTO = requireHouseholdMember(assessmentDTO.getEncounter().getMemberId());
        PregnancyInfo pregnancyInfo = getPatientVitals(assessmentDTO.getEncounter().getMemberId());
        if (Objects.nonNull(householdMemberDTO.getDateOfBirth()) &&
                Constants.CHILD_VISIT_CLOSE_DAYS < DateUtil.daysSincePast(householdMemberDTO.getDateOfBirth())) {
            closeFollowUps(assessmentDTO, List.of(Constants.CHILDHOOD_VISIT), List.of(AppointmentType.HH_VISIT,
                    AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null, null);
            patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                    assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(Constants.CHILDHOOD_VISIT),
                    List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        }
        if (Objects.nonNull(householdMemberDTO.getDateOfBirth()) &&
                Constants.PNC_VISIT_CLOSE_DAYS < DateUtil.daysSincePast(householdMemberDTO.getDateOfBirth())) {
            closeFollowUps(assessmentDTO, List.of(Constants.RMNCH), List.of(AppointmentType.HH_VISIT,
                    AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), Constants.PNC_NEONATE, null);
            patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                    assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(Constants.RMNCH),
                    List.of(Constants.REFERRED, Constants.ON_TREATMENT), Constants.PNC_NEONATE, null);
        }
        Date pncDeliveryDate = Objects.nonNull(pregnancyInfo.getDateOfDelivery()) ? pregnancyInfo.getDateOfDelivery() :
                pregnancyInfo.getPncCreatedDate();
        if (Objects.nonNull(pncDeliveryDate) &&
                Constants.PNC_VISIT_CLOSE_DAYS < DateUtil.daysSincePast(pncDeliveryDate)) {
            closeFollowUps(assessmentDTO, List.of(Constants.RMNCH), List.of(AppointmentType.HH_VISIT,
                    AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null, null);
            patientStatusService.closePatientStatus(assessmentDTO.getEncounter().getMemberId(),
                    assessmentDTO.getEncounter().getProvenance().getSpiceUserId(), List.of(Constants.RMNCH),
                    List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        }
    }

    /**
     * Get Household Member by Id
     *
     * @param memberId - member Id
     * @return Household Member DTO
     */
    private HouseholdMemberDTO getHouseholdMemberById(String memberId) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(memberId);
        return fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * Resolves the household member used by the post-assessment follow-up checks (childhood/PNC
     * visit closing), instead of letting a missing member reach the caller as a NullPointerException
     * (UHIS-3604). A blank memberId (seen from offline-synced childhood/PNC visit assessments whose
     * encounter never carried one) is a bad request; a memberId that does not resolve to any
     * household member is a not-found.
     *
     * @param memberId - member Id from the assessment encounter
     * @return the resolved household member; never null
     */
    private HouseholdMemberDTO requireHouseholdMember(String memberId) {
        if (StringUtil.isBlank(memberId)) {
            throw new BadRequestException(8002);
        }
        HouseholdMemberDTO householdMemberDTO = getHouseholdMemberById(memberId);
        if (Objects.isNull(householdMemberDTO)) {
            throw new DataNotFoundException(8003);
        }
        return householdMemberDTO;
    }

    /**
     * Creates a red risk notification for a patient.
     *
     * @param patientId                - patient id
     * @param encounterId              - encounter id
     * @param memberId                 - member id
     * @return RedRiskNotification - entity
     */
    private RedRiskNotification createRedRiskNotification(String patientId, String encounterId, String memberId) {
        Logger.logDebug("In AssessmentServiceImpl, creating red risk notification information");
        RedRiskNotification redRiskNotification = new RedRiskNotification();
        redRiskNotification.setMemberId(memberId);
        redRiskNotification.setEncounterId(encounterId);
        redRiskNotification.setPatientId(patientId);
        redRiskNotification.setStatus(Constants.NEW);
        return redRiskNotificationRepository.save(redRiskNotification);
    }

    /**
     * To update red risk Notification table
     *
     * @param patientReference  - Patient base reference
     * @param status - Risk status to be update
     */
    private void updateRedRiskNotification(String patientReference, String status) {
        List<RedRiskNotification> redRiskNotification = redRiskNotificationRepository
                .findByPatientIdAndStatus(patientReference, Constants.NEW);
        if (!Objects.isNull(redRiskNotification)) {
            redRiskNotification.stream().forEach(redRisk -> redRisk.setStatus(status));
            redRiskNotificationRepository.saveAll(redRiskNotification);
        }
    }

    /**
     * To send red risk notification.
     *
     * @param patientId                - patient id
     * @param notification Notification that having the id need to saved in appropriate outbound sms
     */
    private void sendRedRiskSms(String patientId, RedRiskNotification notification) {
        List<UserResponseDTO> users = userApiInterface.getUsersByRoleName(CommonUtil.getAuthToken(),
                UserSelectedTenantContextHolder.get(), Constants.ROLE_RED_RISK_USER).getBody();
        List<SmsDTO> smsDtos = new ArrayList<>();
        SMSTemplate smsTemplate = notificationApiInterface
                .getSmsTemplateValues(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), Constants.TEMPLATE_TYPE_RED_RISK)
                .getBody();
        if (Objects.nonNull(users) && !users.isEmpty() && Objects.nonNull(smsTemplate)) {
            users.stream().forEach(user -> {
                if (Objects.equals(user.getTenantId(), UserSelectedTenantContextHolder.get())) {
                    smsDtos.add(new SmsDTO(smsTemplate.getBody(), user.getCountryCode() + user.getPhoneNumber(), user.getUsername(),
                            notification.getTenantId(), patientId, notification.getId()));
                }
            });
        }
        notificationApiInterface.saveOutBoundSms(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(),
                smsDtos);
    }

    /**
     * {@inheritDoc}
     */
    public AssessmentDTO createNcdAssessment(AssessmentDTO assessmentDTO) {
        UserContextDTO userDTO = UserContextHolder.getUserDto();
        Calendar calendar = Calendar.getInstance();
        Date date = new Date();
        boolean isOfflineData = (!Objects.isNull(assessmentDTO.getAssessmentTakenOn()) && assessmentDTO.getAssessmentTakenOn().after(CommonUtil.subtractOneMinute(date, calendar)) && assessmentDTO.getAssessmentTakenOn().before(CommonUtil.addOneMinute(date, calendar)))
                ? false
                : true;
        OfflineSyncLogDTO offlineSyncLog = new OfflineSyncLogDTO();

        try {
        Long cultureId = UserContextHolder.getUserDto().getCultureId();
        ScreeningLogRequestDTO screeningLogRequestDTODTO = new ScreeningLogRequestDTO();
        screeningLogRequestDTODTO.setFhirId(assessmentDTO.getMemberReference());
        ScreeningLog screeningLog = fhirServiceApiInterface.getScreeningLog(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), screeningLogRequestDTODTO);
        if (null == cultureId) {
            cultureId = staticDataService.findCulture(Constants.DEFAULT_CULTURE_VALUE).getId();
        }
        boolean existingRiskLevel = Constants.HIGH.equals(screeningLog.getRiskLevel());
        String riskLevel = calculateRiskLevel(assessmentDTO, screeningLog);
        String riskMessage = setRiskMessage(riskLevel);
        boolean isRedRisk = Constants.HIGH.equals(riskLevel);
        Boolean pregnancyRedRisk = setPregnancySymptoms(assessmentDTO.getPregnancyAnc());
        calculateMentalhealthRiskLevel(assessmentDTO);
        if (Objects.nonNull(pregnancyRedRisk) && Boolean.TRUE.equals(pregnancyRedRisk)) {
            riskLevel = Constants.HIGH;
            assessmentDTO.setRiskLevel(riskLevel);
            assessmentDTO.getPregnancyAnc().setIsPregnancyRisk(Boolean.TRUE);
            riskMessage = setRiskMessage(riskLevel);
        } else if (Boolean.FALSE.equals(pregnancyRedRisk) && (assessmentDTO.getBioMetrics().getAge() < 18 ||
                assessmentDTO.getBioMetrics().getAge() > 35)) {
            assessmentDTO.getPregnancyAnc().setIsPregnancyRisk(Constants.BOOLEAN_TRUE);
        }
        
        if (Objects.nonNull(assessmentDTO.getPregnancyAnc()) && Objects.isNull(assessmentDTO.getPregnancyAnc().getIsPregnancyRisk())) {
            assessmentDTO.getPregnancyAnc().setIsPregnancyRisk(Constants.BOOLEAN_FALSE);
        }

        assessmentDTO.setRiskLevel(riskLevel);
        assessmentDTO.setRiskMessage(riskMessage);
        AssessmentDTO patientAssessmentDTO = fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), assessmentDTO);

        String patientId = Objects.isNull(patientAssessmentDTO.getPatientReference()) ?
                patientAssessmentDTO.getPatientId() : patientAssessmentDTO.getPatientReference();
        if (isRedRisk) {
            updateRedRiskNotification(patientId, Constants.ASSESSMENT_COMPLETED);
            addRedRiskNotification(patientId, patientAssessmentDTO.getEncounter().getId(),
                    patientAssessmentDTO.getMemberReference());
        } else if (existingRiskLevel) {
            updateRedRiskNotification(patientId, Constants.ASSESSMENT_COMPLETED);
        }

        if (!Objects.isNull(assessmentDTO.getCustomizedWorkflows())
                && !assessmentDTO.getCustomizedWorkflows().isEmpty()) {
            customizedModulesService.createCustomizedModules(assessmentDTO.getCustomizedWorkflows(),
                    Constants.WORKFLOW_ASSESSMENT, patientAssessmentDTO.getMemberReference(), patientId);
        }

        if (!Objects.nonNull(assessmentDTO.getPatientReference())) {
            customizedModulesService.updateCustomizedModules(assessmentDTO.getMemberReference(), patientAssessmentDTO.getPatientId());
        }

        if (Objects.nonNull(patientAssessmentDTO.getNextBgAssessmentDate())
                || Objects.nonNull(patientAssessmentDTO.getNextBpAssessmentDate())) {
            createCallRegister(patientAssessmentDTO, AppointmentType.ASSESSMENT);
        }

        if (Objects.nonNull(patientAssessmentDTO.getNextMedicalReviewDate())) {
            createCallRegister(patientAssessmentDTO, AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW);
        }
            offlineSyncLog.setStatus(Constants.SUCCESS);
            Map<String, Object> responseData = patientAssessmentDTO instanceof Map
                    ? (Map<String, Object>) patientAssessmentDTO
                    : objectMapper.convertValue(patientAssessmentDTO, Map.class);
            offlineSyncLog.setResponseData(responseData);
        return patientAssessmentDTO;
        } catch (Exception exception) {
            offlineSyncLog.setStatus(Constants.FAILED);
            offlineSyncLog.setErrorMessage(exception.getMessage());
            Logger.logTrace(exception.getMessage());
            throw new SpiceValidation(1515);
        } finally {
            if(isOfflineData) {
                Map<String, Object> requestData = assessmentDTO instanceof Map
                        ? (Map<String, Object>) assessmentDTO
                        : objectMapper.convertValue(assessmentDTO, Map.class);
                objectMapper.setDefaultPropertyInclusion(JsonInclude.Value.construct(
                        JsonInclude.Include.NON_NULL, JsonInclude.Include.ALWAYS));
                offlineSyncLog.setRequestData(requestData);
                offlineSyncLog.setMethodName(Constants.OFFLINE_ASSESSMENT_CREATE);
                offlineApiInterface.saveOfflineSyncLog(CommonUtil.getAuthToken(), userDTO.getClient(), offlineSyncLog);
            }

        }
    }

    /**
     * <p>
     * Calculates and updates the mental health risk levels for the provided assessment.
     * </p>
     *
     * This method processes the PHQ-4, PHQ-9, and GAD-7 scores from the assessmentDTO,
     * and calculates their respective risk levels using the riskLevelAlgorithm.
     *
     * @param assessmentDTO The data transfer object containing assessment details, including PHQ-4, PHQ-9, and GAD-7 scores.
     */
    private void calculateMentalhealthRiskLevel(AssessmentDTO assessmentDTO) {
        if (Objects.nonNull(assessmentDTO.getPhq4())) {
            MentalHealthDTO phq4 = assessmentDTO.getPhq4();
            phq4.setRiskLevel(riskLevelAlgorithm.calculatePhq4RiskLevel(assessmentDTO.getPhq4().getScore()));
            assessmentDTO.setPhq4(phq4);
        }
        if (Objects.nonNull(assessmentDTO.getPhq9())) {
            MentalHealthDTO phq9 = assessmentDTO.getPhq9();
            phq9.setRiskLevel(riskLevelAlgorithm.calculatePhq9RiskLevel(assessmentDTO.getPhq9().getScore()));
            assessmentDTO.setPhq9(phq9);
        }
        if (Objects.nonNull(assessmentDTO.getGad7())) {
            MentalHealthDTO gad7 = assessmentDTO.getGad7();
            gad7.setRiskLevel(riskLevelAlgorithm.calculateGad7RiskLevel(assessmentDTO.getGad7().getScore()));
            assessmentDTO.setGad7(gad7);
        }
    }

    /**
     * This method is used to set the pregnancy risk.
     *
     * @param pregnancyAncDTO  - set of pregnancyAncDTO
     */
    private Boolean setPregnancySymptoms(PregnancyDetailsDTO pregnancyAncDTO) {
        Boolean redRisk = null;
        if (!Objects.isNull(pregnancyAncDTO) && !Objects.isNull(pregnancyAncDTO.getPregnancySymptoms())
                && !pregnancyAncDTO.getPregnancySymptoms().isEmpty()) {
            redRisk = Boolean.FALSE;
            for (PregnancySymptomDTO symptom : pregnancyAncDTO.getPregnancySymptoms()) {
                redRisk = !symptom.getName().equals(Constants.NO_SYMPTOMS);
            }
        }
        return redRisk;
    }

    /**
     * <p>
     * Sets risk message bases on the risk level.
     * </p>
     *
     * @param riskLevel {@link String} risk level is given
     * @return String {@link String} risk message is returned
     */
    private String setRiskMessage(String riskLevel) {
        Logger.logDebug("In AssessmentServiceImpl, set risk message");
        List<MetaDataDTO> messageMetaData = staticDataService.getMessageMetaData();
        MetaDataDTO redRiskMessage = messageMetaData.stream().filter(message -> message.getCategory().equals(riskLevel))
                .findFirst().orElse(messageMetaData.stream().filter(message -> message.getCategory()
                                .equals(Constants.MODERATE)).findFirst()
                        .orElseThrow(() -> new DataNotFoundException(20007)));
        return redRiskMessage.getDisplayValue();
    }

    /**
     * <p>
     * This function calculates the risk level of a patient based on their medical data and symptoms.
     * </p>
     *
     * @param assessment {@link AssessmentDTO} Object with patient assessment data is given
     * @param screeningLog {@link ScreeningLog} Object with patient screening log data is given
     * @return {@link String} The method returns a String value which represents the calculated risk level based on
     * the given parameters is returned
     */
    public String calculateRiskLevel(AssessmentDTO assessment, ScreeningLog screeningLog) {
        Logger.logDebug("In AssessmentServiceImpl, calculate risk level");
        RiskAlgorithmDTO riskAlgorithmDto = new RiskAlgorithmDTO();
        if (isGlucoseLogGiven(assessment.getGlucoseLog())) {
            riskAlgorithmDto.setGlucoseType(assessment.getGlucoseLog().getGlucoseType());
            riskAlgorithmDto.setGlucoseValue(assessment.getGlucoseLog().getGlucoseValue());
        }
        if (!Objects.isNull(assessment.getBpLog())) {
            riskAlgorithmDto.setAvgDiastolic(assessment.getBpLog().getAvgDiastolic());
            riskAlgorithmDto.setAvgSystolic(assessment.getBpLog().getAvgSystolic());
        }
        riskAlgorithmDto.setIsPregnant(screeningLog.getIsPregnant());
        riskAlgorithmDto.setRiskLevel(screeningLog.getRiskLevel());
        if (!Objects.isNull(assessment.getNcdSymptoms())) {
            riskAlgorithmDto.setNcdSymptoms(
                    assessment.getNcdSymptoms().stream().map(SymptomDTO::getId).collect(Collectors.toSet()));
        }
        return riskAlgorithm.getRiskLevelInAssessmentDbm(riskAlgorithmDto);
    }

    /**
     * <p>
     * The function checks if a glucose log object is not null and has either a glucose value or an
     * HbA1c value.
     * </p>
     *
     * @param glucoseLog It is an object of the class GlucoseLog, which contains information about a
     *                   glucose log entry, such as the glucose value and HbA1c level.
     * @return The method `isGlucoseLogGiven` is returning a boolean value
     */
    public static boolean isGlucoseLogGiven(GlucoseLogDTO glucoseLog) {
        return !Objects.isNull(glucoseLog)
                && (!Objects.isNull(glucoseLog.getGlucoseValue())
                || !Objects.isNull(glucoseLog.getHba1c()));
    }

    /**
     * {@inheritDoc}
     */
    public void createBpAssessment(AssessmentDTO assessment) {
        Logger.logDebug("In AssessmentServiceImpl, creating assessment bp log information");
        Long cultureId = UserContextHolder.getUserDto().getCultureId();
        if (null == cultureId) {
            cultureId = staticDataService.findCulture(Constants.DEFAULT_CULTURE_VALUE).getId();
        }
        boolean isRedRisk = false;
        ScreeningLogRequestDTO screeningLogRequestDTODTO = new ScreeningLogRequestDTO();
        screeningLogRequestDTODTO.setFhirId(assessment.getMemberReference());
        ScreeningLog screeningLog = fhirServiceApiInterface.getScreeningLog(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), screeningLogRequestDTODTO);
        boolean existingRiskLevel = Constants.HIGH.equals(screeningLog.getRiskLevel());

        BpLogDTO existingBpLog = fhirServiceApiInterface.getExistingBpLog(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), assessment);
        if (!Objects.isNull(existingBpLog) && !Objects.isNull(existingBpLog.getBpTakenOn())
                && !Objects.isNull(assessment.getAssessmentTakenOn())
                && (Constants.ZERO > assessment.getAssessmentTakenOn().compareTo(existingBpLog.getBpTakenOn()))) {
            assessment.setOldRecord(true);
        } else {
            assessment.setOldRecord(false);
            String riskLevel = calculateRiskLevel(assessment, screeningLog);
            isRedRisk = Constants.HIGH.equals(riskLevel);
            String riskMessage = setRiskMessage(riskLevel);
            assessment.setRiskLevel(riskLevel);
            assessment.setRiskMessage(riskMessage);
        }
        assessment.setAssessmentType(Constants.NON_COMMUNITY);
        AssessmentDTO patientAssessmentDTO = fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), assessment);
        String patientId = Objects.isNull(patientAssessmentDTO.getPatientReference()) ?
                patientAssessmentDTO.getPatientId() : patientAssessmentDTO.getPatientReference();

        if (isRedRisk) {
            updateRedRiskNotification(patientId, Constants.ASSESSMENT_COMPLETED);
            addRedRiskNotification(patientId, patientAssessmentDTO.getEncounter().getId(),
                    patientAssessmentDTO.getMemberReference());
        } else if (existingRiskLevel) {
            updateRedRiskNotification(patientId, Constants.ASSESSMENT_COMPLETED);
        }

        if (Objects.nonNull(patientAssessmentDTO.getNextBpAssessmentDate())) {
            createCallRegister(patientAssessmentDTO, AppointmentType.ASSESSMENT);
        }
    }

    /**
     * {@inheritDoc}
     */
    public void createGlucoseLog(AssessmentDTO assessment) {
        Logger.logDebug("In AssessmentServiceImpl, creating assessment bg log information");
        boolean isRedRisk = false;
        ScreeningLogRequestDTO screeningLogRequestDTODTO = new ScreeningLogRequestDTO();
        screeningLogRequestDTODTO.setFhirId(assessment.getMemberReference());
        ScreeningLog screeningLog = fhirServiceApiInterface.getScreeningLog(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), screeningLogRequestDTODTO);
        boolean existingRiskLevel = Constants.HIGH.equals(screeningLog.getRiskLevel());

        GlucoseLogDTO existingGlucoseLog = fhirServiceApiInterface.getExistingGlucoseLog(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), assessment);
        if (!Objects.isNull(existingGlucoseLog) && !Objects.isNull(existingGlucoseLog.getBgTakenOn())
                && !Objects.isNull(assessment.getAssessmentTakenOn()) && Objects.nonNull(existingGlucoseLog.getGlucoseValue())
                && (Constants.ZERO > assessment.getAssessmentTakenOn().compareTo(existingGlucoseLog.getBgTakenOn()))) {
            assessment.setOldRecord(true);
        } else {
            assessment.setOldRecord(false);
            String riskLevel = calculateRiskLevel(assessment, screeningLog);
            isRedRisk = Constants.HIGH.equals(riskLevel);
            String riskMessage = setRiskMessage(riskLevel);
            assessment.setRiskLevel(riskLevel);
            assessment.setRiskMessage(riskMessage);
        }
        assessment.setAssessmentType(Constants.NON_COMMUNITY);
        AssessmentDTO patientAssessmentDTO = fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), assessment);
        String patientId = Objects.isNull(patientAssessmentDTO.getPatientReference()) ?
                patientAssessmentDTO.getPatientId() : patientAssessmentDTO.getPatientReference();
        if (isRedRisk) {
            updateRedRiskNotification(patientId, Constants.ASSESSMENT_COMPLETED);
            addRedRiskNotification(patientId, patientAssessmentDTO.getEncounter().getId(),
                    patientAssessmentDTO.getMemberReference());
        } else if (existingRiskLevel) {
            updateRedRiskNotification(patientId, Constants.ASSESSMENT_COMPLETED);
        }

        if (Objects.nonNull(patientAssessmentDTO.getNextBgAssessmentDate())) {
            createCallRegister(patientAssessmentDTO, AppointmentType.ASSESSMENT);
        }
    }

    /**
     * <p>
     * This function Creates and updates patients registers for the patient
     * </p>
     *
     * @param assessmentDTO {@link AssessmentDTO} request that contains the patient related details
     */
    private void createCallRegister(AssessmentDTO assessmentDTO, AppointmentType type) {
        CallRegister callRegister = new CallRegister();
        callRegister.setMemberId(assessmentDTO.getMemberReference());
        callRegister.setPatientId(Objects.nonNull(assessmentDTO.getPatientReference())
                ? assessmentDTO.getPatientReference() : assessmentDTO.getPatientId());
        callRegister.setIsInitiated(Boolean.FALSE);
        callRegister.setType(type);
        callRegister.setIsWrongNumber(Boolean.FALSE);
        callRegister.setVillageId(assessmentDTO.getVillageId());
        if (AppointmentType.ASSESSMENT.equals(type)) {
            if (Objects.nonNull(assessmentDTO.getNextBpAssessmentDate())) {
                callRegister.setNextBPAssessmentDate(assessmentDTO.getNextBpAssessmentDate());
            }
            if (Objects.nonNull(assessmentDTO.getNextBgAssessmentDate())) {
                callRegister.setNextBGAssessmentTime(assessmentDTO.getNextBgAssessmentDate());
            }
        } else {
            callRegister.setNextMedicalReviewDate(assessmentDTO.getNextMedicalReviewDate());
        }
        callRegister.setReferredSiteId(assessmentDTO.getAssessmentOrganizationId());
        followUpService.addCallRegister(callRegister, Boolean.TRUE);
    }
}
