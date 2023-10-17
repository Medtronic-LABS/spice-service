package com.mdtlabs.coreplatform.spiceservice.glucoselog.service.impl;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.UnitConstants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.common.model.dto.spice.GlucoseLogDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientGlucoseLogDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientAssessment;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientSymptom;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTreatmentPlan;
import com.mdtlabs.coreplatform.common.util.ConversionUtil;
import com.mdtlabs.coreplatform.common.util.Pagination;
import com.mdtlabs.coreplatform.spiceservice.assessment.repository.PatientAssessmentRepository;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.repository.GlucoseLogRepository;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.CultureService;
import com.mdtlabs.coreplatform.spiceservice.patientsymptom.service.PatientSymptomService;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;

/**
 * This class implements the GlucoseLogService interface and contains actual
 * business logic to perform operations on GlucoseLog entity.
 *
 * @since  Jun 30, 2022
 * @author Karthick Murugesan
 */
@Service
public class GlucoseLogServiceImpl implements GlucoseLogService {

    @Autowired
    private GlucoseLogRepository glucoseLogRepository;
    
    @Autowired
    private CultureService cultureService;

    @Autowired
    private PatientSymptomService patientSymptomService;
    
    @Autowired
    private PatientTrackerService patientTrackerService;
    
    @Autowired
    private PatientTreatmentPlanService patientTreatmentPlanService; 

    @Autowired
    private PatientAssessmentRepository patientAssessmentRepository;

    /**
     * {@inheritDoc}
     */
    @Transactional
	public GlucoseLog addGlucoseLog(GlucoseLog glucoseLog, boolean isPatientTrackerUpdate, boolean updateAssessment) {

		if (Objects.isNull(glucoseLog)) {
			throw new BadRequestException(1000);
		}
		if (!Objects.isNull(glucoseLog.getGlucoseValue()) || !Objects.isNull(glucoseLog.getGlucoseType())
				|| !Objects.isNull(glucoseLog.getGlucoseDateTime()) || !Objects.isNull(glucoseLog.getLastMealTime())) {
			validateGlucoseLog(glucoseLog);
		}
		if (Objects.isNull(glucoseLog.getId()) && glucoseLog.isLatest()) {
			updateGlucoseLogLatestStatus(glucoseLog);
		}

		if (Objects.isNull(glucoseLog.getBgTakenOn())) {
			glucoseLog.setBgTakenOn(new Date());
		}
        if(Objects.isNull(glucoseLog.getAssessmentTenantId())) {
            glucoseLog.setAssessmentTenantId(UserSelectedTenantContextHolder.get());
        }
        glucoseLogUnitCoversion(glucoseLog);
		StringBuilder uuid = new StringBuilder().append(glucoseLog.getPatientTrackId()).append(Constants.HYPHEN)
                .append(glucoseLog.getGlucoseType()).append(Constants.HYPHEN).append(glucoseLog.getGlucoseValue())
                .append(Constants.HYPHEN).append(glucoseLog.getType()).append(Constants.HYPHEN)
                .append(new SimpleDateFormat(Constants.CURRENT_TIMESTAMP_DATE_FORMAT_CONSTRAINTS).format(new Date()));
        glucoseLog.setUuid(uuid.toString());
        GlucoseLog glucoseLogResponse;
        try {
            glucoseLogResponse = glucoseLogRepository.save(glucoseLog);
        } catch (DataIntegrityViolationException dataViolationException) {
            throw new SpiceValidation(7006);
        }

        if (isPatientTrackerUpdate) {
            PatientTreatmentPlan patientTreatmentPlan = patientTreatmentPlanService
                    .getPatientTreatmentPlan(glucoseLog.getPatientTrackId());
            Date nextBgAssessmentDate = null;
            if (!Objects.isNull(patientTreatmentPlan)) {
                nextBgAssessmentDate = patientTreatmentPlanService
                        .getTreatmentPlanFollowupDateForAssessment(patientTreatmentPlan.getBgCheckFrequency(),
                                Constants.DEFAULT, glucoseLog.getBgTakenOn());
            }
            patientTrackerService.updatePatientTrackerForGlucoseLog(glucoseLog.getPatientTrackId(), glucoseLog,
                    nextBgAssessmentDate);

        }
        if (updateAssessment) {
            patientAssessmentRepository.save(new PatientAssessment(null, glucoseLog.getId(), glucoseLog.getType(),
                    glucoseLog.getTenantId(), glucoseLog.getPatientTrackId(), glucoseLog.getAssessmentTenantId(), null));
        }
		return glucoseLogResponse;
	}
	
    /**
     * {@inheritDoc}
     */
    public void validateGlucoseLog(GlucoseLog glucoseLog) {
        if (Objects.isNull(glucoseLog.getGlucoseValue()) || Objects.isNull(glucoseLog.getGlucoseType())
            || Objects.isNull(glucoseLog.getGlucoseDateTime()) || Objects.isNull(glucoseLog.getGlucoseUnit())) {
            throw new BadRequestException(7005);
        }
    }

    /**
     * {@inheritDoc}
     */
    public void updateGlucoseLogLatestStatus(GlucoseLog glucoseLog) {
        List<GlucoseLog> glucoseLogs = glucoseLogRepository.getGlucoseLogLatestStatus(glucoseLog.getPatientTrackId());
        if (!Objects.isNull(glucoseLogs)) {
            glucoseLogs.stream().forEach(log -> log.setLatest(false));
            glucoseLogRepository.saveAll(glucoseLogs);
        }
    }

    /**
     * {@inheritDoc}
     */
    public GlucoseLog getGlucoseLogById(long glucoseLogId) {
        Optional<GlucoseLog> glucoseLog = glucoseLogRepository.findById(glucoseLogId);
        return glucoseLog.orElseThrow(()->new DataNotFoundException(7004));
    }

    /**
     * {@inheritDoc}
     */
    public GlucoseLog getGlucoseLogByPatientTrackId(long patientTrackId) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, Constants.MINUS_ONE);
        Date yesterday = cal.getTime();
        List<GlucoseLog> glucoseLogs = glucoseLogRepository.findByPatientTrackIdAndIsCreatedToday(patientTrackId, yesterday);
        return (null == glucoseLogs || glucoseLogs.isEmpty()) ? null : glucoseLogs.get(Constants.ZERO);
    }

    /**
     * {@inheritDoc}
     */
    public GlucoseLog getGlucoseLogByPatientTrackIdAndIsLatest(long patientTrackId, boolean isLatest) {
        return glucoseLogRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(patientTrackId, Constants.BOOLEAN_FALSE,
                isLatest);
    }

    /**
     * {@inheritDoc}
     */
    public PatientGlucoseLogDTO getPatientGlucoseLogsWithSymptoms(RequestDTO requestData) {
        PatientGlucoseLogDTO glucoseLogsDto = new PatientGlucoseLogDTO();
        if (Objects.isNull(requestData.getPatientTrackId())) {
            throw new DataNotAcceptableException(1256);
        }
        Pageable pageable = Pagination.setPagination(requestData.getSkip(), requestData.getLimit(),
                Constants.BG_TAKEN_ON, (!(!StringUtils.isEmpty(requestData.getSortField())
                        && Constants.BG_TAKEN_ON.equalsIgnoreCase(requestData.getSortField()))));
        Page<GlucoseLog> glucoseLogs = glucoseLogRepository.getGlucoseLogs(requestData.getPatientTrackId(), pageable);
        List<GlucoseLog> glucoseLogsList = new ArrayList<>();
        if (!glucoseLogs.isEmpty()) {
            getLatestGlucoseLogWithSymptoms(requestData, glucoseLogs, glucoseLogsDto);
            if (!requestData.isLatestRequired()) {
                glucoseLogsList = glucoseLogs.toList();
            } else {
                glucoseLogsList = glucoseLogs.stream().sorted(
                            (glucoselog1, glucoselog2) -> glucoselog1.getBgTakenOn().compareTo(glucoselog2.getBgTakenOn()))
                            .toList();
            }
        }
        setGlucoseLogList(glucoseLogsList, glucoseLogsDto);
        glucoseLogsDto.setTotal(glucoseLogs.getTotalElements());
        glucoseLogsDto.setLimit(requestData.getLimit());
        glucoseLogsDto.setSkip(requestData.getSkip());
        List<Map<String, Object>> thresholds = new ArrayList<>();
        thresholds.add(Map.of(Constants.FBS, Constants.FBS_MMOL_L, Constants.RBS, Constants.RBS_MMOL_L, Constants.UNIT,
            Constants.GLUCOSE_UNIT_MMOL_L));
        thresholds.add(Map.of(Constants.FBS, Constants.FBS_MG_DL, Constants.RBS, Constants.RBS_MG_DL, Constants.UNIT,
            Constants.GLUCOSE_UNIT_MG_DL));
        glucoseLogsDto.setGlucoseThreshold(thresholds);
        return glucoseLogsDto;
    }
    
    /**
     * This method sets glucose log list.
     */
    private PatientGlucoseLogDTO setGlucoseLogList(List<GlucoseLog> glucoseLogs, 
    	PatientGlucoseLogDTO glucoseLogsDto) {
            String userUnit = UserContextHolder.getUserDto().getCountry().getUnitMeasurement();
            glucoseLogsDto.setGlucoseLogList(glucoseLogs.stream()
                .map(glucoselog -> {
                    if (UnitConstants.IMPERIAL.equals(userUnit)) {
                        if (!Objects.isNull(glucoselog.getGlucoseValue())) {
                            glucoselog.setGlucoseValue(ConversionUtil.convertMmolToMgDl(glucoselog.getGlucoseValue()));
                            glucoselog.setGlucoseUnit(Constants.MG_DL);
                        }
                        if (!Objects.isNull(glucoselog.getHba1c())) {
                            glucoselog.setHba1c(ConversionUtil.convertMmolToMgDl(glucoselog.getHba1c()));
                            glucoselog.setHba1cUnit(Constants.MG_DL);
                        }
                    }
                    return new GlucoseLogDTO(glucoselog.getId(), glucoselog.getHba1c(),
                    glucoselog.getHba1cUnit(), glucoselog.getGlucoseType(), glucoselog.getGlucoseValue(),
                    glucoselog.getGlucoseDateTime(), glucoselog.getHba1cDateTime(), glucoselog.getGlucoseUnit(), glucoselog.getCreatedAt());
                }).toList());
		return glucoseLogsDto;
    }

    @Override
    public GlucoseLog findFirstByPatientTrackIdAndIsDeletedOrderByBgTakenOnDesc(Long patientTrackId,
            Boolean booleanFalse) {
        return glucoseLogRepository.findFirstByPatientTrackIdAndIsDeletedOrderByBgTakenOnDesc(patientTrackId,
                booleanFalse);
    }

    /**
     *  Validate the request with is latest required, then get the patient symptoms with the latest
     * glucose log values in the response.
     *
     * @param requestData Request DTO.
     * @param glucoseLogs List of glucose log for the given patients.
     * @param glucoseLogsDto PatientGlucoseLog DTO for the response.
     */
    private  void getLatestGlucoseLogWithSymptoms(RequestDTO requestData, Page<GlucoseLog> glucoseLogs, PatientGlucoseLogDTO glucoseLogsDto) {
        if (requestData.getSkip() == 0 && requestData.isLatestRequired()) {
            GlucoseLog latestGlucoseLog = glucoseLogs.toList().get(0);
            glucoseLogsDto.setLatestGlucoseLog(new GlucoseLogDTO(latestGlucoseLog.getId(), latestGlucoseLog.getHba1c(),
                    latestGlucoseLog.getHba1cUnit(), latestGlucoseLog.getGlucoseType(),
                    latestGlucoseLog.getGlucoseValue(), latestGlucoseLog.getGlucoseDateTime(),
                    latestGlucoseLog.getHba1cDateTime(), latestGlucoseLog.getGlucoseUnit(),
                    latestGlucoseLog.getCreatedAt()));
            List<PatientSymptom> patientSymptoms = patientSymptomService
                    .getSymptomsByGlucoseLogId(requestData.getPatientTrackId(), latestGlucoseLog.getId());
            Long cultureId = UserContextHolder.getUserDto().getCultureId();
            if(null == cultureId) {
                cultureId = cultureService.getCultureByName(Constants.DEFAULT_CULTURE_VALUE).getId();
            }
            Map<Long, String>  symptomMap = Constants.CULTURE_VALUES_MAP.get(cultureId).get(Constants.CULTURE_VALUE_SYMPTOMS);

            List<String> names = patientSymptoms.stream().filter(symptom -> !symptom.getType().equalsIgnoreCase(Constants.PREGNANCY_SYMPTOMS)).map(
                            symptom -> StringUtils.isNotBlank(symptom.getOtherSymptom()) ? symptom.getOtherSymptom() : symptomMap.get(symptom.getSymptomId()))
                    .toList();
            glucoseLogsDto.getLatestGlucoseLog().setSymptoms(names);
        }
    }

    /**
     * {@inheritDoc}
     */
    public List<GlucoseLog> getRecentGlucoseLog(Long patientTrackId) {
        Pageable pageable = Pagination.setPagination(0, 3, Constants.BG_TAKEN_ON, false);
        Page<GlucoseLog> glucoseLogs = glucoseLogRepository.getGlucoseLogs(patientTrackId, pageable);
        return glucoseLogs.toList();
    }

    /**
     * Coverts glucose value and unit by user's unit
     * 
     * @param glucoseLog
     */
    private void glucoseLogUnitCoversion(GlucoseLog glucoseLog) {
        if (UnitConstants.IMPERIAL.equals(UserContextHolder.getUserDto().getCountry().getUnitMeasurement())) {
            if (!Objects.isNull(glucoseLog.getGlucoseValue())) {
                glucoseLog.setGlucoseValue(ConversionUtil.convertMgDlToMmol(glucoseLog.getGlucoseValue()));
                glucoseLog.setGlucoseUnit(Constants.MMOL_L);
            }
            if (!Objects.isNull(glucoseLog.getHba1c())) {
                glucoseLog.setHba1c(ConversionUtil.convertMgDlToMmol(glucoseLog.getHba1c()));
                glucoseLog.setHba1cUnit(Constants.MMOL_L);
            }
        }
    }
}
