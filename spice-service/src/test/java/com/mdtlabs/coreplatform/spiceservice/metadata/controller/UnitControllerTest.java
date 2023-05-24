package com.mdtlabs.coreplatform.spiceservice.metadata.controller;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.common.model.entity.spice.Unit;
import com.mdtlabs.coreplatform.common.service.GenericService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.UnitService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.impl.UnitServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.util.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UnitControllerTest {

    @InjectMocks
    UnitController UnitController;

    @Mock
    private UnitServiceImpl unitService;

    @Test
    void testLine() {
        //given
        Unit unit = TestDataProvider.getUnit();
        List<Unit> units = List.of(unit);

        //when
        when(unitService.getUnitsByType(TestConstants.TYPE)).thenReturn(units);

        //then
        List<Unit> response = UnitController.getUnitsByType(TestConstants.TYPE);
        Assertions.assertNotNull(response);
    }
}