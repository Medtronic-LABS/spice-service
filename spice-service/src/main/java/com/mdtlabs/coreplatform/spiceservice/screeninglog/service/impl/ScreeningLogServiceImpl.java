package com.mdtlabs.coreplatform.spiceservice.screeninglog.service.impl;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TimeZone;

import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPregnancyDetails;
import com.mdtlabs.coreplatform.common.util.DateUtil;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.PatientPregnancyDetailsRepository;
// import org.apache.commons.lang.StringUtils;
import com.mdtlabs.coreplatform.common.model.dto.SmsDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancyAncDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancySymptomsDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.UserResponseDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientSymptom;
import com.mdtlabs.coreplatform.common.model.entity.spice.RedRiskNotification;
import com.mdtlabs.coreplatform.spiceservice.NotificationApiInterface;
import com.mdtlabs.coreplatform.spiceservice.UserApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.repository.RedRiskNotificationRepository;
import com.mdtlabs.coreplatform.spiceservice.patientsymptom.service.PatientSymptomService;

import org.apache.commons.lang3.StringUtils;
import org.json.simple.JSONObject;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.FieldConstants;
import com.mdtlabs.coreplatform.common.UnitConstants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.model.dto.SmsDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.BioDataDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.BioMetricsDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.DiagnosisDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.GlucoseLogDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.OldMentalHealthDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.OldPhq4DTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.OldScreeningLogDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancyAncDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancySymptomsDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ScreeningLogDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ScreeningResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.UserResponseDTO;
import com.mdtlabs.coreplatform.common.model.entity.DeviceDetails;
import com.mdtlabs.coreplatform.common.model.entity.SMSTemplate;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.model.entity.spice.AccountWorkflow;
import com.mdtlabs.coreplatform.common.model.entity.spice.BpLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.BpLogDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealth;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealthDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientAssessment;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientDiagnosis;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientSymptom;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.model.entity.spice.RedRiskNotification;
import com.mdtlabs.coreplatform.common.model.entity.spice.ScreeningLog;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.common.util.ConversionUtil;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.NotificationApiInterface;
import com.mdtlabs.coreplatform.spiceservice.UserApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.repository.PatientAssessmentRepository;
import com.mdtlabs.coreplatform.spiceservice.bplog.service.BpLogService;
import com.mdtlabs.coreplatform.spiceservice.common.mapper.ScreeningMapper;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientDiagnosisRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.RedRiskNotificationRepository;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.devicedetails.service.DeviceDetailsService;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.service.MentalHealthService;
import com.mdtlabs.coreplatform.spiceservice.patientsymptom.service.PatientSymptomService;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.screeninglog.repository.ScreeningLogRepository;
import com.mdtlabs.coreplatform.spiceservice.screeninglog.service.ScreeningLogService;

/**
 * <p>
 * This class implements the screening log service interface and contains actual
 * business logic to perform operations on screening log entity.
 * </p>
 *
 * @author Karthick Murugesan created on Jun 30, 2022
 */
@Service
public class ScreeningLogServiceImpl implements ScreeningLogService {

    @Autowired
    private AdminApiInterface apiInterface;

    @Autowired
    private BpLogService bpLogService;

    @Autowired
    private CustomizedModulesService customizedModulesService;

    @Autowired
    private DeviceDetailsService deviceDetailsService;

    @Autowired
    private GlucoseLogService glucoseLogService;

    @Autowired
    private MentalHealthService mentalHealthService;

    private ModelMapper modelMapper = new ModelMapper();
    
    @Autowired
    private PatientDiagnosisRepository patientDiagnosisRepository;
    
    @Autowired
    private PatientTrackerService patientTrackerService;

    @Autowired
    private ScreeningLogRepository screeningLogRepository;
    
    @Autowired
    private ScreeningMapper screeningMapper;

    @Autowired
    private PatientAssessmentRepository patientAssessmentRepository;

    @Autowired
    private PatientSymptomService patientSymptomService;

    @Autowired
    private RedRiskNotificationRepository redRiskNotificationRepository;

    @Autowired
    private UserApiInterface userApiInterface;

    @Autowired
    private NotificationApiInterface notificationApiInterface;

    @Autowired
    private PatientPregnancyDetailsRepository pregnancyDetailsRepository;

    /**
     * {@inheritDoc}
     */
    @Transactional
    public ScreeningLog addScreeningLog(ScreeningLogDTO screeningLogDto) {
        Logger.logInfo("Creating new screening information");
        validateScreeningLogDto(screeningLogDto);
        Site site = validateScreeningLog(screeningLogDto);
        ScreeningLog screeningLogData = constructScreeningLogData(screeningLogDto, site);
        screeningLogData.setIsLatest(Constants.BOOLEAN_TRUE);
        screeningLogDto.setSiteId(site.getId());
        screeningLogDto.setCountryId(site.getCountryId());
        PatientTracker patientTracker = createPatientTracker(screeningLogDto, site);
        ScreeningLog screeningLogResponse = screeningLogRepository.save(screeningLogData);
        patientTracker.setScreeningLogId(screeningLogResponse.getId());
        MentalHealth mentalHealth = addMentalHealth(screeningLogDto, patientTracker, site.getTenantId());
        if (Objects.isNull(patientTracker.getId()) && !patientTracker.getPatientStatus().equals(Constants.ENROLLED)) {
            patientTracker = patientTrackerService.addOrUpdatePatientTracker(patientTracker);
        }
        PatientPregnancyDetails patientPregnancyDetails =  createOrUpdatePregnancyDetail(patientTracker, screeningLogDto, site.getTenantId());
        Long mentalHealthId = null;
        if(!Objects.isNull(mentalHealth)) {
            mentalHealth.setPatientTrackId(patientTracker.getId());
            mentalHealth.setLatest(Boolean.TRUE);
            mentalHealth.setType(Constants.SCREENING);
            mentalHealth = mentalHealthService.createMentalHealth(mentalHealth, patientTracker, Boolean.TRUE);
            mentalHealthId = mentalHealth.getId();
        }
        BpLog bpLog = createBpLog(screeningLogDto, patientTracker);
        bpLog.setScreeningId(screeningLogResponse.getId());
        bpLog.setTenantId(patientTracker.getTenantId());
        bpLogService.addBpLog(bpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE);
        GlucoseLog glucoseLog = addGlucoseLog(screeningLogDto, patientTracker, screeningLogResponse);
        screeningLogResponse.setPatientTrackId(patientTracker.getId());
        Long glucoseId = Objects.isNull(glucoseLog) ? null : glucoseLog.getId();
        Long assessmentLogId = patientAssessmentRepository.save(new PatientAssessment(bpLog.getId(), glucoseId, Constants.SCREENING,
                patientTracker.getTenantId(), patientTracker.getId(), bpLog.getAssessmentTenantId(), mentalHealthId)).getId();
        if (!Objects.isNull(screeningLogDto.getGlucoseLog()) && !Objects.isNull(screeningLogDto.getGlucoseLog().getDiabetes())){
            createGlucoseSymptoms(screeningLogDto, patientTracker, site.getTenantId(), bpLog.getId(), glucoseId, assessmentLogId);
        }
        if (Objects.nonNull(patientPregnancyDetails)) {
            setPregnancySymptoms(screeningLogDto.getPregnancyAnc(), bpLog.getId(), glucoseId, patientTracker,
                    assessmentLogId, patientPregnancyDetails.getId(), site.getTenantId());
        }
        checkScreeningLogDto(screeningLogDto, patientTracker);
        return screeningLogResponse;
    }

    /**
     * Checks screening log dot values and sets glucose log and creates customized
     * modules.
     *
     * @param screeningLogDto      - screening log dto
     * @param patientTracker       - entity
     */
    private void checkScreeningLogDto(ScreeningLogDTO screeningLogDto, PatientTracker patientTracker) {
        if (!Objects.isNull(screeningLogDto.getCustomizedWorkflows())
                && !screeningLogDto.getCustomizedWorkflows().isEmpty()) {
            customizedModulesService.createCustomizedModules(screeningLogDto.getCustomizedWorkflows(),
                    Constants.WORKFLOW_SCREENING, patientTracker.getId());
        }
    }

    /**
     * This method adds the glucoselog value for a patient.
     *
     * @param screeningLogDto      - screening log dto
     * @param patientTracker       - entity
     * @param screeningLogResponse - entity
     */
    private GlucoseLog addGlucoseLog(ScreeningLogDTO screeningLogDto, PatientTracker patientTracker,
                                     ScreeningLog screeningLogResponse) {
        GlucoseLog glucoseLog = null;
        if (CommonUtil.isGlucoseLogGiven(screeningLogDto.getGlucoseLog())) {
            glucoseLog = createGlucoseLog(screeningLogDto, patientTracker);
            glucoseLog.setScreeningId(screeningLogResponse.getId());
            glucoseLog.setTenantId(patientTracker.getTenantId());
            glucoseLogService.addGlucoseLog(glucoseLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE);
        }
        return glucoseLog;
    }

    /**
     * This method adds the mental health QA for patient.
     *
     * @param screeningLogDto - screening log dto
     * @param patientTracker  - patient tracker entity
     * @param siteTenantId    - site tenantId
     */
	private MentalHealth addMentalHealth(ScreeningLogDTO screeningLogDto, PatientTracker patientTracker, Long siteTenantId) {
        MentalHealth mentalHealth = null;
        boolean createMentalHealth = !Objects.isNull(screeningLogDto.getPhq4()) || !Objects.isNull(screeningLogDto.getSuicideScreener()) ||
                !Objects.isNull(screeningLogDto.getSubstanceAbuse());
        if (createMentalHealth) {
            mentalHealth = new MentalHealth();
            mentalHealth.setTenantId(patientTracker.getTenantId());
            mentalHealth.setAssessmentTenantId(siteTenantId);
            patientTrackerService.resetMentalHealthDetails(patientTracker);
            if (!Objects.isNull(screeningLogDto.getPhq4())) {
                mentalHealth.setPhq4Score(screeningLogDto.getPhq4().getPhq4Score());
                mentalHealth.setPhq4RiskLevel(screeningLogDto.getPhq4().getPhq4RiskLevel());
                mentalHealth.setPhq4MentalHealth(screeningLogDto.getPhq4().getPhq4MentalHealth());
                mentalHealthService.setPhq4Score(mentalHealth);
                patientTracker.setPhq4FirstScore(mentalHealth.getPhq4FirstScore());
                patientTracker.setPhq4SecondScore(mentalHealth.getPhq4SecondScore());
                patientTracker.setPhq4RiskLevel(mentalHealth.getPhq4RiskLevel());
                patientTracker.setPhq4Score(mentalHealth.getPhq4Score());
            }
            if (!Objects.isNull(screeningLogDto.getSuicideScreener())) {
                mentalHealth.setSuicideScreener(screeningLogDto.getSuicideScreener());
                mentalHealth.setSuicidalIdeation(screeningLogDto.getSuicidalIdeation());
                patientTracker.setSuicidalIdeation(mentalHealth.getSuicidalIdeation());
            }
            if (!Objects.isNull(screeningLogDto.getSubstanceAbuse())) {
                mentalHealth.setSubstanceAbuse(screeningLogDto.getSubstanceAbuse());
                mentalHealth.setCageAid(screeningLogDto.getCageAid());
                patientTracker.setCageAid(mentalHealth.getCageAid());
            }
        }
        return mentalHealth;
    }

    /**
     * Validate screening log dto values.
     *
     * @param screeningLogDto - screening log dto
     */
    private void validateScreeningLogDto(ScreeningLogDTO screeningLogDto) {
        if (Objects.isNull(screeningLogDto)) {
            Logger.logError("Request should not be empty");
            throw new BadRequestException(1000);
        }
        if (UnitConstants.IMPERIAL.equalsIgnoreCase(screeningLogDto.getUnitMeasurement())) {
            screeningLogDto.getBioMetrics().setHeight(
                    ConversionUtil.convertHeight(screeningLogDto.getBioMetrics().getHeight(), UnitConstants.IMPERIAL));
            screeningLogDto.getBioMetrics().setWeight(
                    ConversionUtil.convertWeight(screeningLogDto.getBioMetrics().getWeight(), UnitConstants.IMPERIAL));
        }
        CommonUtil.convertGlucoseLogUnit(screeningLogDto.getUnitMeasurement(), screeningLogDto.getGlucoseLog());
    }

    /**
     * This method is used to construct patient tracker.
     *
     * @param site            - entity
     * @param screeningLogDto - entity
     * @return PatientTracker - entity
     */
    private ScreeningLog constructScreeningLogData(ScreeningLogDTO screeningLogDto, Site site) {
        Logger.logInfo("Constructing screening log information");
        ScreeningLog screeningLog = new ScreeningLog();
        setScreeningLog(screeningLogDto, screeningLog);
        screeningMapper.mapScreeningLog(screeningLogDto, screeningLog, site);
        return screeningLog;
    }

    /**
     * This method is used to set screening log details.
     *
     * @param screeningLogDto - screening log dto
     * @param screeningLog    - screening log
     */
    private void setScreeningLog(ScreeningLogDTO screeningLogDto, ScreeningLog screeningLog) {
        Logger.logInfo("Adding screening log information");
        if (!Objects.isNull(screeningLogDto.getBioMetrics())) {
            screeningMapper.mapBiometricsData(screeningLog, screeningLogDto.getBioMetrics());
        }
        if (!Objects.isNull(screeningLogDto.getBioData())) {
            screeningMapper.screeningLogMapper(screeningLogDto, screeningLog);
        }
        if (!Objects.isNull(screeningLogDto.getBpLog())) {
            screeningMapper.mapBpLog(screeningLog, screeningLogDto.getBpLog());
        }
        if (CommonUtil.isGlucoseLogGiven(screeningLogDto.getGlucoseLog())) {
            screeningMapper.mapGlucoseLog(screeningLog, screeningLogDto.getGlucoseLog());
        }
    }

    /**
     * {@inheritDoc}
     */
    public BpLog createBpLog(ScreeningLogDTO screeningLogDto, PatientTracker patientTracker) {
        Logger.logInfo("Creating BP log information");
        BpLog bpLog = screeningLogDto.getBpLog();
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        modelMapper.map(screeningLogDto.getBioMetrics(), bpLog);
        bpLog.setType(Constants.SCREENING);
        bpLog.setCvdRiskScore(screeningLogDto.getCvdRiskScore());
        bpLog.setCvdRiskLevel(screeningLogDto.getCvdRiskLevel());
        bpLog.setPatientTrackId(patientTracker.getId());
        bpLog.setLatest(Constants.BOOLEAN_TRUE);
        return bpLog;
    }

    /**
     * {@inheritDoc}
     */
    public GlucoseLog createGlucoseLog(ScreeningLogDTO screeningLogDto, PatientTracker patientTracker) {
        Logger.logInfo("Creating glucose log information");
        GlucoseLog glucoseLog = screeningLogDto.getGlucoseLog();
        glucoseLog.setPatientTrackId(patientTracker.getId());
        glucoseLog.setType(Constants.SCREENING);
        glucoseLog.setLatest(Constants.BOOLEAN_TRUE);
        return glucoseLog;
    }

    /**
     * This method is used to validate screening log.
     *
     * @param screeningLog - screening log dto
     * @return Site - entity
     */
    private Site validateScreeningLog(ScreeningLogDTO screeningLog) {
        Logger.logInfo("Validating screening log information");

        if (Objects.isNull(screeningLog.getBpLog().getBpLogDetails())
                || Constants.TWO > screeningLog.getBpLog().getBpLogDetails().size()) {
            Logger.logError("Should have minimum two BpLog details");
            throw new BadRequestException(8001);
        }
        Site site = apiInterface
                .getSiteById(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), screeningLog.getSiteId())
                .getBody();
        if (Objects.isNull(site)) {
            Logger.logError("Site is invalid");
            throw new DataNotAcceptableException(9006);
        }
        screeningLog.getBpLog().setTenantId(site.getTenantId());
        screeningLog.getBpLog().setAssessmentTenantId(site.getTenantId());
        if (CommonUtil.isGlucoseLogGiven(screeningLog.getGlucoseLog())) {
            screeningLog.getGlucoseLog().setTenantId(site.getTenantId());
            screeningLog.getGlucoseLog().setAssessmentTenantId(site.getTenantId());
        }
        return site;

    }

    /**
     * This method is used to create patient tracker.
     *
     * @param screeningLog - entity
     * @return PatientTracker - entity
     */
    public PatientTracker createPatientTracker(ScreeningLogDTO screeningLog, Site site) {
        Logger.logInfo("Creating new patient tracker information");
        PatientTracker patientTracker = null;
        PatientTracker existingPatientTracker = patientTrackerService
            .findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted(screeningLog.getBioData().getNationalId(),
                    UserContextHolder.getUserDto().getCountry().getId(), Constants.BOOLEAN_FALSE);
        if (!Objects.isNull(existingPatientTracker)) {
            if (existingPatientTracker.getPatientStatus().equals(Constants.ENROLLED)) {
                updateBpAndGlucoseValues(existingPatientTracker, screeningLog);
                patientTracker = existingPatientTracker;
            } else {
                patientTracker = constructPatientTracker(existingPatientTracker, screeningLog, site);
            }
            if (!Objects.isNull(existingPatientTracker.getScreeningLogId())) {
                ScreeningLog screeningInfo = screeningLogRepository.findById(existingPatientTracker.getScreeningLogId())
                        .orElseThrow(() -> new DataNotFoundException(9007));
                screeningInfo.setIsLatest(Constants.BOOLEAN_FALSE);
                screeningLogRepository.save(screeningInfo);
            }
        } else {
            patientTracker = constructPatientTracker(new PatientTracker(), screeningLog, site);
        }
        return patientTracker;
    }

    /**
     * {@inheritDoc}
     */
    public PatientTracker constructPatientTracker(PatientTracker patientTracker, ScreeningLogDTO screeningLog,
            Site site) {
        Logger.logInfo("Constructing patient tracker information");
        screeningMapper.mapPatientTracker(patientTracker, screeningLog, site);
        updateBpAndGlucoseValues(patientTracker, screeningLog);
        patientTracker.setScreeningReferral(screeningLog.getIsReferAssessment());
        if(Objects.nonNull(screeningLog.getQrCode())) {
            patientTracker.setQrCode(screeningLog.getQrCode());
        }
        return patientTracker;
    }

    /**
     * {@inheritDoc}
     */
    public void updateBpAndGlucoseValues(PatientTracker patientTracker, ScreeningLogDTO screeningLog) {
        Logger.logInfo("Updating BP and glucose values");
        patientTracker.setAvgDiastolic(screeningLog.getBpLog().getAvgDiastolic());
        patientTracker.setAvgSystolic(screeningLog.getBpLog().getAvgSystolic());
        patientTracker.setAvgPulse(screeningLog.getBpLog().getAvgPulse());
        if(!Objects.isNull(screeningLog.getBioMetrics().getIsRegularSmoker())) {
            patientTracker.setIsRegularSmoker(screeningLog.getBioMetrics().getIsRegularSmoker());
        }
        if(!Objects.isNull(screeningLog.getBioMetrics().getBmi())) {
        	patientTracker.setHeight(screeningLog.getBioMetrics().getHeight());
        	patientTracker.setWeight(screeningLog.getBioMetrics().getWeight());
        	patientTracker.setBmi(screeningLog.getBioMetrics().getBmi());
            patientTracker.setCvdRiskScore(screeningLog.getCvdRiskScore());
            patientTracker.setCvdRiskLevel(screeningLog.getCvdRiskLevel());
        }
        if (CommonUtil.isGlucoseLogGiven(screeningLog.getGlucoseLog())) {
            patientTracker.setGlucoseValue(screeningLog.getGlucoseLog().getGlucoseValue());
            patientTracker.setGlucoseUnit(screeningLog.getGlucoseLog().getGlucoseUnit());
            patientTracker.setGlucoseType(screeningLog.getGlucoseLog().getGlucoseType());
        }
        patientTracker.setLastAssessmentDate(new Date());
    }

    /**
     * {@inheritDoc}
     */
    public ScreeningLog getByPatientTrackIdAndIsLatest(long id, boolean isLatest) {
        Logger.logInfo("Fetching screening log information with patient track id and is latest flag");
        return screeningLogRepository.findByIdAndIsDeletedAndIsLatest(id, Constants.BOOLEAN_FALSE, isLatest);
    }

    /**
     * {@inheritDoc}
     */
    public ScreeningLog getByIdAndIsLatest(long screeningId) {
        Logger.logInfo("Fetching screening log information");
        return screeningLogRepository.findByIdAndIsDeletedFalseAndIsLatestTrue(screeningId);
    }

    /**
     * {@inheritDoc}
     */
    public ScreeningResponseDTO getScreeningDetails(RequestDTO screeningRequestDto) {
        Logger.logInfo("Fetching screening log information");
        if (Objects.isNull(screeningRequestDto.getPatientTrackId())) {
            Logger.logError("Patient Tracker Id is Empty");
            throw new DataNotAcceptableException(1256);
        }
        if (Objects.isNull(screeningRequestDto.getScreeningId())) {
            Logger.logError("Screening id is empty");
            throw new DataNotAcceptableException(9005);
        }
        ScreeningLog screeningLog = screeningLogRepository
            .findByIdAndIsDeletedAndIsLatest(screeningRequestDto.getScreeningId(), false, true);
        ScreeningResponseDTO screeningResponse = null;
        if(!Objects.isNull(screeningLog)) {
            screeningResponse = getScreeningResponseDTO(screeningRequestDto, screeningLog);
        }
        return screeningResponse;
    }

    /**
     * used to  get screening response DTO
     * @param screeningRequestDto
     * @param screeningLog
     * @return
     */
    private ScreeningResponseDTO getScreeningResponseDTO(RequestDTO screeningRequestDto, ScreeningLog screeningLog) {
        ScreeningResponseDTO screeningResponse;
        screeningResponse = modelMapper.map(screeningLog, ScreeningResponseDTO.class);
        String organizationUnit = UserContextHolder.getUserDto().getCountry().getUnitMeasurement();
        BpLog bpLog = bpLogService.getPatientTodayBpLog(screeningRequestDto.getPatientTrackId());
        setBpLogAndGlucoseLog(screeningResponse,
                glucoseLogService.getGlucoseLogByPatientTrackId(screeningRequestDto.getPatientTrackId()),
                bpLog, organizationUnit);
        if (Objects.isNull(screeningLog) && UnitConstants.IMPERIAL.equals(organizationUnit)) {
            Logger.logInfo("Convert the value to Imperial");
            screeningLog.setHeight(!Objects.isNull(screeningLog.getHeight())
                    ? ConversionUtil.convertHeight(screeningLog.getHeight(), organizationUnit)
                    : screeningLog.getHeight());
            screeningLog.setWeight(!Objects.isNull(screeningLog.getWeight())
                    ? ConversionUtil.convertWeight(screeningLog.getWeight(), organizationUnit)
                    : screeningLog.getWeight());
        }
        screeningResponse
                .setAge(ConversionUtil.calculatePatientAge(screeningLog.getAge(), screeningLog.getCreatedAt()));
        PatientDiagnosis patientDiagnosis = patientDiagnosisRepository.findByPatientTrackIdAndIsActiveAndIsDeleted(
                screeningRequestDto.getPatientTrackId(), Boolean.TRUE, Boolean.FALSE);
        if (!Objects.isNull(patientDiagnosis)) {
            screeningResponse.setDiagnosis(modelMapper.map(patientDiagnosis, DiagnosisDTO.class));
        }
        PatientTracker patientTracker = patientTrackerService
                .getPatientTrackerById(screeningRequestDto.getPatientTrackId());
        if (!Objects.isNull(patientTracker)) {
            if (!Objects.isNull(patientTracker.getConfirmDiagnosis()) && !Objects.isNull(screeningResponse.getDiagnosis())) {
                screeningResponse.getDiagnosis().getConfirmDiagnosis()
                        .addAll(patientTracker.getConfirmDiagnosis());
                screeningResponse.getDiagnosis().setDiagnosisDiabetes(patientTracker.getConfirmDiagnosis().stream()
                        .filter(Constants.COMMON_DIABETES_CONFIRM_DIAGNOSIS::contains).findFirst().orElse(Constants.EMPTY));
                screeningResponse.getDiagnosis().setDiagnosisHypertension(patientTracker.getConfirmDiagnosis().stream()
                        .filter(Constants.HTM_CONFIRM_DIAGNOSIS::contains).findFirst().orElse(Constants.EMPTY));
                screeningResponse.getDiagnosis().setMentalHealthDiagnosis(patientTracker.getConfirmDiagnosis().stream()
                        .filter(Constants.MENTAL_HEALTH_DIAGNOSIS::contains).toList());
                screeningResponse.getDiagnosis().setSubstanceDisorderDiagnosis(patientTracker.getConfirmDiagnosis().stream()
                        .filter(Constants.SUBSTANCE_DISORDER_DIAGNOSIS::contains).toList());
            }
            screeningResponse.setIsPregnancyRisk(patientTracker.getIsPregnancyRisk());
            screeningResponse.setVillage(patientTracker.getVillage());
            screeningResponse.setIsPregnant(patientTracker.getIsPregnant());
        }
        addMentalHealthDetails(screeningRequestDto.getPatientTrackId(), screeningResponse);
        return screeningResponse;
    }

    /**
     * This method is used to set bp log and glucose log.
     *
     * @param screeningResponse - entity
     * @param latestGlucoseLog  - entity
     * @param latestBpLog       - entity
     */
    private void setBpLogAndGlucoseLog(ScreeningResponseDTO screeningResponse, GlucoseLog latestGlucoseLog,
        BpLog latestBpLog, String organizationUnit) {
        Logger.logInfo("Constructing bp log and glucose log information");
        if (!Objects.isNull(latestBpLog)) {
            screeningResponse.setIsRegularSmoker(latestBpLog.getIsRegularSmoker());
            screeningResponse.setBpLogDetails(latestBpLog.getBpLogDetails());
            screeningResponse.setBpLogId(latestBpLog.getId());
            if (UnitConstants.IMPERIAL.equals(organizationUnit)) {
                Logger.logInfo("Convert the value to Imperial");
                screeningResponse.setHeight(!Objects.isNull(latestBpLog.getHeight())
                    ? ConversionUtil.convertHeight(latestBpLog.getHeight(), organizationUnit)
                    : latestBpLog.getHeight());
                screeningResponse.setWeight(!Objects.isNull(latestBpLog.getWeight())
                    ? ConversionUtil.convertWeight(latestBpLog.getWeight(), organizationUnit)
                    : latestBpLog.getWeight());
            } else {
                screeningResponse.setHeight(latestBpLog.getHeight());
                screeningResponse.setWeight(latestBpLog.getWeight());
            }
        } else {
            screeningResponse.setBpLogDetails(null);
        }
        if (!Objects.isNull(latestGlucoseLog)) {
            if (UnitConstants.IMPERIAL.equals(organizationUnit)) {
                if (!Objects.isNull(latestGlucoseLog.getGlucoseValue())) {
                    latestGlucoseLog.setGlucoseValue(ConversionUtil.convertMmolToMgDl(latestGlucoseLog.getGlucoseValue()));
                    latestGlucoseLog.setGlucoseUnit(Constants.MG_DL);
                }
            }
            screeningResponse.setGlucoseLog(modelMapper.map(latestGlucoseLog, new TypeToken<GlucoseLogDTO>() {
            }.getType()));
            screeningResponse.getGlucoseLog().setGlucoseLogId(latestGlucoseLog.getId());
        } else {
            screeningResponse.setGlucoseLog(null);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    public ScreeningLog addOldScreeningLog(OldScreeningLogDTO screeningLogDto) {
        Logger.logInfo("Adding old screening log information");
        if (Objects.isNull(screeningLogDto)) {
            Logger.logError("Old screening log dto is empty");
            throw new BadRequestException(1000);
        }
        return addScreeningLog(constructOldScreeningLogData(screeningLogDto));
    }

    /**
     * This method is used to construct old screening log data.
     *
     * @param screeningLogDto - old screening log dto
     * @return ScreeningLogDTO - screening log dto
     */
    private ScreeningLogDTO constructOldScreeningLogData(OldScreeningLogDTO screeningLogDto) {
        Logger.logInfo("Constructing old screening log information");
        BioDataDTO bioData = new BioDataDTO();
        setBioDataOld(screeningLogDto, bioData);
        GlucoseLog glucoseLogData = new GlucoseLog();
        JSONObject glucoseLogDataOld = new JSONObject(screeningLogDto.getGlucose_log());
        try {
            if (null != glucoseLogDataOld.get(FieldConstants.GLUCOSE_VALUE)) {
                Logger.logInfo("Constructing the glucose log details");
                DateFormat df = new SimpleDateFormat(Constants.DATE_FORMAT_OLD_SCREENING_LOG);
                glucoseLogData.setGlucoseValue(Double.parseDouble(glucoseLogDataOld.get(FieldConstants.GLUCOSE_VALUE).toString()));
                glucoseLogData.setGlucoseType(glucoseLogDataOld.get(Constants.GLUCOSE_TYPE).toString());
                Date result = df.parse(glucoseLogDataOld.get(Constants.GLUCOSE_DATE_TIME).toString());
                SimpleDateFormat sdf = new SimpleDateFormat(Constants.JSON_DATE_FORMAT);
                sdf.setTimeZone(TimeZone.getTimeZone(Constants.GMT));
                glucoseLogData.setGlucoseDateTime(result);
            }
        } catch (ParseException e) {
            Logger.logError(e);
        }
        glucoseLogData.setGlucoseUnit(glucoseLogDataOld.get(Constants.BLOOD_GLUCOSE_UNIT).toString());
        ScreeningLogDTO constructedScreeningLogDto = new ScreeningLogDTO();
        constructScreeningLogDto(screeningLogDto, constructedScreeningLogDto, bioData, setBpLogData(screeningLogDto), glucoseLogData);
        Site site = apiInterface.getSiteByRefId(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(),
                screeningLogDto.getSiteId());

        DeviceDetails deviceDetails = deviceDetailsService.findByRefId(screeningLogDto.getDevice_info_id());
        constructedScreeningLogDto.setSiteId(site.getId());
        constructedScreeningLogDto.setDeviceInfoId(deviceDetails.getId());
        return constructedScreeningLogDto;

    }

    /**
     * This method is used to set bp log data.
     *
     * @param screeningLogDto - entity
     * @return BpLog - entity
     */
    private BpLog setBpLogData(OldScreeningLogDTO screeningLogDto) {
        Logger.logInfo("Constructing bp log information");
        BpLog bpLogData = new BpLog();
        JSONObject bpLogDataOld = new JSONObject(screeningLogDto.getBp_log());
        bpLogData.setAvgSystolic((int) Math.round(Double.valueOf(bpLogDataOld.get(FieldConstants.AVG_SYSTOLIC).toString())));
        bpLogData.setAvgDiastolic(
                (int) Math.round(Double.valueOf(bpLogDataOld.get(Constants.AVG_DIASTOLIC).toString())));
        List<BpLogDetails> bpLogDetails = (List<BpLogDetails>) bpLogDataOld.get(Constants.BPLOG_DETAILS);
        bpLogData.setBpLogDetails(bpLogDetails);
        return bpLogData;
    }

    /**
     * This method is used to set bio data.
     *
     * @param screeningLogDto - entity
     * @param bioData         - entity
     */
    private void setBioDataOld(OldScreeningLogDTO screeningLogDto, BioDataDTO bioData) {
        Logger.logInfo("Constructing old bio data information");
        JSONObject bioDataOld = screeningLogDto.getBio_data();
        bioData.setNationalId(bioDataOld.get(Constants.NATIONAL_ID).toString());
        bioData.setPhoneNumberCategory(bioDataOld.get(Constants.PHONE_NUMBER_CATEGORY).toString());
        bioData.setLastName(bioDataOld.get(Constants.LAST_NAME).toString().toUpperCase());
        bioData.setPhoneNumber(bioDataOld.get(Constants.PHONE_NUMBER).toString());
        if (null != bioDataOld.get(Constants.MIDDLE_NAME)) {
            bioData.setMiddleName(bioDataOld.get(Constants.MIDDLE_NAME).toString());
        }
        if (null != bioDataOld.get(Constants.LANDMARK)) {
            bioData.setLandmark(bioDataOld.get(Constants.LANDMARK).toString().toUpperCase());
        }
        bioData.setFirstName(bioDataOld.get(Constants.FIRST_NAME).toString().toUpperCase());
    }

    /**
     * This method is used to set screening log dto.
     *
     * @param screeningLogDto            - old screening log dto
     * @param constructedScreeningLogDto - screening log dto
     * @param bioData                    - entity
     * @param bpLogData                  - entity
     * @param glucoseLogData             - entity
     */
    private void constructScreeningLogDto(OldScreeningLogDTO screeningLogDto,
            ScreeningLogDTO constructedScreeningLogDto, BioDataDTO bioData, BpLog bpLogData,
            GlucoseLog glucoseLogData) {
        Logger.logInfo("Constructing screening log dto information");
        constructPhq4Data(screeningLogDto, constructedScreeningLogDto);
        BioMetricsDTO bioMetrics = new BioMetricsDTO();
        JSONObject bioMetricsOld = new JSONObject(screeningLogDto.getBio_metrics());
        bioMetrics.setAge((int) Math.round(Double.valueOf(bioMetricsOld.get(Constants.AGE).toString())));

        bioMetrics.setIsRegularSmoker(Boolean.parseBoolean(bioMetricsOld.get(Constants.IS_REGULAR_SMOKER).toString()));
        bioMetrics.setGender(bioMetricsOld.get(Constants.GENDER).toString());
        if (null != bioMetricsOld.get(Constants.HEIGHT)) {
            bioMetrics.setHeight(Double.parseDouble(bioMetricsOld.get(Constants.HEIGHT).toString()));
        }
        if (null != bioMetricsOld.get(Constants.WEIGHT)) {
            bioMetrics.setWeight(Double.parseDouble(bioMetricsOld.get(Constants.WEIGHT).toString()));
        }
        if (null != bioMetricsOld.get(Constants.BMI)) {
            Logger.logInfo("Get BMI from biometrics");
            bioMetrics.setBmi(Double.parseDouble(bioMetricsOld.get(Constants.BMI).toString()));
        }
        JSONObject bioDataOld = screeningLogDto.getBio_data();
        if (null != bioDataOld.get(Constants.BMI)) {
            Logger.logInfo("Get BMI from bio data");
            bioMetrics.setBmi(Double.parseDouble(bioDataOld.get(Constants.BMI).toString()));
        }
        constructCustomizedWorkflow(screeningLogDto, constructedScreeningLogDto);
        constructedScreeningLogDto.setBioData(bioData);
        constructedScreeningLogDto.setBpLog(bpLogData);
        constructedScreeningLogDto.setGlucoseLog(glucoseLogData);
        constructedScreeningLogDto.setBioMetrics(bioMetrics);
        screeningMapper.constructScreeningLogDto(screeningLogDto, constructedScreeningLogDto);
    }

    /**
     * This method is used to construct customized workflow data.
     *
     * @param screeningLogDto            - entity
     * @param constructedScreeningLogDto - entity
     */
    private void constructCustomizedWorkflow(OldScreeningLogDTO screeningLogDto,
            ScreeningLogDTO constructedScreeningLogDto) {
        Logger.logInfo("Constructing customized workflow information");
        if (null != screeningLogDto.getCustomized_workflows()) {
            List<Map<String, Object>> workFlow = new ArrayList<>();
            List<Map<String, Object>> workFlowOld = screeningLogDto.getCustomized_workflows();
            for (int oldWorkFlow = Constants.ZERO; oldWorkFlow < workFlowOld.size(); oldWorkFlow++) {
                Map<String, Object> workFlowDetails;
                AccountWorkflow workflowData = apiInterface.getWorkflowByRefId(CommonUtil.getAuthToken(),
                        UserSelectedTenantContextHolder.get(), workFlowOld.get(oldWorkFlow).get("_id").toString());
                workFlowDetails = workFlowOld.get(oldWorkFlow);
                workFlowDetails.put(Constants.ID, workflowData.getId());
                workFlow.add(workFlowDetails);
            }
            constructedScreeningLogDto.setCustomizedWorkflows(workFlow);
        }
    }

    /**
     * This method is used to construct phq4 data.
     *
     * @param screeningLogDto            - entity
     * @param constructedScreeningLogDto - entity
     */
    private void constructPhq4Data(OldScreeningLogDTO screeningLogDto, ScreeningLogDTO constructedScreeningLogDto) {
        Logger.logInfo("Constructing phq4 information");
        if (null != screeningLogDto.getPhq4()) {
            MentalHealth phq4Data = new MentalHealth();
            OldPhq4DTO phq4DataOld = screeningLogDto.getPhq4();
            phq4Data.setPhq4RiskLevel(phq4DataOld.getPhq4_risk_level());
            phq4Data.setPhq4Score(phq4DataOld.getPhq4_score());
            List<OldMentalHealthDTO> oldMentalHealthDetails = phq4DataOld.getPhq4_mental_health();
            List<MentalHealthDetails> mentalHealthDetails = new ArrayList<>();
            for (int mentalHealthDetail = Constants.ZERO; mentalHealthDetail < oldMentalHealthDetails
                    .size(); mentalHealthDetail++) {
                MentalHealthDetails mentalHealth = new MentalHealthDetails();
                mentalHealth.setScore(oldMentalHealthDetails.get(mentalHealthDetail).getScore());
                mentalHealth.setDisplayOrder(
                        (Math.round(Float.valueOf(oldMentalHealthDetails.get(mentalHealthDetail).getDisplay_order()))));
                mentalHealthDetails.add(mentalHealth);
            }
            phq4Data.setPhq4MentalHealth(mentalHealthDetails);
            constructedScreeningLogDto.setPhq4(phq4Data);
        }
    }

    /**
     * This method is used to construct pregnancy ANC details.
     *
     * @param patientTracker - entity
     * @param screeningLog   - entity
     * @param siteTenantId   - site tenantId
     */
    private PatientPregnancyDetails createOrUpdatePregnancyDetail(PatientTracker patientTracker, ScreeningLogDTO screeningLog, Long siteTenantId) {
        Logger.logInfo("Create or Update the patient pregnancy ANC details");
        PatientPregnancyDetails pregnancyDetails = null;
        PregnancyAncDTO pregnancyAncDTO = screeningLog.getPregnancyAnc();
        if (!Objects.isNull(pregnancyAncDTO)) {
            if (Boolean.TRUE.equals(pregnancyAncDTO.getIsPregnant())) {
                PatientPregnancyDetails existingPregnantDetails = pregnancyDetailsRepository
                        .findByPatientTrackIdAndIsLatestAndIsDeleted(patientTracker.getId(),
                                Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE);
                pregnancyDetails = modelMapper.map(pregnancyAncDTO, PatientPregnancyDetails.class);
                if (!Objects.isNull(existingPregnantDetails)) {
                    Logger.logError("Patient Pregnancy details already exists.");
                    pregnancyDetails.setId(existingPregnantDetails.getId());
                }
                pregnancyDetails.setTenantId(siteTenantId);
                pregnancyDetails.setIsLatest(Constants.BOOLEAN_TRUE);
                pregnancyDetails.setPatientTrackId(patientTracker.getId());
                pregnancyDetails.setIsDangerSymptom(Constants.BOOLEAN_FALSE);
                Date estimatedDeliveryDate = DateUtil.addDate(pregnancyDetails.getLastMenstrualPeriodDate(), 280);
                pregnancyDetails.setEstimatedDeliveryDate(estimatedDeliveryDate);
                pregnancyDetails = pregnancyDetailsRepository.save(pregnancyDetails);
                List<PregnancySymptomsDTO> pregnancySymptomsList = pregnancyAncDTO.getPregnancySymptoms();
                if (!Objects.isNull(pregnancySymptomsList) && !pregnancySymptomsList.isEmpty() && (!(pregnancySymptomsList.size() == 1 && pregnancySymptomsList.get(0).getName().equals(Constants.NO_SYMPTOMS)))) {
                    patientTracker.setRedRiskPatient(Constants.BOOLEAN_TRUE);
                    pregnancyDetails.setIsDangerSymptom(Constants.BOOLEAN_TRUE);
                    patientTracker.setIsPregnancyRisk(Constants.BOOLEAN_TRUE);
                } else if (patientTracker.getAge() < 18 || patientTracker.getAge() > 35) {
                    patientTracker.setIsPregnancyRisk(Constants.BOOLEAN_TRUE);
                }
            }
            patientTracker.setIsPregnant(pregnancyAncDTO.getIsPregnant());

        }
        return pregnancyDetails;
    }

    /**
     * This method is used to create a pregnancy symptoms.
     *
     * @param pregnancyAncDTO    - set of pregnancyAncDTO
     * @param bpLogId            - bpLog id
     * @param glucoseLogId       - glucoseLog id
     * @param patientTracker     - patientTracker
     * @param assessmentLogId    - assessmentLog id
     * @param patientPregnancyId - Patient Pregnancy details id
     * @param siteTenantId       - site tenantId
     */
    public void setPregnancySymptoms(PregnancyAncDTO pregnancyAncDTO, Long bpLogId, Long glucoseLogId,
                                     PatientTracker patientTracker, Long assessmentLogId, Long patientPregnancyId, Long siteTenantId) {
        if (!Objects.isNull(pregnancyAncDTO) && !Objects.isNull(pregnancyAncDTO.getPregnancySymptoms()) && !pregnancyAncDTO.getPregnancySymptoms().isEmpty()) {
            List<PatientSymptom> pregnancySymptomList = new ArrayList<>();
            List<PregnancySymptomsDTO> pregnancySymptomsList = pregnancyAncDTO.getPregnancySymptoms();
            for (PregnancySymptomsDTO symptom : pregnancySymptomsList) {
                PatientSymptom patientSymptom = new PatientSymptom();
                patientSymptom.setTenantId(siteTenantId);
                patientSymptom.setBpLogId(bpLogId);
                patientSymptom.setGlucoseLogId(glucoseLogId);
                patientSymptom.setType(Constants.PREGNANCY_SYMPTOMS);
                patientSymptom.setName(symptom.getName());
                patientSymptom.setSymptomId(symptom.getId());
                patientSymptom.setPatientTrackId(patientTracker.getId());
                patientSymptom.setAssessmentLogId(assessmentLogId);
                patientSymptom.setPatientPregnancyId(patientPregnancyId);
                patientSymptom.setAssessmentTenantId(siteTenantId);
                patientSymptom.setTenantId(patientTracker.getTenantId());
                if (symptom.getName().equals(Constants.OTHER)) {
                    patientSymptom.setOtherSymptom(pregnancyAncDTO.getPregnancyOtherSymptoms());
                }
                pregnancySymptomList.add(patientSymptom);
            }
            patientSymptomService.addPatientSymptoms(pregnancySymptomList);
            if (!Constants.NO_SYMPTOMS.equals(pregnancyAncDTO.getPregnancySymptoms().get(Constants.ZERO).getName())) {
                RedRiskNotification notification = createRedRiskNotification(patientTracker, bpLogId, glucoseLogId, assessmentLogId);
                sendRedRiskNotification(patientTracker, notification);
            }
        }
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
        Logger.logInfo("In screening log, creating red risk notification information");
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
     * Send a red risk notification for a patient.
     *
     * @param patientTracker - entity
     * @param notification   - notification entity
     */
    public void sendRedRiskNotification(PatientTracker patientTracker, RedRiskNotification notification) {
        Logger.logInfo("In screening log, sending red risk notification information");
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

    private void createGlucoseSymptoms(ScreeningLogDTO screeningLogDto, PatientTracker patientTracker,
                                       Long siteTenantId, Long bpLogId, Long glucoseLogId, Long assessmentLogId) {
        List<PregnancySymptomsDTO> symptoms = screeningLogDto.getGlucoseLog().getDiabetes();
        List<PatientSymptom> patientSymptoms = new ArrayList<>();
        for(PregnancySymptomsDTO symptom: symptoms) {
            PatientSymptom patientSymptom = new PatientSymptom();
            patientSymptom.setSymptomId(symptom.getId());
            patientSymptom.setBpLogId(bpLogId);
            patientSymptom.setTenantId(siteTenantId);
            patientSymptom.setType(Constants.DIABETES);
            patientSymptom.setName(symptom.getName());
            patientSymptom.setGlucoseLogId(glucoseLogId);
            patientSymptom.setPatientTrackId(patientTracker.getId());
            patientSymptom.setAssessmentLogId(assessmentLogId);
            patientSymptom.setAssessmentTenantId(siteTenantId);
            patientSymptom.setTenantId(patientTracker.getTenantId());
            if (patientSymptom.getName().equalsIgnoreCase(Constants.OTHER) && !StringUtils.isBlank(screeningLogDto.getGlucoseLog().getDiabetesOtherSymptoms())){
                patientSymptom.setOtherSymptom(screeningLogDto.getGlucoseLog().getDiabetesOtherSymptoms());
            }
            patientSymptoms.add(patientSymptom);
        }
        patientSymptomService.addPatientSymptoms(patientSymptoms);
    }

    private void setMentalHealthQuestionnaireTypes(MentalHealth mentalHealth,
                                                   ScreeningResponseDTO screeningResponseDTO) {
        if ((!Objects.isNull(mentalHealth.getPhq4SecondScore()) && Constants.TWO <= mentalHealth.getPhq4SecondScore())
                || (!Objects.isNull(mentalHealth.getPhq9Score()))) {
            screeningResponseDTO.setIsPhq9(Constants.BOOLEAN_TRUE);
        }

        if ((!Objects.isNull(mentalHealth.getPhq4FirstScore()) && Constants.TWO <= mentalHealth.getPhq4FirstScore())
                || (!Objects.isNull(mentalHealth.getGad7Score()))) {
            screeningResponseDTO.setIsGad7(Constants.BOOLEAN_TRUE);
        }
    }

    /**
     * <p>
     * Add mental health details to the screeningResponseDTO details.
     * </p>
     *
     * @param patientTrackerId - patientTrackerId
     */
    private void addMentalHealthDetails(Long patientTrackerId, ScreeningResponseDTO screeningResponseDTO) {
        MentalHealth mentalHealth = mentalHealthService.getMentalHealthByPatientTrackerId(patientTrackerId);
        List<String> confirmDiagnosis = (!Objects.isNull(screeningResponseDTO.getDiagnosis()) && !Objects.isNull(screeningResponseDTO.getDiagnosis().getConfirmDiagnosis())) ? screeningResponseDTO.getDiagnosis().getConfirmDiagnosis() : Arrays.asList() ;
        boolean anxiety = confirmDiagnosis.contains(Constants.ANXIETY);
        boolean depression = confirmDiagnosis.contains(Constants.DEPRESSION);
        if(!Objects.isNull(mentalHealth)) {
            screeningResponseDTO.setIsPhq9(depression);
            screeningResponseDTO.setIsGad7(anxiety);
            if (!anxiety && !depression) {
                setMentalHealthQuestionnaireTypes(mentalHealth, screeningResponseDTO);
            }
        }
    }
}
