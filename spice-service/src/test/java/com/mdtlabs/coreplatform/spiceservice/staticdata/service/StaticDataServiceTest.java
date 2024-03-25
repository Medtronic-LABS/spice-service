package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserTenantsContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.FormMetaRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MenuRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl.StaticDataServiceImpl;

@ExtendWith(MockitoExtension.class)
public class StaticDataServiceTest {

    @InjectMocks
    private StaticDataServiceImpl staticDataService;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @Mock
    private MenuRepository menuRepository;

    @Mock
    private FormMetaRepository formMetaRepository;

    @Test
    void getUserStaticData() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        StaticUserDataResponseDTO mockResponse = TestDataProvider.getStaticUserDataResponseDTO();
        List<HealthFacilityDTO> healthFacilityDTOs = List.of(TestDataProvider.getHealthFacilityDTO());
        ResponseEntity<UserResponseDTO> userResponse = new ResponseEntity<UserResponseDTO>(TestDataProvider.getUserResponseDTO(), HttpStatus.OK);
        Menu menu = TestDataProvider.getMenu();

        when(adminServiceApiInterface.getHealthFacilitiesByChiefdom(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), mockResponse.getDefaultHealthFacility().getChiefdom().getId())).thenReturn(healthFacilityDTOs);
        when(adminServiceApiInterface.getHealthFacilitiesByTenants(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), UserTenantsContextHolder.get())).thenReturn(healthFacilityDTOs);
        when(userServiceApiInterface.getUserVillages(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), UserContextHolder.getUserDto().getId())).thenReturn(userResponse);
        when(menuRepository.findByRoleName(UserContextHolder.getUserDto().getRoles().get(0).getName())).thenReturn(menu);

        StaticUserDataResponseDTO actualResponse = staticDataService.getUserStaticData();
        assertNotNull(actualResponse);
    }

    @Test
    void testGetWorkflowFormDataForStaticData() {
        List<FormMeta> formMetas = null;
        List<String> ids = List.of("iccm");
        List<FormMetaDTO> formMetaDTOs = List.of(new FormMetaDTO());

        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        MetaDTO response = staticDataService.getWorkflowFormDataForStaticData(ids);
        assertNotNull(response);
        assertEquals(new ArrayList<>(), response);

        formMetas = new ArrayList<>();
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        response = staticDataService.getWorkflowFormDataForStaticData(ids);
        assertNotNull(response);
        assertEquals(new ArrayList<>(), response);

        formMetas.add(new FormMeta());
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        response = staticDataService.getWorkflowFormDataForStaticData(ids);
        assertNotNull(response);
        assertEquals(formMetaDTOs, response);

    }

    

}
