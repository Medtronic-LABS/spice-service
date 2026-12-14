package com.mdtlabs.coreplatform.adminservice.util;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleAppOperatorAccessTest {

    @AfterEach
    void clear() {
        UserContextHolder.setUserDto(null);
    }

    private static void login(String username, String... roles) {
        UserContextDTO user = new UserContextDTO();
        user.setUsername(username);
        user.setId(1L);
        List<Role> list = new ArrayList<>();
        for (String name : roles) {
            Role role = new Role();
            role.setName(name);
            list.add(role);
        }
        user.setRoles(list);
        UserContextHolder.setUserDto(user);
    }

    @Test
    void aSuperAdminPasses_andIsTheActor_cutToTheColumn() {
        login("u".repeat(30), "NURSE", "SUPER_ADMIN");

        assertThat(SimpleAppOperatorAccess.requireSuperAdmin(10)).isEqualTo("u".repeat(10));
    }

    @Test
    void anyOtherRole_orNoUser_isForbidden() {
        login("nurse01", "NURSE", "SPICE_SK");
        assertForbidden();

        UserContextHolder.setUserDto(null);
        assertForbidden();

        UserContextDTO noRoles = new UserContextDTO();
        UserContextHolder.setUserDto(noRoles);
        assertForbidden();
    }

    private static void assertForbidden() {
        assertThatThrownBy(() -> SimpleAppOperatorAccess.requireSuperAdmin(200))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(e.getCode()).isEqualTo(SimpleAppIntegrationConstants.ERR_FORBIDDEN);
                });
    }
}
