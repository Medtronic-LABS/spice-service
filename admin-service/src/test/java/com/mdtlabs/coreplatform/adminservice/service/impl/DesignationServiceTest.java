package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;
import java.util.Set;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mockStatic;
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

    @Test
    void getAllDesignationTest() {
        //given
        MockedStatic<UserContextHolder> userContextHolderMockedStatic = mockStatic(UserContextHolder.class);
        UserDTO userDTO = com.mdtlabs.coreplatform.adminservice.util.TestDataProvider.getUserDTO();
        userDTO.setId(TestConstants.ONE);
        userDTO.setIsSuperUser(Boolean.FALSE);
        userDTO.setTenantId(TestConstants.ONE);
        Role role = new Role();
        role.setSuiteAccessName(Constants.CLIENT_WEB);
        role.setLevel(1L);
        userDTO.setRoles(Set.of(role));
        userContextHolderMockedStatic.when(UserContextHolder::getUserDto).thenReturn(userDTO);
        Designation designation = TestDataProvider.getDesignation();
        com.mdtlabs.coreplatform.adminservice.util.TestDataProvider.init();
        com.mdtlabs.coreplatform.adminservice.util.TestDataProvider.getStaticMock();

        //when
        when(designationRepository.getAllDesignations(TestConstants.ONE, TestConstants.ONE)).thenReturn(List.of(designation));

        //then
        List<Designation> designationResponse = designationServiceImpl.getAllDesignation(TestConstants.ONE);
        com.mdtlabs.coreplatform.adminservice.util.TestDataProvider.cleanUp();
        assertNotNull(designationResponse);
        userContextHolderMockedStatic.close();
    }
}
