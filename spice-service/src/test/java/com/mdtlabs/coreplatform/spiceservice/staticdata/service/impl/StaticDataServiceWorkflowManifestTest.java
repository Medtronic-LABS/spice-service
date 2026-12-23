package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowManifestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;

/** UHIS-3216: the manifests that go out with the clinical workflows in the form-data payload. */
class StaticDataServiceWorkflowManifestTest {

    private final ClinicalWorkflowManifestRepository repository = mock(ClinicalWorkflowManifestRepository.class);

    @BeforeEach
    void user() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L); // BaseEntity stamps createdBy from the context
        UserContextHolder.setUserDto(user);
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static ClinicalWorkflow workflow(long id) {
        ClinicalWorkflow workflow = new ClinicalWorkflow();
        workflow.setId(id);
        return workflow;
    }

    @Test
    void manifestIsSentForTheWorkflowsInThePayload() {
        ClinicalWorkflowManifest row = new ClinicalWorkflowManifest();
        row.setClinicalWorkflowId(7L);
        row.setManifest(Map.of("slug", "ncd"));
        row.setManifestVersion(1);
        when(repository.findByClinicalWorkflowIdInAndIsDeletedFalseAndIsActiveTrue(List.of(7L, 8L)))
                .thenReturn(List.of(row));

        List<WorkflowManifestDTO> manifests = StaticDataServiceImpl.manifestsFor(repository,
                List.of(workflow(7L), workflow(8L)), List.of());

        assertEquals(List.of(new WorkflowManifestDTO(7L, Map.of("slug", "ncd"), 1)), manifests);
    }

    @Test
    void noWorkflowsMeansNoQuery() {
        assertTrue(StaticDataServiceImpl.manifestsFor(repository, List.of(), List.of()).isEmpty());
        assertTrue(StaticDataServiceImpl.manifestsFor(repository, null, List.of()).isEmpty());
        verifyNoInteractions(repository);
    }

    @Test
    void workflowWithoutARowIsSimplyAbsent() {
        when(repository.findByClinicalWorkflowIdInAndIsDeletedFalseAndIsActiveTrue(anyCollection()))
                .thenReturn(List.of());

        assertTrue(StaticDataServiceImpl.manifestsFor(repository, List.of(workflow(103L)), List.of()).isEmpty());
    }
}
