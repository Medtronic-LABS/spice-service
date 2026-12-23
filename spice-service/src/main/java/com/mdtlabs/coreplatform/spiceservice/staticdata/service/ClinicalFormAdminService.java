package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ClinicalFormDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ClinicalFormEditDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormAuditRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormMetaRepository;

/**
 * UHIS-3402: admin read and save of a clinical form (a {@code form_meta} row). Edits go straight to
 * {@code form_meta}, the table the handset's form data is built from, so there is one copy to keep right.
 * <p>
 * A save may change what is inside a field (label, Bangla text, visibility, order, conditions, ...) but not which
 * fields exist: the set of field ids must stay the same, because answers, reports and the app refer to them.
 * Access, audit and write order follow {@link MenuAdminService}: SUPER_ADMIN or a super user only; the Hibernate
 * listener audits the save; save then {@link ConfigVersionService#bump()}; a save that changes nothing does neither.
 */
@Service
public class ClinicalFormAdminService {

    private static final int BAD_REQUEST = 23200;
    private static final String FORM_LAYOUT = "formLayout";
    private static final String TIME = "time";
    private static final String CONTEXT_RULE = "contextRule";
    private static final String CONTEXT_GESTATIONAL_WEEKS = "gestationalWeeks";
    private static final String CONTEXT_AGE_MONTHS = "ageMonths";
    private static final int MAX_WEEKS = 45;
    private static final int MAX_AGE_MONTHS = 216;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final FormMetaRepository formMetaRepository;
    private final ConfigVersionService configVersionService;
    private final FormAuditRepository formAuditRepository;
    private final ClinicalWorkflowManifestRepository manifestRepository;
    private final WorkflowBuilderFeature workflowBuilder;
    private final WorkflowCatalog catalog;

    public ClinicalFormAdminService(FormMetaRepository formMetaRepository, ConfigVersionService configVersionService,
                                    FormAuditRepository formAuditRepository,
                                    ClinicalWorkflowManifestRepository manifestRepository,
                                    WorkflowBuilderFeature workflowBuilder, WorkflowCatalog catalog) {
        this.workflowBuilder = workflowBuilder;
        this.catalog = catalog;
        this.formMetaRepository = formMetaRepository;
        this.configVersionService = configVersionService;
        this.formAuditRepository = formAuditRepository;
        this.manifestRepository = manifestRepository;
    }

    /**
     * The Workflows screen's rows: each workflow with its name, its forms in the order they are offered and what health
     * workers see for it. The same list in both modes (builder on or off), so a country changes it in one place.
     */
    public List<WorkflowCatalog.Entry> workflows() {
        return catalog.entries();
    }

    /**
     * All live forms, without their JSON, ordered by workflow then form type. Each carries the roles that get its
     * workflow's tile, and when an admin last saved it (null until one has: a migration is not an edit).
     */
    public List<ClinicalFormDTO> list() {
        MenuAdminService.requireAdmin();
        Map<Long, String> lastEdits = lastEdits();
        Map<Long, List<String>> rolesByWorkflow = tileRolesByWorkflow();
        return formMetaRepository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .map(form -> {
                    ClinicalFormDTO dto = toDto(form, false);
                    dto.setLastEditedAt(lastEdits.get(form.getId()));
                    Long workflowId = Objects.nonNull(form.getClinicalWorkflow()) ? form.getClinicalWorkflow().getId() : null;
                    dto.setTileRoles(rolesByWorkflow.getOrDefault(workflowId, List.of()));
                    return dto;
                })
                .sorted(Comparator.comparing(ClinicalFormDTO::getWorkflowName, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(ClinicalFormDTO::getFormType, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private Map<Long, String> lastEdits() {
        Map<Long, String> out = new HashMap<>();
        for (Object[] row : formAuditRepository.lastEdits()) {
            if (Objects.nonNull(row[0]) && Objects.nonNull(row[1])) {
                out.put(((Number) row[0]).longValue(), toIso(row[1]));
            }
        }
        return out;
    }

    private static String toIso(Object time) {
        if (time instanceof java.sql.Timestamp stamp) {
            return stamp.toInstant().toString();
        }
        if (time instanceof java.time.OffsetDateTime offset) {
            return offset.toInstant().toString();
        }
        return time.toString();
    }

    @SuppressWarnings("unchecked")
    private Map<Long, List<String>> tileRolesByWorkflow() {
        Map<Long, List<String>> out = new HashMap<>();
        for (ClinicalWorkflowManifest manifest : manifestRepository.findByIsDeletedFalseAndIsActiveTrue()) {
            Object roles = Objects.isNull(manifest.getManifest()) ? null : manifest.getManifest().get("roles");
            Object tile = roles instanceof Map<?, ?> map ? map.get("tile") : null;
            if (Objects.nonNull(manifest.getClinicalWorkflowId()) && tile instanceof List<?> list) {
                out.put(manifest.getClinicalWorkflowId(), ((List<Object>) list).stream().map(String::valueOf).toList());
            }
        }
        return out;
    }

    public ClinicalFormDTO get(String formType) {
        MenuAdminService.requireAdmin();
        return toDto(find(formType), true);
    }

    public ClinicalFormDTO update(String formType, ClinicalFormEditDTO request) {
        MenuAdminService.requireAdmin();
        if (workflowBuilder.isEnabled()) {
            refuseVersionedForm(formType);
        }
        FormMeta form = find(formType);
        JsonNode next = parse(request.getFormInput(), "The submitted form");
        JsonNode current = parse(form.getFormInput(), "The stored form " + formType);
        Set<String> nextIds = fieldIds(next, "The submitted form");
        Set<String> currentIds = fieldIds(current, "The stored form " + formType);
        if (!nextIds.equals(currentIds)) {
            throw new BadRequestException(BAD_REQUEST, "Fields cannot be added or removed here. Missing: "
                    + minus(currentIds, nextIds) + ". Not in the form: " + minus(nextIds, currentIds));
        }
        if (JsonValues.same(withoutTime(current), withoutTime(next))) {
            return toDto(form, true);
        }
        form.setFormInput(write(next));
        FormMeta saved = formMetaRepository.save(form);
        configVersionService.bump();
        return toDto(saved, true);
    }

    /**
     * UHIS-3820 (WB1-B2): a form of one of the Workflow Builder's workflows is changed only through its draft, so the
     * edit policy, versions and history always apply. This single-step save stays for the portal's other forms, and
     * for every form while {@code config.version.enabled} is off.
     */
    /**
     * While the builder is on, no form is saved straight to form_meta: a form of a shown workflow goes through its
     * builder draft, and any other form (for example one of a workflow switched off in workflow_catalog, such as the
     * registrations) cannot be edited at all, so no change reaches phones without a version.
     */
    private void refuseVersionedForm(String formType) {
        WorkflowCatalog.Entry entry = catalog.byFormType(formType);
        if (Objects.isNull(entry)) {
            throw new DataConflictException(BAD_REQUEST, "Form " + formType + " cannot be edited while the Workflow Builder"
                    + " is on: it is not part of any workflow shown in the builder.");
        }
        throw new DataConflictException(BAD_REQUEST, "Form " + formType + " belongs to the workflow " + entry.name()
                + ", which is versioned. Save it through the Workflow Builder draft (PUT /workflow-builder/workflows/"
                + entry.key() + "/forms/" + formType + "/draft) and publish it.");
    }

    private FormMeta find(String formType) {
        List<FormMeta> rows = formMetaRepository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .filter(form -> Objects.equals(formType, form.getFormType()))
                .toList();
        if (rows.isEmpty()) {
            throw new DataNotFoundException(BAD_REQUEST, "No form of type " + formType);
        }
        if (rows.size() > 1) {
            throw new BadRequestException(BAD_REQUEST, "More than one form of type " + formType + "; fix the data first");
        }
        return rows.get(0);
    }

    static JsonNode parse(String json, String what) {
        if (Objects.isNull(json) || json.isBlank()) {
            throw new BadRequestException(BAD_REQUEST, what + " is empty");
        }
        try {
            return MAPPER.readTree(json);
        } catch (JacksonException _) {
            throw new BadRequestException(BAD_REQUEST, what + " is not valid JSON");
        }
    }

    static String write(JsonNode node) {
        try {
            return MAPPER.writeValueAsString(node);
        } catch (JacksonException _) {
            throw new BadRequestException(BAD_REQUEST, "The form could not be written");
        }
    }

    /** Ids of every entry of {@code formLayout}; each needs an id and a viewType and ids must be unique. */
    static Set<String> fieldIds(JsonNode form, String what) {
        JsonNode layout = form.get(FORM_LAYOUT);
        if (Objects.isNull(layout) || !layout.isArray()) {
            throw new BadRequestException(BAD_REQUEST, what + " has no " + FORM_LAYOUT + " list");
        }
        Set<String> ids = new LinkedHashSet<>();
        for (JsonNode entry : layout) {
            if (!entry.isObject() || !entry.path("id").isString() || entry.path("id").asString().isBlank()
                    || !entry.path("viewType").isString()) {
                throw new BadRequestException(BAD_REQUEST, what + " has an entry without an id and a viewType");
            }
            if (!ids.add(entry.get("id").asString())) {
                throw new BadRequestException(BAD_REQUEST, what + " lists the id " + entry.get("id").asString() + " twice");
            }
            checkContextRule(entry, what);
        }
        return ids;
    }

    /**
     * UHIS-3411: a field's {@code contextRule} must be one the app understands: a known context (gestationalWeeks, ageMonths), numeric bounds in
     * order, and a whenUnknown of show or hide. The app ignores a rule it does not understand, so a bad one would
     * silently do nothing; it is refused here instead.
     */
    private static void checkContextRule(JsonNode entry, String what) {
        JsonNode rule = entry.get(CONTEXT_RULE);
        if (Objects.isNull(rule)) {
            return;
        }
        String id = entry.get("id").asString();
        String context = rule.isObject() ? rule.path("context").asString(null) : null;
        if (!CONTEXT_GESTATIONAL_WEEKS.equals(context) && !CONTEXT_AGE_MONTHS.equals(context)) {
            throw new BadRequestException(BAD_REQUEST, what + ": the contextRule of " + id + " must have context "
                    + CONTEXT_GESTATIONAL_WEEKS + " or " + CONTEXT_AGE_MONTHS);
        }
        int max = CONTEXT_AGE_MONTHS.equals(context) ? MAX_AGE_MONTHS : MAX_WEEKS;
        String unit = CONTEXT_AGE_MONTHS.equals(context) ? "months" : "weeks";
        checkBounds(rule, id, what, max, unit);
        JsonNode unknown = rule.get("whenUnknown");
        if (Objects.nonNull(unknown) && !unknown.isNull() && !"show".equals(unknown.asString()) && !"hide".equals(unknown.asString())) {
            throw new BadRequestException(BAD_REQUEST, what + ": whenUnknown of " + id + " must be show or hide");
        }
    }

    /** A contextRule's bounds: each a number from 0 to {@code max}, the lower ones not above the upper ones. */
    private static void checkBounds(JsonNode rule, String id, String what, int max, String unit) {
        Double lower = null;
        Double upper = null;
        for (String key : List.of("greaterThan", "greaterThanOrEqual", "lessThan", "lessThanOrEqual")) {
            Double value = boundValue(rule.get(key), key, id, what, max, unit);
            if (Objects.isNull(value)) {
                continue;
            }
            if (key.startsWith("greater")) {
                lower = Objects.isNull(lower) ? value : Math.max(lower, value);
            } else {
                upper = Objects.isNull(upper) ? value : Math.min(upper, value);
            }
        }
        if (Objects.nonNull(lower) && Objects.nonNull(upper) && lower > upper) {
            throw new BadRequestException(BAD_REQUEST, what + ": the lower bound of " + id + " is above its upper bound");
        }
    }

    /** One bound of a contextRule: null when left out, else a number from 0 to {@code max}. */
    private static Double boundValue(JsonNode bound, String key, String id, String what, int max, String unit) {
        if (Objects.isNull(bound) || bound.isNull()) {
            return null;
        }
        if (!bound.isNumber() || bound.asDouble() < 0 || bound.asDouble() > max) {
            throw new BadRequestException(BAD_REQUEST, what + ": " + key + " of " + id + " must be a number of " + unit + " from 0 to " + max);
        }
        return bound.asDouble();
    }

    /** The builder stamps a new {@code time} on every save; that alone is not a change. */
    static JsonNode withoutTime(JsonNode form) {
        ObjectNode copy = (ObjectNode) form.deepCopy();
        copy.remove(TIME);
        return copy;
    }

    private static Set<String> minus(Set<String> left, Set<String> right) {
        Set<String> out = new LinkedHashSet<>(left);
        out.removeAll(right);
        return out;
    }

    private static ClinicalFormDTO toDto(FormMeta form, boolean withInput) {
        ClinicalFormDTO dto = new ClinicalFormDTO();
        dto.setId(form.getId());
        dto.setFormType(form.getFormType());
        dto.setWorkflowName(Objects.nonNull(form.getClinicalWorkflow()) ? form.getClinicalWorkflow().getWorkflowName() : null);
        dto.setWorkflowActive(Objects.nonNull(form.getClinicalWorkflow()) ? form.getClinicalWorkflow().isActive() : null);
        dto.setFieldCount(countFields(form.getFormInput()));
        if (withInput) {
            dto.setFormInput(form.getFormInput());
        }
        return dto;
    }

    private static Integer countFields(String formInput) {
        try {
            JsonNode layout = MAPPER.readTree(formInput).get(FORM_LAYOUT);
            if (Objects.isNull(layout) || !layout.isArray()) {
                return 0;
            }
            int count = 0;
            for (JsonNode entry : layout) {
                if (!"CardView".equals(entry.path("viewType").asString())) {
                    count++;
                }
            }
            return count;
        } catch (Exception _) {
            return null;
        }
    }
}
