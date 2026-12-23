package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.WorkflowPermissionRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.ClinicalFormAdminService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowCatalog;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowPermissionService;

class ClinicalFormAdminControllerTest {

    private final ClinicalFormAdminService service = mock(ClinicalFormAdminService.class);
    private final WorkflowPermissionService permissions = new WorkflowPermissionService(mock(WorkflowPermissionRepository.class));
    private final ClinicalFormAdminController controller = new ClinicalFormAdminController(service, permissions);

    @AfterEach
    void signOut() {
        UserContextHolder.clear();
    }

    private static void signIn(boolean superUser) {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setIsSuperUser(superUser);
        UserContextHolder.setUserDto(user);
    }

    @Test
    void theWorkflowListNeedsTheBuilderViewPermission() {
        signIn(false);

        assertThrows(ForbiddenException.class, controller::workflows);
        verify(service, never()).workflows();
    }

    @Test
    void withTheViewPermissionTheWorkflowListIsSent() {
        signIn(true);
        when(service.workflows()).thenReturn(List.<WorkflowCatalog.Entry>of());

        assertEquals(HttpStatus.OK, controller.workflows().getStatusCode());
        verify(service).workflows();
    }
}
