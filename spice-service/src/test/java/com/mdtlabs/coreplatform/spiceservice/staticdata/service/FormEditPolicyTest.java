package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.spiceservice.common.dto.PolicyProblem;

/** UHIS-3820 (WB1-B2): what policy v1 lets a draft change in a form, and the content checks. */
class FormEditPolicyTest {

    private static final String FORM = "{\"time\":1,\"formLayout\":["
            + "{\"id\":\"general\",\"viewType\":\"CardView\",\"title\":\"General\",\"titleCulture\":\"সাধারণ\"},"
            + "{\"id\":\"weight\",\"viewType\":\"EditText\",\"family\":\"general\",\"title\":\"Weight\",\"titleCulture\":\"ওজন\","
            + "\"hint\":\"in {unit}\",\"isMandatory\":true},"
            + "{\"id\":\"risk\",\"viewType\":\"Spinner\",\"family\":\"general\",\"title\":\"Risk\",\"titleCulture\":\"ঝুঁকি\","
            + "\"optionsList\":[{\"id\":\"low\",\"name\":\"Low\",\"cultureValue\":\"কম\"},{\"id\":\"high\",\"name\":\"High\",\"cultureValue\":\"বেশি\"}]},"
            + "{\"id\":\"note\",\"viewType\":\"ExpandableInstruction\",\"family\":\"general\",\"title\":\"How to weigh\",\"titleCulture\":\"কীভাবে\","
            + "\"instructions\":[\"Remove shoes.\",\"Stand still.\"],\"instructionsCulture\":[\"জুতা খুলুন।\",\"স্থির থাকুন।\"]},"
            + "{\"id\":\"bp\",\"viewType\":\"BP\",\"family\":\"general\",\"title\":\"Blood pressure\",\"titleCulture\":\"রক্তচাপ\","
            + "\"instructions\":[\"Rest 5 minutes.\"]}]}";

    private static FormEditPolicy.Result check(String after) {
        return FormEditPolicy.check("anc", ClinicalFormAdminService.parse(FORM, "live"), ClinicalFormAdminService.parse(after, "draft"));
    }

    private static FormEditPolicy.Result checkViewOnly(String after, boolean viewOnlyForm, List<String> sections) {
        return FormEditPolicy.check("anc", ClinicalFormAdminService.parse(FORM, "live"),
                ClinicalFormAdminService.parse(after, "draft"), viewOnlyForm, sections);
    }

    @Test
    void aViewOnlyFormCannotChangeAtAll() {
        FormEditPolicy.Result renamed = checkViewOnly(FORM.replace("\"Weight\"", "\"Body weight\""), true, List.of());
        assertEquals(List.of("anc"), paths(renamed.violations()));
        assertTrue(renamed.violations().get(0).message().contains("cannot change in this version"));
        assertEquals(1, checkViewOnly(FORM.replace("ওজন", "শরীরের ওজন"), true, List.of()).violations().size());
        assertTrue(checkViewOnly(FORM, true, List.of()).violations().isEmpty());
        assertTrue(checkViewOnly(FORM, true, List.of()).warnings().isEmpty());
    }

    @Test
    void aViewOnlySectionCannotChangeButTheRestOfTheFormCan() {
        FormEditPolicy.Result inSection = checkViewOnly(FORM.replace("\"Weight\"", "\"Body weight\""), false, List.of("general"));
        assertEquals(List.of("anc.formLayout[weight]"), paths(inSection.violations()));
        assertTrue(checkViewOnly(FORM.replace("\"Weight\"", "\"Body weight\""), false, List.of("other")).violations().isEmpty());
    }

    @Test
    void aNumberWrittenAsADecimalIsNotAChangeWhenTheBrowserSendsItBackAsAWholeNumber() {
        String live = "{\"formLayout\":[{\"id\":\"height\",\"viewType\":\"EditText\",\"title\":\"Height (in cm)\","
                + "\"inputType\":8192.0,\"minValue\":50.0,\"maxValue\":300.0,\"orientation\":-1.0},"
                + "{\"id\":\"weight\",\"viewType\":\"EditText\",\"title\":\"Weight\",\"inputType\":8192.0,\"minValue\":10.5}]}";
        String renamed = "{\"formLayout\":[{\"id\":\"height\",\"viewType\":\"EditText\",\"title\":\"Height measurement (in cm)\","
                + "\"inputType\":8192,\"minValue\":50,\"maxValue\":300,\"orientation\":-1},"
                + "{\"id\":\"weight\",\"viewType\":\"EditText\",\"title\":\"Weight\",\"inputType\":8192,\"minValue\":10.5}]}";
        FormEditPolicy.Result result = FormEditPolicy.check("ncd", ClinicalFormAdminService.parse(live, "live"),
                ClinicalFormAdminService.parse(renamed, "draft"));
        assertEquals(List.of(), result.violations());
        assertEquals(1, result.wordingChanges());

        FormEditPolicy.Result limitChanged = FormEditPolicy.check("ncd", ClinicalFormAdminService.parse(live, "live"),
                ClinicalFormAdminService.parse(renamed.replace("\"maxValue\":300", "\"maxValue\":250"), "draft"));
        assertEquals(List.of("ncd.formLayout[height].maxValue"), paths(limitChanged.violations()));
    }

    private static List<String> paths(List<PolicyProblem> problems) {
        return problems.stream().map(PolicyProblem::path).toList();
    }

    @Test
    void aRenamedQuestionAndChangedTranslationsAreAllowed() {
        FormEditPolicy.Result result = check(FORM.replace("\"Weight\"", "\"Body weight\"").replace("ওজন", "শরীরের ওজন")
                .replace("কম", "নিম্ন").replace("\"time\":1", "\"time\":9"));

        assertTrue(result.violations().isEmpty(), result.violations().toString());
        assertTrue(result.errors().isEmpty());
    }

    @Test
    void anyOtherPropertyOfAQuestionIsAViolationWithItsPath() {
        FormEditPolicy.Result result = check(FORM.replace("\"isMandatory\":true", "\"isMandatory\":false")
                .replace("\"viewType\":\"EditText\"", "\"viewType\":\"Spinner\"").replace("in {unit}", "in kg"));

        assertEquals(List.of("anc.formLayout[weight].viewType", "anc.formLayout[weight].hint", "anc.formLayout[weight].isMandatory"),
                paths(result.violations()));
        assertEquals("weight", result.violations().get(0).fieldId());
        assertEquals("anc", result.violations().get(0).formType());
    }

    @Test
    void sectionsCannotBeRenamed() {
        assertEquals(List.of("anc.formLayout[general].title"), paths(check(FORM.replace("\"General\"", "\"Basics\"")).violations()));
    }

    @Test
    void questionsCannotBeAddedRemovedOrMoved() {
        String removed = FORM.replace(",{\"id\":\"bp\"", "]}{\"x\":{\"id\":\"bp\"").replaceAll("]}\\{\"x\".*", "]}");
        assertTrue(check(removed).violations().get(0).message().contains("cannot be removed: [bp]"));

        String added = FORM.replace("]}]}", "]},{\"id\":\"extra\",\"viewType\":\"EditText\",\"title\":\"Extra\"}]}");
        assertTrue(check(added).violations().get(0).message().contains("cannot be added: [extra]"));

        String weight = "{\"id\":\"weight\",\"viewType\":\"EditText\",\"family\":\"general\",\"title\":\"Weight\",\"titleCulture\":\"ওজন\","
                + "\"hint\":\"in {unit}\",\"isMandatory\":true},";
        String moved = FORM.replace(weight, "").replace("{\"id\":\"bp\"", weight + "{\"id\":\"bp\"");
        assertTrue(check(moved).violations().get(0).message().contains("cannot be moved"));
    }

    @Test
    void optionsKeepTheirCodesAndNamesOnlyTheirTranslationMayChange() {
        assertEquals(List.of("anc.formLayout[risk].optionsList[0].id"), paths(check(FORM.replace("\"id\":\"low\"", "\"id\":\"lo\"")).violations()));
        assertEquals(List.of("anc.formLayout[risk].optionsList[1].name"), paths(check(FORM.replace("\"High\"", "\"Very high\"")).violations()));
        assertEquals(List.of("anc.formLayout[risk].optionsList"),
                paths(check(FORM.replace(",{\"id\":\"high\",\"name\":\"High\",\"cultureValue\":\"বেশি\"}", "")).violations()));
    }

    @Test
    void noteLinesMayBeRewordedOneForOneButAQuestionsHelpTextMayNot() {
        assertTrue(check(FORM.replace("Remove shoes.", "Take off shoes.")).violations().isEmpty());
        assertEquals(List.of("anc.formLayout[note].instructions"), paths(check(FORM.replace(",\"Stand still.\"", "")).violations()));
        assertEquals(List.of("anc.formLayout[bp].instructions"), paths(check(FORM.replace("Rest 5 minutes.", "Rest.")).violations()));
    }

    @Test
    void anEmptyOrTooLongDisplayNameIsAnErrorNotAViolation() {
        FormEditPolicy.Result empty = check(FORM.replace("\"Weight\"", "\"  \""));
        assertTrue(empty.violations().isEmpty());
        assertEquals(List.of("anc.formLayout[weight].title"), paths(empty.errors()));
        assertTrue(empty.errors().get(0).message().endsWith("Add a display name."));

        assertEquals(1, check(FORM.replace("\"Weight\"", "\"" + "w".repeat(301) + "\"")).errors().size());
        assertTrue(check(FORM.replace("\"How to weigh\"", "\"" + "w".repeat(1000) + "\"")).errors().isEmpty(), "display text may have 1000");
        assertEquals(1, check(FORM.replace("\"How to weigh\"", "\"" + "w".repeat(1001) + "\"")).errors().size());
    }

    @Test
    void textAlreadyLiveIsNeverBlocked() {
        String longLive = FORM.replace("\"Weight\"", "\"" + "w".repeat(400) + "\"");

        FormEditPolicy.Result result = FormEditPolicy.check("anc", ClinicalFormAdminService.parse(longLive, "live"),
                ClinicalFormAdminService.parse(longLive.replace("ওজন", "ওজন২"), "draft"));

        assertTrue(result.errors().isEmpty());
    }

    @Test
    void aTranslationMustKeepEveryPlaceholderOfItsEnglish() {
        FormEditPolicy.Result dropped = check(FORM.replace("\"titleCulture\":\"ওজন\"", "\"titleCulture\":\"ওজন\",\"hintCulture\":\"কেজিতে\""));
        assertEquals(List.of("anc.formLayout[weight].hintCulture"), paths(dropped.errors()));
        assertTrue(dropped.errors().get(0).message().endsWith("Translation drops {unit}."));

        assertTrue(check(FORM.replace("\"titleCulture\":\"ওজন\"", "\"titleCulture\":\"ওজন\",\"hintCulture\":\"{unit} এ\"")).errors().isEmpty());
    }

    @Test
    void theFormsOtherKeysCannotChange() {
        assertEquals(List.of("anc.version"), paths(check(FORM.replace("{\"time\":1,", "{\"time\":1,\"version\":2,")).violations()));
    }

    @Test
    void missingTranslationIsCountedAsAWarning() {
        FormEditPolicy.Result result = check(FORM.replace(",\"titleCulture\":\"ওজন\"", "").replace(",\"cultureValue\":\"বেশি\"", ""));

        assertEquals(List.of("anc: 2 texts have no translation; they will show in English."), result.warnings());
        assertTrue(check(FORM).warnings().isEmpty());
    }

    @Test
    void onlyPolicyV1IsKnown() {
        assertTrue(FormEditPolicy.isKnown("v1"));
        assertFalse(FormEditPolicy.isKnown("v2"));
    }

    /** UHIS-3832: the visit mark is set by the migration from the app's rules; the builder cannot move a question to another visit. */
    @Test
    void theVisitMarkCannotChange() {
        String marked = FORM.replace("\"isMandatory\":true", "\"isMandatory\":true,\"visit\":\"FIRST\"");
        FormEditPolicy.Result moved = FormEditPolicy.check("anc", ClinicalFormAdminService.parse(marked, "live"),
                ClinicalFormAdminService.parse(marked.replace("\"FIRST\"", "\"FOLLOW_UP\""), "draft"));
        assertEquals(List.of("anc.formLayout[weight].visit"), paths(moved.violations()));
        assertEquals(List.of("anc.formLayout[weight].visit"), paths(check(marked).violations()), "adding a mark");
        FormEditPolicy.Result renamed = FormEditPolicy.check("anc", ClinicalFormAdminService.parse(marked, "live"),
                ClinicalFormAdminService.parse(marked.replace("\"Weight\"", "\"Body weight\""), "draft"));
        assertTrue(renamed.violations().isEmpty(), "a marked question can still be renamed");
    }
}
