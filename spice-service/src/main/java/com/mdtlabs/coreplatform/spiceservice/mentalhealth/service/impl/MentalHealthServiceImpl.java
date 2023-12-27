package com.mdtlabs.coreplatform.spiceservice.mentalhealth.service.impl;

import java.util.Date;
import java.util.Objects;

import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.model.dto.spice.MentalHealthDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealth;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealthDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientAssessment;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.spiceservice.assessment.repository.PatientAssessmentRepository;
import com.mdtlabs.coreplatform.spiceservice.common.RiskLevelAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.mapper.MentalHealthMapper;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.repository.MentalHealthRepository;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.service.MentalHealthService;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;

/**
 * <p>
 * This class implements the mental health service class and contains business
 * logic for the operations of mental health entity.
 * </p>
 *
 * @author Karthick Murugesan created on Feb 07, 2023
 */
@Service
public class MentalHealthServiceImpl implements MentalHealthService {

    @Autowired
    private MentalHealthMapper mentalHealthMapper;

    @Autowired
    private MentalHealthRepository mentalHealthRepository;

    @Autowired
    private PatientTrackerService patientTrackerService;
    
    @Autowired
    private PatientAssessmentRepository assessmentRepository;
    
    @Autowired
    private RiskLevelAlgorithm riskLevelAlgorithm;

    private ModelMapper mapper = new ModelMapper();

    /**
     * {@inheritDoc}
     */
    @Transactional
    public MentalHealth createOrUpdateMentalHealth(MentalHealth mentalHealth) {
        if (Objects.isNull(mentalHealth.getPatientTrackId())) {
            throw new BadRequestException(1256);
        }
        PatientTracker patientTracker = patientTrackerService.getPatientTrackerById(mentalHealth.getPatientTrackId());
        setPhq4Score(mentalHealth);
        setPhq9Gad7RiskLevel(mentalHealth);
        mapper.getConfiguration().setPropertyCondition(Conditions.isNotNull());
        MentalHealth newMentalHealth;
        if (Objects.isNull(mentalHealth.getId())) {
            MentalHealth oldMentalHealth = mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(
                    mentalHealth.getPatientTrackId(), Constants.BOOLEAN_FALSE, Constants.BOOLEAN_TRUE);
            if (!Objects.isNull(oldMentalHealth)) {
                mapper.map(mentalHealth, oldMentalHealth);
                oldMentalHealth.setLatest(Constants.BOOLEAN_TRUE);
                oldMentalHealth.setType(Constants.MEDICAL_REVIEW);
                newMentalHealth = mentalHealthRepository.save(oldMentalHealth);
            } else {
                patientTrackerService.resetMentalHealthDetails(patientTracker);
                mentalHealth.setLatest(Boolean.TRUE);
                mentalHealth.setAssessmentDate(new Date());
                mentalHealth.setType(Constants.MEDICAL_REVIEW);
                newMentalHealth = createMentalHealth(mentalHealth, patientTracker, Constants.BOOLEAN_FALSE);
            }
            assessmentRepository.save(new PatientAssessment(null, null, Constants.FREQUENCY_MEDICAL_REVIEW, newMentalHealth.getTenantId(), newMentalHealth.getPatientTrackId(), newMentalHealth.getAssessmentTenantId(), newMentalHealth.getId()));
        } else {
            Logger.logInfo("Updating mental health for ID " + mentalHealth.getId());
            MentalHealth existingMentalHealth = mentalHealthRepository.findByIdAndIsDeleted(mentalHealth.getId(),
                    Constants.BOOLEAN_FALSE);
            if (Objects.isNull(existingMentalHealth)) {
                throw new DataNotFoundException(1701);
            }
            boolean isLatest = existingMentalHealth.isLatest();
            mapper.map(mentalHealth, existingMentalHealth);
            existingMentalHealth.setLatest(isLatest);
            existingMentalHealth.setType(Constants.MEDICAL_REVIEW);
            newMentalHealth = mentalHealthRepository.save(existingMentalHealth);
        }
        patientTrackerService
                .addOrUpdatePatientTracker(mentalHealthMapper.setPatientTracker(patientTracker, mentalHealth));
        return newMentalHealth;
    }

    /**
     * {@inheritDoc}
     */
    public void setPhq4Score(MentalHealth mentalHealth) {
        mentalHealth.setPhq4FirstScore(Constants.ZERO);
        mentalHealth.setPhq4SecondScore(Constants.ZERO);
        if (!Objects.isNull(mentalHealth.getPhq4MentalHealth())) {
            for (MentalHealthDetails mentalHealthDetails : mentalHealth.getPhq4MentalHealth()) {
                if (Constants.ONE == mentalHealthDetails.getDisplayOrder()
                        || Constants.TWO == mentalHealthDetails.getDisplayOrder()) {
                    mentalHealth.setPhq4FirstScore(mentalHealth.getPhq4FirstScore() + mentalHealthDetails.getScore());
                } else if (Constants.THREE == mentalHealthDetails.getDisplayOrder()
                        || Constants.FOUR == mentalHealthDetails.getDisplayOrder()) {
                    mentalHealth.setPhq4SecondScore(mentalHealth.getPhq4SecondScore() + mentalHealthDetails.getScore());
                }
            }
        }
    }
    
    /**
     * <p>
     * To set phq9 and gad7 risk values.
     * </p>
     * 
     * @param mentalHealth
     */
    private void setPhq9Gad7RiskLevel(MentalHealth mentalHealth) {
       if(!Objects.isNull(mentalHealth.getPhq9Score())) {
    	   mentalHealth.setPhq9RiskLevel(riskLevelAlgorithm.calculatePhq9RiskLevel(mentalHealth.getPhq9Score()));
       }
       if(!Objects.isNull(mentalHealth.getGad7Score())) {
    	   mentalHealth.setGad7RiskLevel(riskLevelAlgorithm.calculateGad7RiskLevel(mentalHealth.getGad7Score()));
       }
    }

    /**
     * {@inheritDoc}
     */
    public MentalHealthDTO getMentalHealthDetails(RequestDTO requestData) {
        if (Objects.isNull(requestData.getPatientTrackId())) {
            throw new DataNotAcceptableException(1256);
        }
        MentalHealth mentalHealth = mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(
                requestData.getPatientTrackId(), Constants.BOOLEAN_FALSE, Constants.BOOLEAN_TRUE);
        MentalHealthDTO mentalHealthDto = new MentalHealthDTO();
        if (!Objects.isNull(mentalHealth)) {
            mentalHealthDto = mentalHealthMapper.setMentalHealthDTO(mentalHealthDto, requestData, mentalHealth);
        }

        return mentalHealthDto;
    }

    /**
     * {@inheritDoc}
     */
    public MentalHealth createMentalHealth(MentalHealth mentalHealth, PatientTracker patientTracker,
            boolean updateLatestStatus) {
        Logger.logInfo("Creating new mental health.");
        if (updateLatestStatus) {
            MentalHealth existingMentalHealth = mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(
                    mentalHealth.getPatientTrackId(), Constants.BOOLEAN_FALSE, Constants.BOOLEAN_TRUE);
            if(!Objects.isNull(existingMentalHealth)) {
                existingMentalHealth.setLatest(Constants.BOOLEAN_FALSE);
                mapExistingMentalHealth(mentalHealth, existingMentalHealth);
                mentalHealthRepository.save(existingMentalHealth);
            }
        }
        if (Objects.isNull(mentalHealth.getAssessmentDate())) {
            mentalHealth.setAssessmentDate(new Date());
        }

        if(Objects.isNull(mentalHealth.getAssessmentTenantId())) {
            mentalHealth.setAssessmentTenantId(UserSelectedTenantContextHolder.get());
        }
        return mentalHealthRepository.save(mentalHealth);
    }

    /**
     * {@inheritDoc}
     */
    public MentalHealth getMentalHealthByPatientTrackerId(Long patientTrackerId) {
        return mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(patientTrackerId, Boolean.FALSE, Boolean.TRUE);
    }

    /**
     * {@inheritDoc}
     */
    public MentalHealth findByPatientTrackIdAndIsDeletedAndIsLatest(Long patientTrackId, boolean isDeleted, boolean isLatest) {
        return mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(patientTrackId, isDeleted, isLatest);
    }
    
    /**
     * <p>
     * To map existing mental health values.
     * </p>
     *
     * @param mentalHealth
     * @param existingMentalHealth
     * @return MentalHealth - entity
     */
    public MentalHealth mapExistingMentalHealth(MentalHealth mentalHealth, MentalHealth existingMentalHealth) {
        if(Objects.isNull(mentalHealth.getPhq4MentalHealth())) {
            mentalHealth.setPhq4MentalHealth(existingMentalHealth.getPhq4MentalHealth());
        }
        if(Objects.isNull(mentalHealth.getPhq4Score())) {
            mentalHealth.setPhq4Score(existingMentalHealth.getPhq4Score());
        }
        if(Objects.isNull(mentalHealth.getPhq4FirstScore())) {
            mentalHealth.setPhq4FirstScore(existingMentalHealth.getPhq4FirstScore());
        }
        if(Objects.isNull(mentalHealth.getPhq4SecondScore())) {
            mentalHealth.setPhq4SecondScore(existingMentalHealth.getPhq4SecondScore());
        }
        if(Objects.isNull(mentalHealth.getPhq4RiskLevel())) {
            mentalHealth.setPhq4RiskLevel(existingMentalHealth.getPhq4RiskLevel());
        }
        if(Objects.isNull(mentalHealth.getPhq9MentalHealth())) {
            mentalHealth.setPhq9MentalHealth(existingMentalHealth.getPhq9MentalHealth());
        }
        if(Objects.isNull(mentalHealth.getPhq9Score())) {
            mentalHealth.setPhq9Score(existingMentalHealth.getPhq9Score());
        }
        if(Objects.isNull(mentalHealth.getPhq9RiskLevel())) {
            mentalHealth.setPhq9RiskLevel(existingMentalHealth.getPhq9RiskLevel());
        }
        if(Objects.isNull(mentalHealth.getGad7MentalHealth())) {
            mentalHealth.setGad7MentalHealth(existingMentalHealth.getGad7MentalHealth());
        }
        if(Objects.isNull(mentalHealth.getGad7Score())) {
            mentalHealth.setGad7Score(existingMentalHealth.getGad7Score());
        }
        if(Objects.isNull(mentalHealth.getGad7RiskLevel())) {
            mentalHealth.setGad7RiskLevel(existingMentalHealth.getGad7RiskLevel());
        }
        return mentalHealth;
    }
}
