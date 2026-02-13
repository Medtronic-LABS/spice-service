package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;

/**
 * <p>
 * MetaControllerTest class used to test all possible positive
 * and negative cases for all methods and conditions used in MetaController class.
 * </p>
 *
 * @author UHIS Team
 * @since Feb 10, 2026
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MetaControllerTest {

    @InjectMocks
    private MetaController metaController;

    @Mock
    private StaticDataService staticDataService;

    @Test
    void getShasthyaShebikaPrefixSuccess() {
        //given
        List<MetaDataDTO> metaDataList = new ArrayList<>();
        MetaDataDTO metaData1 = new MetaDataDTO();
        metaData1.setId(1L);
        metaData1.setName("SS01");
        metaData1.setType("Shasthya Shebika Prefix");
        metaData1.setDisplayOrder(1);
        metaDataList.add(metaData1);

        MetaDataDTO metaData2 = new MetaDataDTO();
        metaData2.setId(2L);
        metaData2.setName("SS02");
        metaData2.setType("Shasthya Shebika Prefix");
        metaData2.setDisplayOrder(2);
        metaDataList.add(metaData2);

        //when
        when(staticDataService.getShasthyaShebikaPrefix()).thenReturn(metaDataList);

        //then
        SuccessResponse<List<MetaDataDTO>> response = metaController.getShasthyaShebikaPrefix();
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getBody());
        com.mdtlabs.coreplatform.commonservice.common.SuccessMessage<List<MetaDataDTO>> body = 
                (com.mdtlabs.coreplatform.commonservice.common.SuccessMessage<List<MetaDataDTO>>) response.getBody();
        Assertions.assertNotNull(body);
        @SuppressWarnings("unchecked")
        List<MetaDataDTO> data = (List<MetaDataDTO>) body.getEntity();
        Assertions.assertNotNull(data);
        Assertions.assertEquals(2, data.size());
        Assertions.assertEquals("SS01", data.get(0).getName());
        Assertions.assertEquals("SS02", data.get(1).getName());
    }

    @Test
    void getShasthyaShebikaPrefixEmptyList() {
        //given
        List<MetaDataDTO> emptyList = new ArrayList<>();

        //when
        when(staticDataService.getShasthyaShebikaPrefix()).thenReturn(emptyList);

        //then
        SuccessResponse<List<MetaDataDTO>> response = metaController.getShasthyaShebikaPrefix();
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getBody());
        com.mdtlabs.coreplatform.commonservice.common.SuccessMessage<List<MetaDataDTO>> body = 
                (com.mdtlabs.coreplatform.commonservice.common.SuccessMessage<List<MetaDataDTO>>) response.getBody();
        Assertions.assertNotNull(body);
        @SuppressWarnings("unchecked")
        List<MetaDataDTO> data = (List<MetaDataDTO>) body.getEntity();
        Assertions.assertNotNull(data);
        Assertions.assertTrue(data.isEmpty());
    }

    @Test
    void getShasthyaShebikaPrefixNullList() {
        //given
        List<MetaDataDTO> nullList = null;

        //when
        when(staticDataService.getShasthyaShebikaPrefix()).thenReturn(nullList);

        //then
        SuccessResponse<List<MetaDataDTO>> response = metaController.getShasthyaShebikaPrefix();
        Assertions.assertNotNull(response);
        // Response should handle null gracefully
    }
}

