package com.mdtlabs.coreplatform.adminservice.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.adminservice.repository.UserRepository;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;

@ExtendWith(MockitoExtension.class)
class SuperUserGuardTest {

    @InjectMocks
    private SuperUserGuard superUserGuard;

    @Mock
    private UserRepository userRepository;

    @Test
    void assertNotSuperUserTarget_throwsWhenSuperUser() {
        when(userRepository.existsByIdAndRoles_NameAndIsDeletedFalseAndIsActiveTrue(1L, Constants.ROLE_SUPER_USER))
                .thenReturn(true);

        assertThrows(DataNotAcceptableException.class, () -> superUserGuard.assertNotSuperUserTarget(1L));
    }

    @Test
    void assertNotSuperUserTarget_passesWhenNotSuperUser() {
        when(userRepository.existsByIdAndRoles_NameAndIsDeletedFalseAndIsActiveTrue(2L, Constants.ROLE_SUPER_USER))
                .thenReturn(false);

        assertDoesNotThrow(() -> superUserGuard.assertNotSuperUserTarget(2L));
        verify(userRepository).existsByIdAndRoles_NameAndIsDeletedFalseAndIsActiveTrue(2L, Constants.ROLE_SUPER_USER);
    }

    @Test
    void assertNotSuperUserTarget_skipsCheckWhenUserIdNull() {
        assertDoesNotThrow(() -> superUserGuard.assertNotSuperUserTarget(null));
    }
}
