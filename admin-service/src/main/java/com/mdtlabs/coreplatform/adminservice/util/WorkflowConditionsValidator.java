package com.mdtlabs.coreplatform.adminservice.util;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

/**
 * UHIS-3241: checks the {@code conditions} of a clinical workflow before it is stored. Each entry is one rule
 * (module type, optional sub-module, optional gender, age range in months). Other keys ({@code category},
 * {@code groupName}) are carried through untouched.
 */
public final class WorkflowConditionsValidator {

    static final int INVALID_CONDITION = 2205;

    private static final String MODULE_TYPE = "moduleType";
    private static final String GENDER = "gender";
    private static final String SUB_MODULE = "subModule";
    private static final String MIN_AGE = "minAge";
    private static final String MAX_AGE = "maxAge";

    private static final Set<String> MODULE_TYPES = Set.of("assessment", "medicalreview");
    private static final Set<String> GENDERS = Set.of("male", "female", "other", "both");
    /** Values stored today ({@code childhoodVisit}) and the ones the app switches on ({@code anc}, {@code pncMother}, {@code pncChild}). */
    private static final Set<String> SUB_MODULES = Set.of("childhoodVisit", "anc", "pncMother", "pncChild");

    private WorkflowConditionsValidator() {
    }

    /**
     * Rejects an unknown module type, gender or sub-module, a negative or non-numeric age, a min that is not below
     * the max, and two rules of the same module type, sub-module and gender whose age ranges overlap. The app matches
     * {@code minAge <= age < maxAge} (MetaDataDAO.getClinicalWorkflowId) and a missing max means no upper limit, so
     * 0-24 and 24-60 sit side by side, while 0-24 and 12-36 overlap.
     */
    public static void validate(List<Map<String, Object>> conditions) {
        if (Objects.isNull(conditions)) {
            return;
        }
        for (int i = 0; i < conditions.size(); i++) {
            Map<String, Object> rule = conditions.get(i);
            if (Objects.isNull(rule)) {
                throw invalid(ruleLabel(i) + " is empty");
            }
            oneOf(rule, MODULE_TYPE, MODULE_TYPES, true, i);
            oneOf(rule, GENDER, GENDERS, false, i);
            oneOf(rule, SUB_MODULE, SUB_MODULES, false, i);
            long min = age(rule, MIN_AGE, i, 0);
            long max = age(rule, MAX_AGE, i, Long.MAX_VALUE);
            if (min >= max) {
                throw invalid(ruleLabel(i) + " has minAge " + min + " that is not below maxAge " + max);
            }
        }
        for (int i = 0; i < conditions.size(); i++) {
            for (int j = i + 1; j < conditions.size(); j++) {
                Map<String, Object> a = conditions.get(i);
                Map<String, Object> b = conditions.get(j);
                if (sameScope(a, b) && age(a, MIN_AGE, i, 0) < age(b, MAX_AGE, j, Long.MAX_VALUE)
                        && age(b, MIN_AGE, j, 0) < age(a, MAX_AGE, i, Long.MAX_VALUE)) {
                    throw invalid("rules " + (i + 1) + " and " + (j + 1) + " overlap in age");
                }
            }
        }
    }

    private static boolean sameScope(Map<String, Object> a, Map<String, Object> b) {
        return lower(a, MODULE_TYPE).equals(lower(b, MODULE_TYPE))
                && lower(a, SUB_MODULE).equals(lower(b, SUB_MODULE))
                && lower(a, GENDER).equals(lower(b, GENDER));
    }

    private static String lower(Map<String, Object> rule, String key) {
        Object value = rule.get(key);
        return Objects.isNull(value) ? "" : value.toString().toLowerCase(Locale.ROOT);
    }

    private static void oneOf(Map<String, Object> rule, String key, Set<String> allowed, boolean required, int index) {
        Object value = rule.get(key);
        if (Objects.isNull(value)) {
            if (required) {
                throw invalid(ruleLabel(index) + " has no " + key);
            }
            return;
        }
        boolean known = allowed.stream().anyMatch(a -> a.equalsIgnoreCase(value.toString()));
        if (!known) {
            throw invalid(ruleLabel(index) + " has unknown " + key + " " + value + ". Allowed: " + allowed);
        }
    }

    private static long age(Map<String, Object> rule, String key, int index, long whenMissing) {
        Object value = rule.get(key);
        if (Objects.isNull(value)) {
            return whenMissing;
        }
        if (!(value instanceof Integer || value instanceof Long) || ((Number) value).longValue() < 0) {
            throw invalid(ruleLabel(index) + " has " + key + " " + value + ": it must be a whole number of months, 0 or more");
        }
        return ((Number) value).longValue();
    }

    /** "rule N" for the rule at {@code index}, counted from 1 as the admin sees them. */
    private static String ruleLabel(int index) {
        return "rule " + (index + 1);
    }

    private static BadRequestException invalid(String reason) {
        return new BadRequestException(INVALID_CONDITION, reason);
    }
}
