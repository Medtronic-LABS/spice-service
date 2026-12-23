package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PolicyProblem;

/**
 * UHIS-3820 (WB1-B2, PRD 11): the edit policy and content checks for a clinical form in the Workflow Builder.
 * <p>
 * <b>Edit policy</b> (PRD 11.4, policy {@code "v1"}). Compared with the live form, a draft may change only:
 * <ul>
 *   <li>the display name ({@code title}) of an existing question; display text items (TextLabel, InformationLabel,
 *       Instruction, ExpandableInstruction) count as questions, and the lines of an Instruction or
 *       ExpandableInstruction may be reworded one for one;</li>
 *   <li>translations: every Bangla text (keys ending in {@code Culture}, {@code cultureErrorMessage}, and an option's
 *       {@code cultureValue}), which may be added, changed or removed.</li>
 * </ul>
 * Everything else must equal the live form: which questions exist and their order, ids, types, options and their
 * codes, section names, English help and error text, mandatory, visibility, conditions, rules, limits and any other
 * key. A difference is a <i>violation</i>: the change is refused (422 {@code policy_violation}) and not saved.
 * <p>
 * <b>Content checks</b> (PRD 11.2 V4 and 11.3 V5), only on texts the draft changes, so text already live is never
 * blocked: a display name must not be empty and has at most 300 characters (1,000 for display text); a changed
 * Bangla text must keep every {@code {placeholder}} of its English text. These are <i>errors</i>: the draft is still
 * saved (a half-finished draft can be kept) but cannot be published (422 {@code publish_blocked}).
 * <p>
 * <b>Warnings</b> never block: the number of texts that have no Bangla (PRD 11.3 V6; they show in English).
 * <p>
 * The policy is chosen by configuration ({@code workflow-builder.edit-policy}, default {@code v1}), so a later
 * release can widen what is allowed without new endpoints. {@code v1} is the only policy so far.
 */
public final class FormEditPolicy {

    /** The policy this release enforces. */
    public static final String V1 = "v1";

    static final int MAX_LABEL = 300;
    static final int MAX_DISPLAY_TEXT = 1000;
    private static final String FORM_LAYOUT = "formLayout";
    private static final String TIME = "time";
    private static final String ID = "id";
    private static final String TITLE = "title";
    private static final String VIEW_TYPE = "viewType";
    private static final String SECTION = "CardView";
    private static final String OPTIONS = "optionsList";
    private static final String OPTION_TRANSLATION = "cultureValue";
    private static final String INSTRUCTIONS = "instructions";
    private static final Set<String> DISPLAY_TEXT_TYPES = Set.of("TextLabel", "InformationLabel", "Instruction", "ExpandableInstruction");
    private static final Set<String> INSTRUCTION_TYPES = Set.of("Instruction", "ExpandableInstruction");
    /** The English text each Bangla text translates, for the placeholder check. */
    private static final Map<String, String> ENGLISH_OF = Map.of("titleCulture", TITLE, "hintCulture", "hint",
            "cultureErrorMessage", "errorMessage", "infoTitleCulture", "infoTitle", "titleSummaryCulture", "titleSummary",
            "instructionsCulture", INSTRUCTIONS);
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{[A-Za-z0-9_.]+}");
    private static final String CANNOT_CHANGE = " cannot change in this version";

    private FormEditPolicy() {
    }

    /**
     * What a draft breaks. {@code violations}: never allowed, the draft is refused. {@code errors}: allowed in a draft
     * but block publishing. {@code warnings}: shown, never block. {@code wordingChanges}: how many English texts
     * (display names, note lines) changed; 0 means only translations changed, which {@code workflow.translate} may do
     * (UHIS-3824).
     */
    public record Result(List<PolicyProblem> violations, List<PolicyProblem> errors, List<String> warnings,
                         int wordingChanges) {

        /** True when the draft changes Bangla texts only. */
        public boolean translationOnly() {
            return wordingChanges == 0;
        }
    }

    /** True when {@code name} is a policy this release knows. */
    public static boolean isKnown(String name) {
        return V1.equals(name);
    }

    /** Checks form {@code formType}'s draft {@code next} against its live version {@code live} under policy v1. */
    public static Result check(String formType, JsonNode live, JsonNode next) {
        return check(formType, live, next, false, Set.of());
    }

    /**
     * As {@link #check(String, JsonNode, JsonNode)}, for a form of a workflow: a view-only form
     * ({@link WorkflowCatalog.Entry#viewOnlyForms()}) and the entries of its view-only sections cannot change at all.
     */
    public static Result check(String formType, JsonNode live, JsonNode next, boolean viewOnlyForm,
                               Collection<String> viewOnlySections) {
        Checker checker = new Checker(formType, viewOnlySections);
        if (viewOnlyForm) {
            if (!JsonValues.same(live, next)) {
                checker.violation(null, formType, formType + CANNOT_CHANGE);
            }
            return new Result(checker.violations, checker.errors, checker.warnings, checker.wordingChanges);
        }
        checker.compare(live, next);
        checker.countMissingTranslations(next);
        return new Result(checker.violations, checker.errors, checker.warnings, checker.wordingChanges);
    }

    /** True when {@code key} holds a Bangla text. */
    static boolean isTranslationKey(String key) {
        return key.endsWith("Culture") || "cultureErrorMessage".equals(key) || OPTION_TRANSLATION.equals(key);
    }

    private static final class Checker {
        private final String formType;
        private final List<PolicyProblem> violations = new ArrayList<>();
        private final List<PolicyProblem> errors = new ArrayList<>();
        private final List<String> warnings = new ArrayList<>();
        private int wordingChanges;
        private final Collection<String> viewOnlySections;

        Checker(String formType, Collection<String> viewOnlySections) {
            this.formType = formType;
            this.viewOnlySections = viewOnlySections;
        }

        void compare(JsonNode live, JsonNode next) {
            for (String key : keys(live, next)) {
                if (!FORM_LAYOUT.equals(key) && !TIME.equals(key) && !JsonValues.same(live.get(key), next.get(key))) {
                    violation(null, formType + "." + key, "The form's " + key + CANNOT_CHANGE);
                }
            }
            Map<String, JsonNode> was = byId(live);
            Map<String, JsonNode> now = byId(next);
            Set<String> removed = minus(was.keySet(), now.keySet());
            Set<String> added = minus(now.keySet(), was.keySet());
            if (!removed.isEmpty() || !added.isEmpty()) {
                if (!removed.isEmpty()) {
                    violation(null, formType + "." + FORM_LAYOUT, "Questions and sections cannot be removed: " + removed);
                }
                if (!added.isEmpty()) {
                    violation(null, formType + "." + FORM_LAYOUT, "Questions and sections cannot be added: " + added);
                }
                return;
            }
            if (!new ArrayList<>(was.keySet()).equals(new ArrayList<>(now.keySet()))) {
                violation(null, formType + "." + FORM_LAYOUT, "Questions and sections cannot be moved");
            }
            was.forEach((id, entry) -> compareEntry(id, entry, now.get(id)));
        }

        private void compareEntry(String id, JsonNode live, JsonNode next) {
            String viewType = live.path(VIEW_TYPE).asString();
            String path = formType + "." + FORM_LAYOUT + "[" + id + "]";
            if (TranslationTexts.inSection(live, viewOnlySections)) {
                if (!JsonValues.same(live, next)) {
                    violation(id, path, id + ": this section cannot change in this version");
                }
                return;
            }
            for (String key : keys(live, next)) {
                JsonNode before = live.get(key);
                JsonNode after = next.get(key);
                if (!JsonValues.same(before, after)) {
                    compareKey(id, path + "." + key, viewType, key, live, after);
                }
            }
        }

        /** One key of a form entry that the draft changed. */
        private void compareKey(String id, String at, String viewType, String key, JsonNode live, JsonNode after) {
            JsonNode before = live.get(key);
            if (TITLE.equals(key)) {
                compareTitle(id, at, viewType, after);
            } else if (INSTRUCTIONS.equals(key) && INSTRUCTION_TYPES.contains(viewType)) {
                compareInstructions(id, at, before, after);
            } else if (isTranslationKey(key)) {
                checkTranslation(id, at, after, live.get(ENGLISH_OF.getOrDefault(key, "")));
            } else if (OPTIONS.equals(key)) {
                compareOptions(id, at, before, after);
            } else {
                violation(id, at, id + ": " + key + CANNOT_CHANGE);
            }
        }

        private void compareTitle(String id, String at, String viewType, JsonNode after) {
            if (SECTION.equals(viewType)) {
                violation(id, at, id + ": section names cannot change in this version");
            } else {
                wordingChanges++;
                checkText(id, at, after, DISPLAY_TEXT_TYPES.contains(viewType) ? MAX_DISPLAY_TEXT : MAX_LABEL, "display name");
            }
        }

        /** The note's lines may be reworded, one for one. */
        private void compareInstructions(String id, String at, JsonNode before, JsonNode after) {
            if (Objects.isNull(before) || Objects.isNull(after) || !before.isArray() || !after.isArray()
                    || before.size() != after.size()) {
                violation(id, at, id + ": note lines cannot be added or removed");
                return;
            }
            for (int i = 0; i < after.size(); i++) {
                if (!JsonValues.same(before.get(i), after.get(i))) {
                    wordingChanges++;
                    checkText(id, at + "[" + i + "]", after.get(i), MAX_DISPLAY_TEXT, "note line " + (i + 1));
                }
            }
        }

        /** Options keep their number, order, codes and English names; only their Bangla text may change. */
        private void compareOptions(String id, String at, JsonNode before, JsonNode after) {
            if (Objects.isNull(before) || Objects.isNull(after) || !before.isArray() || !after.isArray()
                    || before.size() != after.size()) {
                violation(id, at, id + ": options cannot be added, removed or replaced");
                return;
            }
            for (int i = 0; i < before.size(); i++) {
                compareOption(id, at + "[" + i + "]", before.get(i), after.get(i));
            }
        }

        /** One option: only its Bangla text may change. */
        private void compareOption(String id, String at, JsonNode was, JsonNode now) {
            if (!was.isObject() || !now.isObject()) {
                if (!JsonValues.same(was, now)) {
                    violation(id, at, id + ": options" + CANNOT_CHANGE);
                }
                return;
            }
            for (String key : keys(was, now)) {
                if (JsonValues.same(was.get(key), now.get(key))) {
                    continue;
                }
                if (OPTION_TRANSLATION.equals(key)) {
                    checkTranslation(id, at + "." + key, now.get(key), was.get("name"));
                } else {
                    violation(id, at + "." + key, id + ": the " + key + " of option \""
                            + was.path("name").asString() + "\"" + CANNOT_CHANGE);
                }
            }
        }

        /** A changed display text must not be empty, and has a length limit (PRD 11.2 V4). */
        private void checkText(String id, String at, JsonNode value, int max, String what) {
            if (Objects.nonNull(value) && !value.isNull() && !value.isString()) {
                violation(id, at, id + ": the " + what + " must be text");
                return;
            }
            String text = Objects.isNull(value) || value.isNull() ? "" : value.asString();
            if (text.isBlank()) {
                error(id, at, id + ": Add a display name.");
            } else if (text.length() > max) {
                error(id, at, id + ": use " + max + " characters or fewer for the " + what);
            }
        }

        /** A changed Bangla text must keep every {placeholder} of its English text (PRD 11.3 V5). */
        private void checkTranslation(String id, String at, JsonNode translated, JsonNode english) {
            if (Objects.isNull(translated) || translated.isNull()) {
                return;
            }
            if (!translated.isString() && !translated.isArray()) {
                violation(id, at, id + ": a translation must be text");
                return;
            }
            Set<String> wanted = placeholders(english);
            Set<String> found = placeholders(translated);
            for (String placeholder : wanted) {
                if (!found.contains(placeholder)) {
                    error(id, at, id + ": Translation drops " + placeholder + ".");
                }
            }
        }

        /** Warning (PRD 11.3 V6): texts with English but no Bangla; the app shows them in English. */
        void countMissingTranslations(JsonNode form) {
            int missing = 0;
            for (JsonNode entry : byId(form).values()) {
                missing += missingTranslations(entry);
            }
            if (missing > 0) {
                warnings.add(formType + ": " + missing + " text" + (missing == 1 ? " has" : "s have")
                        + " no translation; they will show in English.");
            }
        }

        /** How many of one entry's texts (its title and its options) have English but no Bangla. */
        private static int missingTranslations(JsonNode entry) {
            int missing = 0;
            if (hasText(entry.get(TITLE)) && !hasText(entry.get("titleCulture"))) {
                missing++;
            }
            JsonNode options = entry.get(OPTIONS);
            if (Objects.nonNull(options) && options.isArray()) {
                for (JsonNode option : options) {
                    if (option.isObject() && hasText(option.get("name")) && !hasText(option.get(OPTION_TRANSLATION))) {
                        missing++;
                    }
                }
            }
            return missing;
        }

        private void violation(String fieldId, String path, String message) {
            violations.add(new PolicyProblem(path, formType, fieldId, message));
        }

        private void error(String fieldId, String path, String message) {
            errors.add(new PolicyProblem(path, formType, fieldId, message));
        }

        private static boolean hasText(JsonNode node) {
            return Objects.nonNull(node) && node.isString() && !node.asString().isBlank();
        }

        private static Set<String> placeholders(JsonNode node) {
            Set<String> out = new LinkedHashSet<>();
            if (Objects.isNull(node) || node.isNull()) {
                return out;
            }
            List<String> texts = new ArrayList<>();
            if (node.isArray()) {
                node.forEach(n -> texts.add(n.asString()));
            } else {
                texts.add(node.asString());
            }
            for (String text : texts) {
                Matcher m = PLACEHOLDER.matcher(text);
                while (m.find()) {
                    out.add(m.group());
                }
            }
            return out;
        }

        private static Map<String, JsonNode> byId(JsonNode form) {
            Map<String, JsonNode> out = new LinkedHashMap<>();
            JsonNode layout = Objects.isNull(form) ? null : form.get(FORM_LAYOUT);
            if (Objects.nonNull(layout) && layout.isArray()) {
                for (JsonNode entry : layout) {
                    out.put(entry.path(ID).asString(), entry);
                }
            }
            return out;
        }

        private static Set<String> keys(JsonNode first, JsonNode second) {
            Set<String> keys = new LinkedHashSet<>();
            for (JsonNode node : new JsonNode[] {first, second}) {
                if (Objects.nonNull(node) && node.isObject()) {
                    node.propertyNames().forEach(keys::add);
                }
            }
            return keys;
        }

        private static Set<String> minus(Set<String> a, Set<String> b) {
            Set<String> out = new LinkedHashSet<>(a);
            out.removeAll(b);
            return out;
        }
    }
}
