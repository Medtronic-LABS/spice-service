package com.mdtlabs.coreplatform.spiceservice.frequencytype.service;

import java.util.List;

import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.common.model.entity.spice.FrequencyType;
import com.mdtlabs.coreplatform.spiceservice.frequencytype.repository.FrequencyTypeRepository;
import com.mdtlabs.coreplatform.spiceservice.frequencytype.service.impl.FrequencyTypeServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.util.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

@ExtendWith(MockitoExtension.class)
class FrequencyTypeServiceImplTest {

    @InjectMocks
    private FrequencyTypeServiceImpl frequencyTypeService;

    @Mock
    private FrequencyTypeRepository frequencyTypeRepository;

    @Test
    void getFrequencyTypesByCultureId() {
        //given
        FrequencyType frequencyType = TestDataProvider.getFrequencyType();
        List<FrequencyType> frequencyTypes = List.of(frequencyType);

        //when
        when(frequencyTypeRepository.findByCultureId(TestConstants.ONE)).thenReturn(frequencyTypes);

        //then
        List<FrequencyType> response = frequencyTypeService.getFrequencyTypesByCultureId(TestConstants.ONE);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(TestConstants.ONE, response.get(0).getCultureId());
    }
}