package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

/**
 * UHIS-3415: checks an edited CVD risk chart against the stored one. The chart is a table: for each age band, gender and
 * smoking status, a grid of BMI band by systolic BP band, each cell holding a score and a risk level. An admin may change
 * the score and the level in a cell. The age, gender, smoking, BMI and BP bands, and which cells exist, are the shape
 * the app's calculation reads, so they must stay as they are; the rules that combine readings stay in code.
 */
public final class CvdChartValidator {

    static final int INVALID_CHART = 23200;
    static final int MAX_SCORE = 100;

    private static final String SCORE = "risk_score";
    private static final String LEVEL = "risk_level";
    private static final String FACTORS = "risk_factors";
    private static final List<String> BAND_KEYS = List.of("age", "gender", "is_smoker");
    private static final List<String> CELL_BAND_KEYS = List.of("bmi", "sbp");
    private static final String STORED_CHART = "The stored chart";

    private CvdChartValidator() {
    }

    /** The risk levels already in the chart, so a level cannot be invented. */
    public static Set<String> levelsOf(Map<String, Object> chart) {
        Set<String> levels = new LinkedHashSet<>();
        for (List<Map<String, Object>> entries : sections(chart, STORED_CHART).values()) {
            for (Map<String, Object> entry : entries) {
                for (Map<String, Object> cell : cells(entry, STORED_CHART)) {
                    if (cell.get(LEVEL) instanceof String level) {
                        levels.add(level);
                    }
                }
            }
        }
        return levels;
    }

    /**
     * Returns the edited chart with scores kept in the type the stored chart uses, or throws when the shape differs or a
     * score or level is not allowed.
     */
    public static Map<String, Object> validate(Map<String, Object> storedChart, Map<String, Object> edited) {
        Map<String, List<Map<String, Object>>> before = sections(storedChart, STORED_CHART);
        Map<String, List<Map<String, Object>>> after = sections(edited, "The edited chart");
        if (!before.keySet().equals(after.keySet())) {
            throw invalid("The chart must keep its sections " + before.keySet() + " and add none");
        }
        Set<String> levels = levelsOf(storedChart);
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, List<Map<String, Object>>> stored : before.entrySet()) {
            String section = stored.getKey();
            List<Map<String, Object>> was = stored.getValue();
            List<Map<String, Object>> now = after.get(section);
            if (was.size() != now.size()) {
                throw invalid(section + " must keep its " + was.size() + " age/gender/smoking entries (got " + now.size() + ")");
            }
            List<Object> entries = new ArrayList<>();
            for (int i = 0; i < was.size(); i++) {
                entries.add(entry(section, i, was.get(i), now.get(i), levels));
            }
            out.put(section, entries);
        }
        return out;
    }

    private static Map<String, Object> entry(String section, int index, Map<String, Object> was, Map<String, Object> now,
                                             Set<String> levels) {
        String where = section + " entry " + (index + 1);
        for (String key : BAND_KEYS) {
            if (!Objects.equals(was.get(key), now.get(key))) {
                throw invalid(where + ": " + key + " cannot change (" + was.get(key) + " to " + now.get(key) + ")");
            }
        }
        List<Map<String, Object>> oldCells = cells(was, STORED_CHART);
        List<Map<String, Object>> newCells = cells(now, "The edited chart");
        if (oldCells.size() != newCells.size()) {
            throw invalid(where + " must keep its " + oldCells.size() + " cells (got " + newCells.size() + ")");
        }
        Map<String, Object> out = new LinkedHashMap<>(was);
        List<Object> cells = new ArrayList<>();
        for (int i = 0; i < oldCells.size(); i++) {
            cells.add(cell(where + " cell " + (i + 1), oldCells.get(i), newCells.get(i), levels));
        }
        out.put(FACTORS, cells);
        return out;
    }

    private static Map<String, Object> cell(String where, Map<String, Object> was, Map<String, Object> now, Set<String> levels) {
        for (String key : CELL_BAND_KEYS) {
            if (!Objects.equals(was.get(key), now.get(key))) {
                throw invalid(where + ": " + key + " cannot change (" + was.get(key) + " to " + now.get(key) + ")");
            }
        }
        Object level = now.get(LEVEL);
        if (!(level instanceof String text) || !levels.contains(text)) {
            throw invalid(where + ": risk level must be one of " + levels);
        }
        Object score = now.get(SCORE);
        int value = whole(score, where);
        Map<String, Object> out = new LinkedHashMap<>(was);
        out.put(LEVEL, level);
        // keep the stored type: the chart stores scores as text
        out.put(SCORE, was.get(SCORE) instanceof String ? String.valueOf(value) : (Object) value);
        return out;
    }

    private static int whole(Object score, String where) {
        double number = switch (score) {
            case Number n -> n.doubleValue();
            case String s when s.trim().matches("\\d+(\\.0+)?") -> Double.parseDouble(s.trim());
            case null, default -> throw invalid(where + ": risk score must be a whole number");
        };
        if (number != Math.rint(number) || number < 0 || number > MAX_SCORE) {
            throw invalid(where + ": risk score must be a whole number from 0 to " + MAX_SCORE);
        }
        return (int) number;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, List<Map<String, Object>>> sections(Map<String, Object> chart, String what) {
        if (Objects.isNull(chart) || chart.isEmpty()) {
            throw invalid(what + " is empty");
        }
        Map<String, List<Map<String, Object>>> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> section : chart.entrySet()) {
            if (!(section.getValue() instanceof List<?> list)) {
                throw invalid(what + ": " + section.getKey() + " must be a list");
            }
            List<Map<String, Object>> entries = new ArrayList<>();
            for (Object item : list) {
                if (!(item instanceof Map<?, ?>)) {
                    throw invalid(what + ": every entry of " + section.getKey() + " must be an object");
                }
                entries.add((Map<String, Object>) item);
            }
            out.put(section.getKey(), entries);
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> cells(Map<String, Object> entry, String what) {
        Object factors = entry.get(FACTORS);
        if (!(factors instanceof List<?> list)) {
            throw invalid(what + ": an entry has no " + FACTORS);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?>)) {
                throw invalid(what + ": every cell must be an object");
            }
            out.add((Map<String, Object>) item);
        }
        return out;
    }

    private static BadRequestException invalid(String message) {
        return new BadRequestException(INVALID_CHART, message);
    }
}
