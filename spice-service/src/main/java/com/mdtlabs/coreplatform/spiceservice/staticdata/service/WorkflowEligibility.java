package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.mdtlabs.coreplatform.spiceservice.common.dto.PolicyProblem;

/**
 * UHIS-3822 (WB1-B4): the age eligibility of a builder workflow, as the PRD shows it (section 4.4): a lower line
 * ({@code Age ≥ 14 years}) and an upper line ({@code Age ≤ 55 years}), each with an operator and a whole number of
 * years. All lines must match.
 * <p>
 * The rules are stored per clinical workflow in {@code clinical_workflow.conditions}, one row per gender, each an age
 * range in months that phones match as {@code minAge <= age < maxAge} (MetaDataDAO.getClinicalWorkflowId). A builder
 * workflow's rows are the assessment rows of its scope; they all carry the same range, which the two lines edit
 * together. Years and months convert as the stored data already does: {@code ≥ N} = N×12, {@code > N} = (N+1)×12,
 * {@code ≤ N} = N×12+1 (up to the month of the Nth birthday: ANC's 661 = ≤ 55), {@code < N} = N×12.
 * <p>
 * V1 limits (PRD use case 2, AC-03; Selva on UHIS-3822): only the operator and the value of the existing lines change.
 * A line cannot be added or removed, gender stays, and the operators are ≥ or &gt; for the lower line and ≤ or &lt; for
 * the upper line. {@code =}, {@code ≠} and {@code between} are not offered in V1.
 * Which rows a workflow edits comes from its age columns in table workflow_catalog ({@link WorkflowCatalog}),
 * not from code. Workflows naming the same rows (Bangladesh: ANC and PNC, RMNCH's adult row) share one rule on the
 * phone, so changing it from one changes the others.
 */
final class WorkflowEligibility {

    static final String LOWER = "lower";
    static final String UPPER = "upper";
    static final String OP = "op";
    static final String VALUE = "value";
    static final String GE = ">=";
    static final String GT = ">";
    static final String LE = "<=";
    static final String LT = "<";
    /** V1 operators per line (Selva, UHIS-3822): a minimum for the lower line, a maximum for the upper one. */
    static final List<String> LOWER_OPERATORS = List.of(GE, GT);
    static final List<String> UPPER_OPERATORS = List.of(LE, LT);
    static final int MAX_YEARS = 120;
    static final String FIXED = "Eligibility criteria cannot be added or removed; only the operator and value of an existing age criterion can change.";
    static final String INCOMPLETE = "Complete every eligibility criterion.";
    static final String ORDER = "The first value must be smaller.";
    private static final String MIN_AGE = "minAge";
    private static final String MAX_AGE = "maxAge";
    private static final String GENDER = "gender";
    private static final String SUB_MODULE = "subModule";
    private static final String MODULE_TYPE = "moduleType";

    /** Which stored rows a builder workflow edits; {@code sharedWith} names the workflows sharing them on the phone. */
    record Scope(String workflowName, String subModule, String sharedWith) {

        boolean applies(Map<String, Object> rule) {
            return Objects.nonNull(rule) && "assessment".equalsIgnoreCase(text(rule, MODULE_TYPE))
                    && Objects.equals(subModule, blankToNull(text(rule, SUB_MODULE)));
        }
    }

    /** The stored age range of a workflow's rows, in months; null bound = none. */
    record Range(Long min, Long max) {
    }

    private WorkflowEligibility() {
    }

    /** The rows the workflow edits, from its catalog {@code eligibility}; null when it has no editable ages. */
    static Scope scopeOf(WorkflowCatalog.Entry entry) {
        WorkflowCatalog.AgeRule rule = Objects.isNull(entry) ? null : entry.ages();
        if (Objects.isNull(rule)) {
            return null;
        }
        String sharedWith = rule.sharedNames().isEmpty() ? null : String.join(" and ", rule.sharedNames());
        return new Scope(rule.clinicalWorkflow(), rule.subModule(), sharedWith);
    }

    /** The other workflows that use the same stored rows (ANC and PNC), so a change of one changes them too. */
    static List<String> sharing(WorkflowCatalog.Entry entry) {
        return Objects.isNull(entry) || Objects.isNull(entry.ages()) ? List.of()
                : entry.ages().sharedKeys().stream().sorted().toList();
    }

    /** Positions of the workflow's rows in the stored list. */
    static List<Integer> rowsOf(List<Map<String, Object>> all, Scope scope) {
        List<Integer> out = new ArrayList<>();
        if (Objects.nonNull(all) && Objects.nonNull(scope)) {
            for (int i = 0; i < all.size(); i++) {
                if (scope.applies(all.get(i))) {
                    out.add(i);
                }
            }
        }
        return out;
    }

    /** The one age range all the workflow's rows share, or null when they have none or differ. */
    static Range rangeOf(List<Map<String, Object>> all, List<Integer> rows) {
        Range range = null;
        for (int i : rows) {
            Range next = new Range(months(all.get(i).get(MIN_AGE)), months(all.get(i).get(MAX_AGE)));
            if (Objects.nonNull(range) && !range.equals(next)) {
                return null;
            }
            range = next;
        }
        return range;
    }

    /** {@code Female}, or null when the rows cover more than one gender (any gender). */
    static String genderOf(List<Map<String, Object>> all, List<Integer> rows) {
        Set<String> genders = new LinkedHashSet<>();
        rows.forEach(i -> genders.add(text(all.get(i), GENDER).toLowerCase(Locale.ROOT)));
        if (genders.size() != 1 || genders.contains("") || genders.contains("both")) {
            return null;
        }
        String g = genders.iterator().next();
        return g.substring(0, 1).toUpperCase(Locale.ROOT) + g.substring(1);
    }

    /**
     * The two lines for a stored range: {@code {lower:{op,value}, upper:{op,value}}}, a line left out when its bound
     * is open (a minimum of 0 is a line too). Null when a bound is not a whole number of years in today's convention.
     * {@code preferred} (the lines as last published) is given back as it is when it stores the same months.
     * Empty (not "no lines") when the range cannot be shown as lines.
     */
    static Optional<Map<String, Object>> linesOf(Range range, Map<String, Object> preferred) {
        if (Objects.isNull(range)) {
            return Optional.empty();
        }
        if (Objects.nonNull(preferred) && !preferred.isEmpty() && problems("", preferred).isEmpty()
                && toRange(preferred).equals(range)) {
            return Optional.of(preferred);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        if (Objects.nonNull(range.min())) {
            if (range.min() % 12 != 0) {
                return Optional.empty();
            }
            out.put(LOWER, line(GE, range.min() / 12));
        }
        if (Objects.nonNull(range.max())) {
            Optional<Map<String, Object>> upper = upperLine(range.max());
            if (upper.isEmpty()) {
                return Optional.empty();
            }
            out.put(UPPER, upper.get());
        }
        return Optional.of(out);
    }

    /** The upper line for a stored maximum: {@code ≤ N} for N×12+1, {@code < N} for N×12; empty otherwise. */
    private static Optional<Map<String, Object>> upperLine(long max) {
        if ((max - 1) % 12 == 0) {
            return Optional.of(line(LE, (max - 1) / 12));
        }
        if (max % 12 == 0) {
            return Optional.of(line(LT, max / 12));
        }
        return Optional.empty();
    }

    /**
     * The submitted lines, checked against the live ones. A line added or removed, or an operator the app cannot
     * apply, is a violation (422, not saved). A missing or out-of-range value is kept in the draft and reported by
     * {@link #problems}.
     */
    static Map<String, Object> clean(String key, Map<String, Object> live, Map<String, Object> submitted, List<PolicyProblem> violations) {
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, Object> sent = Objects.isNull(submitted) ? Map.of() : submitted;
        // PRD V1 AC-03: a criterion that is not one of the two age lines cannot be added
        sent.keySet().stream().filter(side -> !LOWER.equals(side) && !UPPER.equals(side))
                .forEach(side -> violations.add(problem(key, side, FIXED)));
        for (String side : List.of(LOWER, UPPER)) {
            cleanLine(key, side, live.containsKey(side), sent.get(side), violations).ifPresent(kept -> out.put(side, kept));
        }
        return out;
    }

    /** One submitted line, checked; empty when the live form has no such line or the line is refused. */
    private static Optional<Map<String, Object>> cleanLine(String key, String side, boolean had, Object raw,
                                                           List<PolicyProblem> violations) {
        if (had != (raw instanceof Map<?, ?>)) {
            violations.add(problem(key, side, FIXED));
            return Optional.empty();
        }
        if (!had) {
            return Optional.empty();
        }
        Map<?, ?> line = (Map<?, ?>) raw;
        String op = Objects.isNull(line.get(OP)) ? "" : line.get(OP).toString();
        boolean lower = LOWER.equals(side);
        if (!(lower ? LOWER_OPERATORS : UPPER_OPERATORS).contains(op)) {
            violations.add(problem(key, side, lower ? "Use ≥ or > for this criterion." : "Use ≤ or < for this criterion."));
            return Optional.empty();
        }
        Object value = line.get(VALUE);
        if (Objects.nonNull(value) && Objects.isNull(months(value))) {
            violations.add(problem(key, side, "Enter the age as a whole number of years."));
            return Optional.empty();
        }
        Map<String, Object> kept = new LinkedHashMap<>();
        kept.put(OP, op);
        kept.put(VALUE, months(value));
        return Optional.of(kept);
    }

    /** Errors that block publishing (warnings on save): PRD V2 and V3. */
    static List<PolicyProblem> problems(String key, Map<String, Object> lines) {
        List<PolicyProblem> out = new ArrayList<>();
        for (String side : List.of(LOWER, UPPER)) {
            Map<String, Object> line = line(lines, side);
            if (Objects.isNull(line)) {
                continue;
            }
            Long value = months(line.get(VALUE));
            if (Objects.isNull(value)) {
                out.add(problem(key, side, INCOMPLETE));
            } else if (value < 0 || value > MAX_YEARS) {
                out.add(problem(key, side, "Enter an age from 0 to " + MAX_YEARS + " years."));
            }
        }
        if (out.isEmpty()) {
            Range range = toRange(lines);
            if (Objects.nonNull(range.min()) && Objects.nonNull(range.max()) && range.min() >= range.max()) {
                out.add(problem(key, UPPER, ORDER));
            }
        }
        return out;
    }

    /** The lines as stored months: the overlap of each line's range (a line without its values is left out). */
    static Range toRange(Map<String, Object> lines) {
        Long min = null;
        Long max = null;
        for (String side : List.of(LOWER, UPPER)) {
            Range range = rangeOfLine(line(lines, side));
            if (Objects.isNull(range)) {
                continue;
            }
            if (Objects.nonNull(range.min())) {
                min = Objects.isNull(min) ? range.min() : Math.max(min, range.min());
            }
            if (Objects.nonNull(range.max())) {
                max = Objects.isNull(max) ? range.max() : Math.min(max, range.max());
            }
        }
        return new Range(min, max);
    }

    /** One line as months, {@code minAge <= age < maxAge}; null when its values are missing. */
    private static Range rangeOfLine(Map<String, Object> line) {
        Long n = Objects.isNull(line) ? null : months(line.get(VALUE));
        if (Objects.isNull(n)) {
            return null;
        }
        return switch (String.valueOf(line.get(OP))) {
            case GE -> new Range(n * 12, null);
            case GT -> new Range((n + 1) * 12, null);
            case LE -> new Range(null, n * 12 + 1);
            case LT -> new Range(null, n * 12);
            default -> null;
        };
    }

    /** The stored list with the workflow's rows set to the new range; every other row and key stays as it is. */
    static List<Map<String, Object>> merge(List<Map<String, Object>> all, List<Integer> rows, Range range) {
        List<Map<String, Object>> out = new ArrayList<>();
        all.forEach(rule -> out.add(Objects.isNull(rule) ? null : new LinkedHashMap<>(rule)));
        for (int i : rows) {
            out.get(i).put(MIN_AGE, range.min());
            out.get(i).put(MAX_AGE, range.max());
        }
        return out;
    }

    /** One change line per line that changed, e.g. {@code Eligibility: Age ≥ 14 years → Age ≥ 15 years}. */
    static List<String> describe(Map<String, Object> from, Map<String, Object> to) {
        List<String> out = new ArrayList<>();
        for (String side : List.of(LOWER, UPPER)) {
            String before = text(line(from, side));
            String after = text(line(to, side));
            if (!before.equals(after)) {
                out.add("Eligibility: " + before + " → " + after);
            }
        }
        return out;
    }

    /** {@code Age ≥ 14 years}. */
    static String text(Map<String, Object> line) {
        if (Objects.isNull(line)) {
            return "(none)";
        }
        Long value = months(line.get(VALUE));
        String symbol = switch (String.valueOf(line.get(OP))) {
            case GE -> "≥";
            case GT -> ">";
            case LE -> "≤";
            case LT -> "<";
            default -> String.valueOf(line.get(OP));
        };
        return "Age " + symbol + " " + years(value);
    }

    private static String years(Long value) {
        if (Objects.isNull(value)) {
            return "(no value)";
        }
        return value + (value == 1 ? " year" : " years");
    }

    /** The PRD's read-back: {@code Health workers see this workflow for patients where Gender = Female and Age ≥ 14 years and Age ≤ 55 years.} */
    static String summary(String gender, Map<String, Object> lines) {
        List<String> parts = new ArrayList<>();
        if (Objects.nonNull(gender)) {
            parts.add("Gender = " + gender);
        }
        for (String side : List.of(LOWER, UPPER)) {
            if (Objects.nonNull(line(lines, side))) {
                parts.add(text(line(lines, side)));
            }
        }
        return parts.isEmpty() ? "Health workers see this workflow for every patient."
                : "Health workers see this workflow for patients where " + String.join(" and ", parts) + ".";
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> line(Map<String, Object> lines, String side) {
        Object value = Objects.isNull(lines) ? null : lines.get(side);
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : null;
    }

    private static Map<String, Object> line(String op, long value) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put(OP, op);
        out.put(VALUE, value);
        return out;
    }

    /** A whole number, or null when missing or not a whole number. */
    static Long months(Object value) {
        if (value instanceof Number number) {
            double d = number.doubleValue();
            return d == Math.rint(d) && !Double.isInfinite(d) ? (long) d : null;
        }
        if (value instanceof String s && s.trim().matches("-?\\d+")) {
            return Long.parseLong(s.trim());
        }
        return null;
    }

    private static String text(Map<String, Object> rule, String key) {
        Object value = Objects.isNull(rule) ? null : rule.get(key);
        return Objects.isNull(value) ? "" : value.toString();
    }

    private static String blankToNull(String text) {
        return text.isEmpty() ? null : text;
    }

    private static PolicyProblem problem(String key, String side, String message) {
        return new PolicyProblem(key + ".eligibility." + side, null, null, message);
    }
}
