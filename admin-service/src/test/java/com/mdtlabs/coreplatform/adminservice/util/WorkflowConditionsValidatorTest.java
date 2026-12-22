package com.mdtlabs.coreplatform.adminservice.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

/** UHIS-3241 */
class WorkflowConditionsValidatorTest {

    private static Map<String, Object> rule(String gender, Integer min, Integer max) {
        Map<String, Object> rule = new HashMap<>();
        rule.put("moduleType", "assessment");
        rule.put("gender", gender);
        rule.put("minAge", min);
        rule.put("maxAge", max);
        return rule;
    }

    private static void rejected(List<Map<String, Object>> conditions) {
        assertThrows(BadRequestException.class, () -> WorkflowConditionsValidator.validate(conditions));
    }

    @Test
    void storedShapesPass() {
        Map<String, Object> childhood = rule("female", 0, 25);
        childhood.put("subModule", "childhoodVisit");
        assertDoesNotThrow(() -> WorkflowConditionsValidator.validate(List.of(
                rule("male", 216, null), rule("female", 216, null), rule("Other", 216, null))));
        assertDoesNotThrow(() -> WorkflowConditionsValidator.validate(List.of(
                rule("male", 0, 25), childhood, rule("female", 168, 661))));
        assertDoesNotThrow(() -> WorkflowConditionsValidator.validate(List.of(
                Map.of("moduleType", "medicalreview"), Map.of("moduleType", "assessment"))));
        assertDoesNotThrow(() -> WorkflowConditionsValidator.validate(null));
        assertDoesNotThrow(() -> WorkflowConditionsValidator.validate(List.of()));
    }

    @Test
    void extraKeysAreCarriedThrough() {
        Map<String, Object> rule = rule("male", null, null);
        rule.put("category", "ncd");
        rule.put("groupName", "NCD");
        assertDoesNotThrow(() -> WorkflowConditionsValidator.validate(List.of(rule)));
    }

    @Test
    void unknownValuesAreRejected() {
        Map<String, Object> badModule = rule("male", 0, 10);
        badModule.put("moduleType", "surgery");
        rejected(List.of(badModule));
        rejected(List.of(rule("robot", 0, 10)));
        Map<String, Object> badSub = rule("male", 0, 10);
        badSub.put("subModule", "nope");
        rejected(List.of(badSub));
        rejected(List.of(Map.of("gender", "male")));
    }

    @Test
    void agesMustBeWholeMonthsInOrder() {
        rejected(List.of(rule("male", -1, 10)));
        rejected(List.of(rule("male", 30, 10)));
        rejected(List.of(rule("male", 10, 10)));
        Map<String, Object> text = rule("male", null, null);
        text.put("minAge", "12");
        rejected(List.of(text));
        Map<String, Object> fraction = rule("male", null, null);
        fraction.put("maxAge", 1.5);
        rejected(List.of(fraction));
    }

    @Test
    void overlapInTheSameScopeIsRejected() {
        rejected(List.of(rule("male", 0, 25), rule("male", 24, 60)));
        rejected(List.of(rule("male", 0, 24), rule("male", 12, 36)));
        rejected(List.of(rule("male", 0, 60), rule("male", 12, 24)));
        rejected(List.of(rule("male", 216, null), rule("male", 300, null)));
        rejected(List.of(rule("male", null, null), rule("MALE", 5, 10)));
    }

    @Test
    void differentScopesMayShareAges() {
        Map<String, Object> sub = rule("male", 0, 60);
        sub.put("subModule", "anc");
        assertDoesNotThrow(() -> WorkflowConditionsValidator.validate(List.of(
                rule("male", 0, 60), rule("female", 0, 60), sub,
                Map.of("moduleType", "medicalreview", "minAge", 0, "maxAge", 60))));
        assertDoesNotThrow(() -> WorkflowConditionsValidator.validate(List.of(rule("male", 0, 23), rule("male", 24, 60))));
    }

    @Test
    void rangesAreMinInclusiveMaxExclusiveLikeTheApp() {
        assertDoesNotThrow(() -> WorkflowConditionsValidator.validate(List.of(rule("male", 0, 24), rule("male", 24, 60), rule("male", 60, null))));
        rejected(List.of(rule("male", 24, 24)));
        assertDoesNotThrow(() -> WorkflowConditionsValidator.validate(List.of(rule("both", 0, 60))));
    }
}
