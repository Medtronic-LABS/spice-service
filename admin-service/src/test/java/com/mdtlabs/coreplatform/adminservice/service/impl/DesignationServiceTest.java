package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.adminservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.adminservice.repository.DesignationRepository;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Designation;


/**
 * <p>
 * This class has the test methods for Designation service implementation.
 * </p>
 *
 * @author Divya S
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DesignationServiceTest {

    @InjectMocks
    private DesignationServiceImpl designationServiceImpl;

    @Mock
    private DesignationRepository designationRepository;

   // @Test
    void getAllDesignationTestThrowsException() {
        //given
        Designation designation = TestDataProvider.getDesignation();
        //when
        when(designationRepository.getAllDesignations(1L, 1000L)).thenThrow(DataNotFoundException.class);
        assertThrows(DataNotFoundException.class,() -> designationServiceImpl.getAllDesignation(1L));
    }

    @Test
    void getAllDesignationTest() {
        //given
        TestDataProvider.init();
        Designation designation = TestDataProvider.getDesignation();
        RoleDTO roleDTO = new RoleDTO();
        roleDTO.setSuiteAccessName(Constants.CLIENT_ADMIN);
        roleDTO.setLevel(1L);
        Role role = TestDataProvider.getRole();
        role.setSuiteAccessName(Constants.CLIENT_ADMIN);

        //when
        TestDataProvider.getStaticMock();
        when(designationRepository.getAllDesignations(1L, 1000L)).thenReturn(List.of(designation));
        designationServiceImpl.getAllDesignation(designation.getId());
        TestDataProvider.cleanUp();
    }
}
