package com.mdtlabs.coreplatform.spiceservice.patient.controller;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.mdtlabs.coreplatform.commonservice.common.annotations.ConfigureAppType;
import com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.annotations.TenantValidation;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentHistoryItemDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MemberDetailsResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpListDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TreatmentDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WgsDataDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientService;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralTicketDTO;

/**
 * Controller for managing patient-related operations.
 * <p>
 * This controller handles various patient-related operations such as creating and searching for patients,
 * retrieving patient details, managing patient status and referrals, and handling patient diagnoses.
 * It interacts with the {@link PatientService} to perform these operations.
 * </p>
 */
@RestController
@RequestMapping(value = "/patient")
@Validated
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    /**
     * Creates a new patient record.
     * <p>
     * This endpoint accepts a {@link RequestDTO} containing patient data and uses the {@link PatientService}
     * to create a new patient record. It returns the ID of the newly created patient resource.
     * </p>
     *
     * @param request The {@link RequestDTO} object containing the patient data.
     * @return A {@link ResponseEntity} containing the ID of the created patient resource.
     */
    @PostMapping("/create")
    public ResponseEntity<String> createPatientByPatientId(@RequestBody RequestDTO request) {
        return ResponseEntity.ok().body(patientService.createPatientByPatientId(request));
    }

    /**
     * <p>
     * Update a existing patient record.
     * This endpoint accepts a {@link EnrollmentRequestDTO} containing patient data and uses the {@link PatientService}
     * to create a new patient record. It returns the ID of the newly created patient resource.
     * </p>
     *
     * @param enrollmentRequestDto The {@link EnrollmentRequestDTO} object containing the patient data.
     * @return A {@link EnrollmentResponseDTO} containing the ID of the created patient resource.
     */
    @PostMapping("/update")
    public SuccessResponse<EnrollmentResponseDTO> updatePatient(@RequestBody EnrollmentRequestDTO enrollmentRequestDto) {
        EnrollmentResponseDTO enrollmentResponseDto = patientService.updatePatient(enrollmentRequestDto);
        return new SuccessResponse<>(SuccessCode.UPDATE_PATIENT_DETAILS, enrollmentResponseDto, HttpStatus.OK);
    }


    /**
     * Retrieves a list of patients based on the provided criteria.
     * <p>
     * This endpoint accepts a {@link PatientRequestDTO} as criteria for searching and returns a list of patients
     * matching the criteria.
     * </p>
     *
     * @param patientRequestDTO The criteria for searching patients.
     * @return A {@link SuccessResponse} containing a list of patients matching the criteria.
     */
    @PostMapping("/list")
    public SuccessResponse<PatientDTO> getPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        Map<String, Object> responseMap = patientService.getPatientList(patientRequestDTO);
        List<PatientDTO> patientList =
                Objects.nonNull(responseMap.get(Constants.PATIENT_LIST)) ? (List<PatientDTO>) responseMap.get(
                        Constants.PATIENT_LIST) : null;
        Long totalCount = Optional.ofNullable(responseMap.get(Constants.TOTAL_COUNT))
                .map(value -> ((Number) value).longValue())
                .orElse(null);
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_LIST, patientList, totalCount, HttpStatus.OK);
    }

    /**
     * Retrieves RelatedPerson resources for nurse / HE follow-up lists.
     * SCREENED / REFERRED require {@code unionId}, or resolve unions from
     * {@code patientFilter.upazilaIds}. OVERDUE / MISSED_VISIT / LTF are scoped to
     * facilities under {@code patientFilter.upazilaIds} when provided, otherwise to
     * the logged-in user's health facility.
     *
     * @param patientRequestDTO request containing followUpType, optional unionId / upazilaIds, skip, and limit
     * @return paginated household members mapped from RelatedPerson
     */
    @PostMapping("/followup-list")
    public SuccessResponse<FollowUpListDTO> getFollowUpListByUnionIds(
            @RequestBody PatientRequestDTO patientRequestDTO) {
        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(patientRequestDTO);
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_LIST, response.getData(), response.getTotalCount(),
                HttpStatus.OK);
    }

    /**
     * Searches for patients based on the provided criteria.
     * <p>
     * Similar to the list endpoint, but may implement different search logic or return format.
     * </p>
     *
     * @param patientRequestDTO The criteria for searching patients.
     * @return A {@link SuccessResponse} containing the search results.
     */
    @PostMapping("/search")
    @ConfigureAppType
    public SuccessResponse<PatientDTO> searchPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        Map<String, Object> responseMap = patientService.searchPatient(patientRequestDTO);
        List<PatientDTO> patientList =
                Objects.nonNull(responseMap.get(Constants.PATIENT_LIST)) ? (List<PatientDTO>) responseMap.get(
                        Constants.PATIENT_LIST) : null;
        Long totalCount = Optional.ofNullable(responseMap.get(Constants.TOTAL_COUNT))
                .map(value -> ((Number) value).longValue())
                .orElse(null);

        return new SuccessResponse<>(SuccessCode.PATIENT_SEARCH, patientList, totalCount, HttpStatus.OK);
    }

    /**
     * Validates whether a given identifier exists using key(system) and value.
     *
     * @param requestDTO request containing identityType and identityValue
     * @return SuccessResponse with true when identifier exists
     */
    @PostMapping("/validate-qr-code")
    public SuccessResponse<Boolean> validateQRCode(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.PATIENT_VALIDATED_SUCCESSFULLY,
                patientService.validateQRCode(requestDTO.getQrCode()), HttpStatus.OK);
    }

    /**
     * Validates whether duplicate patient exists using bioData.
     *
     * @param requestDTO request containing bioData and the id of the member being registered
     * @return SuccessResponse with true when duplicate exists
     */
    @PostMapping("/validate-duplicate-nudge")
    public SuccessResponse<PatientDetailsDTO> validateDuplicateNudge(@RequestBody RequestDTO requestDTO) {
        PatientDetailsDTO patientDetailsDTO = patientService.validateDuplicateNudge(requestDTO.getBioData(),
                requestDTO.getId());
        return new SuccessResponse<>(SuccessCode.PATIENT_VALIDATED_SUCCESSFULLY, patientDetailsDTO,
                Objects.isNull(patientDetailsDTO) ? HttpStatus.OK : HttpStatus.CONFLICT);
    }

    /**
     * Retrieves detailed information for a specific patient.
     * <p>
     * This endpoint accepts a {@link PatientDTO} identifying the patient and returns detailed information about the patient.
     * </p>
     * 
     *
     * @param patientDTO The identifier for the patient.
     * @return A {@link SuccessResponse} containing detailed patient information.
     */
    @PostMapping("/patientDetails")
    @ConfigureAppType
    public SuccessResponse<PatientDetailsDTO> getPatientDetails(@RequestBody PatientDTO patientDTO) {
        if (Constants.NON_COMMUNITY.equalsIgnoreCase(SelectedAppTypeContextHolder.get())) {
            return new SuccessResponse<>(SuccessCode.GET_PATIENT_DETAILS,
                    patientService.searchPatientDetails(patientDTO), HttpStatus.OK);
        }
        return new SuccessResponse<>(SuccessCode.GOT_PATIENT, patientService.getPatientDetails(patientDTO), HttpStatus.OK);
    }

    /**
     * Retrieves the current status of a patient by their ID.
     * <p>
     * This endpoint accepts a {@link RequestDTO} containing the patient ID and returns the current status
     * of the patient as a map of status attributes.
     * </p>
     *
     * @param requestDTO The {@link RequestDTO} containing the patient ID.
     * @return A {@link SuccessResponse} containing the patient's status as a map.
     */
    @PostMapping("/patient-status")
    public SuccessResponse<Map<String, Object>> getPatientStatus(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_PATIENT_STATUS, patientService.getPatientStatus(requestDTO), HttpStatus.OK);
    }

    /**
     * Updates the status of a patient by their ID.
     * <p>
     * This endpoint accepts a {@link RequestDTO} containing the patient ID and the new status details,
     * and updates the patient's status accordingly.
     * </p>
     *
     * @param requestDTO The {@link RequestDTO} containing the patient ID and new status details.
     * @return A {@link SuccessResponse} indicating the success of the update operation.
     */
    @PostMapping("/update-patient-status")
    public SuccessResponse<Boolean> updatePatientStatus(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.UPDATED_PATIENT_STATUS,
                patientService.updateStatusOfServiceRequest(requestDTO), HttpStatus.OK);
    }

    /**
     * Creates a new referral ticket for a patient by their ID.
     * <p>
     * This endpoint accepts a {@link ReferralDetailsDTO} containing the patient ID and referral details,
     * and creates a new referral ticket for the patient.
     * </p>
     *
     * @param referralTicketDTO The {@link ReferralDetailsDTO} containing the patient ID and referral details.
     * @return A {@link SuccessResponse} indicating the success of the referral ticket creation.
     */
    @PostMapping("/referral-tickets/create")
    public SuccessResponse<ReferralDetailsDTO> createReferralTicket(@RequestBody ReferralDetailsDTO referralTicketDTO) {
        return new SuccessResponse<>(SuccessCode.REFERRAL_TICKET_SAVE, patientService.createReferralTicket(referralTicketDTO)
                , HttpStatus.OK);
    }

    /**
     * Confirms and records a diagnosis for a patient.
     * <p>
     * This endpoint accepts a {@link DiagnosisDTO} containing the diagnosis details and records the diagnosis
     * for the patient.
     * </p>
     *
     * @param diagnosis The {@link DiagnosisDTO} containing the diagnosis details.
     * @return A {@link SuccessResponse} indicating the success of the diagnosis recording.
     */
    @PostMapping("/confirm-diagnosis")
    public SuccessResponse<Boolean> updatePatientDiagnosis(@RequestBody DiagnosisDTO diagnosis) {
        patientService.createDiagnosis(diagnosis);
        return new SuccessResponse<>(SuccessCode.PATIENT_DIAGNOSIS, HttpStatus.OK);
    }

    /**
     * Retrieves diagnosis details for a patient.
     * <p>
     * This endpoint accepts a {@link RequestDTO} identifying the patient and returns detailed information
     * about the patient's diagnosis.
     * </p>
     *
     * @param request The {@link RequestDTO} identifying the patient.
     * @return A {@link SuccessResponse} containing detailed diagnosis information.
     */
    @PostMapping("/diagnosis-details")
    public SuccessResponse<DiseaseDTO> getPatientDiagnosis(@RequestBody RequestDTO request) {
        return new SuccessResponse<>(SuccessCode.PATIENT_DIAGNOSIS, patientService.getPatientDiagnosis(request), HttpStatus.OK);
    }

    /**
     * Retrieves diagnosis details for a patient.
     * <p>
     * This endpoint accepts a {@link RequestDTO} identifying the patient and returns detailed information
     * about the patient's diagnosis.
     * </p>
     *
     * @param request The {@link RequestDTO} identifying the patient.
     * @return A {@link SuccessResponse} containing detailed diagnosis information.
     */
    @PostMapping("/get-diagnosis-details")
    public SuccessResponse<ConfirmDiagnosisDTO> getPatientDiagnosisDetails(@RequestBody RequestDTO request) {
        return new SuccessResponse<>(SuccessCode.PATIENT_DIAGNOSIS, patientService.getPatientDiagnosisDetails(request), HttpStatus.OK);
    }

    /**
     * Retrieves pregnancy information for patients by villages.
     * <p>
     * This endpoint is responsible for fetching pregnancy information for patients based on the villages they reside in.
     * It accepts a {@link RequestDTO} which contains criteria such as village names or IDs, and returns a list of
     * {@link PregnancyInfo} objects that match the criteria. This can be useful for health monitoring and planning
     * purposes in rural healthcare settings.
     * </p>
     *
     * @param request The {@link RequestDTO} containing the search criteria, typically village identifiers.
     * @return A list of {@link PregnancyInfo} objects containing pregnancy details of patients from specified villages.
     */
    @PostMapping("/pregnancy/info")
    public List<PregnancyInfo> getPregnancyInfoByVillages(@RequestBody RequestDTO request) {
        return patientService.getPregnancyInfoByVillages(request);
    }

    /**
     * V2 variant of {@link #getPregnancyInfoByVillages}, used only by
     * offline-service's {@code /offline-sync/pregnancy-info} endpoint.
     * {@link #getPregnancyInfoByVillages} (and {@code /fetch-synced-data}, which calls it) is
     * unaffected.
     *
     * @param request The {@link RequestDTO} containing the search criteria, typically village identifiers.
     * @return A list of {@link PregnancyInfo} objects containing pregnancy details of patients from specified villages.
     */
    @PostMapping("/pregnancy/info/v2")
    public List<PregnancyInfo> getPregnancyInfoByVillagesV2(@RequestBody RequestDTO request) {
        return patientService.getPregnancyInfoByVillagesV2(request);
    }

    /**
     * Gets member assessment history for all members in the given villages.
     *
     * @param request request with villageIds, optional skip, limit, lastSyncTime, currentSyncTime
     * @return flat list of assessment history items tagged with householdMemberId
     */
    @PostMapping("/member-assessment-history")
    public List<AssessmentHistoryItemDTO> getMemberAssessmentHistory(@RequestBody RequestDTO request) {
        return patientService.getMemberAssessmentHistory(request);
    }

    /**
     * Fetches member profile, follow-ups, pregnancy info, and assessment history for one household member.
     *
     * @param request request with memberId (RelatedPerson FHIR id)
     * @return aggregated member details
     */
    @PostMapping("/member-details")
    public MemberDetailsResponseDTO getMemberDetails(@RequestBody RequestDTO request) {
        return patientService.getMemberDetails(request);
    }

    /**
     * Retrieves the latest pregnancy details for a patient based on the provided request.
     *
     * @param request the request object containing required data to fetch pregnancy details
     * @return a PregnancyDetailsDTO object containing the latest pregnancy details
     */
    @PostMapping("/pregnancy-details")
    public SuccessResponse<PregnancyDetailsDTO> getLatestPregnancyDetails(@RequestBody RequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_PREGNANCY,
                patientService.getLatestPregnancyDetails(request), HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to update pregnancy ANC risk status to the patient.
     * </p>
     *
     * @param pregnancyDetailsDTO - {@link PregnancyDetailsDTO}
     * @return Boolean - boolean
     */
    @PutMapping("/pregnancy-anc-risk/update")
    public SuccessResponse<Boolean> updatePregnancyANCRisk(@RequestBody PregnancyDetailsDTO pregnancyDetailsDTO) {
        pregnancyDetailsDTO.setIsPregnant(Boolean.TRUE);
        return new SuccessResponse<>(SuccessCode.PREGNANCY_ANC_RISK_UPDATE,
                patientService.updatePregnancyANCRisk(pregnancyDetailsDTO), HttpStatus.OK);
    }

    /**
     * Used to delete the patient
     * @param request
     * @return
     */
    @PostMapping("/delete")
    public SuccessResponse<String> deletePatientByPatientId(@RequestBody RequestDTO request) {
        patientService.deletePatientByPatientId(request);
        return new SuccessResponse<>(SuccessCode.DELETE_SUCCESS, HttpStatus.OK);
    }

    /**
     * <p>
     * This function is to update referred site in patient.
     * </p>
     *
     * @param requestDTO {@link ScreeningLogRequestDTO} It contains the  necessary information to
     *                                                   update referred site.
     */
    @PostMapping("/referred-site-update")
    @TenantValidation
    public SuccessResponse<String> updateReferredSite(@RequestBody ScreeningLogRequestDTO requestDTO) {
        patientService.updateReferredSite(requestDTO);
        return new SuccessResponse<>(SuccessCode.REFERRED_SITE_UPDATE, HttpStatus.OK);
    }

    /**
     * <p>
     * Retrieves the calculated growth standards data for a patient based on the provided WgsDataDTO.
     * </p>
     *
     * @param wgsDataDTO - Contains the input params to get WGS data.
     * @return - Returns a SuccessResponse containing a map of calculated WGS data for the patient
     */
    @PostMapping("/calculate-wgs")
    public SuccessResponse<Map<String, Object>> getPatientWgsData(@RequestBody WgsDataDTO wgsDataDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_PATIENT_WGS_DATA,
                patientService.getPatientWgsData(wgsDataDTO), HttpStatus.OK);
    }

    /**
     * Get patient details by village ids
     *
     * @param request - RequestDTO Entity
     * @return List of PatientDetailsDTO entity contains patient details
     */
    @PostMapping("/offline/list")
    public List<PatientDetailsDTO> listPatientDetails(@RequestBody RequestDTO request) {
        return patientService.getPatientDetailsByVillageIds(request);
    }

    /**
     * update patient as deceased and close followup and referral tickets.
     *
     * @param householdMemberDTO - RequestDTO Entity
     */
    @PostMapping("/update-deceased")
    public void updatePatientDeceased(@RequestBody HouseholdMemberDTO householdMemberDTO) {
        patientService.updatePatientDeceased(householdMemberDTO);
    }

    /**
     * <p>
     *     Method used to get the treatment details of patient.
     * </p>
     *
     * @param request - Request params to fetch data.
     * @return        - Returns List of treatment details.
     */
    @PostMapping("/treatment-details")
    public List<TreatmentDetailsDTO> getTreatmentDetails(@RequestBody RequestDTO request) {
        return patientService.getTreatmentDetails(request);
    }

    /**
     * <p>
     *     Method used to get patient by id.
     * </p>
     *
     * @param request - Request params to fetch data.
     * @return PatientDTO contains patient related data.
     */
    @PostMapping("/get-by-id")
    public SuccessResponse<PatientDTO> getPatientById(@RequestBody RequestDTO request) {
        return new SuccessResponse<>(SuccessCode.CREATE_PATIENT_DETAILS, patientService.getPatientById(request), HttpStatus.OK);
    }

    /**
     * Retrieves referral tickets for a patient by their ID.
     * <p>
     * This endpoint accepts a {@link RequestDTO} containing the patient ID and returns a list of referral
     * tickets associated with the patient.
     * </p>
     *
     * @param requestDTO The {@link RequestDTO} containing the patient ID.
     * @return A {@link SuccessResponse} containing a list of referral tickets.
     */
    @PostMapping("/referral-tickets")
    public SuccessResponse<ReferralTicketDTO> getReferralTicket(@RequestBody RequestDTO requestDTO) {
        List<ReferralTicketDTO> referralTicketDTOS = patientService.getReferralTickets(requestDTO);
        return new SuccessResponse<>(SuccessCode.GOT_PATIENT_TICKETS, !referralTicketDTOS.isEmpty() ?
                referralTicketDTOS.getFirst() : null, HttpStatus.OK);
    }

    /**
     * Create pregnancy details to the patient.
     *
     * @param pregnancyDetailsDTO {@link PregnancyDetailsDTO} containing pregnancy details.
     * @return PatientPregnancyDetails Entity.
     */
    @PostMapping("/pregnancy/create")
    public SuccessResponse<PregnancyDetailsDTO> createPregnancyDetails(
            @RequestBody PregnancyDetailsDTO pregnancyDetailsDTO) {
        Logger.logInfo("In Patient controller, creating a patient's pregnancy details");
        return new SuccessResponse<>(SuccessCode.PATIENT_PREGNANCY_SAVE,
                patientService.createPregnancyDetails(pregnancyDetailsDTO), HttpStatus.CREATED);
    }

    /**
     * Gets Pregnancy details of a patient.
     *
     * @param requestData Request data with patientTrackId
     * @return PregnancyDetailsDTO object.
     */
    @PostMapping("/pregnancy/details")
    public SuccessResponse<PregnancyDetailsDTO> getPregnancyDetails(@RequestBody RequestDTO requestData) {
        Logger.logInfo("In Patient controller, getting a patient's pregnancy details");
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_PREGNANCY, patientService.getPregnancyDetails(requestData),
                HttpStatus.CREATED);
    }
}

