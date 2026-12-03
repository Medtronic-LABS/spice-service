package com.mdtlabs.coreplatform.spiceservice.patient.service;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.RequestBody;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentHistoryItemDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MemberDetailsResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpListDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TreatmentDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WgsDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralTicketDTO;

/**
 * <p>
 * This class is a service class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
public interface PatientService {

    /**
     * To get patient details
     *
     * @param patientRequestDTO A PatientDTO objects.
     * @return The method is returning a PatientRequestDTO object.
     */
    Map<String, Object> searchPatient(PatientRequestDTO patientRequestDTO);

    /**
     * To get patient details
     *
     * @param patientDTO A PatientDTO objects.
     * @return The method is returning a PatientDTO object.
     */
    PatientDetailsDTO getPatientDetails(PatientDTO patientDTO);

    /**
     * To get patient list
     *
     * @param patientRequestDTO A PatientDTO objects.
     * @return The method is returning a PatientRequestDTO object.
     */
    Map<String, Object> getPatientList(PatientRequestDTO patientRequestDTO);

    /**
     * Get Patient status by PatientId
     *
     * @param requestDTO patient Id
     * @return Status
     */
    Map<String, Object> getPatientStatus(RequestDTO requestDTO);

    /**
     * Update Patient Status by PatientId
     *
     * @param requestDTO patient id and Details
     * @return FHIR response object
     */
    Boolean updateStatusOfServiceRequest(RequestDTO requestDTO);


    /**
     * Create Patient Referral Ticket by PatientId
     *
     * @param referralTicketDTO patient Id
     * @return List of Tickets
     */
    ReferralDetailsDTO createReferralTicket(ReferralDetailsDTO referralTicketDTO);


    /**
     * Creates a Patient resource in a FHIR Bundle by using patient id.
     *
     * @param request The RequestDTO object containing the Patient data.
     * @return The ID of the created Patient resource.
     */
    String createPatientByPatientId(RequestDTO request);

    /**
     * Update a Patient resource in a FHIR Bundle by using patient id.
     *
     * @param enrollmentRequestDto The RequestDTO object containing the Patient data.
     * @return EnrollmentResponse object.
     */
    EnrollmentResponseDTO updatePatient(EnrollmentRequestDTO enrollmentRequestDto);

    /**
     * Creates patient diagnosis.
     *
     * @param diagnosis
     */
    void createDiagnosis(DiagnosisDTO diagnosis);

    /**
     * Gets a patient diagnosis.
     *
     * @param request
     * @return
     */
    List<DiseaseDTO> getPatientDiagnosis(RequestDTO request);

    /**
     * Retrieves diagnosis details for a patient.
     * <p>
     * This method accepts a {@link RequestDTO} identifying the patient and returns detailed information
     * about the patient's diagnosis.
     * </p>
     *
     * @param request The {@link RequestDTO} identifying the patient.
     * @return A {@link ConfirmDiagnosisDTO} containing detailed diagnosis information.
     */
    ConfirmDiagnosisDTO getPatientDiagnosisDetails(RequestDTO request);

    /**
     * Get patient pregnancy information by villages
     *
     * @param request - RequestDTO Entity
     * @return PregnancyInfo list
     */
    public List<PregnancyInfo> getPregnancyInfoByVillages(RequestDTO request);

    /**
     * V2 variant of {@link #getPregnancyInfoByVillages}, used only by the
     * offline-sync {@code /offline-sync/pregnancy-info} endpoint. {@link #getPregnancyInfoByVillages}
     * is unaffected and still backs {@code /fetch-synced-data}.
     *
     * @param request - RequestDTO Entity
     * @return PregnancyInfo list
     */
    public List<PregnancyInfo> getPregnancyInfoByVillagesV2(RequestDTO request);

    /**
     * Gets member assessment history for all members in the given villages.
     *
     * @param request request with villageIds, optional skip, limit, lastSyncTime, currentSyncTime
     * @return flat list of assessment history items tagged with householdMemberId
     */
    List<AssessmentHistoryItemDTO> getMemberAssessmentHistory(RequestDTO request);

    /**
     * Fetches member profile, follow-ups, pregnancy info, and assessment history for one household member.
     *
     * @param request request with memberId (RelatedPerson FHIR id)
     * @return aggregated member details
     */
    MemberDetailsResponseDTO getMemberDetails(RequestDTO request);

    /**
     * Retrieves the latest pregnancy details of a patient.
     *
     * @param request The {@link RequestDTO} object containing information needed to identify the patient.
     * @return A {@link PregnancyDetailsDTO} containing the most recent pregnancy details of the patient.
     */
    PregnancyDetailsDTO getLatestPregnancyDetails(@RequestBody RequestDTO request);

    /**
     * Get patient details by national id
     *
     * @param requestDTO - PatientDetailsRequestDTO Entity
     * @return Map of search patient details
     */
    Map<String, Object> searchPatients(PatientRequestDTO requestDTO);

    /**
     * Get patient details using patient id
     *
     * @param patientDTO - PatientDTO Entity
     * @return PatientDetailsDTO entity contains searched patient details
     */
    PatientDetailsDTO searchPatientDetails(PatientDTO patientDTO);

    /**
     * Delete the patient based on patient fhir id.
     *
     * @param request The RequestDTO object containing the Patient id and provenance data.
     * @return The ID of the created Patient resource.
     */
    void deletePatientByPatientId(RequestDTO request);

    /**
     * Update the pregnancy anc risk
     *
     * @param pregnancyDetailsDTO {@link PregnancyDetailsDTO} updating pregnancy anc details
     * @return true, if the pregnancy anc risk is updated otherwise returns false.
     */
    Boolean updatePregnancyANCRisk(PregnancyDetailsDTO pregnancyDetailsDTO);

    /**
     * <p>
     * This function is to update referred site in patient.
     * </p>
     *
     * @param requestDTO {@link ScreeningLogRequestDTO} It contains the  necessary information to
     *                                                   update referred site.
     */
    void updateReferredSite(ScreeningLogRequestDTO requestDTO);

    /**
     * <p>
     * Retrieves the calculated growth standards data for a patient based on the provided WgsDataDTO.
     * </p>
     *
     * @param wgsDataDTO - Contains the input params to get WGS data.
     * @return - Returns a SuccessResponse containing a map of calculated WGS data for the patient
     */
    Map<String, Object> getPatientWgsData(WgsDataDTO wgsDataDTO);

    /**
     * Get patient details by village ids
     *
     * @param requestDTO - RequestDTO Entity
     * @return List of PatientDetailsDTO entity contains patient details
     */
    List<PatientDetailsDTO> getPatientDetailsByVillageIds(RequestDTO requestDTO);

    /**
     * update patient as deceased and close followup and referral tickets.
     *
     * @param householdMemberDTO - RequestDTO Entity
     */
    void updatePatientDeceased(HouseholdMemberDTO householdMemberDTO);

    /**
     * <p>
     *     Method used to get the treatment details of patient.
     * </p>
     *
     * @param request - Request params to fetch data.
     * @return        - Returns List of treatment details.
     */
    List<TreatmentDetailsDTO> getTreatmentDetails(RequestDTO request);

    /**
     * <p>
     *     Method used to get patient by id.
     * </p>
     *
     * @param request - Request params to fetch data.
     * @return PatientDTO contains patient related data.
     */
    PatientDTO getPatientById(RequestDTO request);

    /**
     * This method used to Create contact tracing follow ups for a patient .
     * 
     * @param summaryDTO GeneralMedicalReviewSummaryDTO Object
     */
    void createContactTracingFollowup(GeneralMedicalReviewSummaryDTO summaryDTO);

    /**
     * Create contact tracing follow up for child.
     * 
     * @param householdMemberDTO
     */
    void createContactTracingFollowUpForChild(HouseholdMemberDTO householdMemberDTO);

    /**
     * Validate QR code existence.
     *
     * @param qrCode QR code value
     * @return true if exists, otherwise false
     */
    Boolean validateQRCode(String qrCode);

    /**
     * Validate duplicate patient by bio data.
     *
     * @param bioData details used for duplicate check
     * @param memberId id of the member being registered, excluded from the check; null for a new member
     * @return {@link PatientDetailsDTO} if duplicate exists, otherwise null
     */
    PatientDetailsDTO validateDuplicateNudge(BioDataDTO bioData, String memberId);

    /**
     * Fetches nurse / HE follow-up list members from FHIR.
     * SCREENED / REFERRED use union ids (directly or resolved from upazilaIds);
     * tele-support types (OVERDUE, MISSED_VISIT, LTF) use siteId from upazila facilities
     * or the logged-in tenant facility.
     *
     * @param patientRequestDTO request containing followUpType, optional unionId / upazilaIds / siteId, skip, and limit
     * @return paginated household members mapped from RelatedPerson
     */
    ResponseListDTO<FollowUpListDTO> getFollowUpListByUnionIds(PatientRequestDTO patientRequestDTO);

    /**
     * Get Patient Referral Ticket by PatientId
     *
     * @param requestDTO patient Id
     * @return List of Tickets
     */
    List<ReferralTicketDTO> getReferralTickets(RequestDTO requestDTO);

    /**
     * Create pregnancy details to the patient.
     *
     * @param pregnancyDetailsDTO {@link PregnancyDetailsDTO} containing pregnancy details.
     * @return PatientPregnancyDetails Entity.
     */
    PregnancyDetailsDTO createPregnancyDetails(PregnancyDetailsDTO pregnancyDetailsDTO);

    /**
     * Gets Pregnancy details of a patient.
     *
     * @param requestData Request data with patientTrackId
     * @return PregnancyDetailsDTO object.
     */
    PregnancyDetailsDTO getPregnancyDetails(RequestDTO requestData);
}

