package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

/**
 * UHIS-3410: what an admin may set in the {@code rules} block of a workflow manifest, and the defaults the app
 * uses when a rule is absent. The defaults here are the constants the app had before the rules were configurable,
 * so a missing rule changes nothing. Values are whole numbers inside bounded ranges; nothing is an expression.
 */
public final class WorkflowRulesValidator {

    static final int INVALID_RULE = 23200;

    public static final String ANC_REVISIT_DAYS = "ancRevisitDays";
    public static final String CHILD_VISIT_SCHEDULE = "childVisitSchedule";
    public static final String POSTNATAL_WINDOW_DAYS = "postnatalWindowDays";
    public static final String OVERDUE_GRACE_DAYS = "overdueGraceDays";
    public static final String LMP_THRESHOLD_DAYS = "lmpThresholdDays";

    /** Workflow (manifest slug) to the rule keys it may hold. */
    private static final Map<String, Set<String>> ALLOWED = Map.of(
            "rmnch", Set.of(ANC_REVISIT_DAYS, CHILD_VISIT_SCHEDULE, POSTNATAL_WINDOW_DAYS, OVERDUE_GRACE_DAYS),
            "pwProfile", Set.of(LMP_THRESHOLD_DAYS));

    private static final int MAX_BANDS = 8;
    private static final int MAX_MONTH = 60;

    private WorkflowRulesValidator() {
    }

    public static boolean accepts(String workflow) {
        return ALLOWED.containsKey(workflow);
    }

    public static Set<String> workflows() {
        return ALLOWED.keySet();
    }

    /** The values in force when a rule is absent. */
    public static Map<String, Object> defaults(String workflow) {
        Map<String, Object> out = new LinkedHashMap<>();
        if ("rmnch".equals(workflow)) {
            out.put(ANC_REVISIT_DAYS, new LinkedHashMap<>(Map.of("normal", 15, "highRisk", 1)));
            out.put(CHILD_VISIT_SCHEDULE, List.of(band(0, 4, 5), band(5, 5, 9), band(6, 9, 12), band(10, 12, 15)));
            out.put(POSTNATAL_WINDOW_DAYS, 42);
            out.put(OVERDUE_GRACE_DAYS, 45);
        } else if ("pwProfile".equals(workflow)) {
            out.put(LMP_THRESHOLD_DAYS, 42);
        }
        return out;
    }

    private static Map<String, Object> band(int from, int to, int next) {
        Map<String, Object> band = new LinkedHashMap<>();
        band.put("fromMonth", from);
        band.put("toMonth", to);
        band.put("nextAtMonth", next);
        return band;
    }

    /**
     * Rejects an unknown workflow or rule, a value that is not a whole number in its range, a high-risk ANC wait
     * longer than the normal one, and a child schedule whose bands are out of order, overlap, or point at a visit
     * that is not after the band.
     */
    public static void validate(String workflow, Map<String, Object> rules) {
        if (!accepts(workflow)) {
            throw invalid("Workflow " + workflow + " has no editable rules");
        }
        if (Objects.isNull(rules)) {
            throw invalid("No rules were sent");
        }
        for (String key : rules.keySet()) {
            if (!ALLOWED.get(workflow).contains(key)) {
                throw invalid("Rule " + key + " is not editable for " + workflow);
            }
        }
        if (rules.containsKey(ANC_REVISIT_DAYS)) {
            Map<String, Object> wait = asMap(rules.get(ANC_REVISIT_DAYS), ANC_REVISIT_DAYS);
            int normal = whole(wait.get("normal"), ANC_REVISIT_DAYS + ".normal", 1, 90);
            int highRisk = whole(wait.get("highRisk"), ANC_REVISIT_DAYS + ".highRisk", 1, 90);
            if (highRisk > normal) {
                throw invalid(ANC_REVISIT_DAYS + ": the high-risk wait (" + highRisk + ") cannot be longer than the normal wait (" + normal + ")");
            }
        }
        if (rules.containsKey(POSTNATAL_WINDOW_DAYS)) {
            whole(rules.get(POSTNATAL_WINDOW_DAYS), POSTNATAL_WINDOW_DAYS, 7, 90);
        }
        if (rules.containsKey(OVERDUE_GRACE_DAYS)) {
            whole(rules.get(OVERDUE_GRACE_DAYS), OVERDUE_GRACE_DAYS, 0, 180);
        }
        if (rules.containsKey(LMP_THRESHOLD_DAYS)) {
            whole(rules.get(LMP_THRESHOLD_DAYS), LMP_THRESHOLD_DAYS, 1, 120);
        }
        if (rules.containsKey(CHILD_VISIT_SCHEDULE)) {
            validateSchedule(rules.get(CHILD_VISIT_SCHEDULE));
        }
    }

    private static void validateSchedule(Object value) {
        if (!(value instanceof List<?> bands) || bands.isEmpty() || bands.size() > MAX_BANDS) {
            throw invalid(CHILD_VISIT_SCHEDULE + " must be a list of 1 to " + MAX_BANDS + " age bands");
        }
        List<int[]> parsed = new ArrayList<>();
        for (int i = 0; i < bands.size(); i++) {
            String name = CHILD_VISIT_SCHEDULE + " band " + (i + 1);
            Map<String, Object> band = asMap(bands.get(i), name);
            int from = whole(band.get("fromMonth"), name + " fromMonth", 0, MAX_MONTH);
            int to = whole(band.get("toMonth"), name + " toMonth", 0, MAX_MONTH);
            int next = whole(band.get("nextAtMonth"), name + " nextAtMonth", 1, MAX_MONTH + 12);
            if (from > to) {
                throw invalid(name + ": fromMonth " + from + " is after toMonth " + to);
            }
            if (next <= to) {
                throw invalid(name + ": the next visit (month " + next + ") must be after the band ends (month " + to + ")");
            }
            if (!parsed.isEmpty() && from <= parsed.get(parsed.size() - 1)[1]) {
                throw invalid(name + ": bands must be in order and not overlap (it starts at month " + from
                        + ", the band before ends at month " + parsed.get(parsed.size() - 1)[1] + ")");
            }
            parsed.add(new int[] {from, to, next});
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value, String name) {
        if (!(value instanceof Map<?, ?>)) {
            throw invalid(name + " must be an object");
        }
        return (Map<String, Object>) value;
    }

    /** A whole number: a JSON integer, or a decimal that has no fraction. Booleans, text and null are refused. */
    private static int whole(Object value, String name, int min, int max) {
        if (!(value instanceof Number number) || number.doubleValue() != Math.rint(number.doubleValue())) {
            throw invalid(name + " must be a whole number");
        }
        long n = number.longValue();
        if (n < min || n > max) {
            throw invalid(name + " must be between " + min + " and " + max);
        }
        return (int) n;
    }

    private static BadRequestException invalid(String message) {
        return new BadRequestException(INVALID_RULE, message);
    }
}
