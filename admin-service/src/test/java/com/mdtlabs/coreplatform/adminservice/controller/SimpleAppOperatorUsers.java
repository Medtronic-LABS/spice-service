package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;

/** The authenticated user of the SimpleApp operator controller tests (the controllers check the role before the body). */
final class SimpleAppOperatorUsers {

    static final String SUPER_ADMIN = "SUPER_ADMIN";
    static final String NURSE = "NURSE";
    /** Larger than every operator API's body limit: a refusal with 403 rather than 413 shows the body was not read first. */
    static final String OVERSIZED_BODY = "{\"reason\":\"" + "x".repeat(40_000) + "\"}";

    private SimpleAppOperatorUsers() {
    }

    static void signIn(String roleName) {
        UserContextDTO user = new UserContextDTO();
        user.setUsername("operator@test.com");
        user.setId(1L);
        Role role = new Role();
        role.setName(roleName);
        user.setRoles(List.of(role));
        UserContextHolder.setUserDto(user);
    }

    static void signOut() {
        UserContextHolder.setUserDto(null);
    }
}
