package com.mdtlabs.coreplatform.spiceservice.assessment.service.impl;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import javax.validation.Valid;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.mdtlabs.coreplatform.AuthenticationFilter;
import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.UnitConstants;
import com.mdtlabs.coreplatform.common.constants.fhir.FhirConstants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.exception.Validation;
import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.model.dto.SmsDTO;
import com.mdtlabs.coreplatform.common.model.dto.fhir.FhirAssessmentRequestDto;
import com.mdtlabs.coreplatform.common.model.dto.spice.AssessmentDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.AssessmentResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.BpLogDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ComplianceDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.GlucoseLogDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MentalHealthDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientDetailDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancyAncDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancySymptomsDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RiskAlgorithmDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.SymptomDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.UserResponseDTO;
import com.mdtlabs.coreplatform.common.model.entity.SMSTemplate;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.model.entity.spice.BpLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealth;
import com.mdtlabs.coreplatform.common.model.entity.spice.Message;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientAssessment;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientMedicalCompliance;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPregnancyDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientSymptom;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTreatmentPlan;
import com.mdtlabs.coreplatform.common.model.entity.spice.RedRiskNotification;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.common.util.ConversionUtil;
import com.mdtlabs.coreplatform.common.util.StringUtil;
import com.mdtlabs.coreplatform.common.util.spice.SpiceUtil;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.NotificationApiInterface;
import com.mdtlabs.coreplatform.spiceservice.UserApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.repository.PatientAssessmentRepository;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.bplog.service.BpLogService;
import com.mdtlabs.coreplatform.spiceservice.common.fhirconfig.FhirSqsConfig;
import com.mdtlabs.coreplatform.spiceservice.common.RiskAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.RiskLevelAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.repository.RedRiskNotificationRepository;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.service.MentalHealthService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.CultureService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.MessageService;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.PatientPregnancyDetailsRepository;
import com.mdtlabs.coreplatform.spiceservice.patientmedicalcompliance.service.PatientMedicalComplianceService;
import com.mdtlabs.coreplatform.spiceservice.patientsymptom.service.PatientSymptomService;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;




/**
 * <p>
 * This class implements the AssessmentService interface and contains actual
 * business logic to perform operations on assessment entity.
 * </p>
 *
 * @author Karthick Murugesan created on Jun 30, 2022
 */
@Service
@Validated
public class AssessmentServiceImpl implements AssessmentService {

    @Autowired
    private AdminApiInterface adminApiInterface;

    @Autowired
    private AuthenticationFilter authenticationFilter;

    @Autowired
    private PatientAssessmentRepository patientAssessmentRepository;

    @Autowired
    private BpLogService bpLogService;

    @Autowired
    private CustomizedModulesService customizedModulesService;

    @Autowired
    private GlucoseLogService glucoseLogService;

    @Autowired
    private MentalHealthService mentalHealthService;

    @Autowired
    private NotificationApiInterface notificationApiInterface;

    @Autowired
    private PatientTrackerService patientTrackerService;

    @Autowired
    private PatientSymptomService patientSymptomService;

    @Autowired
    private PatientMedicalComplianceService patientMedicalComplianceService;

    @Autowired
    private PatientTreatmentPlanService patientTreatmentPlanService;

    @Autowired
    private RedRiskNotificationRepository redRiskNotificationRepository;

    @Autowired
    private RiskAlgorithm riskAlgorithm;

    @Autowired
    private UserApiInterface userApiInterface;

    @Autowired
    private MessageService messageService;

    @Autowired
    private CultureService cultureService;

    @Autowired
    private PatientPregnancyDetailsRepository pregnancyDetailsRepository;
    
    @Autowired
    private RiskLevelAlgorithm riskLevelAlgorithm;

    @Autowired
    private FhirSqsConfig fhirSqsConfig;

    @Value("${app.enableFhir}")
    private boolean enableFhir;

    private static final List<String> RED_RISK_LEVEL_LIST = Arrays.asList(Constants.HIGHER_MODERATE,
            Constants.BOTH_MODERATE, Constants.GLUCOSE_MODERATE, Constants.BOTH_HIGHER_MODERATE);

    /**
     * {@inheritDoc}
     */
    @Transactional
    public AssessmentResponseDTO createAssessment(@Valid AssessmentDTO assessmentDto) {
        Logger.logInfo("In AssessmentServiceImpl, creating assessment information");
        if (Objects.isNull(assessmentDto)) {
            throw new BadRequestException(1000);
        }
        CommonUtil.convertGlucoseLogUnit(assessmentDto.getUnitMeasurement(), assessmentDto.getGlucoseLog());
        PatientTracker patientTracker = setPatientTracker(assessmentDto);
        constructPatientTracker(patientTracker, assessmentDto);
        String riskLevel = patientTracker.getRiskLevel();
        String riskMessage = Constants.EMPTY;
        Long cultureId = UserContextHolder.getUserDto().getCultureId();
        if (null == cultureId) {
            cultureId = cultureService.getCultureByName(Constants.DEFAULT_CULTURE_VALUE).getId();
        }
        if (!Objects.isNull(patientTracker.getPatientStatus())
                && patientTracker.getPatientStatus().equals(Constants.ENROLLED) && patientTracker.isInitialReview()
                && !patientTracker.isRedRiskPatient()) {
            patientTracker.setRedRiskPatient(Constants.BOOLEAN_FALSE);
            riskLevel = calculateRiskLevel(assessmentDto, patientTracker);
            riskLevel = RED_RISK_LEVEL_LIST.contains(riskLevel) ? Constants.MODERATE : riskLevel;
            riskMessage = setRiskMessage(riskLevel, cultureId);
        }
        patientTracker.setRiskLevel(riskLevel);
        AssessmentResponseDTO response = new AssessmentResponseDTO();
        FhirAssessmentRequestDto fhirAssessmentRequestDto = new FhirAssessmentRequestDto();
        BpLog bpLog = constructBpLog(assessmentDto, response, riskLevel, Constants.BOOLEAN_TRUE);
        GlucoseLog glucoseLog = constructGlucoseLog(assessmentDto, response, patientTracker, Constants.BOOLEAN_TRUE);
        MentalHealth mentalHealth = addMentalHealth(assessmentDto, patientTracker, response);
        PatientAssessment assessmentLog = patientAssessmentRepository.save(new PatientAssessment(bpLog.getId(), Objects.isNull(glucoseLog)? null: glucoseLog.getId(),
                Constants.ASSESSMENT, assessmentDto.getTenantId(), assessmentDto.getPatientTrackId(), bpLog.getAssessmentTenantId(), Objects.isNull(mentalHealth)? null: mentalHealth.getId()));
        patientTracker.setIsPregnancyRisk(null);
        Boolean pregnancyRedRisk = setPregnancySymptoms(assessmentDto.getPregnancyAnc(), bpLog.getId(), patientTracker.getId(), Objects.isNull(assessmentLog)? null: assessmentLog.getId(),
                bpLog.getAssessmentTenantId(), Objects.isNull(glucoseLog)? null: glucoseLog.getId(), bpLog.getTenantId(),fhirAssessmentRequestDto);
        if (!Objects.isNull(pregnancyRedRisk) && Boolean.TRUE.equals(pregnancyRedRisk)) {
            riskLevel = Constants.HIGH;
            patientTracker.setRiskLevel(riskLevel);
            patientTracker.setIsPregnancyRisk(Constants.BOOLEAN_TRUE);
            riskMessage = setRiskMessage(riskLevel, cultureId);
        } else if (Boolean.FALSE.equals(pregnancyRedRisk) && (patientTracker.getAge() < 18 || patientTracker.getAge() > 35)) {
        	patientTracker.setIsPregnancyRisk(Constants.BOOLEAN_TRUE);
        }
        if (Constants.HIGH.equals(riskLevel)) {
            addRedRiskNotification(patientTracker, assessmentDto.getBpLog().getId(), Objects.isNull(glucoseLog)? null: glucoseLog.getId(), Objects.isNull(assessmentLog)? null: assessmentLog.getId(),fhirAssessmentRequestDto);
        }
        constructPatientResponse(assessmentDto, response, bpLog, Objects.isNull(glucoseLog)? null: glucoseLog.getId(), Objects.isNull(assessmentLog)? null: assessmentLog.getId(),fhirAssessmentRequestDto);
        constructPatientPregnancyResponse(assessmentDto, response, patientTracker);
        Site site = adminApiInterface
                .getSiteById(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), assessmentDto.getSiteId())
                .getBody();
        constructPatientDetails(response, patientTracker, Objects.nonNull(site) ? site.getName() : null, riskLevel,
                riskMessage);

        setPatientTracker(assessmentDto, patientTracker);
        if(enableFhir && patientTracker.getCountryId() != FhirConstants.SIERRA_LEONE_COUNTRY_ID) {
            Logger.logInfo(FhirConstants.FHIR_QUEUE_ENTERING_MESSAGE);
            String jsonString = setAndSendFhirAssessmentRequest(fhirAssessmentRequestDto, glucoseLog, bpLog, assessmentLog, patientTracker);
            Logger.logInfo(StringUtil.concatString(FhirConstants.FHIR_ASSESSMENT_DATA, jsonString));
        }
        patientTrackerService.addOrUpdatePatientTracker(patientTracker);
        response.setConfirmDiagnosis(patientTracker.getConfirmDiagnosis());
        return response;
    }

    /**
     * <p>
     * To set fhirAssessmentRequestDto .
     * </p>
     *
     * @param fhirAssessmentRequestDto - assessment request dto
     * @param bpLog - bpLog object
     * @param glucoseLog - glucoseLog object
     * @param assessmentLog - patient-assessment object
     * @param patientTracker  - patientTracker object
     */

    private String setAndSendFhirAssessmentRequest(FhirAssessmentRequestDto fhirAssessmentRequestDto, GlucoseLog glucoseLog, BpLog bpLog,
                                                   PatientAssessment assessmentLog, PatientTracker patientTracker) {
        fhirAssessmentRequestDto.setGlucoseLog(glucoseLog);
        fhirAssessmentRequestDto.setBpLog(bpLog);
        if (bpLog.getType().equals("assessment")) {
            fhirAssessmentRequestDto.setType("Assessment_Data");
        } else if (bpLog.getType().equals("enrollment")) {
            fhirAssessmentRequestDto.setType("Enrollment_Data");
        }
        fhirAssessmentRequestDto.setPatientAssessment(assessmentLog);
        fhirAssessmentRequestDto.setCreatedBy(assessmentLog.getCreatedBy());
        fhirAssessmentRequestDto.setUpdatedBy(assessmentLog.getUpdatedBy());
        fhirAssessmentRequestDto.setPatientTrackId(assessmentLog.getPatientTrackId());
        fhirAssessmentRequestDto.setPatientTracker(patientTrackerService.addOrUpdatePatientTracker(patientTracker));
        ObjectMapper objectMapper = new ObjectMapper();
        String jsonString = null;
        try {
            jsonString = objectMapper.writeValueAsString(fhirAssessmentRequestDto);
        } catch (JsonProcessingException e) {
            Logger.logInfo(e.getMessage());
        }
        fhirSqsConfig.sendingToFhirQueue(jsonString);
        return jsonString;
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    public AssessmentResponseDTO createOfflineAssessment(@Valid AssessmentDTO assessmentDto) {
        Logger.logInfo("In AssessmentServiceImpl, creating assessment information");
        if (Objects.isNull(assessmentDto)) {
            throw new BadRequestException(1000);
        }
        PatientTracker patientTracker = setPatientTracker(assessmentDto);
        String riskLevel = patientTracker.getRiskLevel();
        if (!Objects.isNull(patientTracker.getPatientStatus())
                && patientTracker.getPatientStatus().equals(Constants.ENROLLED) && patientTracker.isInitialReview()
                && !patientTracker.isRedRiskPatient()) {
            riskLevel = calculateRiskLevel(assessmentDto, patientTracker);
            riskLevel = RED_RISK_LEVEL_LIST.contains(riskLevel) ? Constants.MODERATE : riskLevel;
        }
        AssessmentResponseDTO response = new AssessmentResponseDTO();
        BpLog bpLog = assessmentDto.getBpLog();
        if (!Objects.isNull(bpLog.getUnitMeasurement())
                && bpLog.getUnitMeasurement().equals(UnitConstants.IMPERIAL)) {
            SpiceUtil.convertBpLogUnits(bpLog, UnitConstants.METRIC);
        }
        bpLog = constructBpLog(assessmentDto, response, riskLevel, Constants.BOOLEAN_FALSE);
        GlucoseLog glucoseLog = constructGlucoseLog(assessmentDto, response, patientTracker, Constants.BOOLEAN_FALSE);
        Long mentalHealthId = createMentalHeathForOfflineLog(assessmentDto, patientTracker, response);
        Long assessmentLogId = patientAssessmentRepository.save(new PatientAssessment(bpLog.getId(), Objects.isNull(glucoseLog)? null: glucoseLog.getId(),
                Constants.ASSESSMENT, assessmentDto.getTenantId(), assessmentDto.getPatientTrackId(), bpLog.getAssessmentTenantId(), mentalHealthId)).getId();
        setPregnancySymptoms(assessmentDto.getPregnancyAnc(), bpLog.getId(), patientTracker.getId(), assessmentLogId, bpLog.getAssessmentTenantId(),
                Objects.isNull(glucoseLog)? null: glucoseLog.getId(), bpLog.getTenantId(), null);
        constructPatientResponse(assessmentDto, response, bpLog, Objects.isNull(glucoseLog)? null: glucoseLog.getId(), assessmentLogId, null);
        constructPatientPregnancyResponse(assessmentDto, response, patientTracker);
        PatientTreatmentPlan patientTreatmentPlan = patientTreatmentPlanService.getPatientTreatmentPlan(patientTracker.getId());
        if (!Objects.isNull(patientTreatmentPlan)) {
            updateTreatmentPlan(patientTracker, assessmentDto, patientTreatmentPlan, Constants.BOOLEAN_FALSE);
        }

        if (!Objects.isNull(assessmentDto.getCustomizedWorkflows())
            && !assessmentDto.getCustomizedWorkflows().isEmpty()) {
                customizedModulesService.createCustomizedModules(assessmentDto.getCustomizedWorkflows(),
                    Constants.WORKFLOW_ASSESSMENT, patientTracker.getId());
        }
        patientTrackerService.addOrUpdatePatientTracker(patientTracker);
        response.setConfirmDiagnosis(patientTracker.getConfirmDiagnosis());
        return response;
    }

    private boolean checkLatestAssesment(Date lastAssessmentDate, Date currentAssessmentDate) {
        return Objects.isNull(lastAssessmentDate)
            ? Boolean.TRUE
            : (currentAssessmentDate.getTime() > lastAssessmentDate.getTime());
    }

    private Long createMentalHeathForOfflineLog(AssessmentDTO assessmentDto, 
            PatientTracker patientTracker, AssessmentResponseDTO assessmentResponseDTO) {
        MentalHealth oldMentalHealth = mentalHealthService.findByPatientTrackIdAndIsDeletedAndIsLatest(patientTracker.getId(), Constants.BOOLEAN_FALSE, Constants.BOOLEAN_TRUE);
        Long mentalHealthId = null;
        if (Objects.isNull(oldMentalHealth) || (!Objects.isNull(oldMentalHealth) && checkLatestAssesment(oldMentalHealth.getAssessmentDate(), assessmentDto.getLastLoggedDate()))) {
            MentalHealth mentalHealth = addMentalHealth(assessmentDto, patientTracker, assessmentResponseDTO);
            mentalHealthId=Objects.isNull(mentalHealth)? null: mentalHealth.getId();
        } else {
            mentalHealthId = addMentalHealthOffline(assessmentDto, patientTracker, assessmentResponseDTO, Boolean.FALSE);
        }
        return mentalHealthId;
    }

    /**
     * Sets patient tracker information with assessment details.
     *
     * @param assessmentDto - assessment dto
     * @return PatientTracker - entity
     */
    private PatientTracker setPatientTracker(AssessmentDTO assessmentDto) {
        Logger.logInfo("In AssessmentServiceImpl, set patient tracker information");
        PatientTracker patientTracker = patientTrackerService.getPatientTrackerById(assessmentDto.getPatientTrackId());
        if (Objects.isNull(patientTracker)) {
            throw new DataNotFoundException(1252);
        }
        if(!patientTracker.getAccountId().equals(assessmentDto.getAccountId())) {
            throw new Validation(20009);
        }
        return patientTracker;
    }

    /**
     * Sets risk message bases on the risk level.
     *
     * @param riskLevel - risk level
     * @return String - risk message
     */
    private String setRiskMessage(String riskLevel, Long cultureId) {
        Logger.logInfo("In AssessmentServiceImpl, set risk message");
        messageService.getMessages();
        if (Constants.CULTURE_VALUES_MAP.isEmpty()) {
            cultureService.getCultureValues();
        }
        Message redRiskMessage = Constants.MESSAGES.stream().filter(message -> message.getCategory().equals(riskLevel))
                .findFirst().orElse(Constants.MESSAGES.stream().filter(message -> message.getCategory()
                                .equals(Constants.MODERATE)).findFirst()
                        .orElseThrow(() -> new DataNotFoundException(20007)));
        return Constants.CULTURE_VALUES_MAP.get(cultureId).get(Constants.CULTURE_VALUE_MESSAGE)
                .get(redRiskMessage.getId());
    }

    /**
     * Sets patient tracker information for assessment.
     *
     * @param assessmentDto  - assessment dtoformatter
     * @param patientTracker - entity
     * @return PatientTracker - entity
     */
    private PatientTracker setPatientTracker(AssessmentDTO assessmentDto, PatientTracker patientTracker) {
        Logger.logInfo("In AssessmentServiceImpl, set patient tracker information");
        if (Constants.SCREENED.equals(patientTracker.getPatientStatus())) {
            patientTracker.setPatientStatus(Constants.NONE);
        }   
            
        if (!Objects.isNull(assessmentDto.getProvisionalDiagnosis())
                && !assessmentDto.getProvisionalDiagnosis().isEmpty()) {
            patientTracker.setProvisionalDiagnosis(assessmentDto.getProvisionalDiagnosis());
        }
        patientTracker.setLastAssessmentDate(
            Objects.isNull(assessmentDto.getLastLoggedDate()) ? new Date(): assessmentDto.getLastLoggedDate());
        
        PatientTreatmentPlan patientTreatmentPlan = patientTreatmentPlanService
                .getPatientTreatmentPlan(patientTracker.getId());
        if (!Objects.isNull(patientTreatmentPlan)) {
            updateTreatmentPlan(patientTracker, assessmentDto, patientTreatmentPlan, Constants.BOOLEAN_TRUE);
        }

        if (!Objects.isNull(assessmentDto.getCustomizedWorkflows())
                && !assessmentDto.getCustomizedWorkflows().isEmpty()) {
            customizedModulesService.createCustomizedModules(assessmentDto.getCustomizedWorkflows(),
                    Constants.WORKFLOW_ASSESSMENT, patientTracker.getId());
        }
        return patientTracker;
    }

    /**
     * Constructs patient details information for assessment.
     *
     * @param response       - AssessmentResponseDto
     * @param patientTracker - entity
     * @param siteName       - entity
     * @param riskLevel      - risk level
     * @param riskMessage    - risk message
     */
    private void constructPatientDetails(AssessmentResponseDTO response, PatientTracker patientTracker, String siteName,
                                         String riskLevel, String riskMessage) {
        Logger.logInfo("In AssessmentServiceImpl, construct patient details");
        PatientDetailDTO patientDetails = new PatientDetailDTO();
        patientDetails.setFirstName(patientTracker.getFirstName().toUpperCase());
        patientDetails.setId(patientTracker.getId());
        patientDetails.setGender(patientTracker.getGender());
        patientDetails.setAge(patientTracker.getAge());
        patientDetails.setLastName(patientTracker.getLastName().toUpperCase());
        patientDetails.setNationalId(patientTracker.getNationalId().toUpperCase());
        patientDetails.setPatientStatus(patientTracker.getPatientStatus());
        patientDetails.setProgramId(patientTracker.getProgramId());
        patientDetails.setSiteName(siteName);
        response.setRiskLevel(riskLevel);
        response.setRiskMessage(riskMessage);
        response.setPatientDetails(patientDetails);
    }

    /**
     * Constructs Patient response information.
     *
     * @param assessmentDto            - assessment dto
     * @param response                 - assessment response dto
     * @param bpLog                    - entity
     * @param glucoseId                - glucose id
     * @param assessmentLogId          - assessment log id
     * @param fhirAssessmentRequestDto
     */
    private void constructPatientResponse(AssessmentDTO assessmentDto, AssessmentResponseDTO response,
                                          BpLog bpLog, Long glucoseId, Long assessmentLogId, FhirAssessmentRequestDto fhirAssessmentRequestDto) {
        Logger.logInfo("In AssessmentServiceImpl, constructing patient response");
        if (!Objects.isNull(assessmentDto.getSymptoms()) && !assessmentDto.getSymptoms().isEmpty()) {
            List<PatientSymptom> patientSymptoms = createPatientSymptoms(assessmentDto.getSymptoms(), bpLog.getId(),
                    glucoseId, assessmentDto.getPatientTrackId(), assessmentLogId, bpLog.getAssessmentTenantId(), bpLog.getTenantId());
            if(null != fhirAssessmentRequestDto){
                fhirAssessmentRequestDto.setPatientSymptomList(patientSymptoms);
            }
            response.setSymptoms(patientSymptoms);

        }
        if (!Objects.isNull(assessmentDto.getCompliances()) && !assessmentDto.getCompliances().isEmpty()) {
            List<PatientMedicalCompliance> patientMedicalCompliances = createPatientCompliances(
                    assessmentDto.getCompliances(), bpLog.getId(), assessmentDto.getPatientTrackId(), assessmentLogId, bpLog.getAssessmentTenantId(),
                    bpLog.getTenantId());
            if(null != fhirAssessmentRequestDto){
                fhirAssessmentRequestDto.setPatientMedicalComplianceList(patientMedicalCompliances);
            }
            response.setMedicalCompliance(patientMedicalCompliances);
        }
    }

    /**
     * Generates glucose log information on patient.
     *
     * @param assessmentDto - assessment dto
     * @param response      - assessment response dto
     * @return glucoseId - glucose id
     */
    private GlucoseLog constructGlucoseLog(AssessmentDTO assessmentDto, AssessmentResponseDTO response, PatientTracker patientTracker, boolean isLatestAssessment) {
        Logger.logInfo("In AssessmentServiceImpl, constrctig glucose log information");
        GlucoseLog glucoseLog = null;
        if (CommonUtil.isGlucoseLogGiven(assessmentDto.getGlucoseLog())) {
            glucoseLog = constructGlucoseLog(assessmentDto);
            glucoseLog.setLatest(isLatestAssessment);
            if (!isLatestAssessment) {
                GlucoseLog oldGlucoseLog = glucoseLogService.getGlucoseLogByPatientTrackIdAndIsLatest(assessmentDto.getPatientTrackId(), Constants.BOOLEAN_TRUE);
                if (Objects.isNull(oldGlucoseLog) || (checkLatestAssesment(oldGlucoseLog.getBgTakenOn(), glucoseLog.getBgTakenOn()))) {
                    glucoseLog.setLatest(Constants.BOOLEAN_TRUE);
                    patientTracker.setGlucoseValue(assessmentDto.getGlucoseLog().getGlucoseValue());
                    patientTracker.setGlucoseUnit(assessmentDto.getGlucoseLog().getGlucoseUnit());
                    patientTracker.setGlucoseType(assessmentDto.getGlucoseLog().getGlucoseType());
                }
            }
            glucoseLog = glucoseLogService.addGlucoseLog(glucoseLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE);
            response.setGlucoseLog(new GlucoseLogDTO(glucoseLog.getGlucoseType(), glucoseLog.getGlucoseValue(),
                    glucoseLog.getGlucoseUnit()));
            if (UnitConstants.IMPERIAL.equals(assessmentDto.getUnitMeasurement()) && !Objects.isNull(response.getGlucoseLog().getGlucoseValue())) {
                response.getGlucoseLog().setGlucoseValue(ConversionUtil.convertMmolToMgDl(response.getGlucoseLog().getGlucoseValue()));
                response.getGlucoseLog().setGlucoseUnit(Constants.MG_DL);
            }
        }
        return glucoseLog;
    }

    /**
     * Constructs bp log information for the patient.
     *
     * @param assessmentDto - assessment dto
     * @param response      - assessment response dto
     * @param riskLevel     - risk level
     * @return BpLog - entity
     */
    private BpLog constructBpLog(AssessmentDTO assessmentDto, AssessmentResponseDTO response, String riskLevel, boolean isLatestAssessment) {
        Logger.logInfo("In AssessmentServiceImpl, constructing bp log information");
        BpLog bpLog = constructBpLog(assessmentDto, riskLevel);
        bpLog.setLatest(isLatestAssessment);
        bpLog = bpLogService.addBpLog(bpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE);
        response.setBpLog(new BpLogDTO(bpLog.getAvgSystolic(), bpLog.getAvgDiastolic(), bpLog.getBmi(),
                bpLog.getCvdRiskLevel(), bpLog.getCvdRiskScore()));
        return bpLog;
    }

    /**
     * Updates the treatment plan for patient.
     *
     * @param patientTracker       - entity
     * @param assessmentDto        - assessment dto
     * @param patientTreatmentPlan - entity
     * @return patientTracker - entity
     */
    private PatientTracker updateTreatmentPlan(PatientTracker patientTracker, AssessmentDTO assessmentDto,
                                               PatientTreatmentPlan patientTreatmentPlan, boolean isLatestRecord) {
        Logger.logInfo("In AssessmentServiceImpl, updating treatment plan information");
        if (isLatestRecord) {
            Date nextBPAssessmentDate = patientTreatmentPlanService
                    .getTreatmentPlanFollowupDateForAssessment(patientTreatmentPlan.getBpCheckFrequency(), Constants.DEFAULT, assessmentDto.getLastLoggedDate());
            patientTracker.setNextBpAssessmentDate(nextBPAssessmentDate);
        }

        if (CommonUtil.isGlucoseLogGiven(assessmentDto.getGlucoseLog())) {
            Date nextBGAssessmentDate = patientTreatmentPlanService
                    .getTreatmentPlanFollowupDateForAssessment(patientTreatmentPlan.getBgCheckFrequency(), Constants.DEFAULT, assessmentDto.getLastLoggedDate());
            SimpleDateFormat formatter = new SimpleDateFormat(Constants.DATE_FORMAT_YYYY_MM_DD);
            if (!Objects.isNull(nextBGAssessmentDate) && isLatestRecord) {
                patientTracker.setNextBgAssessmentDate(nextBGAssessmentDate);
            } else if (!Objects.isNull(nextBGAssessmentDate) && !Objects.isNull(patientTracker.getNextBgAssessmentDate())
                    && !(Constants.ZERO > formatter.format(nextBGAssessmentDate).compareTo(formatter.format(patientTracker.getNextBgAssessmentDate())))) {
                patientTracker.setNextBgAssessmentDate(nextBGAssessmentDate);
            }
        }
        return patientTracker;
    }

    /**
     * To construct the Bp and glucose valuse in patient tracker.
     *
     * @param patientTracker - entity
     * @param assessmentDto  - AssessmentDTO
     */
    public PatientTracker constructPatientTracker(PatientTracker patientTracker, AssessmentDTO assessmentDto) {
        if (!Objects.isNull(assessmentDto.getBpLog())) {
            Logger.logInfo("In AssessmentServiceImpl, constructing patient tracker information");
            BpLog bpLog = assessmentDto.getBpLog();
            if (!Objects.isNull(bpLog.getUnitMeasurement())
                    && bpLog.getUnitMeasurement().equals(UnitConstants.IMPERIAL)) {
                bpLog = SpiceUtil.convertBpLogUnits(bpLog, UnitConstants.METRIC);
            }
            patientTracker.setAvgDiastolic(bpLog.getAvgDiastolic());
            patientTracker.setAvgSystolic(bpLog.getAvgSystolic());
            patientTracker.setAvgPulse(bpLog.getAvgPulse());
            patientTracker.setHeight(bpLog.getHeight());
            patientTracker.setWeight(bpLog.getWeight());
            patientTracker.setBmi(bpLog.getBmi());
        }
        patientTracker.setCvdRiskScore(assessmentDto.getCvdRiskScore());
        patientTracker.setCvdRiskLevel(assessmentDto.getCvdRiskLevel());
        if (CommonUtil.isGlucoseLogGiven(assessmentDto.getGlucoseLog())) {
            patientTracker.setGlucoseValue(assessmentDto.getGlucoseLog().getGlucoseValue());
            patientTracker.setGlucoseUnit(assessmentDto.getGlucoseLog().getGlucoseUnit());
            patientTracker.setGlucoseType(assessmentDto.getGlucoseLog().getGlucoseType());
        }

        if (!StringUtils.isEmpty(assessmentDto.getVillage())) {
            patientTracker.setVillage(assessmentDto.getVillage());
        }
        return patientTracker;
    }

    /**
     * Calculate the risk level of the patient.
     *
     * @param assessment     - assessment dto
     * @param patientTracker - entity
     * @return String risklevel
     */
    public String calculateRiskLevel(AssessmentDTO assessment, PatientTracker patientTracker) {
        Logger.logInfo("In AssessmentServiceImpl, calculate risk level");
        RiskAlgorithmDTO riskAlgorithmDto = new RiskAlgorithmDTO();
        riskAlgorithmDto.setPatientTrackId(assessment.getPatientTrackId());
        if (CommonUtil.isGlucoseLogGiven(assessment.getGlucoseLog())) {
            riskAlgorithmDto.setGlucoseType(assessment.getGlucoseLog().getGlucoseType());
            riskAlgorithmDto.setGlucoseValue(assessment.getGlucoseLog().getGlucoseValue());
        }
        if (!Objects.isNull(assessment.getBpLog())) {
            riskAlgorithmDto.setAvgDiastolic(assessment.getBpLog().getAvgDiastolic());
            riskAlgorithmDto.setAvgSystolic(assessment.getBpLog().getAvgSystolic());
        }
        riskAlgorithmDto.setIsPregnant(patientTracker.getIsPregnant());
        riskAlgorithmDto.setRiskLevel(patientTracker.getRiskLevel());
        if (!Objects.isNull(assessment.getSymptoms())) {
            riskAlgorithmDto.setSymptoms(
                    assessment.getSymptoms().stream().map(SymptomDTO::getSymptomId).collect(Collectors.toSet()));
        }
        return riskAlgorithm.getRiskLevelInAssessmentDbm(riskAlgorithmDto);
    }

    /**
     * Constructs a BpLog from assessmentDTO.
     *
     * @param assessmentDTO - AssessmentDTO
     * @param riskLevel     - risk level
     * @return BpLog - entity
     */
    public BpLog constructBpLog(AssessmentDTO assessmentDTO, String riskLevel) {
        Logger.logInfo("In AssessmentServiceImpl, constructing bp log information");
        BpLog bpLog = assessmentDTO.getBpLog();
        bpLog.setCvdRiskScore(assessmentDTO.getCvdRiskScore());
        bpLog.setCvdRiskLevel(assessmentDTO.getCvdRiskLevel());
        bpLog.setIsRegularSmoker(assessmentDTO.getIsRegularSmoker());
        bpLog.setType(Constants.ASSESSMENT);
        bpLog.setPatientTrackId(assessmentDTO.getPatientTrackId());
        bpLog.setRiskLevel(riskLevel);
        bpLog.setLatest(Constants.BOOLEAN_TRUE);
        bpLog.setBpTakenOn(Objects.isNull(bpLog.getBpTakenOn()) ? new Date() : bpLog.getBpTakenOn());
        if (!Objects.isNull(assessmentDTO.getUnitMeasurement())) {
            bpLog.setUnitMeasurement(assessmentDTO.getUnitMeasurement());
        }
        if (!Objects.isNull(assessmentDTO.getAssessmentLocation()) && !assessmentDTO.getAssessmentLocation().isEmpty()) {
            if (assessmentDTO.getAssessmentLocation().containsKey(Constants.ASSESSMENT_CATEGORY)) {
                bpLog.setAssessmentCategory(assessmentDTO.getAssessmentLocation().get(Constants.ASSESSMENT_CATEGORY));
            }
            if (assessmentDTO.getAssessmentLocation().containsKey(Constants.ASSESSMENT_TYPE)) {
                bpLog.setAssessmentType(assessmentDTO.getAssessmentLocation().get(Constants.ASSESSMENT_TYPE));
            }
        }

        bpLog.setTenantId(assessmentDTO.getTenantId());
        return bpLog;
    }

    /**
     * Constructs Glucose log from assessmentDTO.
     *
     * @param assessmentDto - AssessmentDTO
     * @return GlucoseLog - entity
     */
    public GlucoseLog constructGlucoseLog(AssessmentDTO assessmentDto) {
        Logger.logInfo("In AssessmentServiceImpl, creating glucose log information");
        GlucoseLog glucoseLog = assessmentDto.getGlucoseLog();
        glucoseLog.setPatientTrackId(assessmentDto.getPatientTrackId());
        glucoseLog.setType(Constants.ASSESSMENT);
        glucoseLog.setLatest(Constants.BOOLEAN_TRUE);
        glucoseLog.setTenantId(assessmentDto.getTenantId());
        return glucoseLog;
    }

    /**
     * Creates a red risk notification for a patient.
     *
     * @param patientTracker - entity
     * @param bpLogId        - bpLog id
     * @param glucoseLogId   - glucoseLog id
     * @return RedRiskNotification - entity
     */
    public RedRiskNotification createRedRiskNotification(PatientTracker patientTracker, Long bpLogId, Long glucoseLogId,
                                                         Long assessmentLogId) {
        Logger.logInfo("In AssessmentServiceImpl, creating red risk notification information");
        RedRiskNotification redRiskNotification = new RedRiskNotification();
        redRiskNotification.setPatientTrackId(patientTracker.getId());
        redRiskNotification.setBpLogId(bpLogId);
        redRiskNotification.setGlucoseLogId(glucoseLogId);
        redRiskNotification.setTenantId(patientTracker.getTenantId());
        redRiskNotification.setAssessmentLogId(assessmentLogId);
        redRiskNotification.setStatus(Constants.NEW);
        return redRiskNotificationRepository.save(redRiskNotification);
    }

    /**
     * Create a patient symptoms.
     *
     * @param symptomDtos      - set of SymptomDTO
     * @param bpLogId          - bpLog id
     * @param glucoseLogId     - glucoseLog id
     * @param patientTrackerId - patientTracker id
     */
    public List<PatientSymptom> createPatientSymptoms(List<SymptomDTO> symptomDtos, Long bpLogId, Long glucoseLogId,
                                                      Long patientTrackerId, Long assessmentLogId, Long assessmentTenantId, Long tenantId) {
        Logger.logInfo("In AssessmentServiceImpl, creating patient symptoms information");
        List<PatientSymptom> patientSymptomList = new ArrayList<>();

        for (SymptomDTO symptom : symptomDtos) {
            PatientSymptom patientSymptom = new PatientSymptom();
            if (Constants.DIABETES.equals(symptom.getType()) && !Objects.isNull(glucoseLogId)) {
                patientSymptom.setGlucoseLogId(glucoseLogId);
            }
            patientSymptom.setBpLogId(bpLogId);
            patientSymptom.setType(symptom.getType());
            patientSymptom.setName(symptom.getName());
            patientSymptom.setSymptomId(symptom.getSymptomId());
            patientSymptom.setOtherSymptom(symptom.getOtherSymptom());
            patientSymptom.setPatientTrackId(patientTrackerId);
            patientSymptom.setAssessmentLogId(assessmentLogId);
            patientSymptom.setAssessmentTenantId(assessmentTenantId);
            patientSymptomList.add(patientSymptom);
            patientSymptom.setTenantId(tenantId);
        }
        return patientSymptomService.addPatientSymptoms(patientSymptomList);
    }

    /**
     * Creates the patient compliances.
     *
     * @param compliances     - set of complainces dto
     * @param bpLogId         - bp log id
     * @param patientTrackId  - patient track id
     * @param assessmentLogId - assessment log id
     */
    public List<PatientMedicalCompliance> createPatientCompliances(List<ComplianceDTO> compliances, Long bpLogId,
                                                                   Long patientTrackId, Long assessmentLogId, Long assessmentTennantId, Long tenantId) {
        Logger.logInfo("In AssessmentServiceImpl, creating patient complainces information");
        List<PatientMedicalCompliance> patientMedicalCompliances = new ArrayList<>();
        for (ComplianceDTO compliance : compliances) {
            PatientMedicalCompliance patientMedicalCompliance = new PatientMedicalCompliance();
            patientMedicalCompliance.setBpLogId(bpLogId);
            patientMedicalCompliance.setComplianceId(compliance.getComplianceId());
            patientMedicalCompliance.setPatientTrackId(patientTrackId);
            patientMedicalCompliance.setName(compliance.getName());
            patientMedicalCompliance.setAssessmentLogId(assessmentLogId);
            patientMedicalCompliance.setTenantId(tenantId);
            patientMedicalCompliance.setOtherCompliance(compliance.getOtherCompliance());
            patientMedicalCompliance.setAssessmentTenantId(assessmentTennantId);
            patientMedicalCompliances.add(patientMedicalCompliance);
        }
        return patientMedicalComplianceService.addPatientMedicalCompliance(patientMedicalCompliances);
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    public BpLog createAssessmentBpLog(BpLog bpLog) {
        Logger.logInfo("In AssessmentServiceImpl, creating assessment bp log information");
        validateBpLog(bpLog);
        BpLog existingBpLog = bpLogService.findFirstByPatientTrackIdAndIsDeletedOrderByBpTakenOnDesc(
                bpLog.getPatientTrackId(), Constants.BOOLEAN_FALSE);

        bpLog.setType(Constants.ASSESSMENT);
        SimpleDateFormat formatter = new SimpleDateFormat(Constants.DATE_FORMAT_YYYY_MM_DD);
        if (!Objects.isNull(bpLog.getBpTakenOn()) && (Constants.ZERO > formatter.format(bpLog.getBpTakenOn()).compareTo(formatter.format(new Date())))) {
            bpLog.setOldRecord(Constants.BOOLEAN_TRUE);
        }
        if (!Objects.isNull(existingBpLog) && !Objects.isNull(existingBpLog.getBpTakenOn())
                && !Objects.isNull(bpLog.getBpTakenOn())
                && (Constants.ZERO > bpLog.getBpTakenOn().compareTo(existingBpLog.getBpTakenOn()))) {
            bpLog.setLatest(Constants.BOOLEAN_FALSE);
            bpLogService.addBpLog(bpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE);
            patientAssessmentRepository.save(new PatientAssessment(bpLog.getId(), null, Constants.ASSESSMENT,
                    bpLog.getTenantId(), bpLog.getPatientTrackId(), bpLog.getAssessmentTenantId(), null));
        } else {
            bpLog = getBpLog(bpLog, existingBpLog);
        }
        return bpLog;
    }

    /**
     * Used to construct and got the bplog
     * @param bpLog
     * @param existingBpLog
     * @return BpLog
     */
    private BpLog getBpLog(BpLog bpLog, BpLog existingBpLog) {
        PatientTracker patientTracker = patientTrackerService.getPatientTrackerById(bpLog.getPatientTrackId());
        String riskLevel = patientTracker.getRiskLevel();
        bpLog.setLatest(Constants.BOOLEAN_TRUE);
        if (Constants.ENROLLED.equals(patientTracker.getPatientStatus()) && patientTracker.isInitialReview()
                && !patientTracker.isRedRiskPatient()) {
            AssessmentDTO assessmentDto = new AssessmentDTO();
            assessmentDto.setPatientTrackId(bpLog.getPatientTrackId());
            assessmentDto.setBpLog(bpLog);
            riskLevel = calculateRiskLevel(assessmentDto, patientTracker);
            if (Constants.HIGH.equalsIgnoreCase(riskLevel)) {
                bpLog.setRedRiskPatient(Boolean.TRUE);
            }
        }
        bpLog.setRiskLevel(RED_RISK_LEVEL_LIST.contains(riskLevel) ? Constants.MODERATE : riskLevel);
        bpLog = bpLogService.addBpLog(bpLog, Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE);
        patientAssessmentRepository.save(new PatientAssessment(bpLog.getId(), null, Constants.ASSESSMENT,
                bpLog.getTenantId(), bpLog.getPatientTrackId(), bpLog.getAssessmentTenantId(), null));
        if (Constants.HIGH.equals(riskLevel)) {
            addRedRiskNotification(patientTracker, Objects.nonNull(existingBpLog) ? existingBpLog.getId() : null,
                    null, null, null);
        }
        return bpLog;
    }

    /**
     * Validates BpLog information.
     *
     * @param bpLog - entity
     */
    private void validateBpLog(BpLog bpLog) {
        Logger.logInfo("In AssessmentServiceImpl, validating bp log information");
        if (Objects.isNull(bpLog)) {
            throw new BadRequestException(1000);
        }

        if (Objects.isNull(bpLog.getAvgDiastolic()) || Objects.isNull(bpLog.getAvgSystolic())
                || Objects.isNull(bpLog.getIsRegularSmoker())) {
            throw new DataNotAcceptableException(8002);
        }

        if (Objects.isNull(bpLog.getPatientTrackId())) {
            throw new DataNotFoundException(1252);
        }
    }

    /**
     * To add red risk notification.
     *
     * @param patientTracker           - entity
     * @param bpLogId                  - bp log id
     * @param glucoseId                - glucose id
     * @param assessmentLogId          - assessment log id
     * @param fhirAssessmentRequestDto
     */
    public void addRedRiskNotification(PatientTracker patientTracker, Long bpLogId, Long glucoseId,
                                       Long assessmentLogId, FhirAssessmentRequestDto fhirAssessmentRequestDto) {
        Logger.logInfo("In AssessmentServiceImpl, adding red risk notification information");
        patientTracker.setRedRiskPatient(Constants.BOOLEAN_TRUE);

        RedRiskNotification notification = createRedRiskNotification(patientTracker, bpLogId, glucoseId,
                assessmentLogId);
        if(null != fhirAssessmentRequestDto){
            fhirAssessmentRequestDto.setRedRiskNotification(notification);
        }
        List<UserResponseDTO> users = userApiInterface.getUsersByRoleName(CommonUtil.getAuthToken(),
                UserSelectedTenantContextHolder.get(), Constants.ROLE_RED_RISK_USER).getBody();
        List<SmsDTO> smsDtos = new ArrayList<>();
        SMSTemplate smsTemplate = notificationApiInterface
                .getSmsTemplateValues(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), Constants.TEMPLATE_TYPE_RED_RISK)
                .getBody();
        if (Objects.nonNull(users) && !users.isEmpty()) {
            users.stream().forEach(user -> {
                if (user.getTenantId() == UserSelectedTenantContextHolder.get()) {
                    smsDtos.add(new SmsDTO(smsTemplate.getBody(), user.getCountryCode() + user.getPhoneNumber(), user.getUsername(),
                            notification.getTenantId(), patientTracker.getPatientId(), notification.getId()));
                }
            });
        }
        notificationApiInterface.saveOutBoundSms(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(),
                smsDtos);
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    public GlucoseLog createAssessmentGlucoseLog(GlucoseLog glucoseLog) {
        Logger.logInfo("In AssessmentServiceImpl, creating assessment glucose log information");
        if (Objects.isNull(glucoseLog)) {
            throw new DataNotFoundException(1000);
        }
        GlucoseLog existingGlucoseLog = glucoseLogService.findFirstByPatientTrackIdAndIsDeletedOrderByBgTakenOnDesc(
                glucoseLog.getPatientTrackId(), Constants.BOOLEAN_FALSE);

        glucoseLog.setType(Constants.ASSESSMENT);
        SimpleDateFormat formatter = new SimpleDateFormat(Constants.DATE_FORMAT_YYYY_MM_DD);
        if (!Objects.isNull(glucoseLog.getBgTakenOn())
                && (Constants.ZERO > formatter.format(glucoseLog.getBgTakenOn()).compareTo(formatter.format(new Date())))) {
            glucoseLog.setOldRecord(Constants.BOOLEAN_TRUE);
        }
        CommonUtil.convertGlucoseLogUnit(UserContextHolder.getUserDto().getCountry().getUnitMeasurement(), glucoseLog);
        if (!Objects.isNull(existingGlucoseLog) && !Objects.isNull(glucoseLog.getBgTakenOn())
                && !Objects.isNull(existingGlucoseLog.getBgTakenOn())
                && (Constants.ZERO > glucoseLog.getBgTakenOn().compareTo(existingGlucoseLog.getBgTakenOn()))) {
            glucoseLog.setType(Constants.ASSESSMENT);
            glucoseLog = glucoseLogService.addGlucoseLog(glucoseLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE);
            patientAssessmentRepository.save(new PatientAssessment(null, glucoseLog.getId(), Constants.ASSESSMENT,
                    glucoseLog.getTenantId(), glucoseLog.getPatientTrackId(), glucoseLog.getAssessmentTenantId(), null));
        } else {
            PatientTracker patientTracker = patientTrackerService.getPatientTrackerById(glucoseLog.getPatientTrackId());
            String riskLevel = patientTracker.getRiskLevel();
            glucoseLog.setLatest(Constants.BOOLEAN_TRUE);
            if (Constants.ENROLLED.equals(patientTracker.getPatientStatus()) && patientTracker.isInitialReview()
                    && !patientTracker.isRedRiskPatient()) {
                AssessmentDTO assessmentDto = new AssessmentDTO();
                assessmentDto.setPatientTrackId(glucoseLog.getPatientTrackId());
                assessmentDto.setGlucoseLog(glucoseLog);
                riskLevel = calculateRiskLevel(assessmentDto, patientTracker);
                riskLevel = RED_RISK_LEVEL_LIST.contains(riskLevel) ? Constants.MODERATE : riskLevel;
            }
            patientTracker.setRiskLevel(riskLevel);
            glucoseLog = glucoseLogService.addGlucoseLog(glucoseLog, Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE);
            patientAssessmentRepository.save(new PatientAssessment(null, glucoseLog.getId(), Constants.ASSESSMENT,
                    glucoseLog.getTenantId(), glucoseLog.getPatientTrackId(), glucoseLog.getAssessmentTenantId(), null));

            if (!Objects.isNull(riskLevel) && riskLevel.equals(Constants.HIGH)) {
                addRedRiskNotification(patientTracker, null, glucoseLog.getId(), null, null);
            }
        }
        return glucoseLog;
    }

    @Override
    public void clearApiPermissions() {
        Logger.logInfo("In AssessmentServiceImpl, clearing api permission");
        authenticationFilter.apiPermissionMap.clear();
    }

    /**
     * This method is used to create a pregnancy symptoms.
     *
     * @param pregnancyAncDTO          - set of pregnancyAncDTO
     * @param bpLogId                  - bpLog id
     * @param patientTrackerId         - patientTracker id
     * @param assessmentLogId          - assessmentLog id
     * @param fhirAssessmentRequestDto - fhirAssessment object
     */
    public Boolean setPregnancySymptoms(PregnancyAncDTO pregnancyAncDTO, Long bpLogId, Long patientTrackerId, Long assessmentLogId,
                                        Long assessmentTenantId, Long glucoseLogId, Long tenantId, FhirAssessmentRequestDto fhirAssessmentRequestDto) {
		Boolean redRisk = null;
        if (!Objects.isNull(pregnancyAncDTO) && !Objects.isNull(pregnancyAncDTO.getPregnancySymptoms()) && !pregnancyAncDTO.getPregnancySymptoms().isEmpty()) {
            List<PatientSymptom> pregnancySymptomList = new ArrayList<>();
            List<PregnancySymptomsDTO> pregnancySymptomsList = pregnancyAncDTO.getPregnancySymptoms();
            PatientPregnancyDetails pregnancyDetails = pregnancyDetailsRepository.findByPatientTrackIdAndIsLatestAndIsDeleted(patientTrackerId, Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE);
            Long  patientPregnancyId = Objects.isNull(pregnancyDetails) ? null : pregnancyDetails.getId();
            redRisk = Boolean.FALSE;
            for (PregnancySymptomsDTO symptom : pregnancySymptomsList) {
                PatientSymptom patientSymptom = new PatientSymptom();
                patientSymptom.setBpLogId(bpLogId);
                patientSymptom.setType(Constants.PREGNANCY_SYMPTOMS);
                patientSymptom.setName(symptom.getName());
                patientSymptom.setSymptomId(symptom.getId());
                patientSymptom.setPatientTrackId(patientTrackerId);
                patientSymptom.setAssessmentLogId(assessmentLogId);
                patientSymptom.setAssessmentTenantId(assessmentTenantId);
                patientSymptom.setGlucoseLogId(glucoseLogId);
                patientSymptom.setTenantId(tenantId);
                patientSymptom.setPatientPregnancyId(patientPregnancyId);
                if (symptom.getName().equals(Constants.OTHER)) {
                    patientSymptom.setOtherSymptom(pregnancyAncDTO.getPregnancyOtherSymptoms());
                }
                pregnancySymptomList.add(patientSymptom);
                redRisk = !symptom.getName().equals(Constants.NO_SYMPTOMS);
            }
            List<PatientSymptom> savedPatientSymptomList = patientSymptomService.addPatientSymptoms(pregnancySymptomList);
            if (!Objects.isNull(pregnancyDetails)) {
                pregnancyDetails.setIsDangerSymptom(redRisk);
                PatientPregnancyDetails patientPregnancyDetails = pregnancyDetailsRepository.save(pregnancyDetails);
                if(null != fhirAssessmentRequestDto){
                    fhirAssessmentRequestDto.setPatientPregnancyDetails(patientPregnancyDetails);
                }
            }
            if(null != fhirAssessmentRequestDto){
                fhirAssessmentRequestDto.setPatientSymptomList(savedPatientSymptomList);
            }
        }
        return redRisk;
    }

    /**
     * Constructs Patient pregnancy response information.
     *
     * @param assessmentDto  - assessment dto
     * @param response       - assessment response dto
     * @param patientTracker - entity
     */
    private void constructPatientPregnancyResponse(AssessmentDTO assessmentDto, AssessmentResponseDTO response, PatientTracker patientTracker) {
        Logger.logInfo("In AssessmentServiceImpl, constructing patient pregnancy response");
        PregnancyAncDTO pregnancyAncResponse = assessmentDto.getPregnancyAnc();
        if (!Objects.isNull(pregnancyAncResponse)) {
            pregnancyAncResponse.setIsPregnant(patientTracker.getIsPregnant());
            pregnancyAncResponse.setLastMenstrualPeriodDate(pregnancyAncResponse.getLastMenstrualPeriodDate());
            if (!Objects.isNull(patientTracker.getConfirmDiagnosis())) {
                pregnancyAncResponse.setIsGestationalDiabetes(patientTracker.getConfirmDiagnosis()
                        .stream().anyMatch(diagnosis -> Objects.equals(diagnosis, Constants.GESTATIONAL_DIABETES)));
            }
            response.setPregnancyAnc(pregnancyAncResponse);
        }
    }

    /**
     * This method adds the mental health QA for patient.
     *
     * @param assessmentDto         - assessment dto
     * @param patientTracker        - patient tracker entity
     * @param assessmentResponseDTO - assessment response dto
     */
    private MentalHealth addMentalHealth(AssessmentDTO assessmentDto, PatientTracker patientTracker, AssessmentResponseDTO assessmentResponseDTO) {
        boolean createMentalHealth = (!Objects.isNull(assessmentDto.getPhq4()) && !Objects.isNull(assessmentDto.getPhq4().getPhq4MentalHealth()))
                || (!Objects.isNull(assessmentDto.getPhq9()) && !Objects.isNull(assessmentDto.getPhq9().getPhq9MentalHealth()))
                || (!Objects.isNull(assessmentDto.getGad7()) && !Objects.isNull(assessmentDto.getGad7().getGad7MentalHealth()));
        if (createMentalHealth) {
            MentalHealth mentalHealth = new MentalHealth();
            if (!Objects.isNull(assessmentDto.getPhq4()) && !Objects.isNull(assessmentDto.getPhq4().getPhq4MentalHealth())) {
                mentalHealth.setPhq4Score(assessmentDto.getPhq4().getPhq4Score());
                mentalHealth.setPhq4RiskLevel(assessmentDto.getPhq4().getPhq4RiskLevel());
                mentalHealth.setPhq4MentalHealth(assessmentDto.getPhq4().getPhq4MentalHealth());
                mentalHealthService.setPhq4Score(mentalHealth);
                patientTracker.setPhq4FirstScore(mentalHealth.getPhq4FirstScore());
                patientTracker.setPhq4SecondScore(mentalHealth.getPhq4SecondScore());
                patientTracker.setPhq4RiskLevel(mentalHealth.getPhq4RiskLevel());
                patientTracker.setPhq4Score(mentalHealth.getPhq4Score());
                MentalHealthDTO phq4Response = new MentalHealthDTO();
                phq4Response.setPhq4Score(mentalHealth.getPhq4Score());
                phq4Response.setPhq4RiskLevel(mentalHealth.getPhq4RiskLevel());
                assessmentResponseDTO.setPhq4(phq4Response);
            }
            if (!Objects.isNull(assessmentDto.getPhq9()) && !Objects.isNull(assessmentDto.getPhq9().getPhq9MentalHealth())) {
                mentalHealth.setPhq9Score(assessmentDto.getPhq9().getPhq9Score());
                mentalHealth.setPhq9RiskLevel(riskLevelAlgorithm.calculatePhq9RiskLevel(mentalHealth.getPhq9Score()));
                mentalHealth.setPhq9MentalHealth(assessmentDto.getPhq9().getPhq9MentalHealth());
                patientTracker.setPhq9RiskLevel(mentalHealth.getPhq9RiskLevel());
                patientTracker.setPhq9Score(mentalHealth.getPhq9Score());
                MentalHealthDTO phq9Response = new MentalHealthDTO();
                phq9Response.setPhq9Score(mentalHealth.getPhq9Score());
                phq9Response.setPhq9RiskLevel(mentalHealth.getPhq9RiskLevel());
                assessmentResponseDTO.setPhq9(phq9Response);
            }
            if (!Objects.isNull(assessmentDto.getGad7()) && !Objects.isNull(assessmentDto.getGad7().getGad7MentalHealth())) {
                mentalHealth.setGad7Score(assessmentDto.getGad7().getGad7Score());
                mentalHealth.setGad7RiskLevel(riskLevelAlgorithm.calculateGad7RiskLevel(mentalHealth.getGad7Score()));
                mentalHealth.setGad7MentalHealth(assessmentDto.getGad7().getGad7MentalHealth());
                patientTracker.setGad7RiskLevel(mentalHealth.getGad7RiskLevel());
                patientTracker.setGad7Score(mentalHealth.getGad7Score());
                MentalHealthDTO gad7Response = new MentalHealthDTO();
                gad7Response.setGad7Score(mentalHealth.getGad7Score());
                gad7Response.setGad7RiskLevel(mentalHealth.getGad7RiskLevel());
                assessmentResponseDTO.setGad7(gad7Response);
            }
            mentalHealth.setPatientTrackId(patientTracker.getId());
            mentalHealth.setTenantId(assessmentDto.getTenantId());
            mentalHealth.setLatest(Constants.BOOLEAN_TRUE);
            mentalHealth.setAssessmentDate(Objects.isNull(assessmentDto.getLastLoggedDate()) ? new Date() : assessmentDto.getLastLoggedDate());
            mentalHealth.setType(Constants.ASSESSMENT);
            mentalHealth = mentalHealthService.createMentalHealth(mentalHealth, patientTracker, Constants.BOOLEAN_TRUE);
            return mentalHealth;
        }
        return null;
    }

    /**
     * This method adds the mental health QA for patient.
     *
     * @param assessmentDto         - assessment dto
     * @param patientTracker        - patient tracker entity
     * @param assessmentResponseDTO - assessment response dto
     */
    private Long addMentalHealthOffline(AssessmentDTO assessmentDto, PatientTracker patientTracker, AssessmentResponseDTO assessmentResponseDTO, boolean isLatest) {
        boolean createMentalHealth = (!Objects.isNull(assessmentDto.getPhq4()) && !Objects.isNull(assessmentDto.getPhq4().getPhq4MentalHealth()))
                || (!Objects.isNull(assessmentDto.getPhq9()) && !Objects.isNull(assessmentDto.getPhq9().getPhq9MentalHealth()))
                || (!Objects.isNull(assessmentDto.getGad7()) && !Objects.isNull(assessmentDto.getGad7().getGad7MentalHealth()));
        if (createMentalHealth) {
            MentalHealth mentalHealth = new MentalHealth();
            if (!Objects.isNull(assessmentDto.getPhq4()) && !Objects.isNull(assessmentDto.getPhq4().getPhq4MentalHealth())) {
                mentalHealth.setPhq4Score(assessmentDto.getPhq4().getPhq4Score());
                mentalHealth.setPhq4RiskLevel(assessmentDto.getPhq4().getPhq4RiskLevel());
                mentalHealth.setPhq4MentalHealth(assessmentDto.getPhq4().getPhq4MentalHealth());
                mentalHealthService.setPhq4Score(mentalHealth);
                MentalHealthDTO phq4Response = new MentalHealthDTO();
                phq4Response.setPhq4Score(mentalHealth.getPhq4Score());
                phq4Response.setPhq4RiskLevel(mentalHealth.getPhq4RiskLevel());
                assessmentResponseDTO.setPhq4(phq4Response);
            }
            if (!Objects.isNull(assessmentDto.getPhq9()) && !Objects.isNull(assessmentDto.getPhq9().getPhq9MentalHealth())) {
                mentalHealth.setPhq9Score(assessmentDto.getPhq9().getPhq9Score());
                mentalHealth.setPhq9RiskLevel(riskLevelAlgorithm.calculatePhq9RiskLevel(mentalHealth.getPhq9Score()));
                mentalHealth.setPhq9MentalHealth(assessmentDto.getPhq9().getPhq9MentalHealth());
                MentalHealthDTO phq9Response = new MentalHealthDTO();
                phq9Response.setPhq9Score(mentalHealth.getPhq9Score());
                phq9Response.setPhq9RiskLevel(mentalHealth.getPhq9RiskLevel());
                assessmentResponseDTO.setPhq9(phq9Response);
            }
            if (!Objects.isNull(assessmentDto.getGad7()) && !Objects.isNull(assessmentDto.getGad7().getGad7MentalHealth())) {
                mentalHealth.setGad7Score(assessmentDto.getGad7().getGad7Score());
                mentalHealth.setGad7RiskLevel(riskLevelAlgorithm.calculateGad7RiskLevel(mentalHealth.getGad7Score()));
                mentalHealth.setGad7MentalHealth(assessmentDto.getGad7().getGad7MentalHealth());
                MentalHealthDTO gad7Response = new MentalHealthDTO();
                gad7Response.setGad7Score(mentalHealth.getGad7Score());
                gad7Response.setGad7RiskLevel(mentalHealth.getGad7RiskLevel());
                assessmentResponseDTO.setGad7(gad7Response);
            }
            mentalHealth.setPatientTrackId(patientTracker.getId());
            mentalHealth.setTenantId(assessmentDto.getTenantId());
            mentalHealth.setLatest(isLatest);
            mentalHealth.setAssessmentDate(assessmentDto.getLastLoggedDate());
            mentalHealth.setType(Constants.ASSESSMENT);
            mentalHealth = mentalHealthService.createMentalHealth(mentalHealth, patientTracker, Constants.BOOLEAN_FALSE);
            return mentalHealth.getId();
        }
        return null;
    }
}
