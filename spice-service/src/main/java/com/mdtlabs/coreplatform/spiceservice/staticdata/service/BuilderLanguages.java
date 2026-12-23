package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CultureRepository;

/**
 * The languages of the Workflow Builder, from the Phase 1 table {@code culture} (one server per country, so its rows
 * are that country's languages): English, the forms' base language, and the second language the builder translates
 * into, which is the first active culture that is not English (lowest id). Its {@code code} keys the display name
 * (in the version and in the manifest labels phones read); its {@code name} is what the portal shows. Nothing about
 * the language is kept in code. The two rows rarely change, so they are read again at most once a minute.
 */
@Component
public class BuilderLanguages {

    /** The forms' base language: the English texts are the forms' own keys (title, hint, ...). */
    public static final String ENGLISH = "en";
    /** What the portal calls the second language while the server has none. */
    static final String NO_NAME = "Second language";
    private static final long READ_AGAIN_MS = 60_000L;

    /** One language: its code (e.g. bn) and its name as stored (e.g. বাংলা (Bangla)). */
    public record Language(String code, String name) {
    }

    private final CultureRepository cultures;
    private final AtomicReference<Optional<Language>> second = new AtomicReference<>();
    private volatile long readAt;

    public BuilderLanguages(CultureRepository cultures) {
        this.cultures = cultures;
    }

    /** The language the builder translates into; empty when the server has no culture besides English. */
    public Optional<Language> second() {
        long now = System.currentTimeMillis();
        Optional<Language> known = second.get();
        if (Objects.nonNull(known) && now - readAt < READ_AGAIN_MS) {
            return known;
        }
        Optional<Language> read = Objects.isNull(cultures) ? Optional.empty()
                : cultures.findByIsDeletedFalseAndIsActiveTrue().stream()
                        .filter(c -> Objects.nonNull(c.getCode()) && !c.getCode().isBlank()
                                && !ENGLISH.equalsIgnoreCase(c.getCode().trim()))
                        .min(Comparator.comparing(Culture::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                        .map(c -> new Language(c.getCode().trim(), nameOf(c)));
        if (read.isEmpty()) {
            Logger.logError("No active culture besides English: the Workflow Builder has no second language");
        }
        second.set(read);
        readAt = now;
        return read;
    }

    /** The culture's stored name, or its code when it has no name. */
    private static String nameOf(Culture culture) {
        if (Objects.isNull(culture.getName()) || culture.getName().isBlank()) {
            return culture.getCode().trim();
        }
        return culture.getName().trim();
    }

    /** The second language's code, or null when there is none. */
    public String secondCode() {
        return second().map(Language::code).orElse(null);
    }

    /** The second language's name as the portal shows it. */
    public String secondName() {
        return second().map(Language::name).orElse(NO_NAME);
    }

    /** The display name's languages, in order: English, then the second language when there is one. */
    public List<String> codes() {
        String code = secondCode();
        return Objects.isNull(code) ? List.of(ENGLISH) : List.of(ENGLISH, code);
    }
}
