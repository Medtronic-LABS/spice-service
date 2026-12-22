package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static com.mdtlabs.coreplatform.spiceservice.staticdata.service.SeededLanguages.culture;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** The builder's second language is data: the first culture that is not English. */
class BuilderLanguagesTest {

    @Test
    void theSecondLanguageIsTheFirstCultureThatIsNotEnglish() {
        BuilderLanguages languages = SeededLanguages.of(culture(3L, "Kiswahili", "sw"), culture(1L, "English", "en"),
                culture(2L, "বাংলা (Bangla)", "bn"));

        assertEquals("bn", languages.secondCode());
        assertEquals("বাংলা (Bangla)", languages.secondName());
        assertEquals(List.of("en", "bn"), languages.codes());
    }

    @Test
    void anotherCountrysLanguageNeedsNoCodeChange() {
        BuilderLanguages languages = SeededLanguages.of(culture(1L, "English", "en"), culture(2L, "Kiswahili", "sw"));

        assertEquals("sw", languages.secondCode());
        assertEquals("Kiswahili", languages.secondName());
        assertEquals(List.of("en", "sw"), languages.codes());
    }

    @Test
    void withOnlyEnglishThereIsNoSecondLanguage() {
        BuilderLanguages languages = SeededLanguages.of(culture(1L, "English", "en"));

        assertTrue(languages.second().isEmpty());
        assertNull(languages.secondCode());
        assertEquals(BuilderLanguages.NO_NAME, languages.secondName());
        assertEquals(List.of("en"), languages.codes());
    }

    @Test
    void aCultureWithoutANameIsCalledByItsCode() {
        assertEquals("sw", SeededLanguages.of(culture(2L, " ", "sw")).secondName());
    }
}
