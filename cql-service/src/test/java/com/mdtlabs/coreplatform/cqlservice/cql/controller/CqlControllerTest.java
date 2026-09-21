package com.mdtlabs.coreplatform.cqlservice.cql.controller;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.cqlservice.constants.CqlConstants;
import com.mdtlabs.coreplatform.cqlservice.cql.service.CqlService;
import com.mdtlabs.coreplatform.cqlservice.model.dto.AncResultDTO;
import com.mdtlabs.coreplatform.cqlservice.model.dto.CqlRequestDTO;
import com.mdtlabs.coreplatform.cqlservice.util.TestConstants;

@ExtendWith(MockitoExtension.class)
class CqlControllerTest {

    @Mock
    private CqlService cqlService;

    @InjectMocks
    private CqlController cqlController;

    @Test
    void evaluateByEncounterId() {
        //given
        Map<String, Object> result = Map.of(CqlConstants.PATIENT, Constants.EMPTY);

        //when
        when(cqlService.evaluateByEncounter(TestConstants.ONE, null)).thenReturn(result);

        //then
        ResponseEntity<Map<String, Object>> actual =
                cqlController.evaluateByEncounterId(TestConstants.ONE, null);
        assertEquals(actual.getBody(), result);
        assertNotNull(actual.getBody());
        assertFalse(actual.getBody().isEmpty());
    }

    @Test
    void getAncResultByPatientId() {
        //given
        Map<String, Object> result = Map.of(CqlConstants.PATIENT, Constants.EMPTY);

        //when
        when(cqlService.getAncResultByPatientId(TestConstants.ONE)).thenReturn(result);

        //then
        ResponseEntity<Map<String, Object>> actual =
                cqlController.getAncResultByPatientId(TestConstants.ONE);
        assertEquals(actual.getBody(), result);
        assertNotNull(actual.getBody());
        assertFalse(actual.getBody().isEmpty());
    }

    @Test
    void getAncResultByVillages() {
        //given
        CqlRequestDTO requestDTO = new CqlRequestDTO();

        //when
        when(cqlService.getAncResultByVillageIdsAndCreatedAtDate(requestDTO)).thenReturn(List.of(new AncResultDTO()));

        //then
        ResponseEntity<List<AncResultDTO>> response = cqlController.getAncResultByVillages(requestDTO);
        Assertions.assertNotNull(response);
    }
}