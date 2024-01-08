package com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPregnancyDetails;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.PatientPregnancyDetailsRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.model.dto.spice.FrequencyDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.Frequency;
import com.mdtlabs.coreplatform.common.model.entity.spice.FrequencyType;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTreatmentPlan;
import com.mdtlabs.coreplatform.common.util.DateUtil;
import com.mdtlabs.coreplatform.spiceservice.frequency.service.FrequencyService;
import com.mdtlabs.coreplatform.spiceservice.frequencytype.service.FrequencyTypeService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.CultureService;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.repository.PatientTreatmentPlanRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;

/**
 * <p>
 * This service class contain all the business logic for patient treatment plan
 * module and perform all the user operation here.
 * </p>
 *
 * @author VigneshKumar created on Jun 30, 2022
 */
@Service
public class PatientTreatmentPlanServiceImpl implements PatientTreatmentPlanService {
    
    @Autowired
    private CultureService cultureService;

    @Autowired
    private FrequencyService frequencyService;
    
    @Autowired
    private FrequencyTypeService frequencyTypeService;

    @Autowired
    private PatientPregnancyDetailsRepository pregnancyDetailsRepository;

    @Autowired
    private PatientTreatmentPlanRepository patientTreatmentPlanRepository;

    /**
     * {@inheritDoc}
     */
    public PatientTreatmentPlan getPatientTreatmentPlan(Long patientTrackId) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, gets patient treatment plan");
        List<PatientTreatmentPlan> treatmentPlan = patientTreatmentPlanRepository
            .findByPatientTrackIdAndIsDeletedOrderByUpdatedAtDesc(patientTrackId, Constants.BOOLEAN_FALSE);
        return treatmentPlan.isEmpty() ? null : treatmentPlan.get(Constants.ZERO);
    }

    /**
     * {@inheritDoc}
     */
    public PatientTreatmentPlan getPatientTreatmentPlanDetails(Long id) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, gets patient treatment plan with id");
        return patientTreatmentPlanRepository.findFirstByPatientTrackIdAndIsDeletedOrderByUpdatedAtDesc(id, Constants.BOOLEAN_FALSE);
    }

    /**
     * {@inheritDoc}
     */
    public PatientTreatmentPlan getPatientTreatmentPlanDetails(Long id, String cvdRiskLevel, Long tenantId) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, gets patient treatment plan with tenant id");
        return patientTreatmentPlanRepository.findByPatientTrackIdAndIsDeleted(id, Boolean.FALSE);
    }

    /**
     * {@inheritDoc}
     */
    public List<Map<String, String>> createProvisionalTreatmentPlan(PatientTracker patientTracker, String cvdRiskLevel,
        Long tenantId, boolean addHba1c, boolean setBgDefaultFrequency, boolean isPregnancyAnc) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, create provisional Treatment plan");
        PatientTreatmentPlan treatmentPlan = getPatientTreatmentPlanByPatientTracker(patientTracker.getId());
        List<Frequency> frequencyList =  new ArrayList<>(frequencyService.getFrequencyListByRiskLevel(cvdRiskLevel));
        if(addHba1c) {
            frequencyList.add(frequencyService
                    .getFrequencyByFrequencyNameAndType(Constants.HBA1C_DEFAULT_FREQUENCY, Constants.FREQUENCY_HBA1C_CHECK));
        }
        List<Map<String, String>> treatmentPlanResponse;
        if(Constants.CULTURE_VALUES_MAP.isEmpty()) {
            cultureService.getCultureValues();
        }
        Long cultureId = UserContextHolder.getUserDto().getCultureId();
        if(null == cultureId) {
            cultureId = cultureService.getCultureByName(Constants.DEFAULT_CULTURE_VALUE).getId();
        }
        Map<Long, String> frequencyMap = new HashMap<>();
        Map<String, String> frequencyTypeMap = new HashMap<>();
        if(!Objects.isNull(Constants.CULTURE_VALUES_MAP.get(cultureId).get(Constants.CULTURE_VALUE_FREQUENCY))) {
            frequencyMap = Constants.CULTURE_VALUES_MAP.get(cultureId).get(Constants.CULTURE_VALUE_FREQUENCY);
        } 
        List<FrequencyType> frequencyTypes = frequencyTypeService.getFrequencyTypesByCultureId(cultureId);      
        frequencyTypes.stream()
            .forEach(frequency -> frequencyTypeMap.put(frequency.getType(), frequency.getCultureValue()));
        
        frequencyTypeMap.put(Constants.STRING_ZERO, frequencyMap.get(frequencyService
            .getFrequencyByFrequencyNameAndType(Constants.BG_DEFAULT_FREQUENCY, Constants.FREQUENCY_BG_CHECK)
            .getId()));
        if (Objects.isNull(treatmentPlan)) {
            treatmentPlan = new PatientTreatmentPlan();
            treatmentPlan.setTenantId(tenantId);
            treatmentPlan.setPatientTrackId(patientTracker.getId());
            treatmentPlan.setRiskLevel(cvdRiskLevel);
            treatmentPlan.setBgCheckFrequency(setBgDefaultFrequency ? Constants.BG_DEFAULT_FREQUENCY : Constants.BG_PROVISIONAL_FREQUENCY_NAME);
            treatmentPlan.setIsProvisional(Constants.BOOLEAN_TRUE);
            if(isPregnancyAnc) {
                setPregnancyTreatmentPlan(patientTracker, frequencyList, null);
            }
            setFrequencies(frequencyList, treatmentPlan, setBgDefaultFrequency);
            treatmentPlan = patientTreatmentPlanRepository.save(treatmentPlan);
            treatmentPlanResponse = updateNextFollowupDetails(treatmentPlan, frequencyList, patientTracker, frequencyMap, frequencyTypeMap, setBgDefaultFrequency);
        } else {
        	 if(isPregnancyAnc && Objects.isNull(treatmentPlan.getChoCheckFrequency())) {
                 setPregnancyTreatmentPlan(patientTracker, frequencyList, treatmentPlan);
             }
            treatmentPlanResponse = updateNextFollowupDetailsForExisting(treatmentPlan, patientTracker, frequencyMap, frequencyTypeMap);
        }
        return treatmentPlanResponse;
    }

    /**
     * <p>
     * This method is used to get next follow-up dates for existing treatment plan.
     * </p>
     *
     * @param treatmentPlan  - entity
     * @param patientTracker - entity
     * @return Treatment plan response
     */
    public List<Map<String, String>> updateNextFollowupDetailsForExisting(PatientTreatmentPlan treatmentPlan,
            PatientTracker patientTracker, Map<Long, String> frequencyMap, Map<String, String> frequencyTypeMap) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, updates next follow up details");
        List<Map<String, String>> responseList = new ArrayList<>();
        patientTracker.setLastAssessmentDate(new Date());
        if (null != treatmentPlan.getBpCheckFrequency()) {
            constructBpCheckFrequency(treatmentPlan, patientTracker, frequencyMap, frequencyTypeMap, responseList);
        } else {
            patientTracker.setNextMedicalReviewDate(null);
        }
        if (null != treatmentPlan.getBgCheckFrequency()
                && !treatmentPlan.getBgCheckFrequency().equals(Constants.BG_PROVISIONAL_FREQUENCY_NAME)) {
            Map<String, String> responseAsMap = new HashMap<>();
            Frequency frequency = frequencyService
                .getFrequencyByFrequencyNameAndType(treatmentPlan.getBgCheckFrequency(), Constants.DEFAULT);
            if (frequencyMap.containsKey(frequency.getId())) {
                frequency.setName(frequencyMap.get(frequency.getId()));
            }
            patientTracker.setNextBgAssessmentDate(
                DateUtil.getTreatmentPlanFollowupDate(frequency.getPeriod(), frequency.getDuration()));
            responseAsMap.put(Constants.LABEL, frequencyTypeMap.get(Constants.FREQUENCY_BG_CHECK));
            responseAsMap.put(Constants.VALUE, frequency.getName());
            responseList.add(responseAsMap);
        } else {
            Map<String, String> responseAsMap = new HashMap<>();
            responseAsMap.put(Constants.LABEL, frequencyTypeMap.get(Constants.FREQUENCY_BG_CHECK));
            responseAsMap.put(Constants.VALUE, Constants.BG_PROVISIONAL_FREQUENCY_NAME);
            responseList.add(responseAsMap);
            patientTracker.setNextMedicalReviewDate(null);
        }
        if (null != treatmentPlan.getMedicalReviewFrequency()) {
            constructMedicalReviewFrequency(treatmentPlan, patientTracker, frequencyMap, frequencyTypeMap, responseList);
        }
        
        if (null != treatmentPlan.getHba1cCheckFrequency()) {
            Map<String, String> responseAsMap = new HashMap<>();
            Frequency frequency = frequencyService
                .getFrequencyByFrequencyNameAndType(treatmentPlan.getHba1cCheckFrequency(), Constants.DEFAULT);
            if (frequencyMap.containsKey(frequency.getId())) {
                frequency.setName(frequencyMap.get(frequency.getId()));
            }
            responseAsMap.put(Constants.LABEL, frequencyTypeMap.get(Constants.FREQUENCY_HBA1C_CHECK));
            responseAsMap.put(Constants.VALUE, frequency.getName());
            responseList.add(responseAsMap);
        }

        if (null != treatmentPlan.getChoCheckFrequency() && (Objects.nonNull(patientTracker.getIsPregnancyRisk()) && Boolean.TRUE.equals(patientTracker.getIsPregnancyRisk()))) {
            Map<String, String> responseAsMap = new HashMap<>();
            responseAsMap.put(Constants.LABEL, frequencyTypeMap.get(Constants.FREQUENCY_CHO_CHECK));
            responseAsMap.put(Constants.VALUE, treatmentPlan.getChoCheckFrequency());
            responseList.add(responseAsMap);
        }

        return responseList;
    }

    /**
     * Used to construct medical review frquency data
     * @param treatmentPlan
     * @param patientTracker
     * @param frequencyMap
     * @param frequencyTypeMap
     * @param responseList
     */
    private void constructMedicalReviewFrequency(PatientTreatmentPlan treatmentPlan, PatientTracker patientTracker, Map<Long, String> frequencyMap, Map<String, String> frequencyTypeMap, List<Map<String, String>> responseList) {
        Map<String, String> responseAsMap = new HashMap<>();
        Frequency frequency = frequencyService
            .getFrequencyByFrequencyNameAndType(treatmentPlan.getMedicalReviewFrequency(), Constants.DEFAULT);
        if (frequencyMap.containsKey(frequency.getId())) {
            frequency.setName(frequencyMap.get(frequency.getId()));
        }
        patientTracker.setNextBpAssessmentDate(
            DateUtil.getTreatmentPlanFollowupDate(frequency.getPeriod(), frequency.getDuration()));
        responseAsMap.put(Constants.LABEL, frequencyTypeMap.get(Constants.FREQUENCY_MEDICAL_REVIEW));
        responseAsMap.put(Constants.VALUE, frequency.getName());
        responseList.add(responseAsMap);
    }

    /**
     * Used to construct Bp frequency data
     * @param treatmentPlan
     * @param patientTracker
     * @param frequencyMap
     * @param frequencyTypeMap
     * @param responseList
     */
    private void constructBpCheckFrequency(PatientTreatmentPlan treatmentPlan, PatientTracker patientTracker, Map<Long, String> frequencyMap, Map<String, String> frequencyTypeMap, List<Map<String, String>> responseList) {
        Map<String, String> responseAsMap = new HashMap<>();
        Frequency frequency = frequencyService.getFrequencyByFrequencyNameAndType(
                treatmentPlan.getBpCheckFrequency(), Constants.DEFAULT);
        if (frequencyMap.containsKey(frequency.getId())) {
            frequency.setName(frequencyMap.get(frequency.getId()));
        }
        patientTracker.setNextBpAssessmentDate(
                DateUtil.getTreatmentPlanFollowupDate(frequency.getPeriod(), frequency.getDuration()));
        responseAsMap.put(Constants.LABEL, frequencyTypeMap.get(Constants.FREQUENCY_BP_CHECK));
        responseAsMap.put(Constants.VALUE, frequency.getName());
        responseList.add(responseAsMap);
    }

    /**
     * <p>
     * This method is used to set the frequency values in the treatment plan data.
     * </p>
     *
     * @param frequencyList - list of frequency
     * @param treatmentPlan - entity
     * @return treatmentPlanDurations A Map of treatment plan frequencies for fields
     *         like medical review, bp check etc.,
     */
    private Map<String, String> setFrequencies(List<Frequency> frequencyList, PatientTreatmentPlan treatmentPlan, boolean setBgDefaultFrequency) {
        Map<String, String> treatmentPlanDurations = new HashMap<>();
        if (!frequencyList.isEmpty()) {
            for (Frequency frequency : frequencyList) {
                switch (frequency.getType()) {
                case Constants.FREQUENCY_BP_CHECK:
                    treatmentPlan.setBpCheckFrequency(frequency.getName());
                    treatmentPlanDurations.put(Constants.BP_CHECK_FREQUENCY, frequency.getName());
                    break;
                case Constants.FREQUENCY_BG_CHECK:
                    treatmentPlanDurations.put(Constants.BG_CHECK_FREQUENCY, (setBgDefaultFrequency ? frequency.getName() : Constants.BG_PROVISIONAL_FREQUENCY_NAME));
                    break;
                case Constants.FREQUENCY_HBA1C_CHECK:
                    treatmentPlan.setHba1cCheckFrequency(frequency.getName());
                    treatmentPlanDurations.put(Constants.HBA1C_CHECK_FREQUENCY, frequency.getName());
                    break;
                case Constants.FREQUENCY_MEDICAL_REVIEW:
                    treatmentPlan.setMedicalReviewFrequency(frequency.getName());
                    treatmentPlanDurations.put(Constants.MEDICAL_REVIEW_FREQUENCY, frequency.getName());
                    break;
                case Constants.FREQUENCY_CHO_CHECK:
                    treatmentPlan.setChoCheckFrequency(frequency.getName());
                    treatmentPlanDurations.put(Constants.CHO_CHECK_FREQUENCY, frequency.getName());
                    break;
                default:
                    break;
                }
            }
        }
        return treatmentPlanDurations;
    }

    /**
     * <p>
     * This method is used to get next follow-up dates for next treatment plans.
     * </p>
     *
     * @param treatmentPlan  - entity
     * @param frequencyList  - list of frequency
     * @param patientTracker - entity
     * @return Treatment plan response
     */
    public List<Map<String, String>> updateNextFollowupDetails(PatientTreatmentPlan treatmentPlan,
        List<Frequency> frequencyList, PatientTracker patientTracker, Map<Long, String> staticFrequencyMap,
        Map<String, String> frequencyTypeMap, boolean setBgDefaultFrequency) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, updates next follow up details");
        Map<String, Frequency> frequencyMap = new HashMap<>();
        if (!frequencyList.isEmpty()) {
            frequencyList.stream().forEach(frequency -> frequencyMap.put(frequency.getType(), frequency));
            if (!Objects.isNull(frequencyMap.get(Constants.FREQUENCY_MEDICAL_REVIEW))) {
                patientTracker.setNextMedicalReviewDate(DateUtil.getTreatmentPlanFollowupDate(
                        frequencyMap.get(Constants.FREQUENCY_MEDICAL_REVIEW).getPeriod(),
                        frequencyMap.get(Constants.FREQUENCY_MEDICAL_REVIEW).getDuration()));
            } else {
                patientTracker.setNextMedicalReviewDate(null);
            }
            if (!Objects.isNull(frequencyMap.get(Constants.FREQUENCY_BP_CHECK))) {
                patientTracker.setNextBpAssessmentDate(DateUtil.getTreatmentPlanFollowupDate(
                        frequencyMap.get(Constants.FREQUENCY_BP_CHECK).getPeriod(),
                        frequencyMap.get(Constants.FREQUENCY_BP_CHECK).getDuration()));
            } else {
                patientTracker.setNextMedicalReviewDate(null);
            }
            if (treatmentPlan.getBgCheckFrequency().equals(Constants.BG_DEFAULT_FREQUENCY)) {
                patientTracker.setNextBgAssessmentDate(DateUtil.getTreatmentPlanFollowupDate(
                        Constants.BG_DEFAULT_FREQUENCY_PERIOD,
                        Constants.BG_DEFAULT_FRQUENCY_DURATION));
            }
        }
        patientTracker.setLastAssessmentDate(new Date());
        ModelMapper mapper = new ModelMapper();
        List<FrequencyDTO> frequencyDTOs = new ArrayList<>();
        for (Frequency frequency : frequencyList) {
            FrequencyDTO frequencyDTO = mapper.map(frequency, FrequencyDTO.class);
            frequencyDTO.setName(staticFrequencyMap.get(frequency.getId()));
            frequencyDTOs.add(frequencyDTO);
        }
        return constructTreatmentPlanResponse(frequencyDTOs, frequencyTypeMap, setBgDefaultFrequency);
    }
    
    /**
     * {@inheritDoc}
     */
    public Date getTreatmentPlanFollowupDate(String frequencyName, String frequencyType) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, gets treatment plan follow up date");
        Frequency frequency = frequencyService.getFrequencyByFrequencyNameAndType(frequencyName, frequencyType);
        return Objects.isNull(frequency) ? null
                : DateUtil.getTreatmentPlanFollowupDate(frequency.getPeriod(), frequency.getDuration());
    }

    /**
     * {@inheritDoc}
     */
    public Date getTreatmentPlanFollowupDateForAssessment(String frequencyName, String frequencyType, Date assessmentDate) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, gets treatment plan follow up date");
        Frequency frequency = frequencyService.getFrequencyByFrequencyNameAndType(frequencyName, frequencyType);
        return Objects.isNull(frequency) ? null
                : DateUtil.getTreatmentPlanFollowupDateForAssessment(frequency.getPeriod(), frequency.getDuration(), assessmentDate);
    }

    /**
     * <p>
     * Constructs a treatment plan response.
     * </p>
     *
     * @param frequencyLabels - frequency labels
     * @param frequencies     - list of frequency entities
     * @return treatment plan response
     */
    public List<Map<String, String>> constructTreatmentPlanResponse(List<FrequencyDTO> frequencies,
        Map<String, String> frequencyTypeMap, boolean setBgDefaultFrequency) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, construct patient treatment plan response");
        List<Map<String, String>> responseList = new ArrayList<>();
        for (FrequencyDTO frequency : frequencies) {
            Map<String, String> responseAsMap = new HashMap<>();
            switch (frequency.getType()) {
                case Constants.FREQUENCY_MEDICAL_REVIEW, Constants.FREQUENCY_BP_CHECK, Constants.FREQUENCY_HBA1C_CHECK, Constants.FREQUENCY_CHO_CHECK:
                    responseAsMap.put(Constants.LABEL, frequencyTypeMap.get(frequency.getType()));
                    responseAsMap.put(Constants.VALUE, frequency.getName());
                    responseList.add(responseAsMap);
                    break;
                case Constants.FREQUENCY_BG_CHECK:
                    responseAsMap.put(Constants.LABEL, frequencyTypeMap.get(frequency.getType()));
                    responseAsMap.put(Constants.VALUE,
                        setBgDefaultFrequency ? frequencyTypeMap.get(Constants.STRING_ZERO) : Constants.BG_PROVISIONAL_FREQUENCY_NAME);
                    responseList.add(responseAsMap);
                    break;
                default:
                    break;
                }
        }
        return responseList;
    }

    /**
     * {@inheritDoc}
     */
    public boolean updateTreatmentPlanData(PatientTreatmentPlan patientTreatmentPlan) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, update patient treatment plan data");
        PatientTreatmentPlan response;
        if (Objects.isNull(patientTreatmentPlan.getId())) {
            patientTreatmentPlan.setLatest(Constants.BOOLEAN_TRUE);
            response = patientTreatmentPlanRepository.save(patientTreatmentPlan);
        } else {
            PatientTreatmentPlan existPatientTreatmentPlan = patientTreatmentPlanRepository
                    .findByIdAndIsDeleted(patientTreatmentPlan.getId(), Constants.BOOLEAN_FALSE);
            if (Objects.isNull(existPatientTreatmentPlan)) {
                throw new DataNotFoundException(1351);
            }
            existPatientTreatmentPlan.setPatientVisitId(patientTreatmentPlan.getPatientVisitId());
            existPatientTreatmentPlan.setBgCheckFrequency(patientTreatmentPlan.getBgCheckFrequency());
            existPatientTreatmentPlan.setBpCheckFrequency(patientTreatmentPlan.getBpCheckFrequency());
            existPatientTreatmentPlan.setHba1cCheckFrequency(patientTreatmentPlan.getHba1cCheckFrequency());
            existPatientTreatmentPlan.setMedicalReviewFrequency(patientTreatmentPlan.getMedicalReviewFrequency());
            existPatientTreatmentPlan.setChoCheckFrequency(patientTreatmentPlan.getChoCheckFrequency());
            existPatientTreatmentPlan.setTenantId(UserSelectedTenantContextHolder.get());
            response = patientTreatmentPlanRepository.save(existPatientTreatmentPlan);
        }

        return !Objects.isNull(response);
    }

    /**
     * <p>
     * To get the next follow up date.
     * </p>
     *
     * @param patientTrackId - patient track id
     * @param freqName       - frequency name
     * @return Date - next follow up date
     */
    public Date getNextFollowUpDate(long patientTrackId, String freqName) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, gets next follow up date");
        PatientTreatmentPlan patientTreatmentPlan = getPatientTreatmentPlan(patientTrackId);
        if (!Objects.isNull(patientTreatmentPlan)) {
            String freqType = Constants.DEFAULT;
            if (freqName.equalsIgnoreCase(Constants.FREQUENCY_MEDICAL_REVIEW)) {
                freqName = patientTreatmentPlan.getMedicalReviewFrequency();
            } else if (freqName.equalsIgnoreCase(Constants.FREQUENCY_BP_CHECK)) {
                freqName = patientTreatmentPlan.getBpCheckFrequency();
            } else if (freqName.equalsIgnoreCase(Constants.FREQUENCY_BG_CHECK)) {
                freqName = patientTreatmentPlan.getBgCheckFrequency();
            }
            return getTreatmentPlanFollowupDate(freqName, freqType);
        }
        return null;
    }

    /**
     * <p>
     * This method is used to get patient treatment plan.
     * </p>
     *
     * @param patientTrackId - patient track Id
     * @return Treatment plan
     */
    private PatientTreatmentPlan getPatientTreatmentPlanByPatientTracker(Long patientTrackId) {
        Logger.logDebug("In PatientTreatmentPlanServiceImpl, gets patient treatment plan with patient track id");
        List<PatientTreatmentPlan> treatmentPlans = patientTreatmentPlanRepository.findByPatientTrackId(patientTrackId);
        return treatmentPlans.isEmpty() ? null : treatmentPlans.get(0);
    }

    /**
     * <p>
     * This method is used to prepare provisional treatment plan for pregnancy ANC
     * </p>
     *
     * @param patientTracker - patient tracker entity
     * @param frequencyList  - list of frequency
     */
    private void setPregnancyTreatmentPlan(PatientTracker patientTracker, List<Frequency> frequencyList,
            PatientTreatmentPlan patientTreatmentPlan) {
        PatientPregnancyDetails pregnancyDetails = pregnancyDetailsRepository
                .findByPatientTrackIdAndIsLatestAndIsDeleted(patientTracker.getId(), Constants.BOOLEAN_TRUE,
                        Constants.BOOLEAN_FALSE);
        if (!Objects.isNull(pregnancyDetails)) {
            Date lastMenstrualDate = pregnancyDetails.getLastMenstrualPeriodDate();
            int gestationalWeeks = DateUtil.getWeeks(lastMenstrualDate);
            if (gestationalWeeks >= 4 && gestationalWeeks <= 40) {
                List<Frequency> frequencies = frequencyService.getFrequencies();
                List<Frequency> defaultFrequencies = frequencies.stream()
                        .filter(frequency -> frequency.getType().equals(Constants.DEFAULT)).toList();
                boolean isDangerSymptoms = Objects.isNull(pregnancyDetails.getIsDangerSymptom())
                        ? Constants.BOOLEAN_FALSE
                        : pregnancyDetails.getIsDangerSymptom();
                List<String> treatmentPlans = Constants.PREGNANCY_TREATMENT_PLANS.entrySet().stream()
                        .filter(treatmentPlan -> treatmentPlan.getValue().contains(gestationalWeeks))
                        .map(Map.Entry::getKey).toList();
                List<Frequency> medicalReviewFrequencies = defaultFrequencies.stream().filter(frequency -> frequency
                        .getName().equals(isDangerSymptoms ? Constants.EVERY_TWO_WEEKS : treatmentPlans.get(0)))
                        .toList();
                frequencyList.removeIf(
                        frequency -> frequency.getType().equalsIgnoreCase(Constants.FREQUENCY_MEDICAL_REVIEW));
                ModelMapper mapper = new ModelMapper();
                FrequencyDTO medicalReviewFrequency = mapper.map(medicalReviewFrequencies.get(0),
                        FrequencyDTO.class);
                medicalReviewFrequency.setType(Constants.FREQUENCY_MEDICAL_REVIEW);
                frequencyList.add(mapper.map(medicalReviewFrequency, Frequency.class));
                if (isDangerSymptoms) {
                    if (Objects.isNull(patientTreatmentPlan)) {
                        List<Frequency> choFrequencies = defaultFrequencies.stream()
                                .filter(frequency -> frequency.getName().equals(Constants.EVERY_ONE_MONTH)).toList();
                        FrequencyDTO choFrequency = mapper.map(choFrequencies.get(0), FrequencyDTO.class);
                        choFrequency.setType(Constants.FREQUENCY_CHO_CHECK);
                        frequencyList.add(mapper.map(choFrequency, Frequency.class));
                    } else {
                        patientTreatmentPlan.setChoCheckFrequency(Constants.EVERY_ONE_MONTH);
                        patientTreatmentPlanRepository.save(patientTreatmentPlan);
                    }
                }
            }
        }
    }
    
}