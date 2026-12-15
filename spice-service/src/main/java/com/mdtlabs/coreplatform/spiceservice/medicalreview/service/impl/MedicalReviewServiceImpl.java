package com.mdtlabs.coreplatform.spiceservice.medicalreview.service.impl;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Date;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.mdtlabs.coreplatform.commonservice.common.MessageValidator;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.bplog.service.BpLogService;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FamilyPlanningContraceptiveDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewTBDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TBSummaryDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BirthHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.IccmResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.LifestyleResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewPregnancyDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MotherNeonateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NCDMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NCDMedicalReviewHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientStatusDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.UnderFiveIccmDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.LabTestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.LabTestRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewCreateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewGlucoseLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewLabTestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewSymptomsLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SymptomDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.labtest.service.InvestigationService;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientService;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PncMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.service.MedicalReviewService;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.impl.RxBuddyServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NeonateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdMedicalReviewResponse;

/**
 * <p>
 * This class is a service class to perform operation on MedicalReviewService
 * operations.
 * </p>
 *
 * @author Nandhakumar created on Mar 28, 2024
 */
@Service
public class MedicalReviewServiceImpl implements MedicalReviewService {

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final FollowUpService followUpService;

    private final PatientStatusService patientStatusService;

    private final CallRegisterRepository callRegisterRepository;

    private final CustomizedModulesService customizedModulesService;

    private final StaticDataService staticDataService;

    private final RxBuddyServiceImpl rxBuddyService;

    private final PatientService patientService;

    private final AdminServiceApiInterface adminServiceApiInterface;

    private final BpLogService bpLogService;

    private final GlucoseLogService glucoseLogService;

    private final InvestigationService investigationService;

    private static final String LAB_TEST_KEY = "labTest";

    private static final String PRESCRIPTION_KEY = "prescription";

    public MedicalReviewServiceImpl(FhirServiceApiInterface fhirServiceApiInterface, FollowUpService followUpService,
                                    CallRegisterRepository callRegisterRepository, CustomizedModulesService customizedModulesService,
                                    StaticDataService staticDataService, RxBuddyServiceImpl rxBuddyService, PatientStatusService patientStatusService,
                                    PatientService patientService, AdminServiceApiInterface adminServiceApiInterface,
                                    BpLogService bpLogService, GlucoseLogService glucoseLogService,
                                    InvestigationService investigationService) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.followUpService = followUpService;
        this.callRegisterRepository = callRegisterRepository;
        this.customizedModulesService = customizedModulesService;
        this.staticDataService = staticDataService;
        this.rxBuddyService = rxBuddyService;
        this.patientStatusService = patientStatusService;
        this.patientService = patientService;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.bpLogService = bpLogService;
        this.glucoseLogService = glucoseLogService;
        this.investigationService = investigationService;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createGeneralMedicalReview(GeneralMedicalReviewDTO generalMedicalReviewDTO) {
        checkAndCloseRmnchDetails(generalMedicalReviewDTO.getEncounter().getMemberId());
        return fhirServiceApiInterface.createIccmGeneralMedialReview(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                generalMedicalReviewDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createTBMedicalReview(MedicalReviewTBDTO medicalReviewTBDTO) {
        checkAndCloseRmnchDetails(medicalReviewTBDTO.getEncounter().getMemberId());
        return fhirServiceApiInterface.createTBMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                medicalReviewTBDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public GeneralMedicalReviewSummaryDetailsDTO getGeneralMedicalReviewDetails(RequestDTO requestDTO) {
        GeneralMedicalReviewSummaryDetailsDTO generalMedicalReviewSummaryDetailsDTO = fhirServiceApiInterface.getIccmGeneralMedialReview(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
        if (Objects.nonNull(generalMedicalReviewSummaryDetailsDTO)) {
            getMedicationName(generalMedicalReviewSummaryDetailsDTO.getPrescriptions());
        }
        return generalMedicalReviewSummaryDetailsDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public GeneralMedicalReviewSummaryDTO saveSummaryDetails(GeneralMedicalReviewSummaryDTO summaryDTO) {
        if (Constants.RECOVERED.equals(summaryDTO.getPatientStatus()) && Constants.ICCM.equals(summaryDTO.getCategory())) {
            closeFollowUps(summaryDTO.getMemberId(),
                    List.of(Constants.CHILDHOOD_VISIT),
                    List.of(AppointmentType.HH_VISIT), null);
        }
        PatientDTO patientDTO = patientService.getPatientById(new RequestDTO(summaryDTO.getPatientReference()));
        summaryDTO.setPreviousTbStatus(patientDTO.getTbConfirmationStatus());
        GeneralMedicalReviewSummaryDTO medicalReviewSummary = fhirServiceApiInterface.createMedicalReviewSummary(
                CommonUtil.getAuthToken(),
                CommonUtil.getClient(),
                summaryDTO);
        if (summaryDTO.getPatientStatus().equals(Constants.DIED)) {
            handlePatientDeath(summaryDTO);
        } else {
            createMedicalReviewFollowUp(summaryDTO);
        }
        if (Constants.NO.equals(patientDTO.getTbConfirmationStatus()) && Constants.YES.equals(medicalReviewSummary.getTbConfirmationStatus())) {
            rxBuddyService.createFollowUp(summaryDTO);
            patientService.createContactTracingFollowup(summaryDTO);
        }
        if (Constants.NA.equals(medicalReviewSummary.getContactTracingStatus())) {
            closeFollowUps(medicalReviewSummary.getMemberId(), List.of(Constants.CONTACT_TRACING), List.of(AppointmentType.HH_VISIT), null);
        }
        return medicalReviewSummary;
    }


    /**
     * {@inheritDoc}
     */
    public Map<String, String> createMedicalReview(MedicalReviewPregnancyDTO medicalReviewDTO) {
        if (medicalReviewDTO.getEncounter().getVisitNumber() == Constants.ONE) {
            PregnancyInfo pregnancyInfo = getPatientVitals(medicalReviewDTO.getEncounter().getMemberId());
            if (Objects.nonNull(pregnancyInfo.getPncVisitNo())
                    || Objects.nonNull(pregnancyInfo.getPncMotherMedicalReviewVisitNo())) {
                closeFollowUps(medicalReviewDTO.getEncounter().getMemberId(), List.of(Constants.RMNCH),
                        List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null);
                patientStatusService.closePatientStatus(medicalReviewDTO.getEncounter().getMemberId(), null,
                        List.of(Constants.RMNCH), List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
            }
        }
        return fhirServiceApiInterface.createMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                medicalReviewDTO);
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, String> createLabourMotherAndNeonate(MotherNeonateDTO requestDTO) {
        closeFollowUps(requestDTO.getMotherDTO().getEncounter().getMemberId(), List.of(Constants.RMNCH),
                List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null);
        patientStatusService.closePatientStatus(requestDTO.getMotherDTO().getEncounter().getMemberId(), null,
                List.of(Constants.RMNCH), List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        Map<String, String> response = fhirServiceApiInterface.createLabourMotherAndNeonateMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
        if (Objects.nonNull(requestDTO.getMotherDTO().getLabourDTO())
                && (Objects.nonNull(requestDTO.getMotherDTO().getLabourDTO().getDateAndTimeOfDelivery()))){
            requestDTO.getMotherDTO().getEncounter().setId(response.get(Constants.MOTHER_ID));
            createFamilyPlanningFollowup(requestDTO.getMotherDTO().getEncounter());
        }
        if (Objects.nonNull(response.get(Constants.KEY_CHILD_HAS_CONTACT_TRACING)) && Constants.BOOLEAN_TRUE.toString().equals(response.get(Constants.KEY_CHILD_HAS_CONTACT_TRACING))) {
            HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
            householdMemberDTO.setHasTbContactTracing(Objects.nonNull(response.get(Constants.KEY_CHILD_HAS_CONTACT_TRACING)) && Boolean.parseBoolean(response.get(Constants.KEY_CHILD_HAS_CONTACT_TRACING)));
            householdMemberDTO.setPatientId(response.get(Constants.KEY_CHILD_PATIENT_ID));
            householdMemberDTO.setHouseholdId(requestDTO.getMotherDTO().getEncounter().getHouseholdId());
            householdMemberDTO.setVillageId(requestDTO.getMotherDTO().getEncounter().getVillageId());
            householdMemberDTO.setId(response.get(Constants.KEY_CHILD_MEMBER_ID));
            householdMemberDTO.setProvenance(requestDTO.getNeonateDTO().getEncounter().getProvenance());
            patientService.createContactTracingFollowUpForChild(householdMemberDTO);
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createICCMUnder2months(UnderFiveIccmDTO iccmdto) {
        checkAndCloseRmnchDetails(iccmdto.getEncounter().getMemberId());
        return fhirServiceApiInterface.createICCMUnder2months(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                iccmdto);
    }

    /**
     * {@inheritDoc}
     */
    public ObservationDTO createWeight(ObservationDTO observationDto) {
        return fhirServiceApiInterface.createWeight(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                observationDto);
    }

    /**
     * {@inheritDoc}
     */
    public ObservationDTO createHeight(ObservationDTO observationDto) {
        return fhirServiceApiInterface.createHeight(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                observationDto);
    }

    /**
     * {@inheritDoc}
     */
    public ObservationDTO createPatientType(ObservationDTO observationDto) {
        return fhirServiceApiInterface.createPatientType(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                observationDto);
    }

    /**
     * {@inheritDoc}
     */
    public ObservationDTO createBMI(ObservationDTO observationDto) {
        return fhirServiceApiInterface.createBMI(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                observationDto);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MedicalReviewHistoryDTO getHistory(MedicalReviewRequestDTO requestDTO) {
        return fhirServiceApiInterface.getMedicalReviewHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * Get Birth-History Details
     *
     * @param requestDTO the requestDTO
     * @return BirthHistoryDTO Details
     */
    @Override
    public BirthHistoryDTO getBirthHistory(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getBirthHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    public ObservationDTO createBp(ObservationDTO observationDto) {
        return fhirServiceApiInterface.createBp(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                observationDto);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IccmResponseDTO getIccmUnder2MSummary(MedicalReviewRequestDTO requestDTO) {
        IccmResponseDTO iccmResponseDTO = fhirServiceApiInterface.getIccmUnder2MSummary(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
        if (Objects.nonNull(iccmResponseDTO)) {
            getMedicationName(iccmResponseDTO.getPrescriptions());
        }
        return iccmResponseDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createICCMUnder5Years(UnderFiveIccmDTO iccmdto) {
        checkAndCloseRmnchDetails(iccmdto.getEncounter().getMemberId());
        return fhirServiceApiInterface.createICCMUnder5Years(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                iccmdto);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> savePncMedicalReview(PncMedicalReviewDTO pncMedicalReviewDTO) {
        if (Boolean.FALSE.equals(pncMedicalReviewDTO.getPncMother().getIsMotherAlive())) {
            closeFollowUps(pncMedicalReviewDTO.getPncMother().getEncounter().getMemberId(), List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                    List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null);
            patientStatusService.closePatientStatus(pncMedicalReviewDTO.getPncMother().getEncounter().getMemberId(), null,
                    List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT), List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        } else if (pncMedicalReviewDTO.getPncMother().getEncounter().getVisitNumber() == Constants.ONE) {
            PregnancyInfo pregnancyInfo = getPatientVitals(pncMedicalReviewDTO.getPncMother().getEncounter().getMemberId());
            if (Objects.nonNull(pregnancyInfo.getAncVisitNo())
                    || Objects.nonNull(pregnancyInfo.getAncMedicalReviewVisitNo())) {
                closeFollowUps(pncMedicalReviewDTO.getPncMother().getEncounter().getMemberId(), List.of(Constants.RMNCH),
                        List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null);
                patientStatusService.closePatientStatus(pncMedicalReviewDTO.getPncMother().getEncounter().getMemberId(), null,
                        List.of(Constants.RMNCH), List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
            }
        }
        HouseholdMemberDTO householdMemberDTO = pncMedicalReviewDTO.getChild();
        if (Objects.nonNull(householdMemberDTO)) {
            String householdId = pncMedicalReviewDTO.getPncMother().getEncounter().getHouseholdId();
            if (Objects.nonNull(householdId)) {
                householdMemberDTO.setHouseholdId(householdId);
            }
            householdMemberDTO.setMotherMemberId(pncMedicalReviewDTO.getPncMother().getEncounter().getMemberId());
            householdMemberDTO = fhirServiceApiInterface.createChild(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdMemberDTO);
            if (Objects.nonNull(pncMedicalReviewDTO.getPncChild())) {
                pncMedicalReviewDTO.getPncChild().getEncounter().setPatientId(householdMemberDTO.getPatientId());
                pncMedicalReviewDTO.getPncChild().getEncounter().setMemberId(householdMemberDTO.getId());
            }
            pncMedicalReviewDTO.getPncMother().getLabourDTO().setNeonatePatientId(householdMemberDTO.getPatientId());

        }
        if (Objects.nonNull(pncMedicalReviewDTO.getPncChild()) && Boolean.FALSE.equals(pncMedicalReviewDTO.getPncChild().getIsChildAlive())) {
            HouseholdMemberDTO householdMember = getHouseholdMemberByPatientId(pncMedicalReviewDTO.getPncChild().getEncounter().getPatientId());
            closeFollowUps(householdMember.getId(), List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                    List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null);
            patientStatusService.closePatientStatus(householdMember.getId(), null,
                    List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT), List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        }
        Map<String, String> response = fhirServiceApiInterface.createPncMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(), pncMedicalReviewDTO);
        if (Objects.nonNull(pncMedicalReviewDTO.getPncMother().getLabourDTO())
                && Objects.nonNull(pncMedicalReviewDTO.getPncMother().getLabourDTO().getDateAndTimeOfDelivery())
                && pncMedicalReviewDTO.getPncMother().getEncounter().getVisitNumber() == Constants.ONE) {
            pncMedicalReviewDTO.getPncMother().getEncounter().setId(response.get(Constants.ENCOUNTER_ID));
            createFamilyPlanningFollowup(pncMedicalReviewDTO.getPncMother().getEncounter());
        }
        if (!Objects.isNull(householdMemberDTO)) {
            patientService.createContactTracingFollowUpForChild(householdMemberDTO);
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IccmResponseDTO getIccmUnder5YSummary(MedicalReviewRequestDTO requestDTO) {
        return fhirServiceApiInterface.getIccmUnder5YSummary(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MedicalReviewPregnancySummaryDetailsDTO getPregnancyMedicalReviewDetails(RequestDTO requestDTO) {
        MedicalReviewPregnancySummaryDetailsDTO summaryDetailsDTO = fhirServiceApiInterface.getPregnancyMedicalReviewDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
        if (Objects.nonNull(summaryDetailsDTO)) {
            getMedicationName(summaryDetailsDTO.getPrescriptions());
        }
        return summaryDetailsDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public TBSummaryDetailsDTO getTBMedicalReviewDetails(RequestDTO requestDTO) {
        TBSummaryDetailsDTO summaryDetailsDTO = fhirServiceApiInterface.getTBMedicalReviewDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
        if (Objects.nonNull(summaryDetailsDTO)) {
            getMedicationName(summaryDetailsDTO.getPrescriptions());
        }
        return summaryDetailsDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PncMedicalReviewDTO getPNCMedicalReviewDetails(RequestDTO requestDTO) {
        PncMedicalReviewDTO summaryDetailsDTO = fhirServiceApiInterface.getPncDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
        if (Objects.nonNull(summaryDetailsDTO) && Objects.nonNull(summaryDetailsDTO.getPncMother())) {
            getMedicationName(summaryDetailsDTO.getPncMother().getPrescriptions());
        }
        return summaryDetailsDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Double> getPatientWeight(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getWeight(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Double> getPatientHeight(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getHeight(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> getPatientType(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getPatientType(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Double> getPatientBMI(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getBMI(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ObservationDTO> getPatientBMIHistory(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getBMIHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Double> getPatientBp(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getBp(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * Creates a new follow-up action based on the delivery date.
     *
     * @param encounterDetails encounter detail of the member
     */
    private void createFamilyPlanningFollowup(EncounterDetailsDTO encounterDetails) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setPatientId(encounterDetails.getPatientId());
        followUpDTO.setEncounterType(Constants.FAMILY_PLANNING);
        followUpDTO.setEncounterName(Constants.FAMILY_PLANNING);
        followUpDTO.setPatientStatus(Constants.REFERRED);
        followUpDTO.setHouseholdId(encounterDetails.getHouseholdId());
        followUpDTO.setMemberId(encounterDetails.getMemberId());
        followUpDTO.setEncounterId(encounterDetails.getId());
        followUpDTO.setEncounterDate(encounterDetails.getProvenance().getModifiedDate());
        followUpDTO.setReferredSiteId(encounterDetails.getProvenance().getOrganizationId());
        followUpDTO.setType(AppointmentType.REFERRED);
        followUpDTO.setReason(Constants.FAMILY_PLANNING_CONSULT);
        followUpDTO.setVillageId(encounterDetails.getVillageId());
        followUpDTO.setFirstInteractionMode(InteractionMode.MEDICAL_REVIEW);
        followUpDTO.setProvenance(encounterDetails.getProvenance());
        followUpService.createFollowUp(followUpDTO);
    }

    /**
     * Creates or updates follow-up and patient status records based on the category
     * and next visit date of the medical review summary.
     *
     * @param summaryDTO The DTO containing general medical review information.
     */
    private void createMedicalReviewFollowUp(GeneralMedicalReviewSummaryDTO summaryDTO) {
        boolean hasNextVisitDate = Objects.nonNull(summaryDTO.getNextVisitDate());

        switch (summaryDTO.getCategory()) {
            case Constants.ICCM -> handleIccmReferralFollowUp(summaryDTO, hasNextVisitDate);
            case Constants.RMNCH -> handleRmnchReferralFollowUp(summaryDTO, hasNextVisitDate);
            case Constants.TB -> handleTbReferralFollowUp(summaryDTO, hasNextVisitDate);
            case Constants.FAMILY_PLANNING -> handleFamilyPlanningReferralFollowUp(summaryDTO);
            case Constants.HIV -> handleHivReferralFollowUp(summaryDTO, hasNextVisitDate);
            default -> {
                // No specific follow-up handling needed for other medical review categories
            }
        }
    }

    /**
     * Closes all follow-ups for died member.
     *
     * @param summaryDTO The assessment DTO containing patient and encounter information.
     */
    private void handlePatientDeath(GeneralMedicalReviewSummaryDTO summaryDTO) {
        closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.ICCM, Constants.RMNCH, Constants.CHILDHOOD_VISIT,
                        Constants.FAMILY_PLANNING, Constants.CBS, Constants.TB, Constants.NCD),
                List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null);
        patientStatusService.closePatientStatus(summaryDTO.getMemberId(),
                summaryDTO.getProvenance().getSpiceUserId(), List.of(Constants.ICCM, Constants.RMNCH,
                        Constants.CHILDHOOD_VISIT, Constants.TB, Constants.FAMILY_PLANNING, Constants.NCD),
                List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
    }

    /**
     * Handles ICCM-specific follow-up closure and creation based on next visit date.
     *
     * @param summaryDTO       The DTO containing general medical review information.
     * @param hasNextVisitDate Whether a next visit date is specified.
     */
    private void handleIccmReferralFollowUp(GeneralMedicalReviewSummaryDTO summaryDTO, boolean hasNextVisitDate) {
        closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                List.of(AppointmentType.REFERRED), null);
        patientStatusService.closePatientStatus(summaryDTO.getMemberId(), null,
                List.of(Constants.ICCM, Constants.RMNCH, Constants.CHILDHOOD_VISIT),
                List.of(Constants.REFERRED), null, null);

        if (hasNextVisitDate) {
            summaryDTO.setType(AppointmentType.MEDICAL_REVIEW);
            createFollowUp(summaryDTO);
            patientStatusService.savePatientStatus(summaryDTO);
        } else {
            closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.ICCM, Constants.CHILDHOOD_VISIT),
                    List.of(AppointmentType.MEDICAL_REVIEW), null);
            patientStatusService.closePatientStatus(summaryDTO.getMemberId(), null,
                    List.of(Constants.ICCM, Constants.CHILDHOOD_VISIT),
                    List.of(Constants.ON_TREATMENT), null, null);
        }
    }

    /**
     * Handles RMNCH-specific follow-up management based on recovery status
     * and next visit date.
     *
     * @param summaryDTO       The DTO containing general medical review information.
     * @param hasNextVisitDate Whether a next visit date is specified.
     */
    private void handleRmnchReferralFollowUp(GeneralMedicalReviewSummaryDTO summaryDTO, boolean hasNextVisitDate) {
        closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                List.of(AppointmentType.REFERRED), null);
        patientStatusService.closePatientStatus(summaryDTO.getMemberId(), null,
                List.of(Constants.ICCM, Constants.RMNCH, Constants.CHILDHOOD_VISIT),
                List.of(Constants.REFERRED), null, null);

        if (hasNextVisitDate) {
            closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.RMNCH),
                    List.of(AppointmentType.MEDICAL_REVIEW), null);
            boolean labourDelivery = Constants.PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW.equals(summaryDTO.getEncounterType());
            summaryDTO.setType(AppointmentType.MEDICAL_REVIEW);
            summaryDTO.setReason(labourDelivery ? Constants.PNC_VISIT : null);
            createFollowUp(summaryDTO);
            patientStatusService.savePatientStatus(summaryDTO);
        }

        if (Constants.RECOVERED.equals(summaryDTO.getPatientStatus())) {
            closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                    List.of(AppointmentType.MEDICAL_REVIEW), null);
            patientStatusService.closePatientStatus(summaryDTO.getMemberId(), null,
                    List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                    List.of(Constants.ON_TREATMENT), null, null);
        }
    }

    /**
     * Handles TB-specific logic for follow-up and patient status updates
     * depending on whether a next visit date exists.
     *
     * @param summaryDTO       The DTO containing general medical review information.
     * @param hasNextVisitDate Whether a next visit date is specified.
     */
    private void handleTbReferralFollowUp(GeneralMedicalReviewSummaryDTO summaryDTO, boolean hasNextVisitDate) {
        closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.TB), List.of(AppointmentType.REFERRED), null);
        patientStatusService.closePatientStatus(summaryDTO.getMemberId(), null,
                List.of(Constants.TB), List.of(Constants.REFERRED), null, null);

        if (hasNextVisitDate) {
            closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.TB), List.of(AppointmentType.MEDICAL_REVIEW), null);
            patientStatusService.closePatientStatus(summaryDTO.getMemberId(), null,
                    List.of(Constants.TB), List.of(Constants.ON_TREATMENT), null, null);
            summaryDTO.setType(AppointmentType.MEDICAL_REVIEW);
            createFollowUp(summaryDTO);
            patientStatusService.savePatientStatus(summaryDTO);
        } else {
            closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.TB, Constants.RX_BUDDY),
                    List.of(AppointmentType.MEDICAL_REVIEW, AppointmentType.HH_VISIT, AppointmentType.REFERRED), null);
            patientStatusService.closePatientStatus(summaryDTO.getMemberId(), null,
                    List.of(Constants.TB), List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
            rxBuddyService.closeRxBuddy(summaryDTO.getMemberId());
        }
    }

    /**
     * Handles follow-up and status closure for Family Planning review category.
     *
     * @param summaryDTO The DTO containing general medical review information.
     */
    private void handleFamilyPlanningReferralFollowUp(GeneralMedicalReviewSummaryDTO summaryDTO) {
        closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.FAMILY_PLANNING),
                List.of(AppointmentType.REFERRED), null);
        patientStatusService.closePatientStatus(summaryDTO.getMemberId(), null,
                List.of(Constants.FAMILY_PLANNING), List.of(Constants.REFERRED), null, null);
    }

    /**
     * Create followup
     *
     * @param summaryDTO - summary object
     */
    private void createFollowUp(GeneralMedicalReviewSummaryDTO summaryDTO) {
        FollowUpDTO followUpDTO = constructMedicalReviewFollowUpDetails(summaryDTO, summaryDTO.getType(), summaryDTO.getReason());
        followUpService.createFollowUp(followUpDTO);
    }

    /**
     * Close followups
     *
     * @param memberId            - member Id
     * @param referralTicketTypes - referral ticket types
     * @param appointmentTypes    - appointment types
     * @param encounterName       - encounter name
     */
    private void closeFollowUps(String memberId, List<String> referralTicketTypes, List<AppointmentType> appointmentTypes, String encounterName) {
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                memberId, referralTicketTypes, appointmentTypes, Boolean.FALSE);
        if (Objects.nonNull(encounterName)) {
            callRegisters = callRegisters.stream().filter(callRegister -> encounterName.equals(callRegister.getEncounterName())).toList();
        }
        callRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setLastInteractionMode(InteractionMode.MEDICAL_REVIEW);
        });
        callRegisterRepository.saveAll(callRegisters);
    }

    /**
     * Handles HIV-specific follow-up and status updates.
     *
     * @param summaryDTO       The DTO containing general medical review information.
     * @param hasNextVisitDate Whether a next visit date is specified.
     */
    private void handleHivReferralFollowUp(GeneralMedicalReviewSummaryDTO summaryDTO, boolean hasNextVisitDate) {
        summaryDTO.setType(AppointmentType.MEDICAL_REVIEW);
        summaryDTO.setReason(Constants.HIV);
        patientStatusService.savePatientStatus(summaryDTO);
        if (!Objects.isNull(summaryDTO.getEncounterType()) && summaryDTO.getEncounterType().equalsIgnoreCase(Constants.EMTCT_HIV_MEDICAL_REVIEW)) {
            summaryDTO.setCategory(Constants.RMNCH);
            summaryDTO.setEncounterType(Constants.ANC_REVIEW);
            handleRmnchReferralFollowUp(summaryDTO, hasNextVisitDate);
            summaryDTO.setEncounterType(Constants.EMTCT_HIV_MEDICAL_REVIEW);
        }
    }

    /**
     * Construct Medical review followup details
     *
     * @param summaryDTO - summary object
     * @return FollowUpDTO
     */
    private FollowUpDTO constructMedicalReviewFollowUpDetails(GeneralMedicalReviewSummaryDTO summaryDTO, AppointmentType type, String reason) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setPatientId(summaryDTO.getPatientId());
        followUpDTO.setEncounterType(summaryDTO.getCategory());
        followUpDTO.setEncounterName(summaryDTO.getEncounterType());
        followUpDTO.setPatientStatus(Constants.ON_TREATMENT);
        followUpDTO.setHouseholdId(summaryDTO.getHouseholdId());
        followUpDTO.setNextVisitDate(summaryDTO.getNextVisitDate());
        followUpDTO.setEncounterDate(summaryDTO.getProvenance().getModifiedDate());
        followUpDTO.setMemberId(summaryDTO.getMemberId());
        followUpDTO.setType(type);
        followUpDTO.setReason(reason);
        followUpDTO.setEncounterId(summaryDTO.getId());
        followUpDTO.setVillageId(summaryDTO.getVillageId());
        followUpDTO.setFirstInteractionMode(InteractionMode.MEDICAL_REVIEW);
        followUpDTO.setProvenance(summaryDTO.getProvenance());
        return followUpDTO;
    }

    /**
     * {@inheritDoc}
     */
    public MotherNeonateDTO getLabourMotherAndNeonateDetails(RequestDTO requestDTO) {
        MotherNeonateDTO summaryDetailsDTO = fhirServiceApiInterface.getLabourMotherAndNeonateDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
        if (Objects.nonNull(summaryDetailsDTO) && Objects.nonNull(summaryDetailsDTO.getMotherDTO())) {
            getMedicationName(summaryDetailsDTO.getMotherDTO().getPrescriptions());
        }
        return summaryDetailsDTO;
    }

    /**
     * Check and close RMNCH details
     *
     * @param memberId - member Id
     */
    public void checkAndCloseRmnchDetails(String memberId) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(memberId);
        HouseholdMemberDTO householdMemberDTO = fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
        PregnancyInfo pregnancyInfo = getPatientVitals(memberId);
        if (Objects.nonNull(householdMemberDTO.getDateOfBirth()) &&
                Constants.CHILD_VISIT_CLOSE_DAYS < DateUtil.daysSincePast(householdMemberDTO.getDateOfBirth())) {
            closeFollowUps(memberId, List.of(Constants.CHILDHOOD_VISIT), List.of(AppointmentType.HH_VISIT,
                    AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null);
            patientStatusService.closePatientStatus(memberId, null,
                    List.of(Constants.CHILDHOOD_VISIT), List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        }
        if (Objects.nonNull(householdMemberDTO.getDateOfBirth()) &&
                Constants.PNC_VISIT_CLOSE_DAYS < DateUtil.daysSincePast(householdMemberDTO.getDateOfBirth())) {
            closeFollowUps(memberId, List.of(Constants.RMNCH), List.of(AppointmentType.HH_VISIT,
                    AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), Constants.PNC_NEONATE);
            patientStatusService.closePatientStatus(memberId, null,
                    List.of(Constants.RMNCH), List.of(Constants.REFERRED, Constants.ON_TREATMENT), Constants.PNC_NEONATE, null);
        }
        Date pncDeliveryDate = Objects.nonNull(pregnancyInfo.getDateOfDelivery()) ? pregnancyInfo.getDateOfDelivery() :
                pregnancyInfo.getPncCreatedDate();
        if (Objects.nonNull(pncDeliveryDate) &&
                Constants.PNC_VISIT_CLOSE_DAYS < DateUtil.daysSincePast(pncDeliveryDate)) {
            closeFollowUps(memberId, List.of(Constants.RMNCH), List.of(AppointmentType.HH_VISIT,
                    AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null);
            patientStatusService.closePatientStatus(memberId, null,
                    List.of(Constants.RMNCH), List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
        }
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
     * Get Household Member by patient Id
     *
     * @param patientId - patient Idf
     * @return Household Member DTO
     */
    private HouseholdMemberDTO getHouseholdMemberByPatientId(String patientId) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientId(patientId);
        return fhirServiceApiInterface.getHouseholdMemberByPatientId(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    public PatientStatusDTO createPatientStatus(PatientStatusDTO patientStatusDto) {
        PatientStatusDTO response = fhirServiceApiInterface.createPatientStatus(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                patientStatusDto);
        if (Objects.nonNull(response.getPatientReference())) {
            customizedModulesService.updateCustomizedModules(patientStatusDto.getMemberReference(), patientStatusDto.getPatientReference());
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public PatientStatusDTO getPatientStatusDetails(PatientStatusDTO patientStatusDto) {
        return fhirServiceApiInterface.getPatientStatusDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                patientStatusDto);
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, String> createNcdMedicalReview(NCDMedicalReviewDTO request) {
        return fhirServiceApiInterface.createNcdMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Object> createMedicalReview(MedicalReviewCreateDTO request) {
        Map<String, Object> response = new HashMap<>();
        request.setProvenance(resolveProvenance(request));
        if (Objects.nonNull(request.getBpLog())) {
            createBpLog(request);
        }
        if (Objects.nonNull(request.getGlucoseLog()) && !request.getGlucoseLog().isEmpty()) {
            request.getGlucoseLog().forEach(glucoseLog -> createGlucoseLog(request, glucoseLog));
        }
        if (Objects.nonNull(request.getLabTest()) && !request.getLabTest().isEmpty()) {
            response.put(LAB_TEST_KEY, createInvestigation(request));
        }
        if (Objects.nonNull(request.getPrescription())
                && Objects.nonNull(request.getPrescription().getPrescriptionList())
                && !request.getPrescription().getPrescriptionList().isEmpty()) {
            response.put(PRESCRIPTION_KEY, createPrescription(request));
        }
        if (Objects.nonNull(request.getConfirmDiagnosis())) {
            request.getConfirmDiagnosis().forEach(diagnosis -> {
                applyDiagnosisReferences(diagnosis, request);
                updateConfirmDiagnosis(diagnosis);
            });
        }
        NCDMedicalReviewDTO ncdMedicalReviewDTO = buildNcdMedicalReviewDTO(request);
        response.putAll(createNcdMedicalReview(ncdMedicalReviewDTO));
        completeOpenNcdCallRegisters(request);
        if (Objects.nonNull(request.getNextMedicalReviewDate())) {
            updateNCDAppointment(ncdMedicalReviewDTO);
        }
        return response;
    }

    /**
     * Marks open medical-review call registers for the patient as completed after
     * a medical review is created with the latest encounter.
     *
     * @param request the combined medical review payload.
     */
    private void completeOpenNcdCallRegisters(MedicalReviewCreateDTO request) {
        if (Objects.isNull(request.getMemberReference())) {
            return;
        }
        List<CallRegister> openRegisters = callRegisterRepository
                .findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                        request.getMemberReference(), AppointmentType.MEDICAL_REVIEW);
        if (openRegisters.isEmpty()) {
            return;
        }
        openRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setLastInteractionMode(InteractionMode.MEDICAL_REVIEW);
            if (Objects.nonNull(request.getEncounterReference())) {
                callRegister.setEncounterId(request.getEncounterReference());
            }
        });
        callRegisterRepository.saveAll(openRegisters);
    }

    /**
     * Propagates the medical review FHIR references into the blood pressure log and creates it.
     *
     * @param request the combined medical review payload.
     */
    private void createBpLog(MedicalReviewCreateDTO request) {
        BpLogDTO bpLog = request.getBpLog();
        bpLog.setRelatedPersonFhirId(request.getMemberReference());
        bpLog.setPatientId(request.getPatientReference());
        bpLog.setEncounterId(request.getEncounterReference());
        bpLog.setAssessmentOrganizationId(request.getAssessmentOrganizationId());
        bpLog.setProvenance(request.getProvenance());
        bpLog.setNcdSymptoms(resolveSymptoms(request.getSymptomsLog()));
        if (Objects.isNull(bpLog.getType())) {
            bpLog.setType(Constants.MEDICAL_REVIEW);
        }
        if (Objects.isNull(bpLog.getBpTakenOn())) {
            bpLog.setBpTakenOn(new Date());
        }
        // CVD for create-medical-review is top-level only (NCD vitals), not BP assessment
        bpLog.setCvdRiskLevel(null);
        bpLog.setCvdRiskScore(null);
        bpLog.setCvdRiskScoreDisplay(null);
        bpLogService.addBpLog(bpLog);
    }

    /**
     * Resolves the mobile symptoms (which carry only {@code id}/{@code name}/
     * {@code type}) into fully-coded {@link SymptomDTO}s by looking up each
     * symptom's meta {@code value} code from the symptom master data, so the
     * assessment symptom observation converter can persist them.
     *
     * @param symptomsLog the mobile symptoms-log section, may be {@code null}.
     * @return the coded symptoms, or {@code null} when none are supplied.
     */
    private List<SymptomDTO> resolveSymptoms(MedicalReviewSymptomsLogDTO symptomsLog) {
        if (Objects.isNull(symptomsLog) || Objects.isNull(symptomsLog.getSymptoms())
                || symptomsLog.getSymptoms().isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Symptom> symptomsById = staticDataService.getSymptoms().stream()
                .filter(symptom -> Objects.nonNull(symptom.getId()))
                .collect(Collectors.toMap(Symptom::getId, Function.identity(), (first, second) -> first));
        return symptomsLog.getSymptoms().stream()
                .map(symptom -> toCodedSymptom(symptom, symptomsById.get(symptom.getId())))
                .toList();
    }

    /**
     * Builds a coded {@link SymptomDTO} from the incoming mobile symptom and its
     * matching master-data entry.
     *
     * @param incoming the mobile symptom (id/name/type).
     * @param master   the matching symptom master entry, may be {@code null}.
     * @return the coded {@link SymptomDTO}.
     */
    private SymptomDTO toCodedSymptom(SymptomDTO incoming, Symptom master) {
        SymptomDTO resolved = new SymptomDTO();
        resolved.setId(incoming.getId());
        resolved.setName(incoming.getName());
        resolved.setType(incoming.getType());
        if (Objects.nonNull(master)) {
            resolved.setValue(master.getValue());
            if (Objects.isNull(resolved.getType())) {
                resolved.setType(master.getType());
            }
        }
        return resolved;
    }

    /**
     * Maps a mobile-shaped glucose entry onto the internal {@link GlucoseLogDTO},
     * propagates the medical review FHIR references, and creates it.
     *
     * @param request    the combined medical review payload.
     * @param mobileLog a single mobile glucose log entry to create.
     */
    private void createGlucoseLog(MedicalReviewCreateDTO request, MedicalReviewGlucoseLogDTO mobileLog) {
        GlucoseLogDTO glucoseLog = new GlucoseLogDTO();
        glucoseLog.setGlucoseDateTime(mobileLog.getGlucoseDate());
        glucoseLog.setGlucoseType(normalizeGlucoseType(mobileLog.getGlucoseType()));
        glucoseLog.setGlucoseValue(mobileLog.getGlucoseValue());
        glucoseLog.setGlucoseUnit(resolveUnit(mobileLog.getGlucoseValue(), mobileLog.getGlucoseUnit(),
                Constants.GLUCOSE_DEFAULT_UNIT));
        glucoseLog.setHba1c(mobileLog.getHba1c());
        glucoseLog.setHba1cUnit(resolveUnit(mobileLog.getHba1c(), mobileLog.getHba1cUnit(),
                Constants.HBA1C_DEFAULT_UNIT));
        glucoseLog.setRelatedPersonFhirId(request.getMemberReference());
        glucoseLog.setPatientId(request.getPatientReference());
        glucoseLog.setEncounterId(request.getEncounterReference());
        glucoseLog.setAssessmentOrganizationId(request.getAssessmentOrganizationId());
        glucoseLog.setProvenance(request.getProvenance());
        glucoseLog.setType(Constants.MEDICAL_REVIEW);
        glucoseLog.setBgTakenOn(Objects.nonNull(mobileLog.getGlucoseDate())
                ? mobileLog.getGlucoseDate() : new Date());
        glucoseLogService.addGlucoseLog(glucoseLog);
    }

    /**
     * Returns the unit to store with a reading. The medical review form labels its readings with a fixed
     * unit but does not send it, so a reading without a unit gets the form's unit.
     *
     * @param value       the reading, may be {@code null}.
     * @param unit        the unit sent with the reading, may be blank.
     * @param defaultUnit the unit the medical review form records the reading in.
     * @return the sent unit, the default when none was sent, or {@code null} when there is no reading.
     */
    private String resolveUnit(Double value, String unit, String defaultUnit) {
        if (Objects.isNull(value)) {
            return null;
        }
        return StringUtils.defaultIfBlank(unit, defaultUnit);
    }

    /**
     * Creates the investigations (lab tests) recorded during the medical review.
     * The mobile lab tests are mapped onto the internal {@link LabTestDTO}; the
     * FHIR practitioner reference ({@code recommendedBy}) is taken from the
     * authenticated user context rather than the mobile {@code referredBy}
     * (which carries the Spice user id, not a FHIR Practitioner id).
     *
     * @param request the combined medical review payload.
     * @return the investigation creation result.
     */
    private Map<String, String> createInvestigation(MedicalReviewCreateDTO request) {
        List<LabTestDTO> labTests = request.getLabTest().stream()
                .map(mobileLab -> mapLabTest(mobileLab, request))
                .toList();
        LabTestRequestDTO labTestRequest = new LabTestRequestDTO();
        labTestRequest.setLabTests(labTests);
        labTestRequest.setEncounter(buildEncounterDetails(request));
        labTestRequest.setType(Constants.MEDICAL_REVIEW);
        return investigationService.createOrUpdateInvestigation(labTestRequest);
    }

    /**
     * Maps a mobile-shaped lab test onto the internal {@link LabTestDTO}.
     *
     * @param mobileLab the mobile lab test entry.
     * @param request   the combined medical review payload.
     * @return the populated {@link LabTestDTO}.
     */
    private LabTestDTO mapLabTest(MedicalReviewLabTestDTO mobileLab, MedicalReviewCreateDTO request) {
        LabTestDTO labTest = new LabTestDTO();
        labTest.setId(mobileLab.getId());
        labTest.setTestName(mobileLab.getLabTestName());
        if (Objects.nonNull(mobileLab.getLabTestId())) {
            labTest.setLabTestId(String.valueOf(mobileLab.getLabTestId()));
        }
        labTest.setRecommendedBy(request.getProvenance().getUserId());
        labTest.setRecommendedOn(resolveRecommendedOn(request));
        labTest.setIsReview(mobileLab.getIsReviewed());
        labTest.setLabTestResults(mobileLab.getPatientLabTestResults());
        return labTest;
    }

    /**
     * Resolves the date an investigation was recommended. The mobile payload does
     * not carry one, so the server-derived provenance timestamp is used (falling
     * back to the current time), persisted onto the FHIR {@code DiagnosticReport.issued}.
     *
     * @param request the combined medical review payload.
     * @return the recommended-on date.
     */
    private Date resolveRecommendedOn(MedicalReviewCreateDTO request) {
        ProvenanceDTO provenance = request.getProvenance();
        if (Objects.nonNull(provenance) && Objects.nonNull(provenance.getModifiedDate())) {
            return provenance.getModifiedDate();
        }
        return new Date();
    }

    /**
     * Creates the prescription recorded during the medical review using the NCD prescription flow.
     *
     * @param request the combined medical review payload.
     * @return the prescription creation result.
     */
    private Map<String, Object> createPrescription(MedicalReviewCreateDTO request) {
        PrescriptionRequestDTO prescription = new PrescriptionRequestDTO();
        List<PrescriptionDTO> prescriptionList = request.getPrescription().getPrescriptionList();
        resolvePrescriptionDates(request, prescriptionList);
        prescription.setPrescriptions(prescriptionList);
        prescription.setEncounter(buildEncounterDetails(request));
        prescription.setProvenance(request.getProvenance());
        prescription.setSignatureFile(null);
        return fhirServiceApiInterface.updateNcdPrescriptionRequest(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), prescription);
    }

    /**
     * Ensures each prescription carries the visit date when {@code prescribedSince}
     * was not supplied (e.g. historical follow-up migration replays).
     */
    private void resolvePrescriptionDates(MedicalReviewCreateDTO request, List<PrescriptionDTO> prescriptions) {
        if (Objects.isNull(prescriptions) || prescriptions.isEmpty()) {
            return;
        }
        Date fallbackDate = resolveRecommendedOn(request);
        prescriptions.forEach(prescription -> {
            if (Objects.isNull(prescription.getPrescribedSince())) {
                prescription.setPrescribedSince(fallbackDate);
            }
        });
    }

    /**
     * Resolves the provenance for the medical review. When the mobile app does
     * not supply provenance, it is derived from the authenticated user context
     * and the {@code assessmentOrganizationId} carried in the request.
     *
     * @param request the combined medical review payload.
     * @return the resolved {@link ProvenanceDTO}.
     */
    private ProvenanceDTO resolveProvenance(MedicalReviewCreateDTO request) {
        if (Objects.nonNull(request.getProvenance())) {
            return request.getProvenance();
        }
        UserContextDTO user = UserContextHolder.getUserDto();
        ProvenanceDTO provenance = new ProvenanceDTO();
        if (Objects.nonNull(user)) {
            provenance.setUserId(user.getFhirId());
            provenance.setSpiceUserId(user.getId());
        }
        provenance.setOrganizationId(request.getAssessmentOrganizationId());
        provenance.setModifiedDate(new Date());
        return provenance;
    }

    /**
     * Normalizes the glucose type to the lowercase form the platform stores and
     * queries against (see {@code fbs}/{@code rbs} constants).
     *
     * @param glucoseType the raw glucose type sent by mobile (e.g. {@code FBS}).
     * @return the lowercased glucose type, or {@code null} when absent.
     */
    private String normalizeGlucoseType(String glucoseType) {
        return Objects.nonNull(glucoseType) ? glucoseType.toLowerCase() : null;
    }

    /**
     * Builds the encounter details shared by the investigation and prescription sub-requests.
     *
     * @param request the combined medical review payload.
     * @return the populated {@link EncounterDetailsDTO}.
     */
    private EncounterDetailsDTO buildEncounterDetails(MedicalReviewCreateDTO request) {
        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setVisitId(request.getEncounterReference());
        encounter.setPatientVisitId(request.getEncounterReference());
        encounter.setPatientReference(request.getPatientReference());
        encounter.setPatientId(request.getPatientReference());
        encounter.setMemberId(request.getMemberReference());
        encounter.setProvenance(request.getProvenance());
        encounter.setVillageId(request.getVillageId());
        return encounter;
    }

    /**
     * Builds the NCD medical review DTO used to finalize the review and schedule the next visit.
     *
     * @param request the combined medical review payload.
     * @return the populated {@link NCDMedicalReviewDTO}.
     */
    private NCDMedicalReviewDTO buildNcdMedicalReviewDTO(MedicalReviewCreateDTO request) {
        NCDMedicalReviewDTO ncdMedicalReviewDTO = new NCDMedicalReviewDTO();
        ncdMedicalReviewDTO.setMemberReference(request.getMemberReference());
        ncdMedicalReviewDTO.setPatientReference(request.getPatientReference());
        ncdMedicalReviewDTO.setEncounterReference(request.getEncounterReference());
        ncdMedicalReviewDTO.setProvenance(request.getProvenance());
        ncdMedicalReviewDTO.setVillageId(request.getVillageId());
        ncdMedicalReviewDTO.setIsPregnant(request.getIsPregnant());
        ncdMedicalReviewDTO.setNextMedicalReviewDate(request.getNextMedicalReviewDate());
        ncdMedicalReviewDTO.setPatientStatus(request.getPatientStatus());
        ncdMedicalReviewDTO.setCvdRiskLevel(request.getCvdRiskLevel());
        ncdMedicalReviewDTO.setCvdRiskScoreDisplay(request.getCvdRiskScoreDisplay());
        if (Objects.nonNull(request.getCvdRiskScore())) {
            ncdMedicalReviewDTO.setCvdRiskScore((int) Math.round(request.getCvdRiskScore()));
        }
        if (Objects.nonNull(request.getSymptomsLog())) {
            ncdMedicalReviewDTO.setCompliance(request.getSymptomsLog().getCompliance());
            ncdMedicalReviewDTO.setHasSymptoms(request.getSymptomsLog().getHasSymptoms());
        }
        return ncdMedicalReviewDTO;
    }

    /**
     * Propagates the medical review FHIR references into a confirm-diagnosis entry when absent.
     *
     * @param diagnosis the confirm-diagnosis entry to enrich.
     * @param request   the combined medical review payload.
     */
    private void applyDiagnosisReferences(ConfirmDiagnosisDTO diagnosis, MedicalReviewCreateDTO request) {
        if (Objects.isNull(diagnosis.getPatientReference())) {
            diagnosis.setPatientReference(request.getPatientReference());
        }
        if (Objects.isNull(diagnosis.getMemberReference())) {
            diagnosis.setMemberReference(request.getMemberReference());
        }
        if (Objects.isNull(diagnosis.getProvenanceDTO())) {
            diagnosis.setProvenanceDTO(request.getProvenance());
        }
    }

    /**
     * {@inheritDoc}
     */
    public void updateConfirmDiagnosis(ConfirmDiagnosisDTO confirmDiagnosisDTO) {
        fhirServiceApiInterface.updateConfirmDiagnosis(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                confirmDiagnosisDTO);
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, Integer> getMedicalReviewCount(RequestDTO request) {
        return fhirServiceApiInterface.getMedicalReviewCount(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request);
    }

    /**
     * {@inheritDoc}
     */
    public NCDMedicalReviewHistoryDTO getNCDMedicalReviewHistory(MedicalReviewRequestDTO medicalReviewRequestDTO) {
        return fhirServiceApiInterface.getNCDMedicalReviewHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                medicalReviewRequestDTO);
    }

    /**
     * {@inheritDoc}
     */
    public boolean updateViewCount(RequestDTO request) {
        return fhirServiceApiInterface.updateViewCount(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean updatePrescribedFacility(RequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getMemberId())) {
            throw new DataNotAcceptableException(16009);
        }
        if (Objects.isNull(requestDTO.getHealthFacilityId())) {
            throw new DataNotAcceptableException(16008);
        }
        ProvenanceDTO provenance = new ProvenanceDTO();
        UserContextDTO user = UserContextHolder.getUserDto();
        if (Objects.nonNull(user)) {
            provenance.setUserId(user.getFhirId());
            provenance.setSpiceUserId(user.getId());
        }
        provenance.setOrganizationId(String.valueOf(requestDTO.getHealthFacilityId()));
        Date referralDate = Objects.nonNull(requestDTO.getProvenance()) && Objects.nonNull(requestDTO.getProvenance().getModifiedDate())
                ? requestDTO.getProvenance().getModifiedDate()
                : new Date();
        provenance.setModifiedDate(referralDate);
        requestDTO.setProvenance(provenance);
        return fhirServiceApiInterface.updatePrescribedFacility(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    public List<LifestyleResponseDTO> getPatientLifestyleDetails(RequestDTO request) {
        if (Objects.isNull(request.getPatientReference())) {
            throw new SpiceValidation();
        }
        List<LifestyleResponseDTO> lifestyleResponses = fhirServiceApiInterface.getPatientLifestyleDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);

        if (!lifestyleResponses.isEmpty()) {
            List<MetaDataDTO> lifestyles = staticDataService.getLifestyles();
            Map<String, MetaDataDTO> lifestylesMap = new HashMap<>();
            lifestyles.stream().forEach(lifestyle -> lifestylesMap.put(lifestyle.getValue().toString(), lifestyle));

            lifestyleResponses.stream().forEach(lifestyleResponse -> {
                lifestyleResponse.setLifestyleType(lifestylesMap.get(lifestyleResponse.getValue()).getType());
                lifestyleResponse.setLifestyle((lifestylesMap.get(lifestyleResponse.getValue()).getName()));
            });
        }
        return lifestyleResponses;

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<String> getInstruction() {
        return MessageValidator.getInstance().getMessage(Constants.INSTRUCTIONS);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateNCDAppointment(NCDMedicalReviewDTO request) {
        fhirServiceApiInterface.updateNCDAppointment(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Object> getVitalObservation(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getVitalObservation(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ObservationDTO createClinicalStage(ObservationDTO observationDTO) {
        return fhirServiceApiInterface.createClinicalStage(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                observationDTO);
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, String> createFamilyPlanningMedicalReview(FamilyPlanningContraceptiveDTO request) {
        return fhirServiceApiInterface.createFamilyPlanningMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public FamilyPlanningContraceptiveDTO getFamilyPlanningDetails(FamilyPlanningContraceptiveDTO request) {
        return fhirServiceApiInterface.getFamilyPlanningDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request);
    }

    /**
     * The medication IDs from each PrescriptionDTO object in the list,
     * filters out any null values, converts them to Long, and collects
     * them into a new list called medicationIds.
     *
     * @param prescriptions The list of prescriptions are given
     **/
    private void getMedicationName(List<PrescriptionDTO> prescriptions) {
        if (Objects.nonNull(prescriptions) && !prescriptions.isEmpty()) {
            List<Long> medicationIds = prescriptions.stream()
                    .map(PrescriptionDTO::getMedicationId)
                    .filter(Objects::nonNull)
                    .map(Long::valueOf)
                    .toList();
            Map<Long, MedicationDTO> medicationNames = adminServiceApiInterface.getMedicationDetailsByIds(CommonUtil.getAuthToken(), CommonUtil.getClient(), medicationIds);
            prescriptions.forEach(
                    prescription -> {
                        if (Objects.nonNull(prescription.getMedicationId()) && Objects.nonNull(medicationNames.get(Long.valueOf(prescription.getMedicationId())))) {
                            MedicationDTO medicationDTO = medicationNames.get(Long.valueOf(prescription.getMedicationId()));
                            prescription.setMedicationName(StringUtil.getCommaSeparatedValues(List.of(medicationDTO.getName(), medicationDTO.getDosageFormName())));
                        }
                    }
            );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ObservationDTO createEmtctVisitStatus(ObservationDTO observationDTO) {
        return fhirServiceApiInterface.createEmtctVisitStatus(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                observationDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MedicalReviewHistoryDTO getPncHistory(MedicalReviewRequestDTO requestDTO) {
        return fhirServiceApiInterface.getPncMedicalReviewHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    public void createSummary(NCDMedicalReviewDTO request) {
        fhirServiceApiInterface.createSummary(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * {@inheritDoc}
     */
    public NcdMedicalReviewResponse ncdMedicalReviewSummary(MedicalReviewRequestDTO request) {
        return fhirServiceApiInterface.getNcdMedicalReviewDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public NeonateDTO getBirthDetails(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getBirthDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }
}

