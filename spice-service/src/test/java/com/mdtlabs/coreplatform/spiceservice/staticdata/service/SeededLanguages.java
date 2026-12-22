package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CultureRepository;

/** The culture rows of a test server: English (en) and Bangla (bn), as on the Bangladesh servers but named plainly. */
final class SeededLanguages {

    private SeededLanguages() {
    }

    static Culture culture(long id, String name, String code) {
        Culture culture = new Culture();
        culture.setId(id);
        culture.setName(name);
        culture.setCode(code);
        return culture;
    }

    /** Languages read from these culture rows. */
    static BuilderLanguages of(Culture... rows) {
        CultureRepository repository = mock(CultureRepository.class);
        when(repository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(new ArrayList<>(List.of(rows)));
        return new BuilderLanguages(repository);
    }

    static BuilderLanguages languages() {
        return of(culture(1L, "English", "en"), culture(2L, "Bangla", "bn"));
    }
}
