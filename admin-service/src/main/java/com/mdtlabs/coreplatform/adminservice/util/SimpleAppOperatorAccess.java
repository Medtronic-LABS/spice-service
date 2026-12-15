package com.mdtlabs.coreplatform.adminservice.util;

import java.util.List;

import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

/**
 * <p>
 * The SimpleApp operator APIs are SUPER_ADMIN only. {@code api_role_permission} alone does not enforce that, because the
 * authentication filter lets mobile and web field roles bypass the permission table; so every operator call checks the
 * authenticated user's roles here as well.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 27, 2026
 */
public final class SimpleAppOperatorAccess {

    private SimpleAppOperatorAccess() {
    }

    /**
     * @return the authenticated user's username (the actor recorded in the audit), cut to {@code maxActorLength}
     * @throws SimpleAppIntegrationException 403 when the user is not a SUPER_ADMIN
     */
    public static String requireSuperAdmin(int maxActorLength) {
        UserContextDTO user = UserContextHolder.getUserDto();
        List<RoleDTO> roles = user == null ? null : user.getRoles();
        boolean superAdmin = roles != null && roles.stream().anyMatch(role -> role != null && Constants.ROLE_SUPER_ADMIN.equals(role.getName()));
        if (!superAdmin) {
            throw new SimpleAppIntegrationException(HttpStatus.FORBIDDEN, SimpleAppIntegrationConstants.ERR_FORBIDDEN,
                    "Only a " + Constants.ROLE_SUPER_ADMIN + " may use the SimpleApp operator APIs");
        }
        String username = user.getUsername() == null ? "" : user.getUsername();
        return username.length() > maxActorLength ? username.substring(0, maxActorLength) : username;
    }
}
