package com.mdtlabs.coreplatform.spiceservice.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.RiskBandService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.RiskBands;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import com.mdtlabs.coreplatform.spiceservice.symptom.service.SymptomService;

/**
 * UHIS-3413: with the default thresholds the risk level is what the code gave before the thresholds became data, for a
 * grid of readings; and changing a threshold moves the level at its boundary.
 */
class RiskAlgorithmBandsTest {

    private final RiskBandService bands = mock(RiskBandService.class);
    private final RiskAlgorithm algorithm = new RiskAlgorithm(mock(StaticDataService.class), mock(SymptomService.class), bands);

    private void useDefaults() {
        when(bands.effective(RiskBands.BLOOD_PRESSURE)).thenReturn(RiskBands.defaults(RiskBands.BLOOD_PRESSURE));
        when(bands.effective(RiskBands.GLUCOSE)).thenReturn(RiskBands.defaults(RiskBands.GLUCOSE));
    }

    private static Symptom redRisk(String type) {
        Symptom symptom = new Symptom();
        symptom.setType(type);
        symptom.setCategory(Constants.RED_RISK);
        return symptom;
    }

    /** The blood pressure rule exactly as it was before UHIS-3413. */
    private static String legacyBp(double sys, double dia, boolean red) {
        String level = null;
        if ((sys >= 180 || dia >= 110) || (sys < 90 || dia < 60)) {
            level = red ? Constants.HIGH : Constants.HIGHER_MODERATE;
        } else if ((sys >= 160 && sys <= 179) || (dia >= 100 && dia <= 109)) {
            level = Constants.MODERATE;
        } else if ((sys >= 140 && sys <= 159) || (dia >= 90 && dia <= 99)) {
            level = Constants.LOWER_MODERATE;
        } else if ((sys >= 90 && sys < 140) && (dia >= 60 && dia < 90)) {
            level = Constants.LOW;
        }
        return level;
    }

    /** The glucose rule exactly as it was before UHIS-3413. */
    private static String legacyGlucose(double v, String type, boolean red) {
        String level = null;
        boolean fbs = type.equals(Constants.FBS);
        boolean rbs = type.equals(Constants.RBS);
        if ((fbs && (v >= 4.4 && v <= 7.2)) || (rbs && (v >= 4.4 && v <= 9.9))) {
            level = Constants.LOW;
        }
        if (((fbs && ((v >= 7.3 && v <= 13.9) || (v >= 3.9 && v <= 4.4)))
                || (rbs && ((v >= 10 && v <= 13.9) || (v >= 3.9 && v <= 4.4)))) && !red) {
            level = Constants.LOWER_MODERATE;
        }
        if ((v >= 13.9 && v <= 16.7) && !red) {
            level = Constants.MODERATE;
        }
        if (((v >= 16.7 && v <= 27.8) || v < 3.9) && !red) {
            level = Constants.HIGHER_MODERATE;
        }
        if (v > 27.8 || red) {
            level = Constants.HIGH;
        }
        return level;
    }

    @Test
    void bloodPressureWithTheDefaultsIsTheOldResultForEveryReadingInAGrid() {
        useDefaults();
        for (boolean red : new boolean[] {false, true}) {
            List<Symptom> symptoms = red ? List.of(redRisk(Constants.HYPERTENSION)) : List.of();
            for (double sys = 50; sys <= 220; sys += 0.5) {
                for (double dia = 30; dia <= 140; dia += 0.5) {
                    assertEquals(legacyBp(sys, dia, red), algorithm.calculateRiskLevelFromBpReading(sys, dia, null, symptoms),
                            sys + "/" + dia + " red=" + red);
                }
            }
        }
    }

    @Test
    void glucoseWithTheDefaultsIsTheOldResultForEveryReadingInAGrid() {
        useDefaults();
        for (String type : new String[] {Constants.FBS, Constants.RBS}) {
            for (boolean red : new boolean[] {false, true}) {
                List<Symptom> symptoms = red ? List.of(redRisk(Constants.DIABETES)) : List.of();
                for (int tenths = 10; tenths <= 400; tenths++) {
                    double value = tenths / 10.0;
                    assertEquals(legacyGlucose(value, type, red), algorithm.calculateRiskLevelFromGlucoseData(value, type, symptoms),
                            type + " " + value + " red=" + red);
                }
            }
        }
    }

    @Test
    void changingABloodPressureThresholdMovesTheLevelAtItsBoundary() {
        Map<String, Object> edited = new LinkedHashMap<>(RiskBands.defaults(RiskBands.BLOOD_PRESSURE));
        edited.put("raisedSystolic", 130);
        when(bands.effective(RiskBands.BLOOD_PRESSURE)).thenReturn(edited);

        assertEquals(Constants.LOWER_MODERATE, algorithm.calculateRiskLevelFromBpReading(135.0, 80.0, null, List.of()));
        assertEquals(Constants.LOW, algorithm.calculateRiskLevelFromBpReading(129.0, 80.0, null, List.of()));
    }

    @Test
    void changingAGlucoseThresholdMovesTheLevelAtItsBoundary() {
        Map<String, Object> edited = new LinkedHashMap<>(RiskBands.defaults(RiskBands.GLUCOSE));
        edited.put("highAbove", 25.0);
        when(bands.effective(RiskBands.GLUCOSE)).thenReturn(edited);

        assertEquals(Constants.HIGH, algorithm.calculateRiskLevelFromGlucoseData(26.0, Constants.RBS, List.of()));
        assertEquals(Constants.HIGHER_MODERATE, algorithm.calculateRiskLevelFromGlucoseData(24.0, Constants.RBS, List.of()));
    }

    @Test
    void withoutAStoreTheDefaultsApply() {
        RiskAlgorithm noStore = new RiskAlgorithm(mock(StaticDataService.class), mock(SymptomService.class), null);

        assertEquals(legacyBp(150, 95, false), noStore.calculateRiskLevelFromBpReading(150.0, 95.0, null, List.of()));
        assertEquals(legacyGlucose(8.0, Constants.FBS, false), noStore.calculateRiskLevelFromGlucoseData(8.0, Constants.FBS, List.of()));
    }
}
