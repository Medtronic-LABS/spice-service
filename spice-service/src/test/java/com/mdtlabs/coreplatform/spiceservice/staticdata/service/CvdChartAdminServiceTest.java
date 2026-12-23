package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static com.mdtlabs.coreplatform.spiceservice.staticdata.service.CvdChartFixtures.cellAt;
import static com.mdtlabs.coreplatform.spiceservice.staticdata.service.CvdChartFixtures.chart;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.model.RiskAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.RiskAlgorithmRepository;

/** UHIS-3415: admin-only read and save of the CVD chart; save then bump once; nothing for a no-op or a bad chart. */
class CvdChartAdminServiceTest {

    private final RiskAlgorithmRepository repository = mock(RiskAlgorithmRepository.class);
    private final ConfigVersionService version = mock(ConfigVersionService.class);
    private final CvdChartAdminService service = new CvdChartAdminService(repository, version);
    private RiskAlgorithm row;

    @BeforeEach
    void setUp() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setIsSuperUser(true);
        UserContextHolder.setUserDto(user);
        row = new RiskAlgorithm();
        row.setId(7L);
        row.setCountryId(5L);
        row.setCvdRiskAlgorithm(chart());
        when(repository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(row));
        when(repository.save(any(RiskAlgorithm.class))).thenAnswer(call -> call.getArgument(0));
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    @Test
    @SuppressWarnings("unchecked")
    void listGivesIdCountryAndChart() {
        Map<String, Object> first = service.list().get(0);

        assertEquals(7L, first.get("id"));
        assertEquals(5L, first.get("countryId"));
        assertEquals(chart(), first.get("chart"));
    }

    @Test
    void aChangedCellIsSavedThenTheVersionMoves() {
        Map<String, Object> edited = chart();
        cellAt(edited, 0, 1).put("risk_score", "27");

        service.update(7L, edited);

        assertEquals("27", cellAt(row.getCvdRiskAlgorithm(), 0, 1).get("risk_score"));
        InOrder order = inOrder(repository, version);
        order.verify(repository).save(row);
        order.verify(version).bump();
    }

    @Test
    void savingTheSameChartDoesNothing() {
        service.update(7L, chart());

        verify(repository, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void aBadChartOrAnUnknownRowChangesNothing() {
        Map<String, Object> bad = chart();
        cellAt(bad, 0, 0).put("sbp", "<100");

        assertThrows(BadRequestException.class, () -> service.update(7L, bad));
        assertThrows(BadRequestException.class, () -> service.update(7L, null));
        var chartInput = chart();
        assertThrows(DataNotFoundException.class, () -> service.update(99L, chartInput));
        verify(repository, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void onlyAnAdminMayReadOrWrite() {
        UserContextDTO sk = new UserContextDTO();
        sk.setId(2L);
        sk.setIsSuperUser(false);
        UserContextHolder.setUserDto(sk);

        assertThrows(ForbiddenException.class, service::list);
        var chartInput = chart();
        assertThrows(ForbiddenException.class, () -> service.update(7L, chartInput));
        verify(repository, never()).save(any());
    }
}
