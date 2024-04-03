package com.mdtlabs.coreplatform.adminservice.controller;

import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityTypes;
import com.mdtlabs.coreplatform.adminservice.service.DataService;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;

@ExtendWith(MockitoExtension.class)
public class DataControllerTest {

    @InjectMocks
    private DataContoller dataContoller;

    @Mock
    private DataService dataService;

    @Test
    void getVillages() {
        DataRequestDTO request = new DataRequestDTO();
        List<VillageDTO> villages = List.of(new VillageDTO());
        when(dataService.getVillages(request)).thenReturn(villages);

        SuccessResponse<VillageDTO> response = dataContoller.getVillages(request);
        assertNotNull(response);    
    }

    @Test
    void getChiefdoms() {
        DataRequestDTO request = new DataRequestDTO();
        List<ChiefdomDTO> chiefdoms = List.of(new ChiefdomDTO());
        when(dataService.getChiefDoms(request)).thenReturn(chiefdoms);

        SuccessResponse<ChiefdomDTO> response = dataContoller.getChiefdoms(request);
        assertNotNull(response);    
    }

    @Test
    void getDistricts() {
        DataRequestDTO request = new DataRequestDTO();
        List<DistrictDTO> districts = List.of(new DistrictDTO());
        when(dataService.getDistricts(request)).thenReturn(districts);

        SuccessResponse<DistrictDTO> response = dataContoller.getDistricts(request);
        assertNotNull(response);    
    }

    @Test
    void getRegionDetails() {
        ResponseListDTO<Map<String, Object>> regionDetails = new ResponseListDTO<>();
        SearchRequestDTO request = new SearchRequestDTO();

        when(dataService.getRegionDetails(request)).thenReturn(regionDetails);

        SuccessResponse<Map<String, Object>> response = dataContoller.getRegionDetails(request);
        assertNotNull(response);    
    }

    @Test
    void getHealthFacilityTypes() {
        List<HealthFacilityTypes> healthFacilityTypes = new ArrayList<>();

        when(dataService.getHealthFacilityTypes()).thenReturn(healthFacilityTypes);

        SuccessResponse<HealthFacilityTypes> response = dataContoller.getHealthFacilityTypes();
        assertNotNull(response);
    } 

    @Test
    void getVillagesByDistrict() {
        DataRequestDTO request = new DataRequestDTO();
        List<VillageDTO> villages = List.of(new VillageDTO());
        when(dataService.getVillages(request)).thenReturn(villages);

        List<VillageDTO> response = dataContoller.getVillagesByDistrict(request);
        assertNotNull(response);    
    }
}
