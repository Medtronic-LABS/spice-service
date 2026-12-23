package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A small CVD chart in the shape the risk_algorithm table holds: sections of age/gender/smoking entries with BMI x SBP cells. */
final class CvdChartFixtures {

    private CvdChartFixtures() {
    }

    static Map<String, Object> cell(String bmi, String sbp, String level, String score) {
        Map<String, Object> cell = new LinkedHashMap<>();
        cell.put("bmi", bmi);
        cell.put("sbp", sbp);
        cell.put("risk_level", level);
        cell.put("risk_score", score);
        return cell;
    }

    static Map<String, Object> entry(String age, String gender, boolean smoker) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("age", age);
        entry.put("gender", gender);
        entry.put("is_smoker", smoker);
        List<Object> cells = new ArrayList<>();
        cells.add(cell("<20", "<120", "Low risk", "3"));
        cells.add(cell("<20", ">=180", "Medium high risk", "24"));
        cells.add(cell(">=35", ">=180", "High risk", "32"));
        entry.put("risk_factors", cells);
        return entry;
    }

    /** A fresh chart each call, so a test can edit it. */
    static Map<String, Object> chart() {
        Map<String, Object> chart = new LinkedHashMap<>();
        List<Object> entries = new ArrayList<>();
        entries.add(entry("40-44", "Male", false));
        entries.add(entry("40-44", "Female", true));
        chart.put("non_lab", entries);
        return chart;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> cellAt(Map<String, Object> chart, int entry, int cell) {
        List<Object> entries = (List<Object>) chart.get("non_lab");
        Map<String, Object> e = (Map<String, Object>) entries.get(entry);
        return (Map<String, Object>) ((List<Object>) e.get("risk_factors")).get(cell);
    }
}
