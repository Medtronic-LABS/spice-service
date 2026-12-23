package com.mdtlabs.coreplatform.spiceservice.common;

import com.mdtlabs.coreplatform.spiceservice.common.dto.RiskAlgorithmDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import com.mdtlabs.coreplatform.spiceservice.symptom.service.SymptomService;

import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.spiceservice.staticdata.service.RiskBandService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.RiskBands;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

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

    private final SymptomService symptomService;

    private final RiskBandService riskBandService;

    public RiskAlgorithm(StaticDataService staticDataService, SymptomService symptomService,
                         RiskBandService riskBandService) {
        this.staticDataService = staticDataService;
        this.symptomService = symptomService;
        this.riskBandService = riskBandService;
    }

    /** UHIS-3413: the thresholds in force for a domain; the built-in values when there is no store (tests, older data). */
    private Map<String, Object> bands(String domain) {
        return Objects.isNull(riskBandService) ? RiskBands.defaults(domain) : riskBandService.effective(domain);
    }

    private static double band(Map<String, Object> bands, String key) {
        return ((Number) bands.get(key)).doubleValue();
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
        if (Boolean.TRUE.equals(riskAlgorithmDto.getIsPregnant())) {
            return Constants.HIGH;
        }
        List<Symptom> symptoms = (!Objects.isNull(riskAlgorithmDto.getNcdSymptoms()) && !riskAlgorithmDto.getNcdSymptoms().isEmpty()) ?
                symptomService.getSymptoms(riskAlgorithmDto.getNcdSymptoms()) : new ArrayList<>();
        String bpRiskLevel = null;
        if (!Objects.isNull(riskAlgorithmDto.getAvgSystolic()) && !Objects.isNull(riskAlgorithmDto.getAvgDiastolic())) {
            bpRiskLevel = calculateRiskLevelFromBpReading(riskAlgorithmDto.getAvgSystolic(),
                    riskAlgorithmDto.getAvgDiastolic(), riskAlgorithmDto.getRiskLevel(), symptoms);
        }
        String bgRiskLevel = calculateRiskLevelFromGlucoseData(riskAlgorithmDto.getGlucoseValue(),
                riskAlgorithmDto.getGlucoseType(), symptoms);
        return calculateRisk(bpRiskLevel, bgRiskLevel);
    }

    /**
     * This method is used to calculate risk level form bp and bg risk level
     *
     * @param bpRiskLevel - bp risk level
     * @param bgRiskLevel - bg risk level
     * @return String - risk level
     */
    public String calculateRisk(String bpRiskLevel, String bgRiskLevel) {
        if (Objects.isNull(bpRiskLevel) && Objects.isNull(bgRiskLevel)) {
            return null;
        }
        int bpRiskLevelIndex = Constants.RED_RISK_ORDER.indexOf(bpRiskLevel);
        int bgRiskLevelIndex = Constants.RED_RISK_ORDER.indexOf(bgRiskLevel);
        return bgRiskLevelIndex >= bpRiskLevelIndex ? bgRiskLevel : bpRiskLevel;
    }

    /**

     * This method is used to calculate risk level from glucose data.
     *
     * @param glucoseValue      - glucose value
     * @param glucoseType       - glucose type
     * @param symptoms          - List of symptoms
     * @return String - risk level
     */
    public String calculateRiskLevelFromGlucoseData(Double glucoseValue, String glucoseType, List<Symptom> symptoms) {
        String riskLevel = null;
        List<Symptom> bgSymptoms = symptoms.stream().filter(symptom -> !Objects.isNull(symptom.getType()) && symptom.getType().equals(Constants.DIABETES)).collect(Collectors.toList());
        boolean isRedRiskSymptoms = bgSymptoms.stream().anyMatch(obj -> !Objects.isNull(obj.getCategory()) && obj.getCategory().equals(Constants.RED_RISK));
        if (Objects.isNull(glucoseValue)) {
            return null;
        }
        Map<String, Object> g = bands(RiskBands.GLUCOSE);
        double hypoglycemia = band(g, "hypoglycemia");
        double lowFrom = band(g, "serverLowFrom");
        double moderateFrom = band(g, "moderateFrom");
        double higherModerateFrom = band(g, "higherModerateFrom");
        double highAbove = band(g, "highAbove");
        if ((glucoseType.equals(Constants.FBS) && (glucoseValue >= lowFrom && glucoseValue <= band(g, "serverFbsLowTo")))
                || (glucoseType.equals(Constants.RBS) && (glucoseValue >= lowFrom && glucoseValue <= band(g, "serverRbsLowTo")))) {
            riskLevel = Constants.LOW;
        }

        if (((glucoseType.equals(Constants.FBS) && ((glucoseValue >= band(g, "serverFbsRaisedFrom") && glucoseValue <= moderateFrom)
                || (glucoseValue >= hypoglycemia && glucoseValue <= lowFrom)))
                || (glucoseType.equals(Constants.RBS) && ((glucoseValue >= band(g, "serverRbsRaisedFrom") && glucoseValue <= moderateFrom)
                || (glucoseValue >= hypoglycemia && glucoseValue <= lowFrom)))) && !isRedRiskSymptoms) {
            riskLevel = Constants.LOWER_MODERATE;
        }

        if ((glucoseValue >= moderateFrom && glucoseValue <= higherModerateFrom) && !isRedRiskSymptoms) {
            riskLevel = Constants.MODERATE;
        }

        if (((glucoseValue >= higherModerateFrom && glucoseValue <= highAbove) || glucoseValue < hypoglycemia) && !isRedRiskSymptoms) {
            riskLevel = Constants.HIGHER_MODERATE;
        }

        if (glucoseValue > highAbove || isRedRiskSymptoms) {
            riskLevel = Constants.HIGH;
        }
        return riskLevel;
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
    // S2589 is a false positive here: below crisis does not imply "up to crisis - 1" for fractional averages (179.5)
    @SuppressWarnings("java:S2589")
    public String calculateRiskLevelFromBpReading(Double avgSystolic, Double avgDiastolic, String existingRiskLevel, List<Symptom> symptoms) {
        Map<String, Object> b = bands(RiskBands.BLOOD_PRESSURE);
        double maxSystolic = band(b, "raisedSystolic");
        double maxDiastolic = band(b, "raisedDiastolic");
        double minSystolic = band(b, "hypotensionSystolic");
        double minDiastolic = band(b, "hypotensionDiastolic");
        double crisisSystolic = band(b, "crisisSystolic");
        double crisisDiastolic = band(b, "crisisDiastolic");
        double highSystolic = band(b, "highSystolic");
        double highDiastolic = band(b, "highDiastolic");
        // Averages can be fractional (e.g. 179.5), so "up to crisis - 1" is a real upper limit, not the same as "below crisis".
        double moderateSystolicTo = crisisSystolic - 1;
        double moderateDiastolicTo = crisisDiastolic - 1;
        String riskLevel = null;
        List<Symptom> bpSymptoms = symptoms.stream().filter(symptom -> symptom.getType().equals(Constants.HYPERTENSION)).toList();
        boolean isRedRiskSymptoms = bpSymptoms.stream().anyMatch(obj -> obj.getCategory().equals(Constants.RED_RISK));
        if ((avgSystolic >= crisisSystolic || avgDiastolic >= crisisDiastolic) || (avgSystolic < minSystolic || avgDiastolic < minDiastolic)) {
            riskLevel = isRedRiskSymptoms ? Constants.HIGH : Constants.HIGHER_MODERATE;
        } else if ((avgSystolic >= highSystolic && avgSystolic <= moderateSystolicTo)
                || (avgDiastolic >= highDiastolic && avgDiastolic <= moderateDiastolicTo)) {
            riskLevel = Constants.MODERATE;
        } else if ((avgSystolic >= maxSystolic && avgSystolic <= highSystolic - 1)
                || (avgDiastolic >= maxDiastolic && avgDiastolic <= highDiastolic - 1)) {
            riskLevel = Constants.LOWER_MODERATE;
        } else if ((avgSystolic >= minSystolic && avgSystolic < maxSystolic) &&
                (avgDiastolic >= minDiastolic && avgDiastolic < maxDiastolic)) {
            riskLevel = Constants.LOW;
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
                && Objects.equals(existingRiskLevel, Constants.HIGH)) {
            riskLevel = Constants.MODERATE;
        }

        if ((avgSystolic > systolicThreshold && avgSystolic <= 179) || (avgDiastolic > diastolicThreshold
                && avgDiastolic <= 109 && (Objects.equals(existingRiskLevel, Constants.MODERATE)
                || Objects.equals(existingRiskLevel, Constants.LOW)))) {
            riskLevel = Constants.MODERATE;
        }
        return riskLevel;
    }

}
