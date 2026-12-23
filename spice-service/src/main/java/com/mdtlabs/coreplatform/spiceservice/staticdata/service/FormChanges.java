package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import tools.jackson.databind.JsonNode;

/**
 * UHIS-3819 (WB1-B1): the change list of a version, as the History and the publish confirmation show it. Each
 * renamed question is listed ({@code anc: "Weight" → "Body weight"}); translations are counted
 * ({@code anc: 12 Bangla translations changed}); anything else is counted as other changes.
 * <p>
 * Bangla texts are the keys ending in {@code Culture} ({@code titleCulture}, {@code hintCulture}, ...),
 * {@code cultureErrorMessage}, and an option's {@code cultureValue}. The builder's {@code time} stamp is ignored.
 */
public final class FormChanges {

    private static final String FORM_LAYOUT = "formLayout";
    private static final String TIME = "time";
    private static final String TITLE = "title";
    private static final String OPTIONS = "optionsList";

    private FormChanges() {
    }

    /** What changed in form {@code formType} from {@code before} to {@code after}. */
    public static List<String> describe(String formType, JsonNode before, JsonNode after) {
        List<String> labels = new ArrayList<>();
        int[] translated = {0};
        int[] other = {0};

        for (String key : union(before, after)) {
            if (!FORM_LAYOUT.equals(key) && !TIME.equals(key) && !JsonValues.same(before.get(key), after.get(key))) {
                other[0]++;
            }
        }
        Map<String, JsonNode> was = byId(before);
        Map<String, JsonNode> now = byId(after);
        for (String id : union(was.keySet(), now.keySet())) {
            JsonNode entryBefore = was.get(id);
            JsonNode entryAfter = now.get(id);
            if (Objects.isNull(entryBefore) || Objects.isNull(entryAfter)) {
                other[0]++;
            } else {
                compareEntry(formType, entryBefore, entryAfter, labels, translated, other);
            }
        }
        List<String> out = new ArrayList<>(labels);
        if (translated[0] > 0) {
            out.add(formType + ": " + translated[0] + " translation" + (translated[0] == 1 ? "" : "s") + " changed");
        }
        if (other[0] > 0) {
            out.add(formType + ": " + other[0] + " other change" + (other[0] == 1 ? "" : "s"));
        }
        return out;
    }

    /** One question or section present before and after: a renamed title is listed, the rest counted. */
    private static void compareEntry(String formType, JsonNode before, JsonNode after, List<String> labels,
                                     int[] translated, int[] other) {
        for (String key : union(before, after)) {
            JsonNode x = before.get(key);
            JsonNode y = after.get(key);
            if (JsonValues.same(x, y)) {
                continue;
            }
            if (TITLE.equals(key)) {
                labels.add(formType + ": \"" + text(x) + "\" → \"" + text(y) + "\"");
            } else if (isTranslationKey(key)) {
                translated[0]++;
            } else if (OPTIONS.equals(key)) {
                compareOptions(x, y, translated, other);
            } else {
                other[0]++;
            }
        }
    }

    static boolean isTranslationKey(String key) {
        return key.endsWith("Culture") || "cultureErrorMessage".equals(key) || "cultureValue".equals(key);
    }

    /** Options are compared one by one: only their Bangla text counts as a translation. */
    private static void compareOptions(JsonNode before, JsonNode after, int[] translated, int[] other) {
        if (Objects.isNull(before) || Objects.isNull(after) || !before.isArray() || !after.isArray()
                || before.size() != after.size()) {
            other[0]++;
            return;
        }
        for (int i = 0; i < before.size(); i++) {
            compareOption(before.get(i), after.get(i), translated, other);
        }
    }

    private static void compareOption(JsonNode was, JsonNode now, int[] translated, int[] other) {
        if (!was.isObject() || !now.isObject()) {
            if (!JsonValues.same(was, now)) {
                other[0]++;
            }
            return;
        }
        for (String key : union(was, now)) {
            if (JsonValues.same(was.get(key), now.get(key))) {
                continue;
            }
            if (isTranslationKey(key)) {
                translated[0]++;
            } else {
                other[0]++;
            }
        }
    }

    private static Map<String, JsonNode> byId(JsonNode form) {
        Map<String, JsonNode> out = new LinkedHashMap<>();
        JsonNode layout = Objects.isNull(form) ? null : form.get(FORM_LAYOUT);
        if (Objects.nonNull(layout) && layout.isArray()) {
            for (JsonNode entry : layout) {
                out.put(entry.path("id").asString(), entry);
            }
        }
        return out;
    }

    private static Set<String> union(JsonNode first, JsonNode second) {
        Set<String> keys = new LinkedHashSet<>();
        for (JsonNode node : new JsonNode[] {first, second}) {
            if (Objects.nonNull(node) && node.isObject()) {
                node.propertyNames().forEach(keys::add);
            }
        }
        return keys;
    }

    private static Set<String> union(Set<String> first, Set<String> second) {
        Set<String> keys = new LinkedHashSet<>(first);
        keys.addAll(second);
        return keys;
    }

    private static String text(JsonNode node) {
        return Objects.isNull(node) || node.isNull() ? "" : node.asString();
    }
}
