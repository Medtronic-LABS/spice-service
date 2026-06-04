package com.mdtlabs.coreplatform.adminservice.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.adminservice.repository.UserRepository;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;

/**
 * Guards admin remove/deactivate flows from targeting super users (UHIS-1025).
 */
@Component
public class SuperUserGuard {

    private final UserRepository userRepository;

    @Autowired
    public SuperUserGuard(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Throws {@link DataNotAcceptableException} when the target user has the super user role.
     */
    public void assertNotSuperUserTarget(Long userId) {
        if (userId == null) {
            return;
        }
        boolean isSuperUser = userRepository.existsByIdAndRoles_NameAndIsDeletedFalseAndIsActiveTrue(
                userId,
                Constants.ROLE_SUPER_USER);
        if (isSuperUser) {
            throw new DataNotAcceptableException(2036);
        }
    }
}
