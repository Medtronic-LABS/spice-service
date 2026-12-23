package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;
import com.mdtlabs.coreplatform.spiceservice.common.model.WorkflowVersion;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormDefinitionRepository;

/** A workflow's versions are kept as Phase 1 form_definition rows with form type workflow:&lt;key&gt;. */
class WorkflowVersionStoreTest {

    private final FormDefinitionRepository repository = mock(FormDefinitionRepository.class);
    private final WorkflowVersionStore store = new WorkflowVersionStore(repository);

    private static WorkflowVersion version(Integer number, String status) {
        WorkflowVersion version = new WorkflowVersion();
        version.setWorkflowKey("anc");
        version.setVersion(number);
        version.setStatus(status);
        version.setFormVersions(new LinkedHashMap<>(Map.of("anc", 3)));
        version.setDetails(new LinkedHashMap<>(Map.of("displayName", Map.of("en", "ANC", "bn", "এএনসি"))));
        version.setChanges(new ArrayList<>(List.of("anc: 1 label changed")));
        version.setPublishedBy(7L);
        version.setPublishedAt(new Date(1000));
        return version;
    }

    @Test
    void aPublishedVersionIsStoredAsAWorkflowRowAndReadBackUnchanged() {
        when(repository.saveAndFlush(any(FormDefinition.class))).thenAnswer(call -> {
            FormDefinition row = call.getArgument(0);
            row.setId(41L);
            return row;
        });

        WorkflowVersion saved = store.saveAndFlush(version(4, WorkflowVersion.STATUS_PUBLISHED));

        ArgumentCaptor<FormDefinition> row = ArgumentCaptor.forClass(FormDefinition.class);
        verify(repository).saveAndFlush(row.capture());
        assertEquals("workflow:anc", row.getValue().getFormType());
        assertEquals(4, row.getValue().getVersion());
        assertEquals("PUBLISHED", row.getValue().getStatus());
        assertEquals(7L, row.getValue().getPublishedBy());
        assertEquals(41L, saved.getId());
        assertEquals("anc", saved.getWorkflowKey());
        assertEquals(4, saved.getVersion());
        assertEquals(Map.of("anc", 3), saved.getFormVersions());
        assertEquals(Map.of("en", "ANC", "bn", "এএনসি"), saved.getDetails().get("displayName"));
        assertEquals(List.of("anc: 1 label changed"), saved.getChanges());
    }

    @Test
    void theDraftHasVersionZeroInTheTableAndNoVersionInTheBuilder() {
        when(repository.saveAndFlush(any(FormDefinition.class))).thenAnswer(call -> call.getArgument(0));

        WorkflowVersion saved = store.saveAndFlush(version(null, WorkflowVersion.STATUS_DRAFT));

        ArgumentCaptor<FormDefinition> row = ArgumentCaptor.forClass(FormDefinition.class);
        verify(repository).saveAndFlush(row.capture());
        assertEquals(0, row.getValue().getVersion());
        assertNull(saved.getVersion());
        verify(repository, never()).findById(any());
    }

    @Test
    void anExistingRowIsUpdatedInPlace() {
        FormDefinition existing = new FormDefinition();
        existing.setId(9L);
        existing.setFormType("workflow:anc");
        when(repository.findById(9L)).thenReturn(Optional.of(existing));
        when(repository.saveAndFlush(any(FormDefinition.class))).thenAnswer(call -> call.getArgument(0));
        WorkflowVersion archived = version(3, WorkflowVersion.STATUS_ARCHIVED);
        archived.setId(9L);

        store.saveAndFlush(archived);

        verify(repository).saveAndFlush(existing);
        assertEquals("ARCHIVED", existing.getStatus());
    }

    @Test
    void onlyTheWorkflowsOwnRowsAreRead() {
        FormDefinition row = new FormDefinition();
        row.setId(5L);
        row.setFormType("workflow:anc");
        row.setVersion(2);
        row.setStatus("PUBLISHED");
        row.setFormInput("{\"formVersions\":{\"anc\":2},\"details\":{},\"changes\":[\"First version\"]}");
        when(repository.findByFormTypeAndIsDeletedFalseOrderByVersionDesc("workflow:anc")).thenReturn(List.of(row));

        List<WorkflowVersion> found = store.findByWorkflowKeyAndIsDeletedFalseOrderByVersionDesc("anc");

        assertEquals(1, found.size());
        assertEquals(2, found.get(0).getVersion());
        assertEquals(Map.of("anc", 2), found.get(0).getFormVersions());
        assertEquals(List.of("First version"), found.get(0).getChanges());
        verify(repository, never()).findByFormTypeAndIsDeletedFalseOrderByVersionDesc("anc");
    }

    @Test
    void deletingRemovesTheRowItRead() {
        FormDefinition row = new FormDefinition();
        row.setId(12L);
        row.setLockVersion(3L);
        when(repository.findById(12L)).thenReturn(Optional.of(row));
        WorkflowVersion draft = version(null, WorkflowVersion.STATUS_DRAFT);
        draft.setId(12L);
        draft.setLockVersion(3L);

        store.delete(draft);
        store.delete(version(null, WorkflowVersion.STATUS_DRAFT));

        verify(repository).delete(row);
        verify(repository, never()).deleteById(any());
    }

    @Test
    void aRowChangedSinceItWasReadIsNeitherSavedNorDeleted() {
        // someone published the draft in between: the row is now PUBLISHED with a newer lock version
        FormDefinition published = new FormDefinition();
        published.setId(12L);
        published.setStatus(WorkflowVersion.STATUS_PUBLISHED);
        published.setLockVersion(4L);
        when(repository.findById(12L)).thenReturn(Optional.of(published));
        WorkflowVersion stale = version(null, WorkflowVersion.STATUS_DRAFT);
        stale.setId(12L);
        stale.setLockVersion(3L);

        assertThrows(ObjectOptimisticLockingFailureException.class, () -> store.saveAndFlush(stale));
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> store.delete(stale));
        assertEquals(WorkflowVersion.STATUS_PUBLISHED, published.getStatus());
        verify(repository, never()).saveAndFlush(any());
        verify(repository, never()).delete(any(FormDefinition.class));
    }

    @Test
    void aRowRemovedSinceItWasReadIsNotCreatedAgain() {
        when(repository.findById(12L)).thenReturn(Optional.empty());
        WorkflowVersion stale = version(null, WorkflowVersion.STATUS_DRAFT);
        stale.setId(12L);
        stale.setLockVersion(0L);

        assertThrows(ObjectOptimisticLockingFailureException.class, () -> store.saveAndFlush(stale));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void theLockVersionIsReadWithTheRow() {
        FormDefinition row = new FormDefinition();
        row.setId(5L);
        row.setFormType("workflow:anc");
        row.setStatus(WorkflowVersion.STATUS_PUBLISHED);
        row.setVersion(2);
        row.setLockVersion(7L);
        when(repository.findByFormTypeAndIsDeletedFalseOrderByVersionDesc("workflow:anc")).thenReturn(List.of(row));

        assertEquals(7L, store.findByWorkflowKeyAndIsDeletedFalseOrderByVersionDesc("anc").get(0).getLockVersion());
    }
}
