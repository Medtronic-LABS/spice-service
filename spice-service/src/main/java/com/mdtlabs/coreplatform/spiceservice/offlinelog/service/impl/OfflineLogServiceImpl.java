package com.mdtlabs.coreplatform.spiceservice.offlinelog.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;


import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.RiskAlgorithm;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.model.dto.spice.AssessmentDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.OfflineLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.offlinelog.repository.OfflineLogRepository;
import com.mdtlabs.coreplatform.spiceservice.offlinelog.service.OfflineLogService;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;

/**
 * <p>
 * This class implements the OfflineLogService interface and contains
 * actual business logic to perform operations on OfflineLog entity.
 * </p>
 *
 * @author Nandhakumar created on jul 03,2023
 */
@Service
public class OfflineLogServiceImpl implements OfflineLogService {

    @Autowired
    OfflineLogRepository offlineLogRepository;

    @Autowired
    private AssessmentService assessmentService;

    @Autowired
    RiskAlgorithm riskAlgorithm;
    @Autowired
    PatientTrackerService patientTrackerService;

    private ModelMapper modelMapper = new ModelMapper();


    @Override
    public OfflineLog createOfflineLog(OfflineLog offlineLog) {
        if (Objects.isNull(offlineLog) || Objects.isNull(offlineLog.getType())) {
            throw new BadRequestException(1000);
        }
        if (offlineLog.getType().equals(Constants.OFFLINE_TYPE_ASSESSMENT)) {
            createAssessment(offlineLog);
        }
        offlineLogRepository.save(offlineLog);
        return offlineLog;
    }

    private void createAssessment(OfflineLog offlineLog) {
        Object offlineDetails = offlineLog.getDetails();
        String status = Constants.OFFLINE_STATUS_FAILED;
        String message = Constants.OFFLINE_ERROR_MESSAGE;
        try {
            modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
            AssessmentDTO assessmentDTO = modelMapper.map(offlineDetails, AssessmentDTO.class);
            List<PatientTracker> patientTrackers = patientTrackerService.getPatientTrackerByQrCode(assessmentDTO.getQrCode());
            if (!Objects.isNull(patientTrackers) && !patientTrackers.isEmpty() && !Objects.isNull(patientTrackers.get(Constants.ZERO))) {
                PatientTracker patientTracker = patientTrackers.get(Constants.ZERO);
                assessmentDTO.setPatientTrackId(patientTracker.getId());
                assessmentDTO.setIsRegularSmoker(patientTracker.getIsRegularSmoker());
                offlineLog.setPatientTrackId(patientTracker.getId());
                Map<String, Object> riskValues = riskAlgorithm.getCVDRiskDetails(offlineLog.getCountryId(), patientTracker.getAge(),
                        patientTracker.getGender(), assessmentDTO.getBpLog().getBmi(),
                        assessmentDTO.getBpLog().getAvgSystolic(), patientTracker.getIsRegularSmoker());
                assessmentDTO.setCvdRiskLevel((String) riskValues.get(Constants.CVD_RISK_LEVEL));
                assessmentDTO.setCvdRiskScore((int) riskValues.get(Constants.CVD_RISK_SCORE));
                assessmentDTO.setTenantId(patientTracker.getTenantId());
                offlineLog.setTenantId(patientTracker.getTenantId());
                assessmentDTO.setLastLoggedDate(offlineLog.getLoggedDateTime());
                boolean isLatestAssesment = Objects.isNull(offlineLog.getLoggedDateTime()) ? Constants.BOOLEAN_TRUE : 
                checkLatestAssesment(patientTracker.getLastAssessmentDate(), offlineLog.getLoggedDateTime());
                if (isLatestAssesment) {
                    assessmentService.createAssessment(assessmentDTO);
                } else {
                    assessmentService.createOfflineAssessment(assessmentDTO);
                }
                status = Constants.SUCCESS;
                message = null;
            }
        } catch (Exception exception) {
            message = String.valueOf(exception);
            Logger.logError(message);
        }
        offlineLog.setStatus(status);
        offlineLog.setMessage(message);
    }

    private boolean checkLatestAssesment(Date lastAssessmentDate, Date currentAssessmentDate) {
        long lastAssessmentTimeInMilli = lastAssessmentDate.getTime();
        long currentAssessmentDateInMilli = currentAssessmentDate.getTime();
        return Objects.isNull(lastAssessmentDate) ? Constants.BOOLEAN_TRUE: currentAssessmentDateInMilli > lastAssessmentTimeInMilli;
    }

}