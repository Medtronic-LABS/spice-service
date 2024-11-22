package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertNotNull;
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
        TestDataProvider.init();
        Designation designation = TestDataProvider.getDesignation();

        //when
        TestDataProvider.getStaticMock();
        when(designationRepository.getAllDesignations(TestConstants.ONE, 1000l)).thenReturn(List.of(designation));

        //then
        List<Designation> designationResponse = designationServiceImpl.getAllDesignation(TestConstants.ONE);
        assertNotNull(designationResponse);
        TestDataProvider.cleanUp();
    }
}
