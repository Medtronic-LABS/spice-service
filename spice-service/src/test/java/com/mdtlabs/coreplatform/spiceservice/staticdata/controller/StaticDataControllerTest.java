package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

import com.mdtlabs.coreplatform.spiceservice.common.dto.*;
import com.mdtlabs.coreplatform.spiceservice.common.model.Frequency;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mockito;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;

/**
 * <p>
 * StaticDataControllerTest class used to test all possible positive
 * and negative cases for all methods and conditions used in StaticDataController class.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on july 03 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StaticDataControllerTest {

    @InjectMocks
    StaticDataController staticDataController;

    @Mock
    private StaticDataService staticDataService;

    @Mock
    private ConfigVersionService configVersionService;

    private static <E> E entity(SuccessResponse<?> response, Class<E> type) {
        return type.cast(((com.mdtlabs.coreplatform.commonservice.common.SuccessMessage<?>) response.getBody()).getEntity());
    }

    @Test
    void userDataCarriesConfigVersionWhenEnabled() {
        when(staticDataService.getUserStaticData()).thenReturn(new StaticUserDataResponseDTO());
        when(configVersionService.currentOrLastKnown()).thenReturn(OptionalLong.of(9));
        Assertions.assertEquals(9L, entity(staticDataController.getUserStatiCData(), StaticUserDataResponseDTO.class).getConfigVersion());
    }

    @Test
    void userDataOmitsConfigVersionWhenDisabled() {
        when(staticDataService.getUserStaticData()).thenReturn(new StaticUserDataResponseDTO());
        when(configVersionService.currentOrLastKnown()).thenReturn(OptionalLong.empty());
        Assertions.assertNull(entity(staticDataController.getUserStatiCData(), StaticUserDataResponseDTO.class).getConfigVersion());
    }

    @Test
    void configVersionEndpoint() {
        when(configVersionService.currentOrLastKnown()).thenReturn(OptionalLong.of(4));
        Assertions.assertEquals(4L, entity(staticDataController.getConfigVersion(), Long.class));
        when(configVersionService.currentOrLastKnown()).thenReturn(OptionalLong.empty());
        Assertions.assertNull(entity(staticDataController.getConfigVersion(), Long.class));
    }

    @Test
    void setMetaDataBumpsThenRebuilds() {
        staticDataController.setMetaData();
        InOrder order = Mockito.inOrder(configVersionService, staticDataService);
        order.verify(configVersionService).bump();
        order.verify(staticDataService).setMetaDateCache();
    }

    @Test
    void getUserStatiCData() {
        //given
        StaticUserDataResponseDTO staticUserDataResponseDTO = TestDataProvider.getStaticUserDataResponseDTO();

        //when
        when(staticDataService.getUserStaticData()).thenReturn(staticUserDataResponseDTO);
        //then
        SuccessResponse<StaticUserDataResponseDTO>  response = staticDataController.getUserStatiCData();
        Assertions.assertNotNull(response);
    }

    @Test
    void getFormData() {
        //given
        SearchRequestDTO requestDTO = new SearchRequestDTO();
        requestDTO.setWorkflowIds(List.of(TestConstants.ONE));

        //when
        when(staticDataService.getWorkflowFormDataForStaticData(requestDTO)).thenReturn(TestDataProvider.getMetaDTO());

        //then
        SuccessResponse<List<FormMetaDTO>> response = staticDataController.getFormData(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getMetaData() {
        //given
        SearchRequestDTO requestDTO = new SearchRequestDTO();
        requestDTO.setMetaNames(List.of(TestConstants.STRING_ONE));
        StaticMetaDataResponseDTO staticMetaDataResponseDTO = TestDataProvider.getStaticMetaDataResponseDTO();

        //when
        when(staticDataService.getNonNCDMetaData(requestDTO.getMetaNames(), null)).thenReturn(staticMetaDataResponseDTO);

        //then
        SuccessResponse<StaticMetaDataResponseDTO> response = staticDataController.getMetaData(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getMobileUsersAndFacilities() {
        //given
        StaticUserDataResponseDTO staticUserDataResponseDTO = TestDataProvider.getStaticUserDataResponseDTO();

        //when
        when(staticDataService.getMobileUsersAndFacilities()).thenReturn(staticUserDataResponseDTO);

        //then
        SuccessResponse<StaticUserDataResponseDTO> response = staticDataController.getMobileUsersAndFacilities();
        Assertions.assertNotNull(response);
    }

    @Test
    void checkAppVersion() {
        //when
        when(staticDataService.checkAppVersion(anyInt())).thenReturn(Boolean.TRUE);
        //then
        SuccessResponse<Object> response = staticDataController.checkAppVersion(TestConstants.INT_ONE, TestConstants.STRING_ONE);
        Assertions.assertNotNull(response);
    }

    @Test
    void checkAppVersion_ifCase() {

        //when
        when(staticDataService.checkAppVersion(anyInt())).thenReturn(Boolean.FALSE);
        //then
        SuccessResponse<Object> response = staticDataController.checkAppVersion(TestConstants.INT_ONE, TestConstants.STRING_ONE);
        Assertions.assertNotNull(response);
    }



    @Test
    void getMetaFormData() {
        when(staticDataService.getMetaFormData(any())).thenReturn(null);
        SuccessResponse<MetaFormDTO> response = staticDataController.getMetaFormData(TestConstants.STRING_ONE);
        Assertions.assertNotNull(response);
    }

    @Test
    void getMenu() {
        SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
        when(staticDataService.getMenu(any())).thenReturn(null);
        SuccessResponse<MenuDTO> response = staticDataController.getMenu(searchRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getAllFrequencies(){
        List<Frequency> frequencies = new ArrayList<>();
        when(staticDataService.getAllFrequencies()).thenReturn(frequencies);
        List<Frequency> response = staticDataController.getAllFrequencies();
        Assertions.assertNotNull(response);
    }
}
