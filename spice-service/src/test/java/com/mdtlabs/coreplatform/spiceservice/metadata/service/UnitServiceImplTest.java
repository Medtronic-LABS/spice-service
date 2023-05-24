package com.mdtlabs.coreplatform.spiceservice.metadata.service;

import java.util.List;

import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.common.FieldConstants;
import com.mdtlabs.coreplatform.common.model.entity.spice.Unit;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.UnitRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.impl.UnitServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.util.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UnitServiceImplTest {

    @InjectMocks
    private UnitServiceImpl unitService;

    @Mock
    private UnitRepository unitRepository;

    @Test
    void getUnitsByType() {
        //given
        Unit unit = TestDataProvider.getUnit();
        List<Unit> units = List.of(unit);

        //when
        when(unitRepository.findByType(TestConstants.TYPE)).thenReturn(units);

        //then
        List<Unit> response = unitService.getUnitsByType(TestConstants.TYPE);
        Assertions.assertNotNull(response);
        System.out.println(response);
    }
}