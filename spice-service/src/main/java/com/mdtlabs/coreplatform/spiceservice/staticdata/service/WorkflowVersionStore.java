package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;
import com.mdtlabs.coreplatform.spiceservice.common.model.WorkflowVersion;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormDefinitionRepository;

/**
 * Workflow Builder V1: keeps a workflow's versions in the Phase 1 table {@code form_definition} (Tech Spec F5 and 7.3:
 * "generalise the status column across config rows"), so the builder adds no table of its own. A workflow is one
 * more config row beside its forms, with form type {@code workflow:<key>} (for example {@code workflow:anc}) and the
 * same DRAFT / PUBLISHED / ARCHIVED status, version number, publisher and the Phase 1 indexes (one draft, one
 * published). Its {@code form_input} holds {@code {"formVersions": {...}, "details": {...}, "changes": [...]}}.
 * <p>
 * No phone ever gets such a row: {@code /static-data/form-data} only reads the form types of a workflow, never
 * {@code workflow:} ones. The draft row has version 0 in the table (the column is not nullable) and no version here.
 */
@Component
public class WorkflowVersionStore {

    /** The form type prefix of a workflow's own rows. */
    public static final String PREFIX = "workflow:";
    private static final int DRAFT_VERSION = 0;
    private static final String FORM_VERSIONS = "formVersions";
    private static final String DETAILS = "details";
    private static final String CHANGES = "changes";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final FormDefinitionRepository repository;

    public WorkflowVersionStore(FormDefinitionRepository repository) {
        this.repository = repository;
    }

    /** Every row of a workflow (draft, live and archived), newest version first, the draft last. */
    public List<WorkflowVersion> findByWorkflowKeyAndIsDeletedFalseOrderByVersionDesc(String workflowKey) {
        return repository.findByFormTypeAndIsDeletedFalseOrderByVersionDesc(PREFIX + workflowKey).stream()
                .map(row -> toVersion(workflowKey, row)).toList();
    }

    /**
     * Saves {@code version}. A version read earlier ({@code id} set) is refused with
     * {@link ObjectOptimisticLockingFailureException} when its row was changed or removed since it was read, so a
     * stale save cannot overwrite someone else's change (or turn a just-published row back into a draft).
     */
    public WorkflowVersion saveAndFlush(WorkflowVersion version) {
        FormDefinition row = Objects.isNull(version.getId()) ? new FormDefinition() : current(version);
        row.setFormType(PREFIX + version.getWorkflowKey());
        row.setVersion(Objects.isNull(version.getVersion()) ? DRAFT_VERSION : version.getVersion());
        row.setStatus(version.getStatus());
        row.setFormInput(write(version));
        row.setPublishedBy(version.getPublishedBy());
        row.setPublishedAt(version.getPublishedAt());
        if (Objects.nonNull(version.getCreatedBy())) {
            row.setCreatedBy(version.getCreatedBy());
        }
        if (Objects.nonNull(version.getUpdatedBy())) {
            row.setUpdatedBy(version.getUpdatedBy());
        }
        return toVersion(version.getWorkflowKey(), repository.saveAndFlush(row));
    }

    /** Deletes {@code version}; refused like {@link #saveAndFlush} when its row changed since it was read. */
    public void delete(WorkflowVersion version) {
        if (Objects.nonNull(version) && Objects.nonNull(version.getId())) {
            repository.delete(current(version));
        }
    }

    /** The row of {@code version} as stored now, when it is still the one that was read. */
    private FormDefinition current(WorkflowVersion version) {
        FormDefinition row = repository.findById(version.getId())
                .orElseThrow(() -> new ObjectOptimisticLockingFailureException(FormDefinition.class, version.getId()));
        if (!Objects.equals(row.getLockVersion(), version.getLockVersion())) {
            throw new ObjectOptimisticLockingFailureException(FormDefinition.class, version.getId());
        }
        return row;
    }

    public void flush() {
        repository.flush();
    }

    static WorkflowVersion toVersion(String workflowKey, FormDefinition row) {
        Map<String, Object> body = read(row.getFormInput());
        WorkflowVersion version = new WorkflowVersion();
        version.setId(row.getId());
        version.setWorkflowKey(workflowKey);
        version.setStatus(row.getStatus());
        version.setVersion(WorkflowVersion.STATUS_DRAFT.equals(row.getStatus()) ? null : row.getVersion());
        version.setFormVersions(MAPPER.convertValue(body.getOrDefault(FORM_VERSIONS, Map.of()),
                new TypeReference<LinkedHashMap<String, Integer>>() { }));
        version.setDetails(MAPPER.convertValue(body.getOrDefault(DETAILS, Map.of()),
                new TypeReference<LinkedHashMap<String, Object>>() { }));
        version.setChanges(MAPPER.convertValue(body.getOrDefault(CHANGES, List.of()),
                new TypeReference<ArrayList<String>>() { }));
        version.setPublishedBy(row.getPublishedBy());
        version.setPublishedAt(row.getPublishedAt());
        version.setCreatedBy(row.getCreatedBy());
        version.setUpdatedBy(row.getUpdatedBy());
        version.setCreatedAt(row.getCreatedAt());
        version.setUpdatedAt(row.getUpdatedAt());
        version.setLockVersion(row.getLockVersion());
        return version;
    }

    static String write(WorkflowVersion version) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(FORM_VERSIONS, Objects.isNull(version.getFormVersions()) ? Map.of() : version.getFormVersions());
        body.put(DETAILS, Objects.isNull(version.getDetails()) ? Map.of() : version.getDetails());
        body.put(CHANGES, Objects.isNull(version.getChanges()) ? List.of() : version.getChanges());
        try {
            return MAPPER.writeValueAsString(body);
        } catch (JacksonException e) {
            throw new IllegalStateException("Cannot store the workflow version of " + version.getWorkflowKey(), e);
        }
    }

    private static Map<String, Object> read(String json) {
        if (Objects.isNull(json) || json.isBlank()) {
            return Map.of();
        }
        try {
            return MAPPER.readValue(json, new TypeReference<LinkedHashMap<String, Object>>() { });
        } catch (JacksonException e) {
            throw new IllegalStateException("A stored workflow version cannot be read", e);
        }
    }
}
