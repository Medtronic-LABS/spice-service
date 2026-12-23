package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

/** UHIS-3413: the thresholds an admin may set, and defaults that equal the numbers the code had before. */
class RiskBandsTest {

    private static Map<String, Object> with(String domain, String key, Object value) {
        Map<String, Object> map = new LinkedHashMap<>(RiskBands.defaults(domain));
        map.put(key, value);
        return map;
    }

    private static void rejects(String domain, Map<String, Object> thresholds, String part) {
        BadRequestException e = assertThrows(BadRequestException.class, () -> RiskBands.validate(domain, thresholds));
        assertTrue(e.getMessage().contains(part), e.getMessage());
    }

    @Test
    void theDefaultsAreValidAndAreTheOldNumbers() {
        for (String domain : RiskBands.domains()) {
            assertDoesNotThrow(() -> RiskBands.validate(domain, RiskBands.defaults(domain)));
        }
        Map<String, Object> bp = RiskBands.defaults(RiskBands.BLOOD_PRESSURE);
        assertTrue(bp.get("crisisSystolic").equals(180) && bp.get("crisisDiastolic").equals(110)
                && bp.get("highSystolic").equals(160) && bp.get("highDiastolic").equals(100)
                && bp.get("raisedSystolic").equals(140) && bp.get("raisedDiastolic").equals(90)
                && bp.get("hypotensionSystolic").equals(90) && bp.get("hypotensionDiastolic").equals(60));
        Map<String, Object> glucose = RiskBands.defaults(RiskBands.GLUCOSE);
        assertTrue(glucose.get("hypoglycemia").equals(3.9) && glucose.get("highAbove").equals(27.8)
                && glucose.get("appFbsRaisedFrom").equals(7.0) && glucose.get("serverFbsRaisedFrom").equals(7.3));
    }

    @Test
    void unknownDomainMissingExtraAndNonNumericValuesAreRefused() {
        rejects("mentalHealth", Map.of(), "Unknown risk domain");
        rejects(RiskBands.GLUCOSE, null, "No thresholds");
        Map<String, Object> missing = new LinkedHashMap<>(RiskBands.defaults(RiskBands.GLUCOSE));
        missing.remove("highAbove");
        rejects(RiskBands.GLUCOSE, missing, "needs a value for highAbove");
        rejects(RiskBands.GLUCOSE, with(RiskBands.GLUCOSE, "phq9", 5), "not a threshold");
        rejects(RiskBands.GLUCOSE, with(RiskBands.GLUCOSE, "highAbove", "27.8"), "must be a number");
        rejects(RiskBands.GLUCOSE, with(RiskBands.GLUCOSE, "highAbove", null), "must be a number");
    }

    @Test
    void valuesMustBeInRangeAndInOrder() {
        rejects(RiskBands.BLOOD_PRESSURE, with(RiskBands.BLOOD_PRESSURE, "crisisSystolic", 400), "between");
        rejects(RiskBands.BLOOD_PRESSURE, with(RiskBands.BLOOD_PRESSURE, "crisisSystolic", 150), "highSystolic must be below crisisSystolic");
        rejects(RiskBands.BLOOD_PRESSURE, with(RiskBands.BLOOD_PRESSURE, "hypotensionDiastolic", 95), "must be below");
        rejects(RiskBands.GLUCOSE, with(RiskBands.GLUCOSE, "higherModerateFrom", 13.9), "must be below");
        rejects(RiskBands.GLUCOSE, with(RiskBands.GLUCOSE, "serverFbsLowTo", 7.3), "serverFbsLowTo must be below serverFbsRaisedFrom");
        rejects(RiskBands.GLUCOSE, with(RiskBands.GLUCOSE, "appRbsRaisedAbove", 14.0), "must be below moderateFrom");
        assertDoesNotThrow(() -> RiskBands.validate(RiskBands.BLOOD_PRESSURE, with(RiskBands.BLOOD_PRESSURE, "raisedSystolic", 130)));
    }
}
