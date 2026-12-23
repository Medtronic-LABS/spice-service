package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

/**
 * UHIS-3413: the named thresholds an admin may set for each risk domain, their defaults and their validation. The
 * defaults are the numbers the code had before the thresholds became configurable, so an empty store changes nothing.
 * Where the server and the app used different numbers for one boundary, each has its own name (prefixed {@code server}
 * or {@code app}); the clinical team's answer is then a normal edit. Mental-health bands are not here: UHIS does not use
 * them.
 */
public final class RiskBands {

    static final int INVALID_BAND = 23200;

    public static final String BLOOD_PRESSURE = "bloodPressure";
    public static final String GLUCOSE = "glucose";

    public static final String CRISIS_SYSTOLIC = "crisisSystolic";
    public static final String CRISIS_DIASTOLIC = "crisisDiastolic";
    public static final String HYPOTENSION_SYSTOLIC = "hypotensionSystolic";
    public static final String HYPOTENSION_DIASTOLIC = "hypotensionDiastolic";
    public static final String HIGH_SYSTOLIC = "highSystolic";
    public static final String HIGH_DIASTOLIC = "highDiastolic";
    public static final String RAISED_SYSTOLIC = "raisedSystolic";
    public static final String RAISED_DIASTOLIC = "raisedDiastolic";

    public static final String HYPOGLYCEMIA = "hypoglycemia";
    public static final String MODERATE_FROM = "moderateFrom";
    public static final String HIGHER_MODERATE_FROM = "higherModerateFrom";
    public static final String HIGH_ABOVE = "highAbove";
    public static final String SERVER_LOW_FROM = "serverLowFrom";
    public static final String SERVER_FBS_LOW_TO = "serverFbsLowTo";
    public static final String SERVER_FBS_RAISED_FROM = "serverFbsRaisedFrom";
    public static final String SERVER_RBS_LOW_TO = "serverRbsLowTo";
    public static final String SERVER_RBS_RAISED_FROM = "serverRbsRaisedFrom";
    public static final String APP_LOW_BAND_TO = "appLowBandTo";
    public static final String APP_FBS_RAISED_FROM = "appFbsRaisedFrom";
    public static final String APP_RBS_RAISED_ABOVE = "appRbsRaisedAbove";

    private static final List<String> BP_KEYS = List.of(CRISIS_SYSTOLIC, CRISIS_DIASTOLIC, HYPOTENSION_SYSTOLIC,
            HYPOTENSION_DIASTOLIC, HIGH_SYSTOLIC, HIGH_DIASTOLIC, RAISED_SYSTOLIC, RAISED_DIASTOLIC);
    private static final List<String> GLUCOSE_KEYS = List.of(HYPOGLYCEMIA, MODERATE_FROM, HIGHER_MODERATE_FROM,
            HIGH_ABOVE, SERVER_LOW_FROM, SERVER_FBS_LOW_TO, SERVER_FBS_RAISED_FROM, SERVER_RBS_LOW_TO,
            SERVER_RBS_RAISED_FROM, APP_LOW_BAND_TO, APP_FBS_RAISED_FROM, APP_RBS_RAISED_ABOVE);

    private RiskBands() {
    }

    public static List<String> domains() {
        return List.of(BLOOD_PRESSURE, GLUCOSE);
    }

    /** Every threshold of a domain at the value the code had before UHIS-3413. */
    public static Map<String, Object> defaults(String domain) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (BLOOD_PRESSURE.equals(domain)) {
            out.put(CRISIS_SYSTOLIC, 180);
            out.put(CRISIS_DIASTOLIC, 110);
            out.put(HYPOTENSION_SYSTOLIC, 90);
            out.put(HYPOTENSION_DIASTOLIC, 60);
            out.put(HIGH_SYSTOLIC, 160);
            out.put(HIGH_DIASTOLIC, 100);
            out.put(RAISED_SYSTOLIC, 140);
            out.put(RAISED_DIASTOLIC, 90);
        } else if (GLUCOSE.equals(domain)) {
            out.put(HYPOGLYCEMIA, 3.9);
            out.put(MODERATE_FROM, 13.9);
            out.put(HIGHER_MODERATE_FROM, 16.7);
            out.put(HIGH_ABOVE, 27.8);
            out.put(SERVER_LOW_FROM, 4.4);
            out.put(SERVER_FBS_LOW_TO, 7.2);
            out.put(SERVER_FBS_RAISED_FROM, 7.3);
            out.put(SERVER_RBS_LOW_TO, 9.9);
            out.put(SERVER_RBS_RAISED_FROM, 10.0);
            out.put(APP_LOW_BAND_TO, 4.5);
            out.put(APP_FBS_RAISED_FROM, 7.0);
            out.put(APP_RBS_RAISED_ABOVE, 9.9);
        }
        return out;
    }

    /**
     * Rejects an unknown domain, a missing, extra or non-numeric threshold, a value outside its range, and values that
     * are out of order (for example a crisis blood pressure below the high one).
     */
    public static void validate(String domain, Map<String, Object> thresholds) {
        if (!domains().contains(domain)) {
            throw invalid("Unknown risk domain " + domain);
        }
        if (Objects.isNull(thresholds)) {
            throw invalid("No thresholds were sent");
        }
        boolean bloodPressure = BLOOD_PRESSURE.equals(domain);
        List<String> keys = bloodPressure ? BP_KEYS : GLUCOSE_KEYS;
        requireExactKeys(domain, keys, thresholds);
        Map<String, Double> v = numbers(keys, thresholds, bloodPressure ? 30 : 0.5, bloodPressure ? 300 : 60);
        if (bloodPressure) {
            inOrder(v, HYPOTENSION_SYSTOLIC, RAISED_SYSTOLIC, HIGH_SYSTOLIC, CRISIS_SYSTOLIC);
            inOrder(v, HYPOTENSION_DIASTOLIC, RAISED_DIASTOLIC, HIGH_DIASTOLIC, CRISIS_DIASTOLIC);
        } else {
            inOrder(v, HYPOGLYCEMIA, MODERATE_FROM, HIGHER_MODERATE_FROM, HIGH_ABOVE);
            inOrder(v, HYPOGLYCEMIA, SERVER_LOW_FROM, SERVER_FBS_LOW_TO, SERVER_FBS_RAISED_FROM, MODERATE_FROM);
            inOrder(v, SERVER_LOW_FROM, SERVER_RBS_LOW_TO, SERVER_RBS_RAISED_FROM, MODERATE_FROM);
            inOrder(v, HYPOGLYCEMIA, APP_LOW_BAND_TO, APP_FBS_RAISED_FROM, MODERATE_FROM);
            inOrder(v, APP_LOW_BAND_TO, APP_RBS_RAISED_ABOVE, MODERATE_FROM);
        }
    }

    /** No threshold the domain does not have, and every one it has. */
    private static void requireExactKeys(String domain, List<String> keys, Map<String, Object> thresholds) {
        for (String key : thresholds.keySet()) {
            if (!keys.contains(key)) {
                throw invalid(key + " is not a threshold of " + domain);
            }
        }
        for (String key : keys) {
            if (!thresholds.containsKey(key)) {
                throw invalid(domain + " needs a value for " + key);
            }
        }
    }

    /** Each threshold as a number within min..max. */
    private static Map<String, Double> numbers(List<String> keys, Map<String, Object> thresholds, double min, double max) {
        Map<String, Double> v = new LinkedHashMap<>();
        for (String key : keys) {
            Object raw = thresholds.get(key);
            if (!(raw instanceof Number number) || Double.isNaN(number.doubleValue())) {
                throw invalid(key + " must be a number");
            }
            if (number.doubleValue() < min || number.doubleValue() > max) {
                throw invalid(key + " must be between " + min + " and " + max);
            }
            v.put(key, number.doubleValue());
        }
        return v;
    }

    /** Each value must be below the next one. */
    private static void inOrder(Map<String, Double> values, String... keys) {
        for (int i = 0; i + 1 < keys.length; i++) {
            if (values.get(keys[i]) >= values.get(keys[i + 1])) {
                throw invalid(keys[i] + " must be below " + keys[i + 1]);
            }
        }
    }

    private static BadRequestException invalid(String message) {
        return new BadRequestException(INVALID_BAND, message);
    }
}
