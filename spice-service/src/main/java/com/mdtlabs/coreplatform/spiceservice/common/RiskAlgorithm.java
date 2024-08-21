package com.mdtlabs.coreplatform.spiceservice.common;

import com.mdtlabs.coreplatform.spiceservice.common.dto.RiskAlgorithmDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * <p>
 * This class is for risk algorithm calculation.
 * </p>
 *
 * @author Gopinath created on Aug 21, 2024
 */
@Component
public class RiskAlgorithm {

    private final StaticDataService staticDataService;

    public RiskAlgorithm(StaticDataService staticDataService) {
        this.staticDataService = staticDataService;
    }

    /**
     * <p>
     * This function calculates the risk level based on pregnancy status and blood pressure readings.
     * </p>
     *
     * @param riskAlgorithmDto {@link RiskAlgorithmDTO} It is an object of type RiskAlgorithmDTO which contains information
     *                         related to a patient's risk assessment, such as their blood pressure readings, symptoms, and
     *                         pregnancy status is given
     * @return {@link String} The method is returning a String variable named "riskLevel" is returned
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
     * <p>
     * This Java function calculates the risk level of a patient based on their symptoms, blood
     * pressure readings, and glucose data.
     * </p>
     *
     * @param riskAlgorithmDto {@link RiskAlgorithmDTO} RiskAlgorithmDTO is a data transfer object that contains information
     *                         about a patient's symptoms, blood pressure readings, and glucose data is given
     * @return {@link String} The method is returning a String which represents the calculated risk level based on the
     * given symptoms and blood pressure readings is returned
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
     * <p>
     * The function calculates the risk level of a patient based on their glucose data and updates
     * the existing risk level accordingly.
     * </p>
     *
     * @param glucoseValue      {@link Double} A Double value representing the glucose level of a patient is given
     * @param glucoseType       {@link String} A string representing the type of glucose data, which can be either "RBS"
     *                          (Random Blood Sugar) or "FBS" (Fasting Blood Sugar) is given
     * @param existingRiskLevel {@link String} The current risk level of the patient based on their glucose data is given
     * @return {@link String} The method returns the updated risk level based on the glucose data provided is returned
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
     * <p>
     * The function calculates the risk level of a patient based on their symptoms and other health
     * data using a set of predefined rules.
     * </p>
     *
     * @param patientSymptomsCount {@link Map<String, Integer>} A map containing the count of different symptom categories for a
     *                             patient is given
     * @param riskAlgorithmDto     {@link RiskAlgorithmDTO} RiskAlgorithmDTO is an object that contains information related to the
     *                             patient's vital signs and other risk factors that can contribute to their overall risk level is given
     * @return {@link String} The method is returning a String value which represents the calculated risk level based
     * on the patient's symptoms count and the risk algorithm DTO is returned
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
     * <p>
     * This Java function returns a map of the count of symptoms in different categories based on a
     * given risk algorithm DTO.
     * </p>
     *
     * @param riskAlgorithmDTO {@link RiskAlgorithmDTO} It is an object of type RiskAlgorithmDTO which contains information
     *                         related to a risk algorithm. It is used to calculate the risk of a patient based on their
     *                         symptoms is given
     * @return {@link Map} A Map<String, Integer> containing the count of symptoms in each category (categories 2,
     * 3, 4, and 5) for the given RiskAlgorithmDTO is returned
     */
    public Map<String, Integer> getPatientSymptomsCategoriesCount(RiskAlgorithmDTO riskAlgorithmDTO) {
        Map<String, List<Long>> symptomsCategories = Map.of(Constants.CATEGORY_TWO, new ArrayList<>(),
                Constants.CATEGORY_THREE, new ArrayList<>(), Constants.CATEGORY_FOUR, new ArrayList<>(),
                Constants.CATEGORY_FIVE, new ArrayList<>());
        List<Symptom> symptoms = staticDataService.getSymptoms();
        for (Symptom symptom : symptoms) {
            if (!Constants.OTHER.equals(symptom.getName())) {
                addSymptomCategories(symptomsCategories, symptom);
            }
        }
        return calculateSymptomsCategoriesCount(riskAlgorithmDTO.getSymptoms(), symptomsCategories);

    }

    /**
     * <p>
     * The function calculates the count of symptoms in different categories for a given set of patient
     * symptoms and a map of symptom categories.
     * </p>
     *
     * @param patientSymptoms    {@link Set<Long>} A set of Long values representing the IDs of symptoms that a patient is
     *                           experiencing is given
     * @param symptomsCategories {@link Map> } A map where the keys are category names (strings) and the values are
     *                           lists of symptom IDs (longs) that belong to that category is given
     * @return {@link Map} The method is returning a Map<String, Integer> object which contains the count of
     * patient symptoms in each category defined in the symptomsCategories map is returned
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
     * <p>
     * The function adds symptom IDs to their respective categories in a map based on the categories
     * specified in the symptom object.
     * </p>
     *
     * @param symptomsCategories {@link Map>} A map that contains symptom categories as keys and lists of symptom
     *                           IDs as values is given
     * @param symptom            {@link Symptom} an object of type Symptom that contains information about a particular symptom,
     *                           including its ID and categories is returned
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
     * <p>
     * This Java function calculates the risk level based on average systolic and diastolic blood
     * pressure readings, and updates the risk level if certain conditions are met.
     * </p>
     *
     * @param avgSystolic       {@link Integer} The average systolic blood pressure of a patient is given
     * @param avgDiastolic      {@link Integer} The average diastolic blood pressure of a patient is given
     * @param existingRiskLevel {@link String} The current risk level of the patient, which is a String value is given
     * @return The method returns a String representing the calculated risk level based on the average
     * systolic and diastolic blood pressure readings, along with the existing risk level is returned
     */
    public String calculateRiskLevelFromBpReading(Double avgSystolic, Double avgDiastolic, String existingRiskLevel) {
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
     * This function calculates the risk level based on average systolic and diastolic blood pressure,
     * existing risk level, and threshold values.
     * </p>
     *
     * @param avgSystolic        {@link Integer} The average systolic blood pressure of a patient is given
     * @param avgDiastolic       {@link Integer} The average diastolic blood pressure of a patient is given
     * @param existingRiskLevel  {@link String} The current risk level of the patient, which is a String value is given
     * @param systolicThreshold  {@link int} The systolic blood pressure threshold used to determine the risk level is given
     * @param diastolicThreshold {@link int} The diastolic blood pressure threshold used to determine the risk level
     *                           of a patient is given
     * @param riskLevel          {@link String} The initial risk level before the method is called is given
     * @return {@link String} The method is returning a String variable named "riskLevel" is reurned
     */
    private String calculateRiskLevel(Double avgSystolic, Double avgDiastolic, String existingRiskLevel,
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

}
