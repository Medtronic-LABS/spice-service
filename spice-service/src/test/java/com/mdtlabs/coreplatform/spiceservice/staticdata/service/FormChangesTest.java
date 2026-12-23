package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

/** UHIS-3819 (WB1-B1): the change list names renamed questions and counts translations. */
class FormChangesTest {

    private static final String FORM = "{\"time\":1,\"formLayout\":["
            + "{\"id\":\"weight\",\"viewType\":\"EditText\",\"title\":\"Weight\",\"titleCulture\":\"ওজন\",\"hintCulture\":\"কেজি\"},"
            + "{\"id\":\"risk\",\"viewType\":\"Spinner\",\"title\":\"Risk\",\"isMandatory\":true,"
            + "\"optionsList\":[{\"id\":\"low\",\"name\":\"Low\",\"cultureValue\":\"কম\"},{\"id\":\"high\",\"name\":\"High\"}]}]}";

    private static List<String> describe(String after) {
        return FormChanges.describe("anc", ClinicalFormAdminService.parse(FORM, "before"), ClinicalFormAdminService.parse(after, "after"));
    }

    @Test
    void namesEachRenamedQuestion() {
        assertEquals(List.of("anc: \"Weight\" → \"Body weight\""), describe(FORM.replace("\"Weight\"", "\"Body weight\"")));
    }

    @Test
    void countsTranslatedTextsIncludingOptions() {
        String after = FORM.replace("ওজন", "শরীরের ওজন").replace("কেজি", "কিলোগ্রাম")
                .replace("{\"id\":\"high\",\"name\":\"High\"}", "{\"id\":\"high\",\"name\":\"High\",\"cultureValue\":\"বেশি\"}");

        assertEquals(List.of("anc: 3 translations changed"), describe(after));
    }

    @Test
    void countsEverythingElseAsOtherChangesAndIgnoresTheTimeStamp() {
        String after = FORM.replace("\"isMandatory\":true", "\"isMandatory\":false").replace("\"time\":1", "\"time\":9")
                .replace("\"name\":\"High\"", "\"name\":\"Very high\"");

        assertEquals(List.of("anc: 2 other changes"), describe(after));
    }

    @Test
    void anUnchangedFormHasNoChanges() {
        assertEquals(List.of(), describe(FORM));
    }
}
