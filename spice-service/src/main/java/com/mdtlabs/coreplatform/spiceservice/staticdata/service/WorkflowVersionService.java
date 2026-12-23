package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.PolicyViolationException;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PolicyProblem;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowDetailsDraftRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowDraftDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowFormDraftRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowVersionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.WorkflowVersion;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowConditionsRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormDefinitionRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormMetaRepository;


/**
 * UHIS-3819 (WB1-B1, PRD use case 6): draft → publish → versions → history → rollback, for a whole workflow.
 * <p>
 * A workflow in the builder ({@link WorkflowCatalog}) is made of one or more clinical forms. Each form's versions are
 * {@code form_definition} rows; each version of the whole workflow is one more {@code form_definition} row, form type
 * {@code workflow:<key>} ({@link WorkflowVersionStore}), naming the version of each of its forms. No table of its own.
 * <ul>
 *   <li><b>Draft.</b> Saving a form creates or replaces that form's draft; the workflow has a draft while any of its
 *       forms has one, and it will be published as version N+1. Phones read {@code form_meta}, which only publishing
 *       writes, so phones never see a draft. A save based on an older live version, or on a draft that someone else
 *       has saved since, is refused (409) saying who changed it and when.</li>
 *   <li><b>Publish.</b> All of the workflow's drafts go live together in one transaction (never half published), a new
 *       workflow version is recorded with the change list, publisher and time, then the config version is bumped so
 *       phones re-pull on their next sync.</li>
 *   <li><b>History.</b> Workflow versions, newest first, with the change list and who published them when.</li>
 *   <li><b>Rollback.</b> An older version's forms are copied into a new draft; the admin then publishes it. Published
 *       versions are never changed.</li>
 *   <li><b>Version 1</b> of each form and workflow is taken from what is live ({@code form_meta}, Bangla included) the
 *       first time the workflow is opened. If {@code form_meta} is later changed outside the builder (a migration, or
 *       the older single-step save), that is recorded as a new version, so the live version always equals what phones
 *       get.</li>
 * </ul>
 * Every save and every publish is checked with the configured edit policy ({@link FormEditPolicy}, UHIS-3820): a
 * change outside it is refused with 422 {@code policy_violation} and not saved; content errors are kept in the draft
 * and returned as {@code problems}, and block publishing with 422 {@code publish_blocked}.
 * <p>
 * <b>Display name</b> (UHIS-3821): the tile name health workers see, English and Bangla, at most 40 characters each.
 * It is versioned with the workflow (the details of its {@code workflow:<key>} row): saved into a DRAFT row, published with the
 * next version, restored with an older one. Publishing writes it into the workflow manifest phones read
 * ({@code tile.labels}, or {@code tile.subModules.<sub-module>.labels} for the RMNCH tile). The English name may not
 * be empty (Selva on UHIS-3821): a blank one is refused on save and blocks publishing. A workflow whose name was never
 * set shows the tile name in its workflow manifest ({@code tile.labels}, seeded by migration with what the app shows),
 * which is what phones show; a blank Bangla name shows the English one.
 * <p>
 * <b>Eligibility</b> (UHIS-3822): the age lines of the workflow's existing criteria ({@code Age ≥ 14 years}, {@code Age ≤
 * 55 years}), operator and value only ({@link WorkflowEligibility}). Saved into the same DRAFT row; publishing writes the
 * new range into {@code clinical_workflow.conditions}, which phones read, after checking it was not changed elsewhere
 * since the draft was saved. Each published version keeps its lines, so restoring an older one brings them back.
 * <p>
 * Access is by permission key ({@link WorkflowPermissionService}, UHIS-3824): reading needs {@code workflow.view};
 * saving needs {@code workflow.edit}, or {@code workflow.translate} when only Bangla texts change; restoring needs
 * {@code workflow.edit}; publishing and discarding need {@code workflow.publish}.
 */
@Service
public class WorkflowVersionService {

    private static final int BAD_REQUEST = 23200;
    static final String FIRST_VERSION = "First version: the workflow as used in UHIS when versioning started";
    static final String OUTSIDE_BUILDER = "Changed outside the Workflow Builder (for example by a migration): ";
    static final String DISPLAY_NAME = "displayName";
    static final String EN = BuilderLanguages.ENGLISH;
    static final int MAX_DISPLAY_NAME = 40;
    static final String TOO_LONG = "Use 40 characters or fewer.";
    static final String NAME_MISSING = "Add a display name.";
    private static final String LABELS = "labels";
    private static final String LIVE_FORM = "The live form ";
    private static final String DRAFT_OF = "The draft of ";
    private static final String SLUG = "slug";
    static final String ELIGIBILITY = "eligibility";
    private static final String ELIGIBILITY_BASE = "eligibilityBase";
    private static final ObjectMapper JSON = new ObjectMapper();
    /** How much larger than twice its live size a submitted form may be (characters). */
    static final int MAX_FORM_GROWTH = 256 * 1024;
    private static final String TILE = "tile";
    private static final String SUB_MODULES = "subModules";
    /** UHIS-3823: text key → the English a translator confirmed the unchanged Bangla still fits ("Mark reviewed"). */
    static final String REVIEWED = "translationReviewed";

    private final FormMetaRepository formMetaRepository;
    private final FormDefinitionRepository definitionRepository;
    private final WorkflowVersionStore versionStore;
    private final ConfigVersionService configVersionService;
    private final TransactionTemplate transaction;
    private final String editPolicy;
    private final WorkflowPermissionService permissions;
    private final ClinicalWorkflowManifestRepository manifestRepository;
    private final ClinicalWorkflowConditionsRepository conditionsRepository;
    private final WorkflowCatalog catalog;
    private final BuilderLanguages languages;

    public WorkflowVersionService(FormMetaRepository formMetaRepository, FormDefinitionRepository definitionRepository,
                                  WorkflowVersionStore versionStore, ConfigVersionService configVersionService,
                                  PlatformTransactionManager transactionManager, WorkflowPermissionService permissions,
                                  ClinicalWorkflowManifestRepository manifestRepository,
                                  ClinicalWorkflowConditionsRepository conditionsRepository,
                                  @Value("${workflow-builder.edit-policy:v1}") String editPolicy, WorkflowCatalog catalog,
                                  BuilderLanguages languages) {
        this.catalog = catalog;
        this.languages = languages;
        this.permissions = permissions;
        this.manifestRepository = manifestRepository;
        this.conditionsRepository = conditionsRepository;
        if (!FormEditPolicy.isKnown(editPolicy)) {
            throw new IllegalStateException("Unknown workflow-builder.edit-policy " + editPolicy + "; known: " + FormEditPolicy.V1);
        }
        this.editPolicy = editPolicy;
        this.formMetaRepository = formMetaRepository;
        this.definitionRepository = definitionRepository;
        this.versionStore = versionStore;
        this.configVersionService = configVersionService;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    /** One form of a workflow: its {@code form_meta} row and its versions, newest first. */
    record Part(String formType, FormMeta form, List<FormDefinition> rows) {
        FormDefinition live() {
            return rows.stream().filter(r -> FormDefinition.STATUS_PUBLISHED.equals(r.getStatus())).findFirst()
                    .orElseThrow(() -> new BadRequestException(BAD_REQUEST, "Form " + formType + " has no published version; fix the data first"));
        }

        FormDefinition draft() {
            return rows.stream().filter(r -> FormDefinition.STATUS_DRAFT.equals(r.getStatus())).findFirst().orElse(null);
        }
    }

    /** A workflow's forms and its versions (newest first), with the live version in step with {@code form_meta}. */
    record State(WorkflowCatalog.Entry entry, List<Part> parts, List<WorkflowVersion> versions, WorkflowVersion detailDraft,
                 List<Map<String, Object>> conditions, Map<String, String> manifestName) {

        State withConditions(List<Map<String, Object>> stored) {
            return new State(entry, parts, versions, detailDraft, stored, manifestName);
        }

        /** With the tile name the workflow manifest gives phones today ({@code tile.labels}). */
        State withManifestName(Map<String, String> name) {
            return new State(entry, parts, versions, detailDraft, conditions, name);
        }

        /**
         * A version's display name: the stored one, or, when that version never had one (both languages blank), the
         * tile name in the workflow manifest, which is what phones show. Nothing here is fixed in code: the manifest
         * labels are data (seeded by migration, then written by every publish).
         */
        Map<String, String> nameOf(WorkflowVersion version) {
            // the languages are the keys of manifestName (English and the server's second language)
            Map<String, String> stored = displayNameOf(version, manifestName.keySet());
            if (!entry.hasTile() || stored.values().stream().anyMatch(v -> !isBlank(v))) {
                return stored;
            }
            return new LinkedHashMap<>(manifestName);
        }

        /** UHIS-3822: the workflow's age criteria as they are live (null lines = nothing editable in V1). */
        Eligibility eligibility() {
            WorkflowEligibility.Scope scope = WorkflowEligibility.scopeOf(entry);
            List<Integer> rows = WorkflowEligibility.rowsOf(conditions, scope);
            if (rows.isEmpty()) {
                return new Eligibility(scope, rows, null, null, null);
            }
            WorkflowEligibility.Range range = WorkflowEligibility.rangeOf(conditions, rows);
            Map<String, Object> published = versions.isEmpty() ? null : linesIn(live());
            return new Eligibility(scope, rows, range, WorkflowEligibility.genderOf(conditions, rows),
                    WorkflowEligibility.linesOf(range, published).orElse(null));
        }

        /** The age lines saved into the draft, or null when the draft does not change them. */
        Map<String, Object> pendingLines() {
            return linesIn(detailDraft);
        }

        Map<String, Object> workingLines() {
            Map<String, Object> pending = pendingLines();
            return Objects.nonNull(pending) ? pending : eligibility().live();
        }

        /** UHIS-3823: the texts marked reviewed as they are live. */
        Map<String, String> liveReviewed() {
            return reviewedIn(live());
        }

        /** UHIS-3823: the texts marked reviewed in the draft, else the live ones. */
        Map<String, String> workingReviewed() {
            return Objects.isNull(detailDraft) ? liveReviewed() : reviewedIn(detailDraft);
        }

        /** The live display name; the manifest's tile name when none was ever set. */
        Map<String, String> liveName() {
            return nameOf(live());
        }

        /** The draft's display name when there is a draft of the details, else the live one. */
        Map<String, String> workingName() {
            return Objects.isNull(detailDraft) ? liveName() : nameOf(detailDraft);
        }

        /** True while any form or the details have unpublished changes. */
        boolean hasDraft() {
            return !drafts().isEmpty() || Objects.nonNull(detailDraft);
        }

        WorkflowVersion live() {
            return versions.stream().filter(v -> WorkflowVersion.STATUS_PUBLISHED.equals(v.getStatus())).findFirst()
                    .orElseThrow(() -> new BadRequestException(BAD_REQUEST, entry.name() + " has no published version; fix the data first"));
        }

        Part part(String formType) {
            return parts.stream().filter(p -> p.formType().equals(formType)).findFirst().orElse(null);
        }

        List<Part> drafts() {
            return parts.stream().filter(p -> Objects.nonNull(p.draft())).toList();
        }
    }

    /** UHIS-3822: a workflow's stored rows (positions), their shared range in months, gender and live age lines. */
    record Eligibility(WorkflowEligibility.Scope scope, List<Integer> rows, WorkflowEligibility.Range range, String gender,
                       Map<String, Object> live) {

        boolean editable() {
            return Objects.nonNull(live);
        }
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> linesIn(WorkflowVersion version) {
        Object stored = Objects.isNull(version) || Objects.isNull(version.getDetails()) ? null : version.getDetails().get(ELIGIBILITY);
        return stored instanceof Map<?, ?> map ? new LinkedHashMap<>((Map<String, Object>) map) : null;
    }

    /** UHIS-3823: a version's reviewed texts (key → English reviewed); empty when none. */
    static Map<String, String> reviewedIn(WorkflowVersion version) {
        Object stored = Objects.isNull(version) || Objects.isNull(version.getDetails()) ? null : version.getDetails().get(REVIEWED);
        Map<String, String> out = new LinkedHashMap<>();
        if (stored instanceof Map<?, ?> map) {
            map.forEach((k, v) -> {
                if (Objects.nonNull(k) && Objects.nonNull(v)) {
                    out.put(String.valueOf(k), String.valueOf(v));
                }
            });
        }
        return out;
    }

    /**
     * UHIS-3828 (WB1-B10): the PRD's 10 workflows in the PRD order, then Child health visit and Communicable diseases, each with its live version, whether it has unpublished
     * changes, and its last change (the latest draft save, or else the live version's publish) and who made it.
     * Workflows are never created, duplicated, retired or deleted here (BR 02).
     */
    public List<WorkflowSummaryDTO> list() {
        permissions.require(WorkflowPermissionService.VIEW);
        List<WorkflowSummaryDTO> out = new ArrayList<>();
        for (WorkflowCatalog.Entry entry : catalog.entries()) {
            State state = load(entry);
            WorkflowVersion live = state.live();
            WorkflowSummaryDTO row = new WorkflowSummaryDTO();
            row.setKey(entry.key());
            row.setName(entry.name());
            row.setVersion(live.getVersion());
            row.setFormTypes(state.parts().stream().map(Part::formType).toList());
            Touch latest = latestDraftSave(state);
            row.setHasDraft(state.hasDraft());
            row.setUpdatedBy(Objects.isNull(latest) ? live.getPublishedBy() : latest.by());
            row.setUpdatedAt(iso(Objects.isNull(latest) ? live.getPublishedAt() : latest.at()));
            out.add(row);
        }
        Set<Long> ids = new LinkedHashSet<>();
        out.stream().map(WorkflowSummaryDTO::getUpdatedBy).filter(Objects::nonNull).forEach(ids::add);
        Map<Long, String> names = names(ids);
        out.stream().filter(r -> Objects.nonNull(r.getUpdatedBy())).forEach(r -> r.setUpdatedByName(nameOf(r.getUpdatedBy(), names)));
        return out;
    }

    /** The builder's languages (from the {@code culture} table), for the translation screens. */
    BuilderLanguages languages() {
        return languages;
    }

    /** The workflow as the builder edits it: each form's working copy, and what the draft changes. */
    public WorkflowDraftDTO draft(String key) {
        permissions.require(WorkflowPermissionService.VIEW);
        return toDraft(load(entry(key)));
    }

    /** Saves one form into the workflow's draft. A form equal to its live version leaves (or removes) no draft. */
    public WorkflowDraftDTO saveFormDraft(String key, String formType, WorkflowFormDraftRequestDTO request) {
        permissions.requireAny(WorkflowPermissionService.EDIT, WorkflowPermissionService.TRANSLATE);
        WorkflowCatalog.Entry entry = entry(key);
        if (!entry.formTypes().contains(formType)) {
            throw new BadRequestException(BAD_REQUEST, formType + " is not a form of " + entry.name());
        }
        State state = load(entry);
        checkBase(state, request.getBaseVersion());
        Part part = state.part(formType);
        if (Objects.isNull(part)) {
            throw new DataNotFoundException(BAD_REQUEST, "No form of type " + formType);
        }
        FormDefinition draft = part.draft();
        if (Objects.nonNull(draft) && changedSince(draft, request)) {
            throw changedBy(draft);
        }
        checkSize(formType, part.live().getFormInput(), request.getFormInput());
        JsonNode live = ClinicalFormAdminService.parse(part.live().getFormInput(), LIVE_FORM + formType);
        JsonNode next = ClinicalFormAdminService.parse(request.getFormInput(), "The submitted form");
        ClinicalFormAdminService.fieldIds(next, "The submitted form");
        FormEditPolicy.Result checked = FormEditPolicy.check(formType, live, next, !entry.isEditable(formType),
                entry.viewOnlySections());
        if (!checked.violations().isEmpty()) {
            throw PolicyViolationException.violation(checked.violations());
        }
        if (!checked.translationOnly()) {
            // a translator may change Bangla texts only; display names and note text need workflow.edit
            permissions.require(WorkflowPermissionService.EDIT);
        }
        if (sameForm(live, next)) {
            if (Objects.nonNull(draft)) {
                definitionRepository.delete(draft);
            }
            return toDraft(load(entry));
        }
        if (Objects.isNull(draft)) {
            draft = newRow(part.form(), nextVersion(part.rows()), FormDefinition.STATUS_DRAFT);
        }
        draft.setFormInput(ClinicalFormAdminService.write(next));
        draft.setHash(hash(next));
        try {
            definitionRepository.saveAndFlush(draft);
        } catch (DataIntegrityViolationException _) {
            throw new DataConflictException(BAD_REQUEST, "Someone else started a draft of " + entry.name()
                    + " at the same moment. Reload to see their changes.");
        }
        return toDraft(load(entry));
    }

    /**
     * Saves the workflow's details into its draft: the display name (UHIS-3821) and the age eligibility (UHIS-3822).
     * A part not sent keeps its working value. A display name is at most 40 characters in each language; changing the
     * English name or the eligibility needs {@code workflow.edit}, a translator may change the Bangla name only. An
     * eligibility line added or removed, or an operator the app cannot apply, is refused (422); a missing or wrong
     * value is kept and reported as a problem that blocks publishing. Details equal to the live ones leave (or remove)
     * no draft of the details.
     */
    public WorkflowDraftDTO saveDetailsDraft(String key, WorkflowDetailsDraftRequestDTO request) {
        permissions.requireAny(WorkflowPermissionService.EDIT, WorkflowPermissionService.TRANSLATE);
        WorkflowCatalog.Entry entry = entry(key);
        WorkflowDetailsDraftRequestDTO sent = Objects.isNull(request) ? new WorkflowDetailsDraftRequestDTO() : request;
        checkDetailsRequest(key, entry, sent);
        State state = load(entry);
        checkBase(state, sent.getBaseVersion());
        Map<String, String> nextName = Objects.isNull(sent.getDisplayName()) ? state.workingName() : cleanName(sent.getDisplayName(), languages.codes());
        // only a name being sent is checked here: saving the ages alone is not blocked by a name still to be added
        List<PolicyProblem> tooLong = Objects.isNull(sent.getDisplayName()) ? List.of() : nameProblems(entry, nextName);
        if (!tooLong.isEmpty()) {
            throw PolicyViolationException.publishBlocked(tooLong);
        }
        if (!Objects.equals(nextName.get(EN), state.workingName().get(EN))) {
            permissions.require(WorkflowPermissionService.EDIT);
        }
        Map<String, Object> nextLines = Objects.isNull(sent.getEligibility()) ? state.pendingLines()
                : nextLines(key, state, sent.getEligibility());
        return writeDetails(state, nextName, nextLines, state.workingReviewed());
    }

    /** Refuses a details save with nothing to save, a name for a workflow that is not a tile, or any other field. */
    private static void checkDetailsRequest(String key, WorkflowCatalog.Entry entry, WorkflowDetailsDraftRequestDTO sent) {
        if (Objects.isNull(sent.getDisplayName()) && Objects.isNull(sent.getEligibility())) {
            throw new BadRequestException(BAD_REQUEST, "Send a display name or eligibility to save");
        }
        if (Objects.nonNull(sent.getDisplayName()) && !entry.hasTile()) {
            throw new BadRequestException(BAD_REQUEST, entry.name() + " is not a tile in the app, so it has no display name");
        }
        if (!sent.getOthers().isEmpty()) {
            // PRD V1 11.4 / AC-03: only the display name and the age values can change here
            throw PolicyViolationException.violation(sent.getOthers().keySet().stream().map(name -> new PolicyProblem(
                    key + "." + name, null, null, name + " cannot change in this version: only the display name and the"
                    + " operator and value of an existing age criterion can change.")).toList());
        }
    }

    /** The submitted age lines, checked; null when they equal the live ages (no draft of the ages). */
    private Map<String, Object> nextLines(String key, State state, Map<String, Object> submitted) {
        Eligibility eligibility = state.eligibility();
        if (!eligibility.editable()) {
            throw new BadRequestException(BAD_REQUEST, state.entry().name() + " has no age eligibility that can be changed in V1");
        }
        List<PolicyProblem> violations = new ArrayList<>();
        Map<String, Object> cleaned = WorkflowEligibility.clean(key, eligibility.live(), submitted, violations);
        if (!violations.isEmpty()) {
            throw PolicyViolationException.violation(violations);
        }
        if (!cleaned.equals(state.workingLines())) {
            permissions.require(WorkflowPermissionService.EDIT);
        }
        return sameAges(cleaned, eligibility) ? null : cleaned;
    }

    /**
     * UHIS-3823: saves which texts a translator marked reviewed (key → the English they checked) into the draft of the
     * details. The caller checks access and the base version.
     */
    WorkflowDraftDTO saveReviewed(State state, Map<String, String> reviewed) {
        return writeDetails(state, state.workingName(), state.pendingLines(), reviewed);
    }

    /** Writes the draft of the details; details equal to the live ones leave (or remove) no draft. */
    private WorkflowDraftDTO writeDetails(State state, Map<String, String> nextName, Map<String, Object> nextLines,
                                          Map<String, String> reviewed) {
        WorkflowCatalog.Entry entry = state.entry();
        WorkflowVersion draft = state.detailDraft();
        if (nextName.equals(state.liveName()) && Objects.isNull(nextLines) && reviewed.equals(state.liveReviewed())) {
            if (Objects.nonNull(draft)) {
                versionStore.delete(draft);
            }
            return toDraft(load(entry));
        }
        if (Objects.isNull(draft)) {
            draft = newDetailDraft(entry);
        }
        Map<String, Object> details = detailsOf(state, nextName, nextLines, state.eligibility());
        details.put(REVIEWED, new LinkedHashMap<>(reviewed));
        draft.setDetails(details);
        try {
            versionStore.saveAndFlush(draft);
        } catch (DataIntegrityViolationException _) {
            throw new DataConflictException(BAD_REQUEST, "Someone else started a draft of " + entry.name()
                    + " at the same moment. Reload to see their changes.");
        }
        return toDraft(load(entry));
    }

    /** True when the lines store the same ages as the live ones (whatever operator spells them). */
    private static boolean sameAges(Map<String, Object> lines, Eligibility eligibility) {
        return WorkflowEligibility.problems("", lines).isEmpty()
                && WorkflowEligibility.toRange(lines).equals(eligibility.range());
    }

    private static WorkflowVersion newDetailDraft(WorkflowCatalog.Entry entry) {
        WorkflowVersion draft = new WorkflowVersion();
        draft.setWorkflowKey(entry.key());
        draft.setStatus(WorkflowVersion.STATUS_DRAFT);
        draft.setFormVersions(new LinkedHashMap<>());
        draft.setChanges(new ArrayList<>());
        return draft;
    }

    /**
     * A draft's details: the live details, the display name, and, when the draft changes them, the age lines with the
     * stored range they were based on (so publishing can tell whether someone changed it elsewhere since).
     */
    private static Map<String, Object> detailsOf(State state, Map<String, String> name, Map<String, Object> lines, Eligibility eligibility) {
        Map<String, Object> details = new LinkedHashMap<>(state.live().getDetails() == null ? Map.of() : state.live().getDetails());
        details.remove(ELIGIBILITY);
        details.remove(ELIGIBILITY_BASE);
        details.put(DISPLAY_NAME, new LinkedHashMap<>(name));
        if (Objects.nonNull(lines)) {
            details.put(ELIGIBILITY, lines);
            Map<String, Object> base = new LinkedHashMap<>();
            base.put("minAge", eligibility.range().min());
            base.put("maxAge", eligibility.range().max());
            details.put(ELIGIBILITY_BASE, base);
        }
        return details;
    }

    /** Throws away every draft of the workflow. The live version is unchanged. */
    public WorkflowDraftDTO discardDraft(String key) {
        permissions.require(WorkflowPermissionService.PUBLISH);
        WorkflowCatalog.Entry entry = entry(key);
        State state = load(entry);
        if (!state.hasDraft()) {
            throw new DataNotFoundException(BAD_REQUEST, entry.name() + " has no draft");
        }
        transaction.executeWithoutResult(status -> {
            state.drafts().forEach(p -> definitionRepository.delete(p.draft()));
            if (Objects.nonNull(state.detailDraft())) {
                versionStore.delete(state.detailDraft());
            }
        });
        return toDraft(load(entry));
    }

    /**
     * Publishes the workflow's draft as version N+1: every draft form goes live and into {@code form_meta} in one
     * transaction, the version is recorded, then phones are told to re-pull.
     */
    public WorkflowVersionDTO publish(String key, Integer baseVersion) {
        permissions.require(WorkflowPermissionService.PUBLISH);
        WorkflowCatalog.Entry entry = entry(key);
        State state = load(entry);
        checkBase(state, baseVersion);
        List<Part> drafts = state.drafts();
        if (!state.hasDraft()) {
            throw new BadRequestException(BAD_REQUEST, entry.name() + " has no draft to publish");
        }
        Map<String, String> nextName = state.workingName();
        boolean nameChanged = !nextName.equals(state.liveName());
        List<Part> changed = new ArrayList<>();
        List<FormDefinition> unchanged = new ArrayList<>();
        List<String> changes = new ArrayList<>();
        List<PolicyProblem> violations = new ArrayList<>();
        List<PolicyProblem> errors = new ArrayList<>();
        for (Part part : drafts) {
            FormEditPolicy.Result checked = checkDraftForPublish(entry, part, changed, unchanged, changes);
            violations.addAll(checked.violations());
            errors.addAll(checked.errors());
        }
        // Selva on UHIS-3821: a tile always has a display name, so a blank one blocks every publish
        errors.addAll(nameProblems(entry, nextName));
        if (nameChanged) {
            changes.addAll(0, describeName(state.liveName(), nextName));
        }
        Eligibility eligibility = state.eligibility();
        Map<String, Object> nextLines = state.pendingLines();
        boolean eligibilityChanged = Objects.nonNull(nextLines);
        if (eligibilityChanged) {
            checkEligibilityForPublish(key, entry, eligibility, nextLines,
                    nameChanged ? describeName(state.liveName(), nextName).size() : 0, changes, errors);
        }
        throwIfAny(violations, errors);
        if (eligibilityChanged && !baseOf(state.detailDraft()).equals(eligibility.range())) {
            throw eligibilityChangedElsewhere(entry, eligibility);
        }
        boolean reviewedChanged = !state.workingReviewed().equals(state.liveReviewed());
        if (reviewedChanged) {
            changes.add(describeReviewed(state.liveReviewed(), state.workingReviewed()));
        }
        if (changed.isEmpty() && !nameChanged && !eligibilityChanged && !reviewedChanged) {
            discardSameDraft(state, unchanged);
        }
        WorkflowVersion published = makeLiveOnce(state, changed, unchanged, changes, nextName,
                nameChanged ? manifestOf(entry) : null, eligibilityChanged ? nextLines : null);
        configVersionService.bump();
        return toDto(published, names(idsOf(List.of(published))));
    }

    /** The draft's age lines at publish: their problems, and their change lines put after the name's ({@code at}). */
    private static void checkEligibilityForPublish(String key, WorkflowCatalog.Entry entry, Eligibility eligibility,
                                                   Map<String, Object> nextLines, int at, List<String> changes,
                                                   List<PolicyProblem> errors) {
        if (!eligibility.editable()) {
            throw new BadRequestException(BAD_REQUEST, "The eligibility of " + entry.name()
                    + " can no longer be changed here (its stored rules changed shape); discard the draft and fix the data first");
        }
        errors.addAll(WorkflowEligibility.problems(key, nextLines));
        changes.addAll(at, WorkflowEligibility.describe(eligibility.live(), nextLines));
    }

    /** Refuses with the violations (never allowed), else with the errors (block publishing), when there are any. */
    private static void throwIfAny(List<PolicyProblem> violations, List<PolicyProblem> errors) {
        if (!violations.isEmpty()) {
            throw PolicyViolationException.violation(violations);
        }
        if (!errors.isEmpty()) {
            throw PolicyViolationException.publishBlocked(errors);
        }
    }

    /** {@link #makeLive} in one transaction; a publish of the same workflow at the same moment is refused (409). */
    private WorkflowVersion makeLiveOnce(State state, List<Part> changed, List<FormDefinition> unchanged, List<String> changes,
                                         Map<String, String> nextName, ClinicalWorkflowManifest manifest,
                                         Map<String, Object> nextLines) {
        try {
            return transaction.execute(status -> makeLive(state, changed, unchanged, changes, nextName, manifest, nextLines));
        } catch (DataIntegrityViolationException _) {
            throw new DataConflictException(BAD_REQUEST, state.entry().name() + " was published by someone else at the same moment. Reload it.");
        }
    }

    /**
     * Checks one draft form for publishing against its live form; adds it to {@code changed} (with its change lines)
     * or, when it equals the live form, its draft row to {@code unchanged}.
     */
    private static FormEditPolicy.Result checkDraftForPublish(WorkflowCatalog.Entry entry, Part part, List<Part> changed,
                                                              List<FormDefinition> unchanged, List<String> changes) {
        FormDefinition draft = draftOf(part);
        JsonNode live = ClinicalFormAdminService.parse(part.live().getFormInput(), LIVE_FORM + part.formType());
        JsonNode next = ClinicalFormAdminService.parse(draft.getFormInput(), DRAFT_OF + part.formType());
        ClinicalFormAdminService.fieldIds(next, DRAFT_OF + part.formType());
        FormEditPolicy.Result checked = FormEditPolicy.check(part.formType(), live, next,
                !entry.isEditable(part.formType()), entry.viewOnlySections());
        if (sameForm(live, next)) {
            unchanged.add(draft);
        } else {
            changed.add(part);
            changes.addAll(FormChanges.describe(part.formType(), live, next));
        }
        return checked;
    }

    private static DataConflictException eligibilityChangedElsewhere(WorkflowCatalog.Entry entry, Eligibility eligibility) {
        String sharedWith = eligibility.scope().sharedWith();
        return new DataConflictException(BAD_REQUEST, "The eligibility of " + entry.name() + " was changed elsewhere"
                + (Objects.nonNull(sharedWith) ? " (for example from " + sharedWith + ")" : "")
                + " after this draft was saved. Reload it and make your change again.");
    }

    /** A draft equal to the live version: removes it and refuses the publish. */
    private void discardSameDraft(State state, List<FormDefinition> unchanged) {
        transaction.executeWithoutResult(status -> {
            unchanged.forEach(definitionRepository::delete);
            if (Objects.nonNull(state.detailDraft())) {
                versionStore.delete(state.detailDraft());
            }
        });
        throw new BadRequestException(BAD_REQUEST, DRAFT_OF + state.entry().name() + " is the same as the live version; nothing to publish");
    }

    /** The part's draft row; only called for parts from {@link State#drafts()}, which all have one. */
    private static FormDefinition draftOf(Part part) {
        return Objects.requireNonNull(part.draft(), () -> "Form " + part.formType() + " has no draft");
    }

    /** History: the workflow's versions, newest first. */
    public List<WorkflowVersionDTO> versions(String key) {
        permissions.require(WorkflowPermissionService.VIEW);
        List<WorkflowVersion> versions = load(entry(key)).versions();
        Map<Long, String> names = names(idsOf(versions));
        return versions.stream().map(v -> toDto(v, names)).toList();
    }

    /**
     * Rollback, step 1: copies the forms of an older version into a new draft. The admin then publishes it (step 2),
     * which records a new version; the old one is not changed.
     */
    public WorkflowDraftDTO restore(String key, int version) {
        permissions.require(WorkflowPermissionService.EDIT);
        WorkflowCatalog.Entry entry = entry(key);
        State state = load(entry);
        WorkflowVersion target = state.versions().stream().filter(v -> v.getVersion() == version).findFirst()
                .orElseThrow(() -> new DataNotFoundException(BAD_REQUEST, entry.name() + " has no version " + version));
        if (target.getVersion().equals(state.live().getVersion())) {
            throw new BadRequestException(BAD_REQUEST, "Version " + version + " of " + entry.name() + " is already live");
        }
        if (state.hasDraft()) {
            throw new DataConflictException(BAD_REQUEST, entry.name()
                    + " has an unpublished draft. Publish or discard it before restoring an older version.");
        }
        List<FormDefinition> restored = new ArrayList<>();
        for (Map.Entry<String, Integer> form : target.getFormVersions().entrySet()) {
            Part part = state.part(form.getKey());
            // a view-only form (the summary forms in V1) cannot change in this version, so it stays as it is live
            if (Objects.nonNull(part) && !form.getValue().equals(part.live().getVersion()) && entry.isEditable(form.getKey())) {
                restoredDraft(part, form.getKey(), form.getValue()).ifPresent(restored::add);
            }
        }
        WorkflowVersion nameDraft = restoredDetails(entry, state, target);
        if (restored.isEmpty() && Objects.isNull(nameDraft)) {
            throw new BadRequestException(BAD_REQUEST, "Version " + version + " of " + entry.name()
                    + " is the same as the live version; nothing to restore");
        }
        WorkflowVersion restoredName = nameDraft;
        try {
            transaction.executeWithoutResult(status -> {
                restored.forEach(definitionRepository::saveAndFlush);
                if (Objects.nonNull(restoredName)) {
                    versionStore.saveAndFlush(restoredName);
                }
            });
        } catch (DataIntegrityViolationException _) {
            throw new DataConflictException(BAD_REQUEST, "Someone else started a draft of " + entry.name()
                    + " at the same moment. Reload to see their changes.");
        }
        return toDraft(load(entry));
    }

    /** A draft of the details holding the name and ages of {@code target}; null when they equal the live ones. */
    private WorkflowVersion restoredDetails(WorkflowCatalog.Entry entry, State state, WorkflowVersion target) {
        Map<String, String> oldName = entry.hasTile() ? state.nameOf(target) : state.liveName();
        Eligibility eligibility = state.eligibility();
        Map<String, Object> oldLines = linesIn(target);
        if (!eligibility.editable() || Objects.isNull(oldLines) || sameAges(oldLines, eligibility)) {
            oldLines = null;
        }
        if (oldName.equals(state.liveName()) && Objects.isNull(oldLines)) {
            return null;
        }
        WorkflowVersion nameDraft = newDetailDraft(entry);
        nameDraft.setDetails(detailsOf(state, oldName, oldLines, eligibility));
        return nameDraft;
    }

    /** A new draft row holding version {@code version} of the form; empty when that version equals the live form. */
    private Optional<FormDefinition> restoredDraft(Part part, String formType, Integer version) {
        FormDefinition source = part.rows().stream()
                .filter(r -> r.getVersion().equals(version) && !FormDefinition.STATUS_DRAFT.equals(r.getStatus()))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(BAD_REQUEST, "Version " + version + " of form "
                        + formType + " is missing; fix the data first"));
        // UHIS-3832: the visit marks are not part of a version's content; the live ones are kept
        JsonNode liveForm = ClinicalFormAdminService.parse(part.live().getFormInput(), LIVE_FORM + formType);
        JsonNode old = withVisitsOf(ClinicalFormAdminService.parse(source.getFormInput(), "Version " + version
                + " of form " + formType), liveForm);
        // compared as JSON: the database may store the keys in another order
        if (sameForm(old, liveForm)) {
            return Optional.empty();
        }
        String oldHash = hash(old);
        FormDefinition draft = newRow(part.form(), nextVersion(part.rows()), FormDefinition.STATUS_DRAFT);
        draft.setFormInput(ClinicalFormAdminService.write(old));
        draft.setHash(oldHash);
        return Optional.of(draft);
    }

    /** Archives the live forms and workflow version, publishes the drafts and records version N+1. In a transaction. */
    private WorkflowVersion makeLive(State state, List<Part> changed, List<FormDefinition> unchanged, List<String> changes,
                                     Map<String, String> nextName, ClinicalWorkflowManifest manifest, Map<String, Object> nextLines) {
        // read before the live version is archived below
        Eligibility eligibility = state.eligibility();
        Map<String, String> reviewed = state.workingReviewed();
        unchanged.forEach(definitionRepository::delete);
        if (Objects.nonNull(state.detailDraft())) {
            versionStore.delete(state.detailDraft());
            versionStore.flush();
        }
        Date now = new Date();
        Long user = currentUserId();
        Map<String, Integer> formVersions = new LinkedHashMap<>(liveFormVersions(state.parts()));
        for (Part part : changed) {
            FormDefinition live = part.live();
            FormDefinition draft = draftOf(part);
            live.setStatus(FormDefinition.STATUS_ARCHIVED);
            definitionRepository.saveAndFlush(live);
            draft.setVersion(maxPublishedVersion(part.rows()) + 1);
            draft.setStatus(FormDefinition.STATUS_PUBLISHED);
            draft.setPublishedBy(user);
            draft.setPublishedAt(now);
            definitionRepository.saveAndFlush(draft);
            part.form().setFormInput(draft.getFormInput());
            formMetaRepository.save(part.form());
            formVersions.put(part.formType(), draft.getVersion());
        }
        WorkflowVersion live = state.live();
        Map<String, String> liveName = state.liveName();
        live.setStatus(WorkflowVersion.STATUS_ARCHIVED);
        if (state.entry().hasTile() && !displayNameOf(live, languages.codes()).equals(liveName)) {
            // a version with no name of its own showed the manifest's; keep that name with it, since publishing may
            // change the manifest and restoring this version must bring back what phones showed then
            Map<String, Object> details = new LinkedHashMap<>(Objects.isNull(live.getDetails()) ? Map.of() : live.getDetails());
            details.put(DISPLAY_NAME, new LinkedHashMap<>(liveName));
            live.setDetails(details);
        }
        recordAges(live, eligibility);
        versionStore.saveAndFlush(live);
        WorkflowVersion next = newVersion(state.entry(), live.getVersion() + 1, formVersions, changes, live.getDetails());
        next.getDetails().put(DISPLAY_NAME, new LinkedHashMap<>(nextName));
        next.getDetails().remove(ELIGIBILITY_BASE);
        next.getDetails().put(REVIEWED, new LinkedHashMap<>(reviewed));
        if (Objects.nonNull(nextLines)) {
            recordSharedAges(state.entry(), eligibility);
            writeEligibility(state, eligibility, nextLines, user);
            next.getDetails().put(ELIGIBILITY, nextLines);
        } else if (eligibility.editable()) {
            next.getDetails().put(ELIGIBILITY, eligibility.live());
        } else {
            next.getDetails().remove(ELIGIBILITY);
        }
        next.setPublishedBy(user);
        next.setPublishedAt(now);
        if (Objects.nonNull(manifest)) {
            writeLabel(state.entry(), manifest, nextName);
        }
        return versionStore.saveAndFlush(next);
    }

    /**
     * Reads the workflow's forms and versions, first making sure they match {@code form_meta}: version 1 is created
     * the first time, and a change made outside the builder becomes a new version. If another request does the same
     * at the same moment, the unique indexes refuse one of them and it reads again.
     */
    State load(WorkflowCatalog.Entry entry) {
        Map<String, FormMeta> forms = formsOf(entry);
        State state;
        try {
            state = transaction.execute(status -> sync(entry, forms));
        } catch (DataIntegrityViolationException _) {
            state = transaction.execute(status -> sync(entry, forms));
        }
        return state.withConditions(conditionsOf(entry)).withManifestName(manifestNameOf(entry));
    }

    /** UHIS-3822: the stored eligibility rows of the workflow's clinical workflow, or empty when it has none to edit. */
    private List<Map<String, Object>> conditionsOf(WorkflowCatalog.Entry entry) {
        WorkflowEligibility.Scope scope = WorkflowEligibility.scopeOf(entry);
        if (Objects.isNull(scope)) {
            return List.of();
        }
        List<String> stored = conditionsRepository.conditionsOf(scope.workflowName());
        if (Objects.isNull(stored) || stored.size() != 1 || Objects.isNull(stored.get(0))) {
            return List.of();
        }
        try {
            return JSON.readValue(stored.get(0), new TypeReference<List<Map<String, Object>>>() { });
        } catch (JacksonException _) {
            throw new BadRequestException(BAD_REQUEST, "The eligibility of " + entry.name() + " is not valid JSON; fix the data first");
        }
    }

    private State sync(WorkflowCatalog.Entry entry, Map<String, FormMeta> forms) {
        List<Part> parts = new ArrayList<>();
        List<String> outside = new ArrayList<>();
        for (String formType : entry.formTypes()) {
            FormMeta form = forms.get(formType);
            if (Objects.nonNull(form)) {
                parts.add(new Part(formType, form, syncForm(formType, form, outside)));
            }
        }
        return new State(entry, parts, syncVersions(entry, parts, outside), detailDraftOf(entry.key()), null, blankName());
    }

    /**
     * The form's versions, newest first, after making its live version match {@code form_meta}: version 1 the first
     * time, and a new version (its type added to {@code outside}) when the form was changed outside the builder.
     */
    private List<FormDefinition> syncForm(String formType, FormMeta form, List<String> outside) {
        List<FormDefinition> rows = definitionRepository.findByFormTypeAndIsDeletedFalseOrderByVersionDesc(formType);
        String current = hash(ClinicalFormAdminService.parse(form.getFormInput(), "The stored form " + formType));
        if (rows.isEmpty()) {
            FormDefinition first = newRow(form, 1, FormDefinition.STATUS_PUBLISHED);
            first.setFormInput(form.getFormInput());
            first.setHash(current);
            first.setPublishedAt(new Date());
            definitionRepository.saveAndFlush(first);
            return definitionRepository.findByFormTypeAndIsDeletedFalseOrderByVersionDesc(formType);
        }
        FormDefinition live = new Part(formType, form, rows).live();
        if (current.equals(live.getHash())) {
            return rows;
        }
        live.setStatus(FormDefinition.STATUS_ARCHIVED);
        definitionRepository.saveAndFlush(live);
        FormDefinition changed = newRow(form, nextVersion(rows), FormDefinition.STATUS_PUBLISHED);
        changed.setFormInput(form.getFormInput());
        changed.setHash(current);
        changed.setPublishedAt(new Date());
        definitionRepository.saveAndFlush(changed);
        outside.add(formType);
        return definitionRepository.findByFormTypeAndIsDeletedFalseOrderByVersionDesc(formType);
    }

    /** The workflow's versions, newest first, after recording version 1 or a version for forms changed outside. */
    private List<WorkflowVersion> syncVersions(WorkflowCatalog.Entry entry, List<Part> parts, List<String> outside) {
        Map<String, Integer> current = liveFormVersions(parts);
        List<WorkflowVersion> versions = publishedVersions(entry.key());
        if (versions.isEmpty()) {
            WorkflowVersion first = newVersion(entry, 1, current, List.of(FIRST_VERSION), null);
            first.setPublishedAt(new Date());
            recordAges(first, new State(entry, parts, versions, null, conditionsOf(entry), blankName()).eligibility());
            versionStore.saveAndFlush(first);
            versions = publishedVersions(entry.key());
        } else {
            WorkflowVersion live = new State(entry, parts, versions, null, null, blankName()).live();
            if (!current.keySet().equals(live.getFormVersions().keySet())) {
                // the workflow list gave this workflow other forms than its versions: refuse, so history stays true
                throw new DataConflictException(BAD_REQUEST, "The workflow list gives " + entry.name() + " the forms "
                        + current.keySet() + ", but its versions are made of " + live.getFormVersions().keySet()
                        + ". Put its forms back in the workflow list; a workflow's forms cannot change.");
            }
            if (!current.equals(live.getFormVersions())) {
                Set<String> differ = new LinkedHashSet<>(outside);
                current.forEach((type, v) -> {
                    if (!v.equals(live.getFormVersions().get(type))) {
                        differ.add(type);
                    }
                });
                // read before the live version is archived
                Eligibility ages = new State(entry, parts, versions, null, conditionsOf(entry), blankName()).eligibility();
                live.setStatus(WorkflowVersion.STATUS_ARCHIVED);
                versionStore.saveAndFlush(live);
                WorkflowVersion next = newVersion(entry, versions.get(0).getVersion() + 1, current,
                        List.of(OUTSIDE_BUILDER + String.join(", ", differ)), live.getDetails());
                next.setPublishedAt(new Date());
                if (ages.editable()) {
                    // the version before may carry older ages than the live ones (ANC and PNC share one rule)
                    next.getDetails().remove(ELIGIBILITY);
                    recordAges(next, ages);
                }
                versionStore.saveAndFlush(next);
                versions = publishedVersions(entry.key());
            }
        }
        return versions;
    }

    /** The live {@code form_meta} row of each of the workflow's forms; a form missing here is left out. */
    private Map<String, FormMeta> formsOf(WorkflowCatalog.Entry entry) {
        Map<String, FormMeta> out = new HashMap<>();
        for (FormMeta form : formMetaRepository.findByIsDeletedFalseAndIsActiveTrue()) {
            if (entry.formTypes().contains(form.getFormType()) && Objects.nonNull(out.put(form.getFormType(), form))) {
                throw new BadRequestException(BAD_REQUEST, "More than one form of type " + form.getFormType() + "; fix the data first");
            }
        }
        return out;
    }

    /** The builder workflow with this key, or null. */
    WorkflowCatalog.Entry findEntry(String key) {
        return catalog.byKey(key);
    }

    /** The builder workflow with this key (404 when the workflow list has none). */
    WorkflowCatalog.Entry entry(String key) {
        WorkflowCatalog.Entry entry = catalog.byKey(key);
        if (Objects.isNull(entry)) {
            throw new DataNotFoundException(BAD_REQUEST, "No workflow " + key);
        }
        return entry;
    }

    /**
     * Refuses, before it is read, a submitted form far larger than its live version: only texts may change, each with
     * a length limit, so a real edit stays close to the live size. Without this a huge pasted text would be kept in
     * the draft (publishing blocks it, but every open and autosave would carry it).
     */
    static void checkSize(String formType, String live, String submitted) {
        int liveLength = Objects.isNull(live) ? 0 : live.length();
        long max = 2L * liveLength + MAX_FORM_GROWTH;
        if (Objects.nonNull(submitted) && submitted.length() > max) {
            throw new BadRequestException(BAD_REQUEST, "The submitted " + formType + " form is far larger than the live one ("
                    + submitted.length() + " characters, at most " + max + "). Check for a text pasted by mistake.");
        }
    }

    /**
     * Refuses a change made from another version than the live one. {@code baseVersion} (the live version the admin
     * loaded) is required, so a client cannot skip the check by leaving it out.
     */
    static void checkBase(State state, Integer baseVersion) {
        int live = state.live().getVersion();
        if (Objects.isNull(baseVersion)) {
            throw new BadRequestException(BAD_REQUEST, "baseVersion is required: send the version of "
                    + state.entry().name() + " you loaded (now " + live + ")");
        }
        if (baseVersion != live) {
            throw new DataConflictException(BAD_REQUEST, state.entry().name() + " is now at version " + live
                    + " (you started from version " + baseVersion + "). Reload it and make your change again.");
        }
    }

    /**
     * True when someone saved the draft after the admin loaded it: the hash differs, or the admin loaded the workflow
     * when this form had no draft (no hash) and one exists now. {@link #checkBase} has already required a base version.
     */
    private static boolean changedSince(FormDefinition draft, WorkflowFormDraftRequestDTO request) {
        return Objects.isNull(request.getDraftHash()) || !request.getDraftHash().equals(draft.getHash());
    }

    private DataConflictException changedBy(FormDefinition draft) {
        Long by = authorOf(draft);
        Map<Long, String> names = names(Objects.isNull(by) ? Set.of() : Set.of(by));
        return new DataConflictException(BAD_REQUEST, "This draft was changed by " + nameOf(by, names) + " at "
                + iso(lastSaved(draft)) + ". Reload to see their changes.");
    }

    private WorkflowDraftDTO toDraft(State state) {
        WorkflowDraftDTO dto = new WorkflowDraftDTO();
        dto.setKey(state.entry().key());
        dto.setName(state.entry().name());
        int live = state.live().getVersion();
        dto.setLiveVersion(live);
        List<Part> drafts = state.drafts();
        dto.setHasDraft(state.hasDraft());
        dto.setDraftVersion(state.hasDraft() ? live + 1 : null);
        List<String> changes = new ArrayList<>();
        List<PolicyProblem> problems = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        dto.setDisplayNameEditable(state.entry().hasTile());
        dto.setLanguageCode(languages.secondCode());
        dto.setLanguageName(languages.secondName());
        dto.setLiveDisplayName(state.liveName());
        dto.setDisplayName(state.workingName());
        if (!state.workingName().equals(state.liveName())) {
            changes.addAll(describeName(state.liveName(), state.workingName()));
        }
        problems.addAll(nameProblems(state.entry(), state.workingName()));
        addEligibility(dto, state, changes, problems, warnings);
        if (!state.workingReviewed().equals(state.liveReviewed())) {
            changes.add(describeReviewed(state.liveReviewed(), state.workingReviewed()));
        }
        for (Part part : drafts) {
            checkDraftForm(state, part, changes, problems, warnings);
        }
        dto.setChanges(changes);
        dto.setProblems(problems);
        dto.setWarnings(warnings);
        dto.setEditPolicy(editPolicy);
        Touch touched = latestDraftSave(state);
        if (Objects.nonNull(touched)) {
            Long by = touched.by();
            dto.setUpdatedBy(by);
            dto.setUpdatedByName(Objects.isNull(by) ? null : nameOf(by, names(Set.of(by))));
            dto.setUpdatedAt(iso(touched.at()));
        }
        dto.setForms(state.parts().stream().map(WorkflowVersionService::formOf).toList());
        return dto;
    }

    /** The draft's age lines, with their change lines, problems and the shared-rule warning. */
    private static void addEligibility(WorkflowDraftDTO dto, State state, List<String> changes, List<PolicyProblem> problems,
                                       List<String> warnings) {
        Eligibility eligibility = state.eligibility();
        dto.setEligibilityEditable(eligibility.editable());
        if (!eligibility.editable()) {
            return;
        }
        Map<String, Object> working = state.workingLines();
        String sharedWith = eligibility.scope().sharedWith();
        dto.setLiveEligibility(eligibility.live());
        dto.setEligibility(working);
        dto.setEligibilityGender(eligibility.gender());
        dto.setEligibilitySharedWith(sharedWith);
        dto.setEligibilitySummary(WorkflowEligibility.summary(eligibility.gender(), working));
        if (Objects.nonNull(state.pendingLines())) {
            changes.addAll(WorkflowEligibility.describe(eligibility.live(), working));
            problems.addAll(WorkflowEligibility.problems(state.entry().key(), working));
            if (Objects.nonNull(sharedWith)) {
                warnings.add(state.entry().name() + " and " + sharedWith
                        + " share one age rule on the phone: publishing changes it for " + sharedWith + " too.");
            }
        }
    }

    /** One draft form against its live form: its change lines, problems, warnings and outdated translations. */
    private void checkDraftForm(State state, Part part, List<String> changes, List<PolicyProblem> problems,
                                List<String> warnings) {
        FormDefinition draft = draftOf(part);
        JsonNode liveForm = ClinicalFormAdminService.parse(part.live().getFormInput(), LIVE_FORM + part.formType());
        JsonNode draftForm = ClinicalFormAdminService.parse(draft.getFormInput(), DRAFT_OF + part.formType());
        changes.addAll(FormChanges.describe(part.formType(), liveForm, draftForm));
        FormEditPolicy.Result checked = FormEditPolicy.check(part.formType(), liveForm, draftForm,
                !state.entry().isEditable(part.formType()), state.entry().viewOnlySections());
        problems.addAll(checked.violations());
        problems.addAll(checked.errors());
        warnings.addAll(checked.warnings());
        int outdated = state.entry().isEditable(part.formType())
                ? WorkflowTranslationService.outdatedInDraft(part, draftForm, state.workingReviewed(),
                        state.entry().viewOnlySections())
                : 0;
        if (outdated > 0) {
            String language = languages.secondName();
            warnings.add(part.formType() + ": " + outdated + " " + language + " text" + (outdated == 1 ? " is" : "s are")
                    + " outdated: the English changed after the " + language + " was written.");
        }
    }

    /** One form of the draft as the page shows it: the draft when there is one, else the live form. */
    private static WorkflowDraftDTO.Form formOf(Part part) {
        FormDefinition draft = part.draft();
        WorkflowDraftDTO.Form form = new WorkflowDraftDTO.Form();
        form.setFormType(part.formType());
        form.setLiveFormVersion(part.live().getVersion());
        form.setHasDraft(Objects.nonNull(draft));
        form.setDraftHash(Objects.isNull(draft) ? null : draft.getHash());
        form.setFormInput(Objects.isNull(draft) ? part.live().getFormInput() : draft.getFormInput());
        return form;
    }

    private static WorkflowVersionDTO toDto(WorkflowVersion version, Map<Long, String> names) {
        WorkflowVersionDTO dto = new WorkflowVersionDTO();
        dto.setKey(version.getWorkflowKey());
        dto.setVersion(version.getVersion());
        dto.setStatus(version.getStatus());
        dto.setFormVersions(version.getFormVersions());
        dto.setChanges(version.getChanges());
        dto.setPublishedBy(version.getPublishedBy());
        dto.setPublishedByName(Objects.isNull(version.getPublishedBy()) ? null : nameOf(version.getPublishedBy(), names));
        dto.setPublishedAt(iso(version.getPublishedAt()));
        return dto;
    }

    private static Map<String, Integer> liveFormVersions(List<Part> parts) {
        Map<String, Integer> out = new LinkedHashMap<>();
        parts.forEach(p -> out.put(p.formType(), p.live().getVersion()));
        return out;
    }

    /** UHIS-3822: keeps the live ages with a version that has none recorded, so restoring it brings them back. */
    private static void recordAges(WorkflowVersion version, Eligibility eligibility) {
        if (eligibility.editable() && Objects.isNull(linesIn(version))) {
            Map<String, Object> details = new LinkedHashMap<>(Objects.isNull(version.getDetails()) ? Map.of() : version.getDetails());
            details.put(ELIGIBILITY, eligibility.live());
            version.setDetails(details);
        }
    }

    /**
     * Before the ages of a shared rule change: keeps the ages live until now with the other workflow's live version
     * when it has none recorded. Otherwise its next publish would record the new ages there, and restoring that
     * version would bring back ages it never had.
     */
    private void recordSharedAges(WorkflowCatalog.Entry entry, Eligibility eligibility) {
        for (String other : WorkflowEligibility.sharing(entry)) {
            publishedVersions(other).stream()
                    .filter(v -> WorkflowVersion.STATUS_PUBLISHED.equals(v.getStatus()) && Objects.isNull(linesIn(v)))
                    .findFirst()
                    .ifPresent(live -> {
                        recordAges(live, eligibility);
                        versionStore.saveAndFlush(live);
                    });
        }
    }

    private static WorkflowVersion newVersion(WorkflowCatalog.Entry entry, int version, Map<String, Integer> formVersions,
                                              List<String> changes, Map<String, Object> details) {
        WorkflowVersion row = new WorkflowVersion();
        row.setDetails(new LinkedHashMap<>(Objects.isNull(details) ? Map.of() : details));
        row.setWorkflowKey(entry.key());
        row.setVersion(version);
        row.setStatus(WorkflowVersion.STATUS_PUBLISHED);
        row.setFormVersions(new LinkedHashMap<>(formVersions));
        row.setChanges(new ArrayList<>(changes));
        return row;
    }

    private static FormDefinition newRow(FormMeta form, int version, String status) {
        FormDefinition row = new FormDefinition();
        row.setFormType(form.getFormType());
        row.setClinicalWorkflowId(Objects.nonNull(form.getClinicalWorkflow()) ? form.getClinicalWorkflow().getId() : null);
        row.setVersion(version);
        row.setStatus(status);
        return row;
    }

    /** A number no row of the form uses yet. */
    private static int nextVersion(List<FormDefinition> rows) {
        return rows.stream().mapToInt(FormDefinition::getVersion).max().orElse(0) + 1;
    }

    private static int maxPublishedVersion(List<FormDefinition> rows) {
        return rows.stream().filter(r -> !FormDefinition.STATUS_DRAFT.equals(r.getStatus()))
                .mapToInt(FormDefinition::getVersion).max().orElse(0);
    }

    private static boolean sameForm(JsonNode a, JsonNode b) {
        return JsonValues.same(ClinicalFormAdminService.withoutTime(a), ClinicalFormAdminService.withoutTime(b));
    }

    /**
     * UHIS-3832: {@code form} with the visit mark of each question as {@code live} has it (set, changed or removed). The
     * marks come from the app's rules through a migration and the builder cannot change them, so restoring a version
     * from before they were added must not take them away. Changes {@code form} in place.
     */
    static JsonNode withVisitsOf(JsonNode form, JsonNode live) {
        Map<String, JsonNode> marks = new HashMap<>();
        live.path(TranslationTexts.FORM_LAYOUT).forEach(e -> {
            if (e.hasNonNull("id") && e.has(TranslationTexts.VISIT)) {
                marks.put(e.get("id").asString(), e.get(TranslationTexts.VISIT));
            }
        });
        form.path(TranslationTexts.FORM_LAYOUT).forEach(e -> {
            if (e instanceof ObjectNode o && e.hasNonNull("id")) {
                JsonNode mark = marks.get(e.get("id").asString());
                if (Objects.isNull(mark)) {
                    o.remove(TranslationTexts.VISIT);
                } else {
                    o.set(TranslationTexts.VISIT, mark.deepCopy());
                }
            }
        });
        return form;
    }

    /** SHA-256 of the form JSON without its {@code time} stamp. */
    static String hash(JsonNode form) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(
                    ClinicalFormAdminService.write(ClinicalFormAdminService.withoutTime(form)).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    /** Who last saved into the draft and when, forms and details together; null when there is no draft. */
    record Touch(Long by, Date at) {
    }

    private static Touch latestDraftSave(State state) {
        Touch latest = null;
        for (Part part : state.drafts()) {
            FormDefinition draft = draftOf(part);
            Touch t = new Touch(authorOf(draft), lastSaved(draft));
            if (Objects.isNull(latest) || after(t, latest)) {
                latest = t;
            }
        }
        WorkflowVersion detail = state.detailDraft();
        if (Objects.nonNull(detail)) {
            Touch t = new Touch(Objects.nonNull(detail.getUpdatedBy()) ? detail.getUpdatedBy() : detail.getCreatedBy(),
                    Objects.nonNull(detail.getUpdatedAt()) ? detail.getUpdatedAt() : detail.getCreatedAt());
            if (Objects.isNull(latest) || after(t, latest)) {
                latest = t;
            }
        }
        return latest;
    }

    private static boolean after(Touch a, Touch b) {
        if (Objects.isNull(b.at())) {
            return true;
        }
        return Objects.nonNull(a.at()) && a.at().after(b.at());
    }

    /** The published (live and archived) versions of a workflow, newest first; the draft row is left out. */
    private List<WorkflowVersion> publishedVersions(String key) {
        return versionStore.findByWorkflowKeyAndIsDeletedFalseOrderByVersionDesc(key).stream()
                .filter(v -> !WorkflowVersion.STATUS_DRAFT.equals(v.getStatus())).toList();
    }

    private WorkflowVersion detailDraftOf(String key) {
        return versionStore.findByWorkflowKeyAndIsDeletedFalseOrderByVersionDesc(key).stream()
                .filter(v -> WorkflowVersion.STATUS_DRAFT.equals(v.getStatus())).findFirst().orElse(null);
    }

    /** A version's display name in these languages ("" when not set); other stored languages are left out. */
    static Map<String, String> displayNameOf(WorkflowVersion version, Collection<String> languages) {
        Object stored = Objects.isNull(version) || Objects.isNull(version.getDetails()) ? null : version.getDetails().get(DISPLAY_NAME);
        Map<String, String> out = blankName(languages);
        if (stored instanceof Map<?, ?> map) {
            map.forEach((k, v) -> {
                if (out.containsKey(String.valueOf(k)) && Objects.nonNull(v)) {
                    out.put(String.valueOf(k), String.valueOf(v).trim());
                }
            });
        }
        return out;
    }

    /** The submitted display name, trimmed, every language present; other languages are ignored. */
    static Map<String, String> cleanName(Map<String, String> submitted, Collection<String> languages) {
        Map<String, String> out = blankName(languages);
        if (Objects.nonNull(submitted)) {
            submitted.forEach((k, v) -> {
                if (out.containsKey(k) && Objects.nonNull(v)) {
                    out.put(k, v.trim());
                }
            });
        }
        return out;
    }

    /**
     * A tile with no English display name (Selva on UHIS-3821: it may not be empty; a blank second-language one shows
     * the English), or a name longer than 40 characters in any language, counted in characters as people read them.
     */
    private static List<PolicyProblem> nameProblems(WorkflowCatalog.Entry entry, Map<String, String> name) {
        List<PolicyProblem> out = new ArrayList<>();
        if (entry.hasTile() && isBlank(name.get(EN))) {
            out.add(new PolicyProblem(entry.key() + ".displayName." + EN, null, null, NAME_MISSING));
        }
        for (String lang : name.keySet()) {
            String value = name.getOrDefault(lang, "");
            if (value.codePointCount(0, value.length()) > MAX_DISPLAY_NAME) {
                out.add(new PolicyProblem(entry.key() + ".displayName." + lang, null, null, TOO_LONG));
            }
        }
        return out;
    }

    /** The history line(s) for a display name change. Blank shows as what the phone shows instead. */
    private List<String> describeName(Map<String, String> from, Map<String, String> to) {
        List<String> out = new ArrayList<>();
        if (!Objects.equals(from.get(EN), to.get(EN))) {
            out.add("Display name: " + shown(from.get(EN)) + " → " + shown(to.get(EN)));
        }
        String second = languages.secondCode();
        if (Objects.nonNull(second) && !Objects.equals(from.get(second), to.get(second))) {
            out.add("Display name (" + languages.secondName() + "): " + shownSecond(from, second) + " → "
                    + shownSecond(to, second));
        }
        return out;
    }

    /** The history line for texts marked reviewed: their translation was checked and still fits the changed English. */
    private String describeReviewed(Map<String, String> from, Map<String, String> to) {
        long marked = to.entrySet().stream().filter(e -> !e.getValue().equals(from.get(e.getKey()))).count();
        return "Translations: " + marked + " " + languages.secondName() + " text" + (marked == 1 ? "" : "s")
                + " marked reviewed (still correct after the English changed)";
    }

    private static String shown(String name) {
        return isBlank(name) ? "(the app's own name)" : "\"" + name + "\"";
    }

    /** Without a second-language name its users see the English one; the app's own name only when both are blank. */
    private static String shownSecond(Map<String, String> name, String second) {
        return isBlank(name.get(second)) && !isBlank(name.get(EN)) ? "(the English name)" : shown(name.get(second));
    }

    private static boolean isBlank(String name) {
        return Objects.isNull(name) || name.isBlank();
    }

    /** The stored range a draft's eligibility was based on. */
    private static WorkflowEligibility.Range baseOf(WorkflowVersion draft) {
        Object stored = Objects.isNull(draft) || Objects.isNull(draft.getDetails()) ? null : draft.getDetails().get(ELIGIBILITY_BASE);
        Map<?, ?> base = stored instanceof Map<?, ?> map ? map : Map.of();
        return new WorkflowEligibility.Range(WorkflowEligibility.months(base.get("minAge")), WorkflowEligibility.months(base.get("maxAge")));
    }

    /** Writes the new age range into the workflow's rows of {@code clinical_workflow.conditions}; every other row stays. */
    private void writeEligibility(State state, Eligibility eligibility, Map<String, Object> lines, Long user) {
        List<Map<String, Object>> merged = WorkflowEligibility.merge(state.conditions(), eligibility.rows(),
                WorkflowEligibility.toRange(lines));
        try {
            int updated = conditionsRepository.updateConditions(eligibility.scope().workflowName(), JSON.writeValueAsString(merged), user);
            if (updated != 1) {
                throw new BadRequestException(BAD_REQUEST, "The clinical workflow " + eligibility.scope().workflowName()
                        + " was not found to update; fix the data first");
            }
        } catch (JacksonException e) {
            throw new IllegalStateException("Eligibility could not be written as JSON", e);
        }
    }

    /** Every builder language (English, then the server's second language), empty. */
    private Map<String, String> blankName() {
        return blankName(languages.codes());
    }

    /** These languages, empty, in order. */
    static Map<String, String> blankName(Collection<String> languages) {
        Map<String, String> out = new LinkedHashMap<>();
        languages.forEach(lang -> out.put(lang, ""));
        return out;
    }

    /**
     * The tile name the workflow's manifest gives phones today: {@code tile.labels}, or
     * {@code tile.subModules.<sub-module>.labels} for a tile shared by several workflows (RMNCH). Empty values when
     * the manifest has none or is missing.
     */
    private Map<String, String> manifestNameOf(WorkflowCatalog.Entry entry) {
        Map<String, String> out = blankName();
        if (!entry.hasTile()) {
            return out;
        }
        Map<String, Object> manifest = manifestRepository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .map(ClinicalWorkflowManifest::getManifest)
                .filter(m -> Objects.nonNull(m) && entry.manifestSlug().equals(String.valueOf(m.get(SLUG))))
                .findFirst().orElse(Map.of());
        Map<String, Object> tile = copy(manifest.get(TILE));
        Map<String, Object> holder = Objects.isNull(entry.labelKey()) ? tile
                : copy(copy(tile.get(SUB_MODULES)).get(entry.labelKey()));
        copy(holder.get(LABELS)).forEach((lang, value) -> {
            if (out.containsKey(lang) && Objects.nonNull(value)) {
                out.put(lang, String.valueOf(value).trim());
            }
        });
        return out;
    }

    /** The manifest phones read for this workflow; publishing a display name needs it. */
    private ClinicalWorkflowManifest manifestOf(WorkflowCatalog.Entry entry) {
        if (!entry.hasTile()) {
            return null;
        }
        return manifestRepository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .filter(m -> Objects.nonNull(m.getManifest()) && entry.manifestSlug().equals(String.valueOf(m.getManifest().get(SLUG))))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(BAD_REQUEST, "No workflow manifest " + entry.manifestSlug()
                        + " for " + entry.name() + "; the display name cannot reach the app. Fix the data first."));
    }

    /**
     * Writes the display name into the manifest's {@code tile} block, the shape agreed for the app (UHIS-3835):
     * {@code tile.labels} for a workflow with its own manifest, {@code tile.subModules.<sub-module>.labels} for one
     * sharing the RMNCH tile, keyed by the app's sub-module ids ({@code anc}, {@code pncMother}, {@code pncChild}).
     * A blank name removes the label, so the app keeps its own. Only {@code tile} changes (other keys in it, such as a
     * future {@code iconKey}, are kept); the manifest version moves so phones take it on their next sync.
     */
    private void writeLabel(WorkflowCatalog.Entry entry, ClinicalWorkflowManifest row, Map<String, String> name) {
        Map<String, Object> manifest = new LinkedHashMap<>(row.getManifest());
        Map<String, String> label = new LinkedHashMap<>();
        name.forEach((lang, value) -> {
            if (!value.isBlank()) {
                label.put(lang, value);
            }
        });
        Map<String, Object> tile = copy(manifest.get(TILE));
        if (Objects.isNull(entry.labelKey())) {
            putOrRemove(tile, LABELS, label);
        } else {
            Map<String, Object> subModules = copy(tile.get(SUB_MODULES));
            Map<String, Object> subModule = copy(subModules.get(entry.labelKey()));
            putOrRemove(subModule, LABELS, label);
            putOrRemove(subModules, entry.labelKey(), subModule);
            putOrRemove(tile, SUB_MODULES, subModules);
        }
        putOrRemove(manifest, TILE, tile);
        row.setManifest(manifest);
        row.setManifestVersion(Objects.isNull(row.getManifestVersion()) ? 1 : row.getManifestVersion() + 1);
        manifestRepository.save(row);
    }

    private static Map<String, Object> copy(Object value) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            map.forEach((k, v) -> out.put(String.valueOf(k), v));
        }
        return out;
    }

    private static void putOrRemove(Map<String, Object> target, String key, Map<String, ?> value) {
        if (value.isEmpty()) {
            target.remove(key);
        } else {
            target.put(key, value);
        }
    }

    private static Long currentUserId() {
        return Objects.nonNull(UserContextHolder.getUserDto()) ? UserContextHolder.getUserDto().getId() : null;
    }

    /** Who last saved a draft (the entity sets {@code updated_by} on every save). */
    private static Long authorOf(FormDefinition row) {
        return Objects.nonNull(row.getUpdatedBy()) ? row.getUpdatedBy() : row.getCreatedBy();
    }

    private static Date lastSaved(FormDefinition row) {
        return Objects.nonNull(row.getUpdatedAt()) ? row.getUpdatedAt() : row.getCreatedAt();
    }


    private static Set<Long> idsOf(Collection<WorkflowVersion> versions) {
        Set<Long> ids = new LinkedHashSet<>();
        versions.stream().map(WorkflowVersion::getPublishedBy).filter(Objects::nonNull).forEach(ids::add);
        return ids;
    }

    /** Display names of these users, in one query. */
    private Map<Long, String> names(Set<Long> ids) {
        Map<Long, String> out = new HashMap<>();
        if (ids.isEmpty()) {
            return out;
        }
        List<Object[]> found = definitionRepository.userNames(ids);
        if (Objects.nonNull(found)) {
            for (Object[] row : found) {
                if (Objects.nonNull(row[0]) && Objects.nonNull(row[1]) && !String.valueOf(row[1]).isBlank()) {
                    out.put(((Number) row[0]).longValue(), String.valueOf(row[1]));
                }
            }
        }
        return out;
    }

    private static String nameOf(Long id, Map<Long, String> names) {
        if (Objects.isNull(id)) {
            return "another administrator";
        }
        return names.getOrDefault(id, "user " + id);
    }

    private static String iso(Date date) {
        return Objects.isNull(date) ? null : date.toInstant().toString();
    }
}
