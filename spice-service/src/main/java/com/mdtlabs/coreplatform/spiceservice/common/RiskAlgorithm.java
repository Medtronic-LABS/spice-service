package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.mdtlabs.coreplatform.spiceservice.metadata.service.RiskAlgorithmService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.dto.spice.RedRiskDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RiskAlgorithmDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.model.entity.spice.Symptom;
import com.mdtlabs.coreplatform.spiceservice.symptom.service.SymptomService;

/**
 * <p>
 * This class is for risk algorithm calculation.
 * </p>
 *
 * @author VigneshKumar created on Jun 30, 2022
 */
@Service
public class RiskAlgorithm {

    @Autowired
    private SymptomService symptomService;

    @Autowired
    private RiskAlgorithmService riskAlgorithmService;

    /**
     * This method is used to get risk level in assessment.
     *
     * @param riskAlgorithmDto - risk algorithm
     * @return String - risk level
     */
    public String getRiskLevelInAssessmentDbm(RiskAlgorithmDTO riskAlgorithmDto) {
        String riskLevel = null;
        if (!Objects.isNull(riskAlgorithmDto.getIsPregnant()) && Boolean.TRUE.equals(riskAlgorithmDto.getIsPregnant())) {
            riskLevel = Constants.HIGH;
        } else if (!Objects.isNull(riskAlgorithmDto.getRiskLevel())) {
            riskAlgorithmDto.setRiskLevel(calculateRiskLevelFromBpReading(riskAlgorithmDto.getAvgSystolic(),
                riskAlgorithmDto.getAvgDiastolic(), riskAlgorithmDto.getRiskLevel()));

            riskLevel = calculateRiskFromSymptomAndBpReading(riskAlgorithmDto);
        }
        return riskLevel;
    }

    /**
     * This method is used to calculate risk level form bp reading.
     *
     * @param avgSystolic       - average systolic
     * @param avgDiastolic      - average diastolic
     * @param existingRiskLevel - existing risk level
     * @return String - bp reading
     */
    public String calculateRiskLevelFromBpReading(Integer avgSystolic, Integer avgDiastolic, String existingRiskLevel) {
        int systolicThreshold = Constants.BP_THRESHOLD_SYSTOLIC;
        int diastolicThreshold = Constants.BP_THRESHOLD_DIASTOLIC;
        String riskLevel = null;
        if (!Objects.isNull(avgSystolic) && !Objects.isNull(avgDiastolic)) {
            riskLevel = calculateRiskLevel(avgSystolic, avgDiastolic, existingRiskLevel, systolicThreshold,
                    diastolicThreshold, riskLevel);
            if (((avgSystolic >= 161 && avgSystolic <= 179) || (avgDiastolic >= 100 && avgDiastolic <= 109))
                && StringUtils.equals(existingRiskLevel, Constants.HIGH)) {
                riskLevel = Constants.HIGHER_MODERATE;
            }

            if ((avgSystolic >= 180 && avgSystolic <= 199) || (avgDiastolic >= 110 && avgDiastolic <= 119)) {
                riskLevel = Constants.HIGHER_MODERATE;
            }
        } else {
            riskLevel = existingRiskLevel;
        }
        return riskLevel;
    }

    /**
     * <p>
     * Calculate risk level using various values.
     * </p>
     * 
     * @param avgSystolic - average systolic
     * @param avgDiastolic - average diastolic
     * @param existingRiskLevel - existing risk level
     * @param systolicThreshold - systolic threshold
     * @param diastolicThreshold - diastolic threshold
     * @param riskLevel - risk level
     * @return String - risk level
     */
    private String calculateRiskLevel(Integer avgSystolic, Integer avgDiastolic, String existingRiskLevel,
            int systolicThreshold, int diastolicThreshold, String riskLevel) {
        if (avgSystolic <= systolicThreshold && avgDiastolic <= diastolicThreshold) {
            riskLevel = Constants.LOW;
        }

        if (((avgSystolic >= 141 && avgSystolic <= 160) || (avgDiastolic >= 91 && avgDiastolic <= 99))
                && StringUtils.equals(existingRiskLevel, Constants.HIGH)) {
            riskLevel = Constants.MODERATE;
        }

        if ((avgSystolic > systolicThreshold && avgSystolic <= 179) || (avgDiastolic > diastolicThreshold
                && avgDiastolic <= 109 && (StringUtils.equals(existingRiskLevel, Constants.MODERATE)
                        || StringUtils.equals(existingRiskLevel, Constants.LOW)))) {
            riskLevel = Constants.MODERATE;
        }
        return riskLevel;
    }

    /**
     * Calculates risk level from symptom and bp reading.
     *
     * @param riskAlgorithmDto - risk algorithm dto
     * @return String - risk level
     */
    public String calculateRiskFromSymptomAndBpReading(RiskAlgorithmDTO riskAlgorithmDto) {
        if (!Objects.isNull(riskAlgorithmDto.getSymptoms()) && !riskAlgorithmDto.getSymptoms().isEmpty()) {
            Map<String, Integer> patientSymptomsCount = getPatientSymptomsCategoriesCount(riskAlgorithmDto);
            String symptomRiskLevel = calculateRiskLevelFromSymptoms(patientSymptomsCount, riskAlgorithmDto);
            riskAlgorithmDto.setRiskLevel(symptomRiskLevel);
        }

        if (!Objects.isNull(riskAlgorithmDto.getAvgSystolic()) && (riskAlgorithmDto.getAvgSystolic() >= 200
            || riskAlgorithmDto.getAvgDiastolic() >= 120)) {
            riskAlgorithmDto.setRiskLevel(Constants.HIGH);
        }
        if (!Objects.isNull(riskAlgorithmDto.getGlucoseValue())) {
            riskAlgorithmDto.setRiskLevel(calculateRiskLevelFromGlucoseData(riskAlgorithmDto.getGlucoseValue(),
                riskAlgorithmDto.getGlucoseType(), riskAlgorithmDto.getRiskLevel()));
        }
        return riskAlgorithmDto.getRiskLevel();

    }

    /**
     * Gets the patient symptoms categories count by risk algorithm dto.
     *
     * @param riskAlgorithmDTO - dto
     * @return Map - symptoms categories count map
     */
    public Map<String, Integer> getPatientSymptomsCategoriesCount(RiskAlgorithmDTO riskAlgorithmDTO) {
        Map<String, List<Long>> symptomsCategories = Map.of(Constants.CATEGORY_TWO, new ArrayList<>(),
            Constants.CATEGORY_THREE, new ArrayList<>(), Constants.CATEGORY_FOUR, new ArrayList<>(),
            Constants.CATEGORY_FIVE, new ArrayList<>());
        List<Symptom> symptoms = symptomService.getSymptoms();
        for (Symptom symptom : symptoms) {
            if (!Constants.OTHER.equals(symptom.getName())) {
                addSymptomCategories(symptomsCategories, symptom);
            }
        }
        return calculateSymptomsCategoriesCount(riskAlgorithmDTO.getSymptoms(), symptomsCategories);

    }

    /**
     * <p>
     * Adds symptom categories using symptom.
     * <p>
     *
     * @param symptomsCategories - symptom categoried
     * @param symptom - entity
     */
    private void addSymptomCategories(Map<String, List<Long>> symptomsCategories, Symptom symptom) {
        if (!Objects.isNull(symptom.getCategories())
                && Boolean.TRUE.equals(symptom.getCategories().get(Constants.STRING_TWO))) {
            symptomsCategories.get(Constants.CATEGORY_TWO).add(symptom.getId());
        }
        if (!Objects.isNull(symptom.getCategories())
                && Boolean.TRUE.equals(symptom.getCategories().get(Constants.STRING_THREE))) {
            symptomsCategories.get(Constants.CATEGORY_THREE).add(symptom.getId());
        }
        if (!Objects.isNull(symptom.getCategories())
                && Boolean.TRUE.equals(symptom.getCategories().get(Constants.STRING_FOUR))) {
            symptomsCategories.get(Constants.CATEGORY_FOUR).add(symptom.getId());
        }
        if (!Objects.isNull(symptom.getCategories())
                && Boolean.TRUE.equals(symptom.getCategories().get(Constants.STRING_FIVE))) {
            symptomsCategories.get(Constants.CATEGORY_FIVE).add(symptom.getId());
        }
    }

    /**
     * Calculates symptoms categories count.
     *
     * @param patientSymptoms    - set of symptoms
     * @param symptomsCategories - map of categories
     * @return Map - symptoms categories map
     */
    public Map<String, Integer> calculateSymptomsCategoriesCount(Set<Long> patientSymptoms,
        Map<String, List<Long>> symptomsCategories) {
        Map<String, Integer> symptomsCategoriesCount = new HashMap<>();
        symptomsCategoriesCount.put(Constants.CATEGORY_TWO_COUNT, Constants.ZERO);
        symptomsCategoriesCount.put(Constants.CATEGORY_THREE_COUNT, Constants.ZERO);
        symptomsCategoriesCount.put(Constants.CATEGORY_FOUR_COUNT, Constants.ZERO);
        symptomsCategoriesCount.put(Constants.CATEGORY_FIVE_COUNT, Constants.ZERO);

        for (Long symptomId : patientSymptoms) {
            if (symptomsCategories.get(Constants.CATEGORY_TWO).contains(symptomId)) {
                symptomsCategoriesCount.replace(Constants.CATEGORY_TWO_COUNT,
                    symptomsCategoriesCount.get(Constants.CATEGORY_TWO_COUNT) + Constants.ONE);
            }
            if (symptomsCategories.get(Constants.CATEGORY_THREE).contains(symptomId)) {
                symptomsCategoriesCount.replace(Constants.CATEGORY_THREE_COUNT,
                    symptomsCategoriesCount.get(Constants.CATEGORY_THREE_COUNT) + Constants.ONE);
            }
            if (symptomsCategories.get(Constants.CATEGORY_FOUR).contains(symptomId)) {
                symptomsCategoriesCount.replace(Constants.CATEGORY_FOUR_COUNT,
                    symptomsCategoriesCount.get(Constants.CATEGORY_FOUR_COUNT) + Constants.ONE);
            }
            if (symptomsCategories.get(Constants.CATEGORY_FIVE).contains(symptomId)) {
                symptomsCategoriesCount.replace(Constants.CATEGORY_FIVE_COUNT,
                    symptomsCategoriesCount.get(Constants.CATEGORY_FIVE_COUNT) + Constants.ONE);
            }

        }
        return symptomsCategoriesCount;
    }

    /**
     * Calculate risk level from symptoms information.
     *
     * @param patientSymptomsCount - patient symptoms count
     * @param riskAlgorithmDto     - dto
     * @return String - risk level
     */
    public String calculateRiskLevelFromSymptoms(Map<String, Integer> patientSymptomsCount,
        RiskAlgorithmDTO riskAlgorithmDto) {
        String symptomRiskLevel = riskAlgorithmDto.getRiskLevel();
        if (patientSymptomsCount.get(Constants.CATEGORY_FOUR_COUNT) >= Constants.ONE) {
            symptomRiskLevel = Constants.HIGHER_MODERATE;
        }
        if (patientSymptomsCount.get(Constants.CATEGORY_FIVE_COUNT) >= Constants.ONE
            || patientSymptomsCount.get(Constants.CATEGORY_TWO_COUNT) >= Constants.ONE) {
            symptomRiskLevel = Constants.HIGH;
        }
        if ((riskAlgorithmDto.getAvgSystolic() <= 90 || riskAlgorithmDto.getAvgDiastolic() <= 60)
            && patientSymptomsCount.get(Constants.CATEGORY_THREE_COUNT) >= Constants.ONE) {
            symptomRiskLevel = Constants.HIGH;
        }
        return symptomRiskLevel;
    }

    /**
     * This method is used to calculate risk level from glucose data.
     *
     * @param glucoseValue      - glucose value
     * @param glucoseType       - glucose type
     * @param existingRiskLevel - existing risk level
     * @return String - risk level
     */
    public String calculateRiskLevelFromGlucoseData(Double glucoseValue, String glucoseType, String existingRiskLevel) {

        if (!existingRiskLevel.equals(Constants.HIGH)
            && ((glucoseType.equals(Constants.RBS) && (glucoseValue >= 13 || glucoseValue < 4))
            || (glucoseType.equals(Constants.FBS) && (glucoseValue > 11 || glucoseValue < 4))
            || (glucoseType.equals(Constants.RBS) && (glucoseValue > 11 || glucoseValue < 4)))) {
            existingRiskLevel = Constants.HIGH;
        }
        if ((glucoseType.equals(Constants.RBS) && glucoseValue > 10 && glucoseValue < 12.9)
            || (glucoseType.equals(Constants.FBS) && glucoseValue > 7.8 && glucoseValue < 11)
            || (glucoseType.equals(Constants.RBS) && glucoseValue > 7.8 && glucoseValue < 11)) {
            switch (existingRiskLevel) {
                case Constants.LOW:
                    existingRiskLevel = Constants.GLUCOSE_MODERATE;
                    break;
                case Constants.MODERATE:
                    existingRiskLevel = Constants.BOTH_MODERATE;
                    break;
                case Constants.HIGHER_MODERATE:
                    existingRiskLevel = Constants.BOTH_HIGHER_MODERATE;
                    break;
                default:
                    break;
            }
        }
        return existingRiskLevel;
    }

    /**
     * Get risk level for new patient based on patient comorbidities, risk factors,
     * diabetes diagnosis and average BP.
     *
     * @param patientTracker PatientTracker object
     * @param redRiskDto     RedRiskDTO object
     * @return riskLevel of the new Patient.
     * @author Niraimathi S
     */
    public String getRiskLevelForNewPatient(PatientTracker patientTracker, RedRiskDTO redRiskDto) {
        String riskLevel = null;
        if (!Objects.isNull(patientTracker.getIsPregnant()) && Boolean.TRUE.equals(patientTracker.getIsPregnant())) {
            riskLevel = Constants.HIGH;
        } else if (Constants.ONE <= redRiskDto.getComorbiditiesCount() || Objects
            .equals(redRiskDto.getDiabetesDiagControlledType(), Constants.DIABETES_UNCONTROLLED_OR_POORLY_CONTROLLED)) {
            riskLevel = Constants.HIGH;
        } else {
            int riskFactorsCount = getRiskFactorsCount(patientTracker);
            riskLevel = calculateRiskFromBpAndRiskFactors(patientTracker, riskFactorsCount, redRiskDto);
        }
        return riskLevel;
    }

    /**
     * Get patient Risk factor count.
     *
     * @param patientTracker PatientTracker object
     * @return riskFactorCount risk factor count
     * @author Niraimathi S
     */
    public int getRiskFactorsCount(PatientTracker patientTracker) {
        int riskFactorCount = Constants.ZERO;
        if (patientTracker.getGender().equals(Constants.GENDER_MALE)) {
            riskFactorCount++;
        }

        if ((patientTracker.getGender().equals(Constants.GENDER_MALE) && patientTracker.getAge() >= 55)
            || (patientTracker.getGender().equals(Constants.GENDER_FEMALE) && patientTracker.getAge() >= 65)) {
            riskFactorCount++;
        }

        if (Boolean.TRUE.equals(patientTracker.getIsRegularSmoker())) {
            riskFactorCount++;
        }

        if (!Objects.isNull(patientTracker.getGlucoseType()) && patientTracker.getGlucoseType().equals(Constants.FBS)
            && patientTracker.getGlucoseValue() >= 5.6 && patientTracker.getGlucoseValue() <= 6.9) {
            riskFactorCount++;
        }
        if (patientTracker.getBmi() >= 30) {
            riskFactorCount++;
        }
        return riskFactorCount;
    }

    /**
     * Calculate the patient risk level from patient BP level, risk factors count
     * and diabetes diagnosis status.
     *
     * @param patientTracker   PatientTracker object
     * @param riskFactorsCount riskFactor count
     * @param redRiskDto       ResRiskDTO object
     * @return risk level of the patient.
     * @author Niraimathi S
     */
    private String calculateRiskFromBpAndRiskFactors(PatientTracker patientTracker, int riskFactorsCount,
        RedRiskDTO redRiskDto) {
        String riskLevel = null;
        if (patientTracker.getAvgSystolic() >= 180 || patientTracker.getAvgDiastolic() >= 110) {
            riskLevel = Constants.HIGH;
        } else if ((patientTracker.getAvgSystolic() >= 160 && patientTracker.getAvgSystolic() <= 179)
                || (patientTracker.getAvgDiastolic() >= 100 && patientTracker.getAvgDiastolic() <= 109)) {
            riskLevel = setsRiskLevel(riskFactorsCount, redRiskDto);
        } else if ((patientTracker.getAvgSystolic() >= 140 && patientTracker.getAvgSystolic() <= 159)
            || (patientTracker.getAvgDiastolic() >= 90 && patientTracker.getAvgDiastolic() <= 99)) {
            riskLevel = setRiskLevel(riskFactorsCount, redRiskDto);
        } else if (patientTracker.getAvgSystolic() <= 139 || patientTracker.getAvgSystolic() <= 89) {
            riskLevel = setRiskLevelOnCount(riskFactorsCount, redRiskDto);
        }
        return riskLevel;
    }

    /**
     * <p>
     * Sets risk level by risk factors count.
     * </p>
     *
     * @param riskFactorsCount - risk factor count
     * @param redRiskDto - red risk dto
     * @return String - risk level
     */
    private String setsRiskLevel(int riskFactorsCount, RedRiskDTO redRiskDto) {
        String riskLevel;
        if (riskFactorsCount > 0 || Objects.equals(redRiskDto.getDiabetesDiagControlledType(), Constants.DIABETES_WELL_CONTROLLED)
                || Objects
                .equals(redRiskDto.getDiabetesDiagControlledType(), Constants.PRE_DIABETES)) {
            riskLevel = Constants.HIGH;
        } else {
            riskLevel = Constants.MODERATE;
        }
        return riskLevel;
    }

    /**
     * <p>
     * Sets risk level on count.
     * </p>
     *
     * @param riskFactorsCount - risk factors count
     * @param redRiskDto - red risk dto
     * @return String - risk level
     */
    private String setRiskLevelOnCount(int riskFactorsCount, RedRiskDTO redRiskDto) {
        String riskLevel;
        if (riskFactorsCount >= 3
                || Objects
                .equals(redRiskDto.getDiabetesDiagControlledType(), Constants.DIABETES_WELL_CONTROLLED)) {
            riskLevel = Constants.MODERATE;
        } else {
            riskLevel = Constants.LOW;
        }
        return riskLevel;
    }

    /**
     * <p>
     * Sets risk level on count.
     * </p>
     *
     * @param riskFactorsCount - risk factors count
     * @param redRiskDto - red risk dto
     * @return String - risk level
     */
    private String setRiskLevel(int riskFactorsCount, RedRiskDTO redRiskDto) {
        String riskLevel;
        if (riskFactorsCount >= 3
                || Objects
                .equals(redRiskDto.getDiabetesDiagControlledType(), Constants.DIABETES_WELL_CONTROLLED)) {
            riskLevel = Constants.HIGH;
        } else if ((riskFactorsCount > 0 && riskFactorsCount <= 2)
                || Objects
                .equals(redRiskDto.getDiabetesDiagControlledType(), Constants.PRE_DIABETES)) {
            riskLevel = Constants.MODERATE;
        } else {
            riskLevel = Constants.LOW;
        }
        return riskLevel;
    }

    /**
     * <p>
     * Calculate CVD risk level and risk score
     * </p>
     *
     * @param countryId       - country ID
     * @param age             - age
     * @param gender          - gender
     * @param bmiValue        - bmi value
     * @param averageSystolic - average systolic value
     * @param isRegularSmoker - regular smoker
     * @return Map<String, Object> - risk details
     */
    public Map<String, Object> getCVDRiskDetails(long countryId, int age, String gender, double bmiValue, int averageSystolic, boolean isRegularSmoker) {
        Map<String, Object> cvdRiskDetails = new HashMap<>();
        cvdRiskDetails.put(Constants.CVD_RISK_LEVEL, null);
        cvdRiskDetails.put(Constants.CVD_RISK_SCORE, null);
        com.mdtlabs.coreplatform.common.model.entity.spice.RiskAlgorithm riskAlgorithmData = riskAlgorithmService.getRiskAlogorithms(countryId);
        List<Map<String, Object>> riskAlgorithm = (List<Map<String, Object>>) riskAlgorithmData.getCvdRiskAlgorithm().get(Constants.NON_LAB);
        List<Map<String, Object>> filteredRiskAlgorithm = riskAlgorithm.stream().filter(riskDetails -> ((String) riskDetails.get(Constants.GENDER)).equalsIgnoreCase(gender)
                && this.checkAgeLimit(age, (String) riskDetails.get(Constants.AGE)) && (boolean) riskDetails.get(Constants.IS_SMOKER) == isRegularSmoker).toList();
        if (!filteredRiskAlgorithm.isEmpty()) {
            List<Map<String, Object>> riskFactors = (List<Map<String, Object>>) filteredRiskAlgorithm.get(0).get(Constants.RISK_FACTORS);
            List<Map<String, Object>> filteredRiskFactors = riskFactors.stream().filter(riskFactor -> this.checkBMIRange((String) riskFactor.get(Constants.BMI), bmiValue)
                    && this.checkSystolicRange((String) riskFactor.get(Constants.SBP), averageSystolic)).toList();
            if (!filteredRiskFactors.isEmpty()) {
                Map<String, Object> riskFactor = filteredRiskFactors.get(0);
                cvdRiskDetails.put(Constants.CVD_RISK_LEVEL, riskFactor.get(Constants.RISK_LEVEL));
                cvdRiskDetails.put(Constants.CVD_RISK_SCORE, riskFactor.get(Constants.RISK_SCORE));
            }
        }
        return cvdRiskDetails;
    }

    /**
     * <p>
     * Check BMI range
     * </p>
     *
     * @param bmiRange - bmi range
     * @param bmiValue - bmi value
     * @return boolean
     */
    private boolean checkBMIRange(String bmiRange, Double bmiValue) {
        if (bmiRange.contains(Constants.GREATER_THAN_OR_EQUAL_TO)) {
            return bmiValue >= Double.parseDouble(bmiRange.split(Constants.GREATER_THAN_OR_EQUAL_TO)[1]);
        } else if (bmiRange.contains(Constants.LESSER_THAN_OR_EQUAL_TO)) {
            return bmiValue <= Double.parseDouble(bmiRange.split(Constants.LESSER_THAN_OR_EQUAL_TO)[1]);
        } else if (bmiRange.contains(Constants.LESSER_THAN)) {
            return bmiValue < Double.parseDouble(bmiRange.split(Constants.LESSER_THAN)[1]);
        } else if (bmiRange.contains(Constants.HYPHEN)) {
            String[] splitRange = bmiRange.split(Constants.HYPHEN);
            Double minValue = Double.parseDouble(splitRange[0]);
            Double maxValue = Double.parseDouble(splitRange[1]);
            return bmiValue >= minValue && bmiValue <= maxValue;
        } else if (bmiRange.contains(Constants.GREATER_THAN)) {
            return bmiValue > Double.parseDouble(bmiRange.split(Constants.GREATER_THAN)[1]);
        } else {
            return false;
        }
    }

    /**
     * <p>
     * Check systolic range
     * </p>
     *
     * @param systolicRange - systolic range
     * @param systolicValue - systolic value
     * @return boolean
     */
    private boolean checkSystolicRange(String systolicRange, Integer systolicValue) {
        if (systolicRange.contains(Constants.GREATER_THAN_OR_EQUAL_TO)) {
            return systolicValue >= Integer.parseInt(systolicRange.split(Constants.GREATER_THAN_OR_EQUAL_TO)[1]);
        } else if (systolicRange.contains(Constants.LESSER_THAN_OR_EQUAL_TO)) {
            return systolicValue <= Integer.parseInt(systolicRange.split(Constants.LESSER_THAN_OR_EQUAL_TO)[1]);
        } else if (systolicRange.contains(Constants.LESSER_THAN)) {
            return systolicValue < Integer.parseInt(systolicRange.split(Constants.LESSER_THAN)[1]);
        } else if (systolicRange.contains(Constants.HYPHEN)) {
            String[] splitRange = systolicRange.split(Constants.HYPHEN);
            Integer minValue = Integer.parseInt(splitRange[0]);
            Integer maxValue = Integer.parseInt(splitRange[1]);
            return systolicValue >= minValue && systolicValue <= maxValue;
        } else if (systolicRange.contains(Constants.GREATER_THAN)) {
            return systolicValue > Integer.parseInt(systolicRange.split(Constants.GREATER_THAN)[1]);
        } else {
            return false;
        }
    }

    /**
     * <p>
     * Check age limit
     * </p>
     *
     * @param age   - age
     * @param limit - age limit
     * @return boolean
     */
    private boolean checkAgeLimit(Integer age, String limit) {
        String[] splitAge = limit.split(Constants.HYPHEN);
        Integer minValue = Integer.parseInt(splitAge[0]);
        Integer maxValue = Integer.parseInt(splitAge[1]);
        return age >= minValue && age <= maxValue;
    }
}
