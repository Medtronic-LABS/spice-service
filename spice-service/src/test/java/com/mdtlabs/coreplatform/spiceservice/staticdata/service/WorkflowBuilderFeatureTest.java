package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.SuccessMessage;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.staticdata.controller.WorkflowListController;
import com.mdtlabs.coreplatform.spiceservice.staticdata.controller.WorkflowPermissionController;
import com.mdtlabs.coreplatform.spiceservice.staticdata.controller.WorkflowVersionController;

/** The Workflow Builder V1 switch: off by default, and off means the builder cannot be used at all. */
class WorkflowBuilderFeatureTest {

    private final WorkflowVersionService versions = mock(WorkflowVersionService.class);
    private final WorkflowPermissionService permissions = mock(WorkflowPermissionService.class);

    @Test
    void offRefusesWithNotFound() {
        WorkflowBuilderFeature off = new WorkflowBuilderFeature(false);
        assertFalse(off.isEnabled());
        assertThrows(DataNotFoundException.class, off::requireEnabled);
    }

    @Test
    void onLetsThrough() {
        WorkflowBuilderFeature on = new WorkflowBuilderFeature(true);
        assertTrue(on.isEnabled());
        assertDoesNotThrow(on::requireEnabled);
    }

    @Test
    void whileOffEveryBuilderApiAnswersNotFoundWithoutTouchingTheService() {
        WorkflowVersionController controller = new WorkflowVersionController(versions, new WorkflowBuilderFeature(false));

        assertThrows(DataNotFoundException.class, () -> controller.draft("anc"));
        assertThrows(DataNotFoundException.class, () -> controller.saveFormDraft("anc", "anc", null));
        assertThrows(DataNotFoundException.class, () -> controller.discardDraft("anc"));
        assertThrows(DataNotFoundException.class, () -> controller.publish("anc", null));
        assertThrows(DataNotFoundException.class, () -> controller.versions("anc"));
        assertThrows(DataNotFoundException.class, () -> controller.restore("anc", 1));
        assertThrows(DataNotFoundException.class, () -> controller.saveDetailsDraft("anc", null));
        var target = new WorkflowListController(versions, new WorkflowBuilderFeature(false));
        assertThrows(DataNotFoundException.class,
                target::workflows);
        verifyNoInteractions(versions);
    }

    @Test
    void whileOffThePermissionsSayDisabledWithNoKeys() {
        WorkflowPermissionController controller = new WorkflowPermissionController(permissions, new WorkflowBuilderFeature(false));

        SuccessMessage<?> body = (SuccessMessage<?>) controller.permissions().getBody();

        assertTrue(body.getEntityList().isEmpty());
        assertEquals(Map.of("enabled", false), body.getEntity());
        verifyNoInteractions(permissions);
    }

    @Test
    void whileOnThePermissionsCarryTheKeys() {
        when(permissions.keys()).thenReturn(Set.of(WorkflowPermissionService.VIEW));
        WorkflowPermissionController controller = new WorkflowPermissionController(permissions, new WorkflowBuilderFeature(true));

        SuccessMessage<?> body = (SuccessMessage<?>) controller.permissions().getBody();

        assertEquals(List.of(WorkflowPermissionService.VIEW), body.getEntityList());
        assertEquals(Map.of("enabled", true), body.getEntity());
    }
}
