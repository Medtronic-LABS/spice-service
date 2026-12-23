package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * UHIS-3823 (WB1-B5): every text a health worker sees in a form, with its Bangla, under a stable key.
 * <p>
 * Texts and their Bangla live side by side in the form JSON, as the app reads them ({@code titleCulture ?: title}):
 * {@code title}/{@code titleCulture}, {@code hint}/{@code hintCulture}, {@code errorMessage}/{@code cultureErrorMessage},
 * {@code infoTitle}/{@code infoTitleCulture}, {@code titleSummary}/{@code titleSummaryCulture}, each line of
 * {@code instructions}/{@code instructionsCulture}, and each option's {@code name}/{@code cultureValue}. A section
 * title is a text too. Empty Bangla means none: the key is left out and the app shows the English.
 * <p>
 * The key is {@code formType|fieldId|kind} plus the option id or line number. Question ids and option codes never
 * change in V1 (UHIS-3820), so a key always names the same text, even when its English is reworded.
 * <p>
 * The workflow's view-only sections ({@link WorkflowCatalog.Entry#viewOnlySections()}, PRD V1: no referrals) are left
 * out; they stay in the form with their Bangla, so the phone still shows them, but V1 neither lists, counts, downloads
 * nor edits their texts.
 */
final class TranslationTexts {

    static final String TITLE = "title";
    static final String HINT = "hint";
    static final String ERROR = "error";
    static final String INFO = "infoTitle";
    static final String SUMMARY = "titleSummary";
    static final String INSTRUCTION = "instruction";
    static final String OPTION = "option";
    static final String FORM_LAYOUT = "formLayout";
    /** A form entry's visit mark (one visit tab key or a list), set from the app's rules; see WorkflowCatalog visitTabs. */
    static final String VISIT = WorkflowCatalog.VISIT;
    private static final String OPTIONS = "optionsList";
    private static final String SECTION = "CardView";
    private static final String INSTRUCTIONS = "instructions";
    private static final String INSTRUCTIONS_BN = "instructionsCulture";
    private static final String VIEW_TYPE = "viewType";
    private static final String FAMILY = "family";
    private static final String WHERE_SEPARATOR = " › ";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{[A-Za-z0-9_.]+}");

    /** kind → [English key, Bangla key], for texts held directly on a form entry. */
    private static final Map<String, String[]> KEYS = new LinkedHashMap<>();

    static {
        KEYS.put(TITLE, new String[] {TITLE, "titleCulture"});
        KEYS.put(HINT, new String[] {"hint", "hintCulture"});
        KEYS.put(ERROR, new String[] {"errorMessage", "cultureErrorMessage"});
        KEYS.put(INFO, new String[] {INFO, "infoTitleCulture"});
        KEYS.put(SUMMARY, new String[] {SUMMARY, "titleSummaryCulture"});
    }

    private static final Map<String, String> TYPE_LABELS = Map.of(TITLE, "Question", HINT, "Help text", ERROR, "Error message",
            INFO, "Information", SUMMARY, "Summary label", INSTRUCTION, "Instruction", OPTION, "Option");

    private static final Set<String> DISPLAY_TEXT_TYPES = Set.of("TextLabel", "InformationLabel", "Instruction", "ExpandableInstruction");

    /** One text: where it is, its English, its Bangla ("" when none) and the most characters its Bangla may have. */
    record Text(String key, String formType, String fieldId, String kind, String part, String where, String type,
                String en, String bn, int max) {
    }

    private TranslationTexts() {
    }

    /** The texts of one form, in the form's order of sections and questions. */
    static List<Text> of(String formType, JsonNode form) {
        return of(formType, form, Set.of());
    }

    /** The texts of one form, leaving out the sections in {@code hiddenSections}. */
    static List<Text> of(String formType, JsonNode form, Collection<String> hiddenSections) {
        List<JsonNode> layout = visibleLayout(form, hiddenSections);
        List<JsonNode> sections = layout.stream().filter(TranslationTexts::isSection).toList();
        List<JsonNode> sorted = new ArrayList<>(layout);
        sorted.sort(Comparator.<JsonNode>comparingInt(e -> sectionIndex(sections, e)).thenComparingDouble(e -> e.path("orderId").asDouble(0)));
        List<Text> out = new ArrayList<>();
        for (JsonNode e : sorted) {
            String id = e.get("id").asString();
            boolean section = isSection(e);
            String sectionName = section ? text(e.get(TITLE)) : sectionTitle(sections, e);
            String question = text(e.get(TITLE)).isEmpty() ? id : text(e.get(TITLE));
            String place = sectionName + WHERE_SEPARATOR + question;
            addEntryTexts(out, formType, e, section, sectionName, place);
            addInstructionTexts(out, formType, e, place);
            addOptionTexts(out, formType, e, place);
        }
        return out;
    }

    /** The form's entries with an id, leaving out those in {@code hiddenSections}. */
    private static List<JsonNode> visibleLayout(JsonNode form, Collection<String> hiddenSections) {
        List<JsonNode> layout = new ArrayList<>();
        JsonNode raw = Objects.isNull(form) ? null : form.get(FORM_LAYOUT);
        if (Objects.nonNull(raw) && raw.isArray()) {
            raw.forEach(e -> {
                if (e.isObject() && e.hasNonNull("id") && !inSection(e, hiddenSections)) {
                    layout.add(e);
                }
            });
        }
        return layout;
    }

    /** The texts held directly on the entry: title, hint, error message, information and summary label. */
    private static void addEntryTexts(List<Text> out, String formType, JsonNode e, boolean section, String sectionName,
                                      String place) {
        String id = e.get("id").asString();
        boolean displayText = DISPLAY_TEXT_TYPES.contains(text(e.get(VIEW_TYPE)));
        for (Map.Entry<String, String[]> kind : KEYS.entrySet()) {
            String en = text(e.get(kind.getValue()[0]));
            if (en.isEmpty()) {
                continue;
            }
            int max = displayText || INFO.equals(kind.getKey()) ? FormEditPolicy.MAX_DISPLAY_TEXT : FormEditPolicy.MAX_LABEL;
            out.add(new Text(key(formType, id, kind.getKey(), null), formType, id, kind.getKey(), null,
                    section ? sectionName : place,
                    section ? "Section" : TYPE_LABELS.get(kind.getKey()), en, text(e.get(kind.getValue()[1])), max));
        }
    }

    /** One text for each line of the entry's instructions. */
    private static void addInstructionTexts(List<Text> out, String formType, JsonNode e, String place) {
        JsonNode lines = e.get(INSTRUCTIONS);
        if (Objects.isNull(lines) || !lines.isArray()) {
            return;
        }
        String id = e.get("id").asString();
        JsonNode bnLines = e.get(INSTRUCTIONS_BN);
        boolean hasBn = Objects.nonNull(bnLines) && bnLines.isArray();
        for (int i = 0; i < lines.size(); i++) {
            String en = text(lines.get(i));
            if (!en.isEmpty()) {
                String bn = hasBn ? text(bnLines.get(i)) : "";
                out.add(new Text(key(formType, id, INSTRUCTION, String.valueOf(i)), formType, id, INSTRUCTION,
                        String.valueOf(i), place + " › line " + (i + 1),
                        TYPE_LABELS.get(INSTRUCTION), en, bn, FormEditPolicy.MAX_DISPLAY_TEXT));
            }
        }
    }

    /** One text for each option of the entry. */
    private static void addOptionTexts(List<Text> out, String formType, JsonNode e, String place) {
        JsonNode options = e.get(OPTIONS);
        if (Objects.isNull(options) || !options.isArray()) {
            return;
        }
        String id = e.get("id").asString();
        for (JsonNode option : options) {
            String en = text(option.get("name"));
            if (option.isObject() && !en.isEmpty()) {
                String optionId = optionId(option);
                out.add(new Text(key(formType, id, OPTION, optionId), formType, id, OPTION, optionId,
                        place + WHERE_SEPARATOR + en, TYPE_LABELS.get(OPTION), en,
                        text(option.get("cultureValue")), FormEditPolicy.MAX_LABEL));
            }
        }
    }

    private static boolean isSection(JsonNode e) {
        return SECTION.equals(text(e.get(VIEW_TYPE)));
    }

    /** Where a question asked on every visit is, in a workflow with visit tabs. */
    static final String EVERY_VISIT = "Every visit";

    /**
     * The visit tabs of each entry of a form, by entry id (PRD UC-05: "Where (visit › section)"): a question marked
     * {@code "visit"} is in the tabs of its mark (names joined, in tab order), an unmarked one or one in every tab in
     * {@link #EVERY_VISIT}, and a section in the place all its questions share, else {@link #EVERY_VISIT}. Empty for a
     * workflow without visit tabs or a form without any mark, so its texts keep their place without a visit.
     */
    static Map<String, String> visitLabels(JsonNode form, Map<String, String> visitTabs) {
        Map<String, String> out = new HashMap<>();
        if (Objects.isNull(form) || Objects.isNull(visitTabs) || visitTabs.isEmpty()) {
            return out;
        }
        List<JsonNode> layout = new ArrayList<>();
        form.path(FORM_LAYOUT).forEach(e -> {
            if (e.isObject() && e.hasNonNull("id")) {
                layout.add(e);
            }
        });
        if (layout.stream().noneMatch(e -> WorkflowCatalog.visitsOf(e.get(VISIT)).stream()
                .anyMatch(visitTabs::containsKey))) {
            return out;
        }
        Map<String, Set<String>> bySection = new HashMap<>();
        for (JsonNode e : layout) {
            if (isSection(e)) {
                continue;
            }
            String label = visitLabel(WorkflowCatalog.visitsOf(e.get(VISIT)), visitTabs);
            out.put(e.get("id").asString(), label);
            bySection.computeIfAbsent(e.path(FAMILY).asString(), k -> new LinkedHashSet<>()).add(label);
        }
        for (JsonNode e : layout) {
            if (isSection(e)) {
                Set<String> labels = bySection.getOrDefault(e.get("id").asString(), Set.of());
                out.put(e.get("id").asString(), labels.size() == 1 ? labels.iterator().next() : EVERY_VISIT);
            }
        }
        return out;
    }

    /** The names of the tabs a mark puts a question in, in tab order; {@link #EVERY_VISIT} when unmarked or in all. */
    private static String visitLabel(List<String> marks, Map<String, String> visitTabs) {
        List<String> names = visitTabs.entrySet().stream().filter(t -> marks.contains(t.getKey()))
                .map(Map.Entry::getValue).toList();
        return names.isEmpty() || names.size() == visitTabs.size() ? EVERY_VISIT : String.join(", ", names);
    }

    /** The text with its visit tab in front of its place, when {@code labels} (from {@link #visitLabels}) has one. */
    static Text withVisit(Text t, Map<String, String> labels) {
        String label = labels.get(t.fieldId());
        return Objects.isNull(label) ? t : new Text(t.key(), t.formType(), t.fieldId(), t.kind(), t.part(),
                label + WHERE_SEPARATOR + t.where(), t.type(), t.en(), t.bn(), t.max());
    }

    /** The form with one Bangla text set (blank removes it, so the app shows the English). Changes {@code form} in place. */
    static void setTranslation(JsonNode form, Text text, String translated) {
        String value = Objects.isNull(translated) ? "" : translated.trim();
        for (JsonNode e : form.path(FORM_LAYOUT)) {
            if (e.isObject() && text.fieldId().equals(e.path("id").asString())) {
                setOn((ObjectNode) e, text, value);
            }
        }
    }

    /** Sets one Bangla text on the form entry it belongs to. */
    private static void setOn(ObjectNode entry, Text text, String value) {
        if (KEYS.containsKey(text.kind())) {
            put(entry, KEYS.get(text.kind())[1], value);
        } else if (INSTRUCTION.equals(text.kind())) {
            setInstructionLine(entry, Integer.parseInt(text.part()), value);
        } else if (OPTION.equals(text.kind())) {
            for (JsonNode option : entry.path(OPTIONS)) {
                if (option.isObject() && text.part().equals(optionId(option))) {
                    put((ObjectNode) option, "cultureValue", value);
                }
            }
        }
    }

    private static void setInstructionLine(ObjectNode entry, int line, String value) {
        ArrayNode bn = entry.get(INSTRUCTIONS_BN) instanceof ArrayNode existing ? existing : entry.putArray(INSTRUCTIONS_BN);
        while (bn.size() <= line) {
            bn.add("");
        }
        bn.set(line, bn.stringNode(value));
    }

    /** The {placeholders} of the English that the Bangla leaves out (PRD 11.3 V5). */
    static Set<String> droppedPlaceholders(String english, String translated) {
        Set<String> wanted = placeholders(english);
        wanted.removeAll(placeholders(translated));
        return wanted;
    }

    private static Set<String> placeholders(String text) {
        Set<String> out = new LinkedHashSet<>();
        Matcher m = PLACEHOLDER.matcher(Objects.isNull(text) ? "" : text);
        while (m.find()) {
            out.add(m.group());
        }
        return out;
    }

    static String key(String formType, String fieldId, String kind, String part) {
        return formType + "|" + fieldId + "|" + kind + (Objects.isNull(part) ? "" : "|" + part);
    }

    private static void put(ObjectNode target, String key, String value) {
        if (value.isEmpty()) {
            target.remove(key);
        } else {
            target.put(key, value);
        }
    }

    private static String optionId(JsonNode option) {
        for (String k : List.of("id", "value", "name")) {
            if (option.hasNonNull(k) && !option.get(k).asString().isEmpty()) {
                return option.get(k).asString();
            }
        }
        return "";
    }

    /** True for a section in {@code sections} and for every entry in one. */
    static boolean inSection(JsonNode e, Collection<String> sections) {
        String family = isSection(e) ? e.path("id").asString() : e.path(FAMILY).asString();
        return sections.contains(family);
    }

    private static int sectionIndex(List<JsonNode> sections, JsonNode e) {
        String family = isSection(e) ? e.path("id").asString() : e.path(FAMILY).asString();
        for (int i = 0; i < sections.size(); i++) {
            if (sections.get(i).path("id").asString().equals(family)) {
                return i;
            }
        }
        return sections.size();
    }

    private static String sectionTitle(List<JsonNode> sections, JsonNode e) {
        String family = e.path(FAMILY).asString();
        return sections.stream().filter(s -> s.path("id").asString().equals(family)).map(s -> text(s.get(TITLE)))
                .filter(t -> !t.isEmpty()).findFirst().orElse(family);
    }

    private static String text(JsonNode value) {
        return Objects.isNull(value) || !value.isString() ? "" : value.asString().trim();
    }
}
