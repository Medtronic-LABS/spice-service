package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowRulesDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowRulesEditDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;

/** UHIS-3410: the admin edits the rules block of a manifest; everything else in the manifest stays as it was. */
class WorkflowRulesAdminServiceTest {

    private final ClinicalWorkflowManifestRepository manifests = mock(ClinicalWorkflowManifestRepository.class);
    private final ConfigVersionService version = mock(ConfigVersionService.class);
    private final WorkflowPermissionService permissions = mock(WorkflowPermissionService.class);
    private final WorkflowRulesAdminService service =
            new WorkflowRulesAdminService(manifests, version, new WorkflowBuilderFeature(false), permissions);

    private ClinicalWorkflowManifest rmnch;

    @BeforeEach
    void setUp() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setIsSuperUser(true);
        UserContextHolder.setUserDto(user);
        rmnch = row("rmnch");
        when(manifests.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(rmnch, row("ncd")));
        when(manifests.save(any(ClinicalWorkflowManifest.class))).thenAnswer(call -> call.getArgument(0));
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static ClinicalWorkflowManifest row(String slug) {
        ClinicalWorkflowManifest row = new ClinicalWorkflowManifest();
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("slug", slug);
        manifest.put("listFilters", List.of("PREGNANT_WOMEN"));
        row.setManifest(manifest);
        row.setManifestVersion(1);
        return row;
    }

    private static WorkflowRulesEditDTO edit(Map<String, Object> rules) {
        WorkflowRulesEditDTO dto = new WorkflowRulesEditDTO();
        dto.setRules(rules);
        return dto;
    }

    @Test
    void listHasOnlyEditableWorkflowsThatHaveAManifestWithTheirDefaults() {
        List<WorkflowRulesDTO> list = service.list();

        assertEquals(List.of("rmnch"), list.stream().map(WorkflowRulesDTO::getWorkflow).toList());
        assertTrue(list.get(0).getRules().isEmpty());
        assertEquals(42, list.get(0).getDefaults().get("postnatalWindowDays"));
    }

    @Test
    void aSavedRuleIsWrittenIntoTheManifestThenTheVersionMoves() {
        WorkflowRulesDTO saved = service.update("rmnch", edit(Map.of("postnatalWindowDays", 30)));

        assertEquals(Map.of("postnatalWindowDays", 30), saved.getRules());
        assertEquals(List.of("PREGNANT_WOMEN"), rmnch.getManifest().get("listFilters"));
        assertEquals(2, rmnch.getManifestVersion());
        InOrder order = inOrder(manifests, version);
        order.verify(manifests).save(rmnch);
        order.verify(version).bump();
    }

    @Test
    void savingTheSameRulesAgainDoesNothing() {
        service.update("rmnch", edit(Map.of("postnatalWindowDays", 30)));
        org.mockito.Mockito.clearInvocations(manifests, version);

        service.update("rmnch", edit(Map.of("postnatalWindowDays", 30)));

        verify(manifests, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void anInvalidSaveChangesNothing() {
        var editInput = edit(Map.of("postnatalWindowDays", 3));
        assertThrows(BadRequestException.class, () -> service.update("rmnch", editInput));
        assertThrows(BadRequestException.class, () -> service.update("rmnch", null));
        var editInput2 = edit(Map.of());
        assertThrows(BadRequestException.class, () -> service.update("ncd", editInput2));
        verify(manifests, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void aWorkflowWithoutAManifestRowIsNotFound() {
        var editInput = edit(Map.of("lmpThresholdDays", 40));
        assertThrows(DataNotFoundException.class, () -> service.update("pwProfile", editInput));
    }

    @Test
    void whileTheWorkflowBuilderIsOnRulesCanBeReadButNotSaved() {
        WorkflowRulesAdminService builderOn =
                new WorkflowRulesAdminService(manifests, version, new WorkflowBuilderFeature(true), permissions);

        assertEquals(1, builderOn.list().size());
        verify(permissions).require(WorkflowPermissionService.VIEW);
        var editInput = edit(Map.of("postnatalWindowDays", 30));
        assertThrows(DataConflictException.class, () -> builderOn.update("rmnch", editInput));
        verify(manifests, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void onlyAnAdminMayReadOrWrite() {
        UserContextDTO sk = new UserContextDTO();
        sk.setId(2L);
        sk.setIsSuperUser(false);
        UserContextHolder.setUserDto(sk);

        assertThrows(ForbiddenException.class, service::list);
        var editInput = edit(Map.of("postnatalWindowDays", 30));
        assertThrows(ForbiddenException.class, () -> service.update("rmnch", editInput));
        verify(manifests, never()).save(any());
    }

    @Test
    void whileTheWorkflowBuilderIsOnAProgramAdminWhoMayViewWorkflowsReadsTheRules() {
        UserContextDTO programAdmin = new UserContextDTO();
        programAdmin.setId(3L);
        programAdmin.setIsSuperUser(false);
        UserContextHolder.setUserDto(programAdmin);
        WorkflowRulesAdminService builderOn =
                new WorkflowRulesAdminService(manifests, version, new WorkflowBuilderFeature(true), permissions);

        assertEquals(1, builderOn.list().size());
        var editInput = edit(Map.of("postnatalWindowDays", 30));
        assertThrows(ForbiddenException.class, () -> builderOn.update("rmnch", editInput));
    }

    @Test
    void whileTheWorkflowBuilderIsOnSomeoneWhoMayNotViewWorkflowsCannotReadTheRules() {
        doThrow(ForbiddenException.class).when(permissions).require(WorkflowPermissionService.VIEW);
        WorkflowRulesAdminService builderOn =
                new WorkflowRulesAdminService(manifests, version, new WorkflowBuilderFeature(true), permissions);

        assertThrows(ForbiddenException.class, builderOn::list);
    }
}
