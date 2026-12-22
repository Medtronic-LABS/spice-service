package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

/** UHIS-3410: the rules an admin may set, and the defaults that must equal the app's old constants. */
class WorkflowRulesValidatorTest {

    private static Map<String, Object> band(Object from, Object to, Object next) {
        return Map.of("fromMonth", from, "toMonth", to, "nextAtMonth", next);
    }

    private static void rejects(String workflow, Map<String, Object> rules, String messagePart) {
        BadRequestException e = assertThrows(BadRequestException.class, () -> WorkflowRulesValidator.validate(workflow, rules));
        assertTrue(e.getMessage().contains(messagePart), e.getMessage());
    }

    @Test
    void theDefaultsAreValid() {
        for (String workflow : WorkflowRulesValidator.workflows()) {
            assertDoesNotThrow(() -> WorkflowRulesValidator.validate(workflow, WorkflowRulesValidator.defaults(workflow)));
        }
    }

    @Test
    void unknownWorkflowOrRuleIsRefused() {
        rejects("ncd", Map.of(), "no editable rules");
        rejects("rmnch", Map.of("lmpThresholdDays", 42), "not editable for rmnch");
        rejects("pwProfile", Map.of("postnatalWindowDays", 42), "not editable for pwProfile");
        rejects("rmnch", null, "No rules");
    }

    @Test
    void numbersMustBeWholeAndInRange() {
        rejects("rmnch", Map.of("postnatalWindowDays", 6), "between 7 and 90");
        rejects("rmnch", Map.of("postnatalWindowDays", 91), "between 7 and 90");
        rejects("rmnch", Map.of("postnatalWindowDays", 30.5), "whole number");
        rejects("rmnch", Map.of("postnatalWindowDays", "30"), "whole number");
        rejects("rmnch", Map.of("overdueGraceDays", -1), "between 0 and 180");
        rejects("pwProfile", Map.of("lmpThresholdDays", 0), "between 1 and 120");
        assertDoesNotThrow(() -> WorkflowRulesValidator.validate("rmnch", Map.of("postnatalWindowDays", 30.0, "overdueGraceDays", 0)));
    }

    @Test
    void theHighRiskAncWaitCannotExceedTheNormalOne() {
        rejects("rmnch", Map.of("ancRevisitDays", Map.of("normal", 7, "highRisk", 8)), "cannot be longer");
        rejects("rmnch", Map.of("ancRevisitDays", Map.of("normal", 7)), "must be a whole number");
        rejects("rmnch", Map.of("ancRevisitDays", 7), "must be an object");
        assertDoesNotThrow(() -> WorkflowRulesValidator.validate("rmnch", Map.of("ancRevisitDays", Map.of("normal", 7, "highRisk", 7))));
    }

    @Test
    void theChildScheduleMustBeOrderedWithoutOverlapAndPointForward() {
        rejects("rmnch", Map.of("childVisitSchedule", List.of()), "1 to 8");
        rejects("rmnch", Map.of("childVisitSchedule", "x"), "1 to 8");
        rejects("rmnch", Map.of("childVisitSchedule", List.of(band(5, 4, 9))), "is after toMonth");
        rejects("rmnch", Map.of("childVisitSchedule", List.of(band(0, 4, 4))), "must be after the band ends");
        rejects("rmnch", Map.of("childVisitSchedule", List.of(band(0, 4, 5), band(4, 6, 9))), "not overlap");
        rejects("rmnch", Map.of("childVisitSchedule", List.of(band(6, 9, 12), band(0, 4, 5))), "not overlap");
        rejects("rmnch", Map.of("childVisitSchedule", List.of(band(0, "4", 5))), "whole number");
        assertDoesNotThrow(() -> WorkflowRulesValidator.validate("rmnch",
                Map.of("childVisitSchedule", List.of(band(0, 5, 6), band(8, 12, 15)))));
    }
}
