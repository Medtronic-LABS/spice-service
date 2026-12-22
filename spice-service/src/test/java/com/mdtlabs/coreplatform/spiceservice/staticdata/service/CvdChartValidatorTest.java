package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static com.mdtlabs.coreplatform.spiceservice.staticdata.service.CvdChartFixtures.cellAt;
import static com.mdtlabs.coreplatform.spiceservice.staticdata.service.CvdChartFixtures.chart;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

/** UHIS-3415: an edit may change a cell's score and level, never the bands or which cells exist. */
class CvdChartValidatorTest {

    private static void rejects(Map<String, Object> edited, String part) {
        var chartInput = chart();
        BadRequestException e = assertThrows(BadRequestException.class, () -> CvdChartValidator.validate(chartInput, edited));
        assertTrue(e.getMessage().contains(part), e.getMessage());
    }

    @Test
    void anUnchangedChartIsValid() {
        assertEquals(chart(), CvdChartValidator.validate(chart(), chart()));
    }

    @Test
    void aChangedScoreAndLevelAreKeptAndTheScoreKeepsItsStoredTextType() {
        Map<String, Object> edited = chart();
        cellAt(edited, 0, 1).put("risk_score", 26);
        cellAt(edited, 0, 1).put("risk_level", "High risk");

        Map<String, Object> checked = CvdChartValidator.validate(chart(), edited);

        assertEquals("26", cellAt(checked, 0, 1).get("risk_score"));
        assertEquals("High risk", cellAt(checked, 0, 1).get("risk_level"));
        assertEquals("24", cellAt(chart(), 0, 1).get("risk_score"));
    }

    @Test
    void aScoreMustBeAWholeNumberFromZeroTo100() {
        for (Object bad : new Object[] {"abc", "", -1, 101, 12.5, "12.5", null, true}) {
            Map<String, Object> edited = chart();
            cellAt(edited, 1, 0).put("risk_score", bad);
            rejects(edited, "risk score");
        }
        Map<String, Object> edited = chart();
        cellAt(edited, 1, 0).put("risk_score", "100");
        assertEquals("100", cellAt(CvdChartValidator.validate(chart(), edited), 1, 0).get("risk_score"));
    }

    @Test
    void aLevelMustAlreadyBeInTheChart() {
        Map<String, Object> edited = chart();
        cellAt(edited, 0, 0).put("risk_level", "Very high risk");
        rejects(edited, "risk level must be one of");
        cellAt(edited, 0, 0).put("risk_level", null);
        rejects(edited, "risk level must be one of");
    }

    @Test
    void bandsAndCellsCannotChange() {
        Map<String, Object> age = chart();
        ((Map<String, Object>) ((List<?>) age.get("non_lab")).get(0)).put("age", "45-49");
        rejects(age, "age cannot change");

        Map<String, Object> gender = chart();
        ((Map<String, Object>) ((List<?>) gender.get("non_lab")).get(1)).put("gender", "Male");
        rejects(gender, "gender cannot change");

        Map<String, Object> sbp = chart();
        cellAt(sbp, 0, 2).put("sbp", ">=190");
        rejects(sbp, "sbp cannot change");

        Map<String, Object> bmi = chart();
        cellAt(bmi, 0, 0).put("bmi", "<21");
        rejects(bmi, "bmi cannot change");
    }

    @Test
    void entriesAndCellsCannotBeAddedOrRemoved() {
        Map<String, Object> fewer = chart();
        ((List<?>) fewer.get("non_lab")).remove(1);
        rejects(fewer, "must keep its 2");

        Map<String, Object> more = chart();
        ((List<Object>) more.get("non_lab")).add(CvdChartFixtures.entry("45-49", "Male", false));
        rejects(more, "must keep its 2");

        Map<String, Object> cells = chart();
        ((List<?>) ((Map<?, ?>) ((List<?>) cells.get("non_lab")).get(0)).get("risk_factors")).remove(2);
        rejects(cells, "must keep its 3 cells");

        Map<String, Object> section = chart();
        section.put("lab", new ArrayList<>());
        rejects(section, "must keep its sections");
    }

    @Test
    void notAChartIsRefused() {
        var chartInput = chart();
        Map<String, Object> mapInput = Map.of();
        assertThrows(BadRequestException.class, () -> CvdChartValidator.validate(chartInput, mapInput));
        var chartInput2 = chart();
        Map<String, Object> mapInput2 = Map.of("non_lab", "x");
        assertThrows(BadRequestException.class, () -> CvdChartValidator.validate(chartInput2, mapInput2));
        var chartInput3 = chart();
        Map<String, Object> mapInput3 = Map.of("non_lab", List.of("x"));
        assertThrows(BadRequestException.class, () -> CvdChartValidator.validate(chartInput3, mapInput3));
    }
}
