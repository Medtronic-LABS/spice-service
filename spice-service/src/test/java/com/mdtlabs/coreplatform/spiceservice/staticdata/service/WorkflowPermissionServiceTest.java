package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.WorkflowPermissionRepository;

/** UHIS-3824 (WB1-B6): a user holds the keys of their roles; a super user holds every builder key. */
class WorkflowPermissionServiceTest {

    private final WorkflowPermissionRepository repository = mock(WorkflowPermissionRepository.class);
    private final WorkflowPermissionService service = new WorkflowPermissionService(repository);

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static void signIn(boolean superUser, String... roles) {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setIsSuperUser(superUser);
        user.setRoles(java.util.Arrays.stream(roles).map(name -> {
            Role role = new Role();
            role.setName(name);
            return role;
        }).toList());
        UserContextHolder.setUserDto(user);
    }

    @Test
    void aUserHoldsTheKeysOfTheApisTheirRolesMayCall() {
        signIn(false, "HO", "TRANSLATOR");
        // api_role_permission rows: the details draft API alone grants no key
        when(repository.apisOfRoles(Set.of("HO", "TRANSLATOR"))).thenReturn(List.of("GET /workflow-builder/workflows",
                "PUT /workflow-builder/workflows/{key}/translations", "PUT /workflow-builder/workflows/{key}/details/draft"));

        assertEquals(Set.of("workflow.translate", "workflow.view"), service.keys());
        assertDoesNotThrow(() -> service.require("workflow.view"));
        assertDoesNotThrow(() -> service.requireAny("workflow.edit", "workflow.translate"));
        ForbiddenException refused = assertThrows(ForbiddenException.class, () -> service.require("workflow.publish"));
        assertEquals("You need the permission workflow.publish for this", refused.getMessage());
    }

    @Test
    void aSuperUserHoldsEveryBuilderKeyWithoutALookup() {
        signIn(true);

        assertEquals(Set.of("workflow.view", "workflow.edit", "workflow.translate", "workflow.publish"), service.keys());
        verify(repository, never()).apisOfRoles(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void noUserOrNoRolesMeansNoKeys() {
        assertEquals(Set.of(), service.keys());
        signIn(false);
        assertEquals(Set.of(), service.keys());
        assertThrows(ForbiddenException.class, () -> service.requireAny("workflow.edit", "workflow.translate"));
    }
}
