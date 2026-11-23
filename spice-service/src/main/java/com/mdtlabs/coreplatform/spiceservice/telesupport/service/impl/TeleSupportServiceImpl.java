package com.mdtlabs.coreplatform.spiceservice.telesupport.service.impl;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserFhirSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentHistoryItemDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDetailDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportBioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportCallInfoDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportClinicalInfoDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportPatientRecordDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO.ChiefdomDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;
import com.mdtlabs.coreplatform.spiceservice.telesupport.service.TeleSupportService;

/**
 * Aggregates Tele Support patient record data from FHIR and spice-service call register tables.
 */
@Service
public class TeleSupportServiceImpl implements TeleSupportService {

    /** "Upazila id is required for TeleCounsellor requests." */
    private static final int UPAZILA_REQUIRED_CODE = 20501;


    private static final int CLINICAL_HISTORY_LIMIT = 10;

    private static final int CALL_HISTORY_LIMIT = 10;

    /** Single FHIR page — enough to pick 10 clinical rows plus latest screening. */
    private static final int ASSESSMENT_HISTORY_FETCH_LIMIT = 20;

    private static final String BP_OBSERVATION_KEY = "bp";

    private static final String BG_OBSERVATION_KEY = "bg";

    private static final String BMI_OBSERVATION_KEY = "bmi";

    private static final String HEIGHT_OBSERVATION_KEY = "height";

    private static final String WEIGHT_OBSERVATION_KEY = "weight";

    private static final String CVD_RISK_SCORE_KEY = "cvdRiskScore";

    private static final String CVD_RISK_LEVEL_KEY = "cvdRiskLevel";

    private static final String NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE = "ncdmedicalreview";

    private static final String MEDICAL_REVIEW_VISIT_ENCOUNTER_TYPE = "medicalreviewvisit";

    /** Only recent prescriptions are needed for the last 10 clinical visits. */
    private static final int PRESCRIPTION_FETCH_LIMIT = 50;

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final AdminServiceApiInterface adminServiceApiInterface;

    private final UserServiceApiInterface userServiceApiInterface;

    private final FollowUpService followUpService;

    private final PrescriptionService prescriptionService;

    public TeleSupportServiceImpl(FhirServiceApiInterface fhirServiceApiInterface,
            AdminServiceApiInterface adminServiceApiInterface,
            UserServiceApiInterface userServiceApiInterface,
            FollowUpService followUpService,
            PrescriptionService prescriptionService) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.userServiceApiInterface = userServiceApiInterface;
        this.followUpService = followUpService;
        this.prescriptionService = prescriptionService;
    }

    @Override
    public TeleSupportPatientRecordDTO getPatientRecord(Long patientTrackId, String followUpType, Long upazilaId) {
        if (Objects.isNull(patientTrackId)) {
            throw new BadRequestException(3000);
        }
        if (Objects.isNull(upazilaId)) {
            if (isTelecounselor(UserContextHolder.getUserDto())) {
                // TeleCounsellor reads must be scoped to one Upazila's district partition - never _ALL.
                throw new BadRequestException(UPAZILA_REQUIRED_CODE);
            }
            return buildPatientRecord(patientTrackId, followUpType);
        }
        UpazilaScopeContextHolder.set(upazilaId);
        try {
            return buildPatientRecord(patientTrackId, followUpType);
        } finally {
            UpazilaScopeContextHolder.clear();
        }
    }

    /**
     * True for Technical/Non-Technical TeleCounsellor roles.
     */
    private boolean isTelecounselor(UserContextDTO userDto) {
        return Objects.nonNull(userDto) && userDto.getRoles().stream()
                .filter(Objects::nonNull)
                .map(RoleDTO::getName)
                .filter(Objects::nonNull)
                .anyMatch(com.mdtlabs.coreplatform.commonservice.common.Constants.TELECOUNSELOR_ROLES::contains);
    }

    private TeleSupportPatientRecordDTO buildPatientRecord(Long patientTrackId, String followUpType) {
        String memberId = String.valueOf(patientTrackId);
        String authToken = CommonUtil.getAuthToken();
        String client = CommonUtil.getClient();

        HouseholdMemberDTO member = fetchMemberById(memberId, authToken, client);

        CompletableFuture<PatientDetailsDTO> patientDetailsFuture = CompletableFuture.supplyAsync(
                UpazilaScopeContextHolder.wrap(() -> fetchPatientDetails(memberId, authToken, client)));
        // Same source as /patient/patientDetails — includes patient-status confirm diagnosis + vitals.
        CompletableFuture<PatientDetailsDTO> enrolledDetailsFuture = CompletableFuture.supplyAsync(
                UpazilaScopeContextHolder.wrap(() -> fetchEnrolledPatientDetails(member, null, authToken, client)));
        CompletableFuture<List<AssessmentHistoryItemDTO>> assessmentHistoryFuture = CompletableFuture.supplyAsync(
                UpazilaScopeContextHolder.wrap(() -> fetchAssessmentHistory(memberId, authToken, client)));
        CompletableFuture<List<Date>> prescribedFacilityDatesFuture = CompletableFuture.supplyAsync(
                UpazilaScopeContextHolder.wrap(() -> fetchPrescribedFacilityUpdateDates(memberId, authToken, client)));
        // buildLastTenCalls → FollowUpService resolves callers via CommonUtil (ThreadLocal).
        // Propagate UserContextHolder onto the worker thread so calledBy / calledByRole enrich.
        UserContextDTO userContext = UserContextHolder.getUserDto();
        CompletableFuture<List<TeleSupportCallInfoDTO>> callsFuture = CompletableFuture.supplyAsync(UpazilaScopeContextHolder.wrap(() -> {
            UserContextDTO previous = UserContextHolder.getUserDto();
            try {
                if (Objects.nonNull(userContext)) {
                    UserContextHolder.setUserDto(userContext);
                }
                return buildLastTenCalls(memberId);
            } finally {
                if (Objects.isNull(previous)) {
                    UserContextHolder.clear();
                } else {
                    UserContextHolder.setUserDto(previous);
                }
            }
        }));

        PatientDetailsDTO searchDetails = patientDetailsFuture.join();
        PatientDetailsDTO enrolledDetails = enrolledDetailsFuture.join();
        if (Objects.isNull(enrolledDetails)
                && Objects.isNull(resolvePatientIdForDetails(member, null))
                && Objects.nonNull(resolvePatientIdForDetails(member, searchDetails))) {
            // Member omitted patientId; search returned patientReference — fetch enrolled details once.
            enrolledDetails = fetchEnrolledPatientDetails(member, searchDetails, authToken, client);
        }
        PatientDetailsDTO patientDetails = mergePatientDetails(searchDetails, enrolledDetails);
        List<AssessmentHistoryItemDTO> assessmentHistory = assessmentHistoryFuture.join();
        List<TeleSupportCallInfoDTO> calls = callsFuture.join();
        List<Date> prescribedFacilityDates = prescribedFacilityDatesFuture.join();
        enrichConfirmDiagnosis(patientDetails, member, authToken, client);
        Map<String, List<String>> medicationsByEncounter = buildMedicationsByEncounter(member, patientDetails);

        List<TeleSupportClinicalInfoDTO> lastTenClinical = buildLastTenClinical(assessmentHistory, medicationsByEncounter);
        applyNurseReferralCheck(lastTenClinical, prescribedFacilityDates);

        TeleSupportPatientRecordDTO patientRecord = new TeleSupportPatientRecordDTO();
        patientRecord.setBioData(buildBioData(member, patientDetails, assessmentHistory, followUpType, authToken, client));
        patientRecord.setLastTenClinicalInformation(lastTenClinical);
        patientRecord.setLastTenCallInformation(calls);
        return patientRecord;
    }

    /**
     * Fetches every "Prescribed Facility Update" (down-referral to CC) timestamp recorded for the
     * member, used to recompute {@code referredToCc} for NURSE-performed clinical records.
     */
    private List<Date> fetchPrescribedFacilityUpdateDates(String memberId, String authToken, String client) {
        try {
            RequestDTO requestDTO = new RequestDTO();
            requestDTO.setMemberId(memberId);
            List<Date> dates = fhirServiceApiInterface.getPrescribedFacilityUpdateDates(authToken, client, requestDTO);
            return Objects.isNull(dates) ? List.of() : dates;
        } catch (Exception exception) {
            Logger.logError("Failed to fetch prescribed-facility update dates for tele support memberId=" + memberId, exception);
            return List.of();
        }
    }

    /**
     * For NURSE-performed clinical records, {@code referredToCc} reflects the static
     * {@code referralFacilityType} recorded at that visit (see {@link #formatReferralStatus}), which
     * doesn't capture a later down-referral. Recompute it instead: per product, a down-referral is
     * only considered associated with a nurse medical review when it was authored on the same
     * calendar date as that review — not merely at any point afterward. Non-NURSE records keep
     * their existing value.
     */
    private void applyNurseReferralCheck(List<TeleSupportClinicalInfoDTO> clinicalInfoList, List<Date> prescribedFacilityDates) {
        for (TeleSupportClinicalInfoDTO info : clinicalInfoList) {
            if (com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE.equalsIgnoreCase(info.getPerformedByRole())
                    && Objects.nonNull(info.getVisitDate())) {
                boolean referredOnSameDate = prescribedFacilityDates.stream()
                        .anyMatch(date -> DateUtil.isSameDate(date, info.getVisitDate()));
                info.setReferredToCc(referredOnSameDate);
            }
        }
    }

    private HouseholdMemberDTO fetchMemberById(String memberId, String authToken, String client) {
        RequestDTO memberRequest = new RequestDTO();
        memberRequest.setMemberId(memberId);
        HouseholdMemberDTO member = fhirServiceApiInterface.getHouseholdMemberById(authToken, client, memberRequest);
        if (Objects.isNull(member)) {
            throw new DataNotFoundException(1007);
        }
        return member;
    }

    private PatientDetailsDTO fetchPatientDetails(String memberId, String authToken, String client) {
        try {
            PatientDTO patientDTO = new PatientDTO();
            patientDTO.setId(memberId);
            patientDTO.setType(Constants.ASSESSMENT);
            patientDTO.setScopeToCurrentUser(Boolean.TRUE);
            return fhirServiceApiInterface.searchPatientDetails(authToken, client, patientDTO);
        } catch (Exception exception) {
            // Screened / incomplete FHIR records can fail ncd-patientDetails; bio falls back to member.
            Logger.logError("Failed to fetch patient details for tele support memberId=" + memberId, exception);
            return null;
        }
    }

    /**
     * Loads enrolled patient details via the same FHIR {@code /patient/patientDetails} path used by
     * the mobile patientDetails API. That path reads patient-status Conditions (e.g. Hypertension)
     * that {@code searchPatientDetails} / confirm-diagnosis enrichment do not.
     */
    private PatientDetailsDTO fetchEnrolledPatientDetails(HouseholdMemberDTO member,
            PatientDetailsDTO searchDetails, String authToken, String client) {
        String patientId = resolvePatientIdForDetails(member, searchDetails);
        if (Objects.isNull(patientId) || patientId.isBlank()) {
            return null;
        }
        try {
            PatientDTO patientDTO = new PatientDTO();
            patientDTO.setPatientId(patientId);
            return fhirServiceApiInterface.getPatientDetails(authToken, client, patientDTO);
        } catch (Exception exception) {
            Logger.logError("Failed to fetch enrolled patient details for tele support patientId=" + patientId,
                    exception);
            return null;
        }
    }

    /**
     * Prefer search-based NCD details for screening/assessment fields; fill gaps (especially
     * {@code patientConfirmDiagnosis} and bio metrics) from enrolled {@code getPatientDetails}.
     */
    private PatientDetailsDTO mergePatientDetails(PatientDetailsDTO searchDetails,
            PatientDetailsDTO enrolledDetails) {
        if (Objects.isNull(enrolledDetails)) {
            return searchDetails;
        }
        if (Objects.isNull(searchDetails)) {
            return enrolledDetails;
        }
        mergeMissingClinicalFields(searchDetails, enrolledDetails);
        return searchDetails;
    }

    private void mergeMissingClinicalFields(PatientDetailsDTO target, PatientDetailsDTO source) {
        mergeMissingDiagnosisFields(target, source);
        mergeMissingVitalFields(target, source);
        mergeMissingReferenceFields(target, source);
        if (Objects.isNull(target.getPatientHealthHistory())
                && Objects.nonNull(source.getPatientHealthHistory())) {
            target.setPatientHealthHistory(source.getPatientHealthHistory());
        }
    }

    private void mergeMissingDiagnosisFields(PatientDetailsDTO target, PatientDetailsDTO source) {
        if (isBlankDiagnosisList(target.getPatientConfirmDiagnosis())
                && !isBlankDiagnosisList(source.getPatientConfirmDiagnosis())) {
            target.setPatientConfirmDiagnosis(source.getPatientConfirmDiagnosis());
        }
        if (Objects.isNull(target.getConfirmDiagnosis()) && Objects.nonNull(source.getConfirmDiagnosis())) {
            target.setConfirmDiagnosis(source.getConfirmDiagnosis());
        }
    }

    private void mergeMissingVitalFields(PatientDetailsDTO target, PatientDetailsDTO source) {
        if (Objects.isNull(target.getHeight())) {
            target.setHeight(source.getHeight());
        }
        if (Objects.isNull(target.getWeight())) {
            target.setWeight(source.getWeight());
        }
        if (Objects.isNull(target.getBmi())) {
            target.setBmi(source.getBmi());
        }
        if (Objects.isNull(target.getLastReviewDate())) {
            target.setLastReviewDate(source.getLastReviewDate());
        }
        if (Objects.isNull(target.getNextMedicalReviewDate())) {
            target.setNextMedicalReviewDate(source.getNextMedicalReviewDate());
        }
    }

    private void mergeMissingReferenceFields(PatientDetailsDTO target, PatientDetailsDTO source) {
        if (Objects.isNull(target.getEnrollmentAt()) || target.getEnrollmentAt().isBlank()) {
            target.setEnrollmentAt(source.getEnrollmentAt());
        }
        if (Objects.isNull(target.getPatientReference()) || target.getPatientReference().isBlank()) {
            target.setPatientReference(firstNonBlank(source.getPatientReference(), source.getId()));
        }
    }

    private boolean isBlankDiagnosisList(List<String> diagnoses) {
        return Objects.isNull(diagnoses) || diagnoses.isEmpty();
    }

    private String resolvePatientIdForDetails(HouseholdMemberDTO member, PatientDetailsDTO patientDetails) {
        if (Objects.nonNull(member)) {
            String memberPatientId = firstNonBlankStripped(member.getPatientId(), member.getPatientReference());
            if (Objects.nonNull(memberPatientId)) {
                return memberPatientId;
            }
        }
        if (Objects.nonNull(patientDetails)) {
            return firstNonBlankStripped(patientDetails.getPatientReference(), patientDetails.getId(),
                    patientDetails.getPatientId());
        }
        return null;
    }

    private String firstNonBlankStripped(String... values) {
        String value = firstNonBlank(values);
        return Objects.nonNull(value) ? stripResourcePrefix(value) : null;
    }

    /**
     * Fetches a single page of assessment history directly from fhir-mapper.
     * Avoids {@code PatientService.getMemberAssessmentHistory}, which paginates through the
     * member's entire encounter history.
     */
    private List<AssessmentHistoryItemDTO> fetchAssessmentHistory(String memberId, String authToken, String client) {
        try {
            RequestDTO historyRequest = new RequestDTO();
            historyRequest.setMemberId(memberId);
            historyRequest.setSkip(Constants.ZERO);
            historyRequest.setLimit(ASSESSMENT_HISTORY_FETCH_LIMIT);
            List<AssessmentHistoryItemDTO> history = fhirServiceApiInterface.getMemberAssessmentHistory(
                    authToken, client, historyRequest);
            if (Objects.isNull(history) || history.isEmpty()) {
                return List.of();
            }
            enrichServiceProviderDetails(history, authToken, client);
            return history;
        } catch (Exception exception) {
            Logger.logError("Failed to fetch assessment history for tele support memberId=" + memberId, exception);
            return List.of();
        }
    }

    private void enrichServiceProviderDetails(List<AssessmentHistoryItemDTO> items, String authToken, String client) {
        List<String> practitionerIds = items.stream()
                .map(AssessmentHistoryItemDTO::getPractitionerId)
                .filter(id -> Objects.nonNull(id) && !id.isBlank())
                .distinct()
                .toList();
        if (practitionerIds.isEmpty()) {
            return;
        }
        ResponseEntity<List<UserFhirSummaryDTO>> response = userServiceApiInterface.getUsersByFhirIds(
                authToken, client, practitionerIds);
        if (Objects.isNull(response)) {
            return;
        }
        List<UserFhirSummaryDTO> users = response.getBody();
        if (Objects.isNull(users) || users.isEmpty()) {
            return;
        }
        Map<String, UserFhirSummaryDTO> usersByFhirId = users.stream()
                .filter(user -> Objects.nonNull(user.getFhirId()))
                .collect(Collectors.toMap(UserFhirSummaryDTO::getFhirId, user -> user, (left, right) -> left));
        for (AssessmentHistoryItemDTO item : items) {
            UserFhirSummaryDTO user = usersByFhirId.get(item.getPractitionerId());
            if (Objects.nonNull(user)) {
                item.setServiceProvidedByName(buildServiceProviderName(user));
                item.setServiceProvidedByRole(resolveServiceProviderRoleCode(user));
            }
        }
    }

    private String buildServiceProviderName(UserFhirSummaryDTO user) {
        return Stream.of(user.getFirstName(), user.getLastName())
                .filter(name -> Objects.nonNull(name) && !name.isBlank())
                .collect(Collectors.joining(" "));
    }

    private String resolveServiceProviderRoleCode(UserFhirSummaryDTO user) {
        if (Objects.nonNull(user.getRoleCode()) && !user.getRoleCode().isBlank()) {
            return user.getRoleCode();
        }
        return user.getRoleName();
    }

    private Map<String, List<String>> buildMedicationsByEncounter(HouseholdMemberDTO member,
            PatientDetailsDTO patientDetails) {
        String patientReference = resolvePatientReference(member, patientDetails);
        if (Objects.isNull(patientReference) || patientReference.isBlank()) {
            return Map.of();
        }
        RequestDTO prescriptionRequest = new RequestDTO();
        prescriptionRequest.setPatientReference(patientReference);
        prescriptionRequest.setIsActive(Boolean.TRUE);
        prescriptionRequest.setLimit(PRESCRIPTION_FETCH_LIMIT);
        List<PrescriptionDTO> prescriptions = prescriptionService.getPrescriptions(prescriptionRequest);
        if (Objects.isNull(prescriptions) || prescriptions.isEmpty()) {
            return Map.of();
        }
        Map<String, List<String>> medicationsByEncounter = new HashMap<>();
        for (PrescriptionDTO prescription : prescriptions) {
            if (Objects.isNull(prescription.getEncounterId())
                    || Objects.isNull(prescription.getMedicationName())
                    || prescription.getMedicationName().isBlank()) {
                continue;
            }
            medicationsByEncounter
                    .computeIfAbsent(prescription.getEncounterId(), key -> new ArrayList<>())
                    .add(prescription.getMedicationName());
        }
        return medicationsByEncounter;
    }

    private String resolvePatientReference(HouseholdMemberDTO member, PatientDetailsDTO patientDetails) {
        if (Objects.nonNull(patientDetails) && Objects.nonNull(patientDetails.getPatientReference())
                && !patientDetails.getPatientReference().isBlank()) {
            return patientDetails.getPatientReference();
        }
        if (Objects.nonNull(member.getPatientReference()) && !member.getPatientReference().isBlank()) {
            return member.getPatientReference();
        }
        return member.getPatientId();
    }

    private TeleSupportBioDataDTO buildBioData(HouseholdMemberDTO member, PatientDetailsDTO patientDetails,
            List<AssessmentHistoryItemDTO> assessmentHistory, String followUpType, String authToken, String client) {
        TeleSupportBioDataDTO bioData = new TeleSupportBioDataDTO();
        applyDemographics(bioData, member, patientDetails);
        applyLocation(bioData, member, patientDetails, authToken, client);
        applyClinicalSummary(bioData, patientDetails, followUpType);
        enrichLastVisitDateFromAssessmentHistory(bioData, assessmentHistory, followUpType);
        applyLatestScreening(bioData, patientDetails, assessmentHistory);
        enrichBioMetricsFromAssessmentHistory(bioData, assessmentHistory);
        ensureBmiFromHeightAndWeight(bioData);
        return bioData;
    }

    private void applyDemographics(TeleSupportBioDataDTO bioData, HouseholdMemberDTO member,
            PatientDetailsDTO patientDetails) {
        if (Objects.nonNull(patientDetails)) {
            applyNames(bioData, patientDetails.getName(), patientDetails.getFirstName(), patientDetails.getLastName());
            bioData.setGender(formatGender(patientDetails.getGender()));
            bioData.setDateOfBirth(patientDetails.getDateOfBirth());
            if (Objects.nonNull(patientDetails.getDateOfBirth())) {
                bioData.setAge(patientDetails.getAge());
            }
            bioData.setMobileNumber(patientDetails.getPhoneNumber());
            bioData.setAddress(patientDetails.getLandmark());
        } else {
            applyNames(bioData, member.getName(), null, null);
            bioData.setGender(formatGender(member.getGender()));
            bioData.setDateOfBirth(member.getDateOfBirth());
            bioData.setMobileNumber(member.getPhoneNumber());
        }
        if (isBlank(bioData.getFullName()) && isBlank(bioData.getFirstName()) && isBlank(bioData.getLastName())) {
            applyNames(bioData, member.getName(), null, null);
        }
        ensureNameFieldsNotNull(bioData);
        if (Objects.isNull(bioData.getMobileNumber())) {
            bioData.setMobileNumber(member.getPhoneNumber());
        }
        if (Objects.isNull(bioData.getDateOfBirth())) {
            bioData.setDateOfBirth(member.getDateOfBirth());
        }
        if (Objects.isNull(bioData.getGender())) {
            bioData.setGender(formatGender(member.getGender()));
        }
        if (Objects.isNull(bioData.getAge()) && Objects.nonNull(bioData.getDateOfBirth())) {
            bioData.setAge(computeAge(bioData.getDateOfBirth()));
        }
    }

    /**
     * Sets {@code fullName}, {@code firstName}, and {@code lastName}. When {@code firstName} holds a
     * compound name and {@code lastName} is blank, splits on the first space (same pattern as follow-up mapping).
     */
    private void applyNames(TeleSupportBioDataDTO bioData, String preferredFullName, String firstName,
            String lastName) {
        String first = blankToNull(Objects.nonNull(firstName) ? firstName.trim() : null);
        String last = blankToNull(Objects.nonNull(lastName) ? lastName.trim() : null);
        String preferredFull = blankToNull(Objects.nonNull(preferredFullName) ? preferredFullName.trim() : null);

        if (Objects.nonNull(first) && first.contains(Constants.EMPTY_SPACE) && Objects.isNull(last)) {
            applyNameFromFullName(bioData, first);
            bioData.setFullName(Objects.requireNonNullElse(preferredFull, first.trim()));
            return;
        }

        if (Objects.nonNull(first) || Objects.nonNull(last)) {
            bioData.setFirstName(Objects.requireNonNullElse(first, Constants.EMPTY));
            bioData.setLastName(Objects.requireNonNullElse(last, Constants.EMPTY));
            bioData.setFullName(Objects.requireNonNullElse(preferredFull,
                    joinNameParts(bioData.getFirstName(), bioData.getLastName())));
            return;
        }

        if (Objects.nonNull(preferredFull)) {
            applyNameFromFullName(bioData, preferredFull);
            bioData.setFullName(preferredFull.trim());
        }
    }

    private void ensureNameFieldsNotNull(TeleSupportBioDataDTO bioData) {
        bioData.setFullName(Objects.requireNonNullElse(bioData.getFullName(), Constants.EMPTY));
        bioData.setFirstName(Objects.requireNonNullElse(bioData.getFirstName(), Constants.EMPTY));
        bioData.setLastName(Objects.requireNonNullElse(bioData.getLastName(), Constants.EMPTY));
    }

    private boolean isBlank(String value) {
        return Objects.isNull(value) || value.isBlank();
    }

    private String joinNameParts(String firstName, String lastName) {
        if (isBlank(firstName)) {
            return Objects.requireNonNullElse(lastName, Constants.EMPTY).trim();
        }
        if (isBlank(lastName)) {
            return firstName.trim();
        }
        return firstName.trim() + Constants.EMPTY_SPACE + lastName.trim();
    }

    /**
     * BD display labels: entity sub-village → {@code villageName}, entity village → {@code unionName},
     * entity chiefdom → {@code upazilaName}.
     * Member {@code villageId} is the parent village (FHIR union-id); {@code subVillage} is the UI village.
     */
    private void applyLocation(TeleSupportBioDataDTO bioData, HouseholdMemberDTO member,
            PatientDetailsDTO patientDetails, String authToken, String client) {
        try {
            Long tenantId = CommonUtil.getTenantId();
            GeoLocation geoLocation = fetchGeoLocation(authToken, client, tenantId, member, patientDetails);
            if (Objects.nonNull(geoLocation.villageName()) && !geoLocation.villageName().isBlank()) {
                bioData.setVillageName(geoLocation.villageName());
            }
            if (Objects.nonNull(geoLocation.unionName()) && !geoLocation.unionName().isBlank()) {
                bioData.setUnionName(geoLocation.unionName());
            }
            if (Objects.nonNull(geoLocation.upazilaName()) && !geoLocation.upazilaName().isBlank()) {
                bioData.setUpazilaName(geoLocation.upazilaName());
            }
        } catch (Exception exception) {
            Logger.logError("Failed to resolve location for tele support patient record", exception);
        }
    }

    private GeoLocation fetchGeoLocation(String authToken, String client, Long tenantId,
            HouseholdMemberDTO member, PatientDetailsDTO patientDetails) {
        Long villageId = resolveVillageId(member, patientDetails);
        Long subVillageId = resolveSubVillageId(member, patientDetails);

        String unionName = null;
        String upazilaName = null;
        if (Objects.nonNull(villageId)) {
            List<VillageDTO> villages = adminServiceApiInterface.getVillageByIds(authToken, client, List.of(villageId));
            if (Objects.nonNull(villages) && !villages.isEmpty()) {
                VillageDTO village = villages.get(Constants.ZERO);
                unionName = village.getName();
                upazilaName = fetchChiefdomName(authToken, tenantId, village.getCountryId(), village.getChiefdomId());
            }
        }
        if (Objects.isNull(upazilaName) || upazilaName.isBlank()) {
            upazilaName = fetchUpazilaNameFromHealthFacility(authToken, tenantId);
        }

        String villageName = resolveVillageDisplayName(authToken, client, member, villageId, subVillageId,
                unionName, upazilaName);
        return new GeoLocation(villageName, unionName, upazilaName);
    }

    private Long resolveVillageId(HouseholdMemberDTO member, PatientDetailsDTO patientDetails) {
        Long villageId = parseLong(member.getVillageId());
        if (Objects.isNull(villageId) && Objects.nonNull(patientDetails)
                && Objects.nonNull(patientDetails.getVillageId())) {
            return parseLong(patientDetails.getVillageId());
        }
        return villageId;
    }

    private Long resolveSubVillageId(HouseholdMemberDTO member, PatientDetailsDTO patientDetails) {
        Long subVillageId = member.getSubVillageId();
        if (Objects.isNull(subVillageId) && Objects.nonNull(patientDetails)) {
            return parseLong(patientDetails.getSubVillageId());
        }
        return subVillageId;
    }

    private String resolveVillageDisplayName(String authToken, String client, HouseholdMemberDTO member,
            Long villageId, Long subVillageId, String unionName, String upazilaName) {
        String villageName = null;
        if (Objects.nonNull(subVillageId) && Objects.nonNull(villageId)) {
            villageName = fetchSubVillageName(authToken, client, villageId, subVillageId);
        }
        if (Objects.isNull(villageName) || villageName.isBlank()) {
            villageName = firstNonBlank(member.getSubVillage());
        }
        villageName = sanitizeVillageName(villageName, unionName, upazilaName);
        return appendOtherVillage(villageName, member.getOtherVillage());
    }

    private String appendOtherVillage(String villageName, String otherVillage) {
        if (Objects.isNull(otherVillage) || otherVillage.isBlank()) {
            return villageName;
        }
        if (Objects.nonNull(villageName) && !villageName.isBlank()) {
            return villageName + " - " + otherVillage;
        }
        return otherVillage;
    }

    /**
     * Drops address.city fallbacks that merely repeat union/upazila labels.
     */
    private String sanitizeVillageName(String villageName, String unionName, String upazilaName) {
        if (Objects.isNull(villageName) || villageName.isBlank()) {
            return null;
        }
        if (equalsIgnoreCaseTrimmed(villageName, upazilaName) || equalsIgnoreCaseTrimmed(villageName, unionName)) {
            return null;
        }
        return villageName;
    }

    private boolean equalsIgnoreCaseTrimmed(String left, String right) {
        if (Objects.isNull(left) || Objects.isNull(right)) {
            return false;
        }
        return left.trim().equalsIgnoreCase(right.trim());
    }

    private String fetchSubVillageName(String authToken, String client, Long villageId, Long subVillageId) {
        try {
            Map<Long, List<SubVillageDTO>> subVillagesByVillage = adminServiceApiInterface.getSubVillagesByVillageIds(
                    authToken, client, List.of(villageId));
            if (Objects.isNull(subVillagesByVillage) || subVillagesByVillage.isEmpty()) {
                return null;
            }
            List<SubVillageDTO> subVillages = subVillagesByVillage.get(villageId);
            if (Objects.isNull(subVillages) || subVillages.isEmpty()) {
                return null;
            }
            return subVillages.stream()
                    .filter(subVillage -> Objects.equals(subVillageId, subVillage.getId()))
                    .map(SubVillageDTO::getName)
                    .filter(name -> Objects.nonNull(name) && !name.isBlank())
                    .findFirst()
                    .orElse(null);
        } catch (Exception exception) {
            Logger.logError("Failed to resolve sub-village name for villageId=" + villageId, exception);
            return null;
        }
    }

    private String fetchChiefdomName(String authToken, Long tenantId, Long countryId, Long chiefdomId) {
        if (Objects.isNull(tenantId) || Objects.isNull(countryId) || Objects.isNull(chiefdomId)) {
            return null;
        }
        try {
            List<ChiefdomDTO> chiefdoms = adminServiceApiInterface.getChiefdomsByIds(
                    authToken, tenantId, countryId, List.of(chiefdomId));
            if (Objects.isNull(chiefdoms) || chiefdoms.isEmpty()) {
                return null;
            }
            return chiefdoms.get(Constants.ZERO).getName();
        } catch (Exception exception) {
            Logger.logError("Failed to resolve chiefdom/upazila name for chiefdomId=" + chiefdomId, exception);
            return null;
        }
    }

    /**
     * Fallback when patient village→chiefdom cannot be resolved: use the logged-in facility's chiefdom
     * (BD upazila), never the facility display name.
     */
    private String fetchUpazilaNameFromHealthFacility(String authToken, Long tenantId) {
        if (Objects.isNull(tenantId)) {
            return null;
        }
        HealthFacility healthFacility = adminServiceApiInterface.getHealthFacilitiy(authToken, tenantId, tenantId);
        if (Objects.isNull(healthFacility) || Objects.isNull(healthFacility.getChiefdom())) {
            return null;
        }
        return healthFacility.getChiefdom().getName();
    }

    private String firstNonBlank(String... values) {
        if (Objects.isNull(values)) {
            return null;
        }
        for (String value : values) {
            if (Objects.nonNull(value) && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private void applyClinicalSummary(TeleSupportBioDataDTO bioData, PatientDetailsDTO patientDetails,
            String followUpType) {
        if (Objects.isNull(patientDetails)) {
            return;
        }
        bioData.setHeight(patientDetails.getHeight());
        bioData.setWeight(patientDetails.getWeight());
        bioData.setBmi(patientDetails.getBmi());
        if (shouldIncludeLastVisitDate(followUpType)) {
            bioData.setLastVisitDate(patientDetails.getLastReviewDate());
        }
        bioData.setNextVisitDate(patientDetails.getNextMedicalReviewDate());
        bioData.setDiagnosis(resolveDiagnosis(patientDetails));
        bioData.setPatientConfirmDiagnosis(resolveConfirmDiagnosisList(patientDetails));
        bioData.setCvdRisk(formatCvdRisk(patientDetails.getCvdRiskScore(), patientDetails.getCvdRiskLevel()));
        bioData.setReferredReason(formatReferredReason(patientDetails.getReferredReasons()));
        bioData.setEnrolledDate(parseEnrollmentDate(patientDetails.getEnrollmentAt()));
    }

    /**
     * SCREENED / REFERRED cards must not show last visit date. For enrolled tele-support types,
     * prefer the newest medical-review encounter date from assessment history when it is later
     * than (or fills in for) {@code lastReviewDate} from patient details.
     */
    private void enrichLastVisitDateFromAssessmentHistory(TeleSupportBioDataDTO bioData,
            List<AssessmentHistoryItemDTO> assessmentHistory, String followUpType) {
        if (!shouldIncludeLastVisitDate(followUpType)) {
            bioData.setLastVisitDate(null);
            return;
        }
        if (Objects.isNull(assessmentHistory) || assessmentHistory.isEmpty()) {
            return;
        }
        assessmentHistory.stream()
                .filter(item -> isClinicalReviewEncounter(item.getServiceProvided()))
                .map(AssessmentHistoryItemDTO::getVisitDate)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .ifPresent(latestFromHistory -> {
                    if (Objects.isNull(bioData.getLastVisitDate())
                            || latestFromHistory.after(bioData.getLastVisitDate())) {
                        bioData.setLastVisitDate(latestFromHistory);
                    }
                });
    }

    private boolean shouldIncludeLastVisitDate(String followUpType) {
        if (Objects.isNull(followUpType) || followUpType.isBlank()) {
            return true;
        }
        return !(Constants.SCREENED.equalsIgnoreCase(followUpType)
                || Constants.REFERRED.equalsIgnoreCase(followUpType)
                || "REFERRED".equalsIgnoreCase(followUpType));
    }

    /**
     * Prefer the flat {@code patientConfirmDiagnosis} list; otherwise use display names from
     * {@code confirmDiagnosis.diagnosis} maps that {@code searchPatientDetails} already returns.
     */
    private String resolveDiagnosis(PatientDetailsDTO patientDetails) {
        return formatDiagnosis(resolveConfirmDiagnosisList(patientDetails));
    }

    /**
     * Same preference order as {@link #resolveDiagnosis}: flat list first, then confirm-diagnosis maps.
     */
    private List<String> resolveConfirmDiagnosisList(PatientDetailsDTO patientDetails) {
        if (Objects.nonNull(patientDetails.getPatientConfirmDiagnosis())
                && !patientDetails.getPatientConfirmDiagnosis().isEmpty()) {
            return patientDetails.getPatientConfirmDiagnosis();
        }
        ConfirmDiagnosisDTO confirmDiagnosis = patientDetails.getConfirmDiagnosis();
        if (Objects.isNull(confirmDiagnosis) || Objects.isNull(confirmDiagnosis.getDiagnosis())
                || confirmDiagnosis.getDiagnosis().isEmpty()) {
            return List.of();
        }
        List<String> diagnosisNames = confirmDiagnosis.getDiagnosis().stream()
                .map(this::diagnosisDisplayName)
                .filter(name -> Objects.nonNull(name) && !name.isBlank())
                .distinct()
                .toList();
        return diagnosisNames.isEmpty() ? List.of() : diagnosisNames;
    }

    private String diagnosisDisplayName(Map<String, String> diagnosis) {
        if (Objects.isNull(diagnosis) || diagnosis.isEmpty()) {
            return null;
        }
        String name = diagnosis.get(Constants.NAME);
        if (Objects.nonNull(name) && !name.isBlank()) {
            return name;
        }
        return diagnosis.get("displayValue");
    }

    /**
     * When ncd-patientDetails omitted flat diagnosis names, re-fetch confirm diagnosis by patient reference.
     */
    private void enrichConfirmDiagnosis(PatientDetailsDTO patientDetails, HouseholdMemberDTO member,
            String authToken, String client) {
        if (Objects.isNull(patientDetails) || Objects.nonNull(resolveDiagnosis(patientDetails))) {
            return;
        }
        String patientReference = resolvePatientReference(member, patientDetails);
        if (Objects.isNull(patientReference) || patientReference.isBlank()) {
            return;
        }
        String patientId = stripResourcePrefix(patientReference);
        try {
            RequestDTO diagnosisRequest = new RequestDTO();
            diagnosisRequest.setPatientReference(patientId);
            diagnosisRequest.setPatientId(patientId);
            ConfirmDiagnosisDTO confirmDiagnosis = fhirServiceApiInterface.getPatientDiagnosisDetails(
                    authToken, client, diagnosisRequest);
            if (Objects.nonNull(confirmDiagnosis)) {
                patientDetails.setConfirmDiagnosis(confirmDiagnosis);
                if (Objects.nonNull(confirmDiagnosis.getDiagnosis()) && !confirmDiagnosis.getDiagnosis().isEmpty()) {
                    List<String> names = confirmDiagnosis.getDiagnosis().stream()
                            .map(this::diagnosisDisplayName)
                            .filter(name -> Objects.nonNull(name) && !name.isBlank())
                            .distinct()
                            .toList();
                    patientDetails.setPatientConfirmDiagnosis(names);
                }
            }
            if (Objects.nonNull(resolveDiagnosis(patientDetails))) {
                return;
            }
            // Fallback: disease-category diagnosis list used by medical-review summary.
            List<DiagnosisDTO.DiseaseDTO> diseases = fhirServiceApiInterface.getPatientDiagnosis(
                    authToken, client, diagnosisRequest);
            if (Objects.isNull(diseases) || diseases.isEmpty()) {
                return;
            }
            List<String> diseaseNames = diseases.stream()
                    .map(DiagnosisDTO.DiseaseDTO::getDiseaseCategory)
                    .filter(name -> Objects.nonNull(name) && !name.isBlank())
                    .distinct()
                    .toList();
            if (!diseaseNames.isEmpty()) {
                patientDetails.setPatientConfirmDiagnosis(diseaseNames);
            }
        } catch (Exception exception) {
            Logger.logError("Failed to enrich diagnosis for tele support patient", exception);
        }
    }

    private String stripResourcePrefix(String reference) {
        if (Objects.isNull(reference) || !reference.contains("/")) {
            return reference;
        }
        return reference.substring(reference.lastIndexOf('/') + 1);
    }

    private record GeoLocation(String villageName, String unionName, String upazilaName) {
    }

    /**
     * Community NCD stores BMI / CVD as standalone vitals-type Observations that
     * {@code ncd-patientDetails} often omits. Assessment history already surfaces those
     * keys, so fill any bioData gaps from the newest matching encounter observations.
     */
    private void enrichBioMetricsFromAssessmentHistory(TeleSupportBioDataDTO bioData,
            List<AssessmentHistoryItemDTO> assessmentHistory) {
        if (Objects.isNull(assessmentHistory) || assessmentHistory.isEmpty() || !hasMissingBioMetrics(bioData)) {
            return;
        }
        List<AssessmentHistoryItemDTO> newestFirst = assessmentHistory.stream()
                .sorted(Comparator.comparing(AssessmentHistoryItemDTO::getVisitDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        fillMissingBioMetricsFromHistory(bioData, newestFirst);
    }

    private boolean hasMissingBioMetrics(TeleSupportBioDataDTO bioData) {
        return Objects.isNull(bioData.getHeight())
                || Objects.isNull(bioData.getWeight())
                || Objects.isNull(bioData.getBmi())
                || Objects.isNull(bioData.getCvdRisk())
                || bioData.getCvdRisk().isBlank();
    }

    private void fillMissingBioMetricsFromHistory(TeleSupportBioDataDTO bioData,
            List<AssessmentHistoryItemDTO> newestFirst) {
        String[] cvdParts = new String[2];
        for (AssessmentHistoryItemDTO item : newestFirst) {
            Map<String, String> observations = item.getObservations();
            if (Objects.nonNull(observations) && !observations.isEmpty()) {
                applyObservationToMissingBioMetrics(bioData, observations, cvdParts);
            }
            if (!hasMissingBioMetrics(bioData)) {
                break;
            }
        }
    }

    private void applyObservationToMissingBioMetrics(TeleSupportBioDataDTO bioData,
            Map<String, String> observations, String[] cvdParts) {
        bioData.setHeight(coalesceParsedDouble(bioData.getHeight(), observations.get(HEIGHT_OBSERVATION_KEY)));
        bioData.setWeight(coalesceParsedDouble(bioData.getWeight(), observations.get(WEIGHT_OBSERVATION_KEY)));
        bioData.setBmi(coalesceParsedDouble(bioData.getBmi(), observations.get(BMI_OBSERVATION_KEY)));
        applyCvdRiskIfMissing(bioData, observations, cvdParts);
    }

    private Double coalesceParsedDouble(Double current, String rawValue) {
        return Objects.nonNull(current) ? current : parseDouble(rawValue);
    }

    private void applyCvdRiskIfMissing(TeleSupportBioDataDTO bioData, Map<String, String> observations,
            String[] cvdParts) {
        if (Objects.nonNull(bioData.getCvdRisk()) && !bioData.getCvdRisk().isBlank()) {
            return;
        }
        if (Objects.isNull(cvdParts[0])) {
            cvdParts[0] = blankToNull(observations.get(CVD_RISK_SCORE_KEY));
        }
        if (Objects.isNull(cvdParts[1])) {
            cvdParts[1] = blankToNull(observations.get(CVD_RISK_LEVEL_KEY));
        }
        String formatted = formatCvdRisk(cvdParts[0], cvdParts[1]);
        if (Objects.nonNull(formatted)) {
            bioData.setCvdRisk(formatted);
        }
    }

    private void ensureBmiFromHeightAndWeight(TeleSupportBioDataDTO bioData) {
        if (Objects.nonNull(bioData.getBmi())
                || Objects.isNull(bioData.getHeight())
                || Objects.isNull(bioData.getWeight())
                || bioData.getHeight() <= 0
                || bioData.getWeight() <= 0) {
            return;
        }
        double heightInMeters = bioData.getHeight() / 100.0d;
        double bmi = Math.round((bioData.getWeight() / (heightInMeters * heightInMeters)) * 100.0d) / 100.0d;
        bioData.setBmi(bmi);
    }

    private String blankToNull(String value) {
        return Objects.nonNull(value) && !value.isBlank() ? value : null;
    }

    private void applyLatestScreening(TeleSupportBioDataDTO bioData, PatientDetailsDTO patientDetails,
            List<AssessmentHistoryItemDTO> assessmentHistory) {
        AssessmentHistoryItemDTO latestScreening = findLatestScreeningEncounter(assessmentHistory);
        if (Objects.nonNull(latestScreening)) {
            bioData.setLatestScreeningDate(latestScreening.getVisitDate());
            bioData.setLatestScreenedByName(latestScreening.getServiceProvidedByName());
            bioData.setLatestScreenedByRole(latestScreening.getServiceProvidedByRole());
            applyScreeningVitalsFromObservations(bioData, latestScreening.getObservations());
        }
        applyScreeningFallbacksFromPatientDetails(bioData, patientDetails);
    }

    private void applyScreeningFallbacksFromPatientDetails(TeleSupportBioDataDTO bioData,
            PatientDetailsDTO patientDetails) {
        if (Objects.isNull(patientDetails)) {
            return;
        }
        if (Objects.isNull(bioData.getLatestScreeningDate())) {
            bioData.setLatestScreeningDate(patientDetails.getGlucoseDateTime());
        }
        if (Objects.isNull(bioData.getLatestScreeningAvgSystolic())
                && Objects.nonNull(patientDetails.getAvgSystolic())) {
            bioData.setLatestScreeningAvgSystolic(patientDetails.getAvgSystolic().intValue());
        }
        if (Objects.isNull(bioData.getLatestScreeningAvgDiastolic())
                && Objects.nonNull(patientDetails.getAvgDiastolic())) {
            bioData.setLatestScreeningAvgDiastolic(patientDetails.getAvgDiastolic().intValue());
        }
        if (Objects.isNull(bioData.getLatestScreeningAvgPulse())
                && Objects.nonNull(patientDetails.getAvgPulse())) {
            bioData.setLatestScreeningAvgPulse(patientDetails.getAvgPulse().intValue());
        }
        if (Objects.isNull(bioData.getLatestScreeningGlucoseValue())) {
            bioData.setLatestScreeningGlucoseValue(patientDetails.getGlucoseValue());
        }
        if (Objects.isNull(bioData.getLatestScreeningGlucoseType())) {
            bioData.setLatestScreeningGlucoseType(patientDetails.getGlucoseType());
        }
        if (Objects.isNull(bioData.getLatestScreeningGlucoseUnit())) {
            bioData.setLatestScreeningGlucoseUnit(patientDetails.getGlucoseUnit());
        }
    }

    private List<TeleSupportClinicalInfoDTO> buildLastTenClinical(List<AssessmentHistoryItemDTO> assessmentHistory,
            Map<String, List<String>> medicationsByEncounter) {
        return selectClinicalHistory(assessmentHistory).stream()
                .map(item -> toClinicalInfo(item, medicationsByEncounter))
                .toList();
    }

    private List<AssessmentHistoryItemDTO> selectClinicalHistory(List<AssessmentHistoryItemDTO> assessmentHistory) {
        // Exclude medicalreviewvisit shells from patientvisit/create — they have no clinical payload.
        // Exclude enrollment (patient/register) — those only carry confirm-diagnosis / health-history
        // Conditions, which already surface on bioData. Include medical reviews and assessments
        // (NCD, screening, etc.) in one timeline.
        return assessmentHistory.stream()
                .filter(item -> !isVisitShellEncounter(item.getServiceProvided()))
                .filter(item -> !isEnrollmentEncounter(item.getServiceProvided()))
                .filter(this::isClinicalHistoryEncounter)
                .sorted(Comparator.comparing(AssessmentHistoryItemDTO::getVisitDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(CLINICAL_HISTORY_LIMIT)
                .toList();
    }

    private boolean isClinicalHistoryEncounter(AssessmentHistoryItemDTO item) {
        if (isClinicalReviewEncounter(item.getServiceProvided())) {
            return true;
        }
        Map<String, String> observations = item.getObservations();
        return Objects.nonNull(observations) && !observations.isEmpty();
    }

    /**
     * Encounter stamped by {@code /patient/register}. Assessment history enriches these with
     * confirm-diagnosis Conditions, not visit vitals/symptoms — keep them off clinical timeline.
     */
    private boolean isEnrollmentEncounter(String serviceProvided) {
        return Constants.ENROLLMENT.equalsIgnoreCase(serviceProvided);
    }

    private TeleSupportClinicalInfoDTO toClinicalInfo(AssessmentHistoryItemDTO item,
            Map<String, List<String>> medicationsByEncounter) {
        TeleSupportClinicalInfoDTO clinicalInfo = new TeleSupportClinicalInfoDTO();
        clinicalInfo.setVisitDate(item.getVisitDate());
        clinicalInfo.setVisitPlace(item.getFacilityName());
        clinicalInfo.setPerformedBy(item.getServiceProvidedByName());
        clinicalInfo.setPerformedByRole(item.getServiceProvidedByRole());
        clinicalInfo.setBloodPressure(formatBloodPressure(item.getObservations()));
        clinicalInfo.setBgFbs(formatBloodGlucose(item.getObservations()));
        clinicalInfo.setSymptoms(extractSymptoms(item.getObservations()));
        clinicalInfo.setMedications(lookupMedications(item.getEncounterId(), medicationsByEncounter));
        clinicalInfo.setReferredToCc(formatReferralStatus(item));
        return clinicalInfo;
    }

    private List<String> lookupMedications(String encounterId, Map<String, List<String>> medicationsByEncounter) {
        if (Objects.isNull(encounterId) || medicationsByEncounter.isEmpty()) {
            return List.of();
        }
        List<String> medications = medicationsByEncounter.get(encounterId);
        return Objects.nonNull(medications) && !medications.isEmpty() ? medications : List.of();
    }

    private List<TeleSupportCallInfoDTO> buildLastTenCalls(String memberId) {
        List<FollowUpDTO> followUps = followUpService.getFollowUpsByMemberId(memberId);
        if (followUps.isEmpty()) {
            return List.of();
        }
        return followUps.stream()
                .flatMap(followUp -> {
                    if (Objects.isNull(followUp.getFollowUpDetails()) || followUp.getFollowUpDetails().isEmpty()) {
                        return Stream.empty();
                    }
                    return followUp.getFollowUpDetails().stream()
                            .map(detail -> toCallInfo(detail, followUp));
                })
                .sorted(Comparator.comparing(TeleSupportCallInfoDTO::getCallDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(CALL_HISTORY_LIMIT)
                .toList();
    }

    private TeleSupportCallInfoDTO toCallInfo(FollowUpDetailDTO detail, FollowUpDTO followUp) {
        TeleSupportCallInfoDTO callInfo = new TeleSupportCallInfoDTO();
        callInfo.setCallDate(Objects.nonNull(detail.getCallDate()) ? detail.getCallDate() : detail.getCreatedAt());
        callInfo.setCalledBy(detail.getCalledByUserFullName());
        callInfo.setCalledByRole(detail.getCalledByUserRole());
        callInfo.setCallCategory(resolveCallCategory(followUp, detail));
        callInfo.setCallStatus(formatCallStatus(detail.getStatus()));
        callInfo.setAgreedToVisit(detail.getIsWillingToVisitUHC());
        callInfo.setReason(combineReason(detail.getReason(), detail.getOtherReason()));
        callInfo.setCallDuration(detail.getDuration());
        return callInfo;
    }

    private AssessmentHistoryItemDTO findLatestScreeningEncounter(List<AssessmentHistoryItemDTO> assessmentHistory) {
        return assessmentHistory.stream()
                .filter(item -> isScreeningEncounter(item.getServiceProvided()))
                .max(Comparator.comparing(AssessmentHistoryItemDTO::getVisitDate,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);
    }

    /**
     * Visit shell created by {@code /patientvisit/create}. Not a clinical encounter —
     * vitals and review data live on related encounters such as {@code ncdmedicalreview}.
     */
    private boolean isVisitShellEncounter(String serviceProvided) {
        return MEDICAL_REVIEW_VISIT_ENCOUNTER_TYPE.equals(serviceProvided);
    }

    private boolean isClinicalReviewEncounter(String serviceProvided) {
        if (Objects.isNull(serviceProvided) || serviceProvided.isBlank() || isVisitShellEncounter(serviceProvided)) {
            return false;
        }
        return NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE.equals(serviceProvided)
                || serviceProvided.toLowerCase().contains(Constants.MEDICAL_REVIEW.toLowerCase());
    }

    private boolean isScreeningEncounter(String serviceProvided) {
        if (Objects.isNull(serviceProvided) || serviceProvided.isBlank()) {
            return false;
        }
        String normalized = serviceProvided.toLowerCase();
        return normalized.contains(Constants.SCREENED.toLowerCase())
                || normalized.contains("screen");
    }

    private void applyScreeningVitalsFromObservations(TeleSupportBioDataDTO bioData, Map<String, String> observations) {
        if (Objects.isNull(observations) || observations.isEmpty()) {
            return;
        }
        String bloodPressure = observations.get(BP_OBSERVATION_KEY);
        if (Objects.nonNull(bloodPressure) && bloodPressure.contains("/")) {
            String[] parts = bloodPressure.split("/");
            if (parts.length >= Constants.TWO) {
                bioData.setLatestScreeningAvgSystolic(parseInteger(parts[Constants.ZERO].trim()));
                bioData.setLatestScreeningAvgDiastolic(parseInteger(parts[Constants.ONE].trim()));
            }
        }
        String glucose = observations.get(BG_OBSERVATION_KEY);
        if (Objects.nonNull(glucose) && !glucose.isBlank()) {
            String[] glucoseParts = glucose.trim().split("\\s+", Constants.TWO);
            bioData.setLatestScreeningGlucoseValue(parseDouble(glucoseParts[Constants.ZERO]));
            if (glucoseParts.length > Constants.ONE) {
                bioData.setLatestScreeningGlucoseUnit(glucoseParts[Constants.ONE]);
            }
        }
        String glucoseType = observations.get("bgType");
        if (Objects.nonNull(glucoseType) && !glucoseType.isBlank()) {
            bioData.setLatestScreeningGlucoseType(glucoseType);
        }
    }

    private String formatBloodPressure(Map<String, String> observations) {
        if (Objects.isNull(observations)) {
            return null;
        }
        String bloodPressure = observations.get(BP_OBSERVATION_KEY);
        if (Objects.isNull(bloodPressure) || bloodPressure.isBlank()) {
            return null;
        }
        return bloodPressure.contains("mmHg") ? bloodPressure : bloodPressure + " mmHg";
    }

    private String formatBloodGlucose(Map<String, String> observations) {
        if (Objects.isNull(observations)) {
            return null;
        }
        String glucose = observations.get(BG_OBSERVATION_KEY);
        if (Objects.isNull(glucose) || glucose.isBlank()) {
            return null;
        }
        return glucose;
    }

    private List<String> extractSymptoms(Map<String, String> observations) {
        if (Objects.isNull(observations) || observations.isEmpty()) {
            return List.of();
        }
        String symptoms = observations.get("symptoms");
        if (Objects.isNull(symptoms) || symptoms.isBlank()) {
            return List.of();
        }
        return Stream.of(symptoms.split(","))
                .map(String::trim)
                .filter(symptom -> !symptom.isEmpty())
                .toList();
    }

    private Boolean formatReferralStatus(AssessmentHistoryItemDTO item) {
        String referralFacilityType = item.getReferralFacilityType();
        if (Objects.isNull(referralFacilityType) || referralFacilityType.isBlank()) {
            return Boolean.FALSE;
        }
        return com.mdtlabs.coreplatform.commonservice.common.Constants.COMMUNITY_CLINIC
                .equalsIgnoreCase(referralFacilityType.trim());
    }

    private String resolveCallCategory(FollowUpDTO followUp, FollowUpDetailDTO detail) {
        if (Objects.nonNull(detail.getCallType()) && !detail.getCallType().isBlank()) {
            return detail.getCallType();
        }
        AppointmentType type = followUp.getType();
        return Objects.nonNull(type) ? type.name() : null;
    }

    private String formatCallStatus(CallStatus status) {
        return Objects.nonNull(status) ? status.name() : null;
    }

    private String combineReason(String reason, String otherReason) {
        if (Objects.nonNull(otherReason) && !otherReason.isBlank()) {
            if (Objects.isNull(reason) || reason.isBlank()) {
                return otherReason;
            }
            return reason + ", " + otherReason;
        }
        return reason;
    }

    private void applyNameFromFullName(TeleSupportBioDataDTO bioData, String fullName) {
        if (Objects.isNull(fullName) || fullName.isBlank()) {
            return;
        }
        String[] nameParts = fullName.trim().split(Constants.EMPTY_SPACE, Constants.TWO);
        bioData.setFirstName(nameParts[Constants.ZERO]);
        bioData.setLastName(nameParts.length > Constants.ONE ? nameParts[Constants.ONE] : Constants.EMPTY);
    }

    private String formatGender(String gender) {
        if (Objects.isNull(gender) || gender.isBlank()) {
            return null;
        }
        if (gender.length() == Constants.ONE) {
            return gender.toUpperCase();
        }
        return gender.substring(Constants.ZERO, Constants.ONE).toUpperCase() + gender.substring(Constants.ONE).toLowerCase();
    }

    private String formatDiagnosis(List<String> diagnoses) {
        if (Objects.isNull(diagnoses) || diagnoses.isEmpty()) {
            return null;
        }
        return String.join(", ", diagnoses);
    }

    private String formatCvdRisk(String cvdRiskScore, String cvdRiskLevel) {
        if (Objects.nonNull(cvdRiskScore) && !cvdRiskScore.isBlank()) {
            return cvdRiskScore.endsWith("%") ? cvdRiskScore : cvdRiskScore + "%";
        }
        if (Objects.nonNull(cvdRiskLevel) && !cvdRiskLevel.isBlank()) {
            return cvdRiskLevel;
        }
        return null;
    }

    private String formatReferredReason(List<String> referredReasons) {
        if (Objects.isNull(referredReasons) || referredReasons.isEmpty()) {
            return null;
        }
        if (referredReasons.size() == Constants.ONE) {
            return referredReasons.get(Constants.ZERO);
        }
        return String.join(", ", referredReasons);
    }

    private Date parseEnrollmentDate(String enrollmentAt) {
        if (Objects.isNull(enrollmentAt) || enrollmentAt.isBlank()) {
            return null;
        }
        try {
            return DateUtil.formatDate(enrollmentAt);
        } catch (Exception exception) {
            Logger.logError("Failed to parse enrollment date: " + enrollmentAt, exception);
            return null;
        }
    }

    private Integer computeAge(Date dateOfBirth) {
        Calendar birthCalendar = Calendar.getInstance();
        Calendar currentCalendar = Calendar.getInstance();
        birthCalendar.setTime(dateOfBirth);
        return currentCalendar.get(Calendar.YEAR) - birthCalendar.get(Calendar.YEAR);
    }

    private Long parseLong(String value) {
        if (Objects.isNull(value) || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException exception) {
            Logger.logError("Failed to parse long value: " + value, exception);
            return null;
        }
    }

    private Integer parseInteger(String value) {
        if (Objects.isNull(value) || value.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(value.replaceAll("[^0-9-]", ""));
        } catch (NumberFormatException exception) {
            Logger.logError("Failed to parse integer value: " + value, exception);
            return null;
        }
    }

    private Double parseDouble(String value) {
        if (Objects.isNull(value) || value.isBlank()) {
            return null;
        }
        try {
            return Double.valueOf(value.replaceAll("[^0-9.-]", ""));
        } catch (NumberFormatException exception) {
            Logger.logError("Failed to parse double value: " + value, exception);
            return null;
        }
    }
}
