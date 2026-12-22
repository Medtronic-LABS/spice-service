package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.model.RiskBandSet;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.RiskBandSetRepository;

/** UHIS-3413: reading falls back to the defaults, saving is admin-only and bumps the config version once. */
class RiskBandServiceTest {

    private final RiskBandSetRepository repository = mock(RiskBandSetRepository.class);
    private final ConfigVersionService version = mock(ConfigVersionService.class);
    private RiskBandService service;
    private RiskBandSet bp;

    @BeforeEach
    void setUp() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setIsSuperUser(true);
        UserContextHolder.setUserDto(user);
        bp = row(RiskBands.BLOOD_PRESSURE, RiskBands.defaults(RiskBands.BLOOD_PRESSURE));
        when(repository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(bp));
        when(repository.save(any(RiskBandSet.class))).thenAnswer(call -> call.getArgument(0));
        service = new RiskBandService(repository, version);
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static RiskBandSet row(String domain, Map<String, Object> thresholds) {
        RiskBandSet row = new RiskBandSet();
        row.setDomain(domain);
        row.setThresholds(new LinkedHashMap<>(thresholds));
        row.setVersion(1);
        return row;
    }

    @Test
    void aDomainWithNoRowGetsTheDefaultsAndIsNotSentToTheHandset() {
        assertEquals(RiskBands.defaults(RiskBands.GLUCOSE), service.effective(RiskBands.GLUCOSE));
        assertTrue(service.storedForHandset().containsKey(RiskBands.BLOOD_PRESSURE));
        assertTrue(!service.storedForHandset().containsKey(RiskBands.GLUCOSE));
    }

    @Test
    void aStoredValueIsUsedAndAnInvalidRowFallsBackToTheDefaults() {
        Map<String, Object> edited = new LinkedHashMap<>(RiskBands.defaults(RiskBands.BLOOD_PRESSURE));
        edited.put("raisedSystolic", 130);
        bp.setThresholds(edited);
        service = new RiskBandService(repository, version);
        assertEquals(130, service.effective(RiskBands.BLOOD_PRESSURE).get("raisedSystolic"));

        edited.put("crisisSystolic", 100); // below the high one: a bad row
        service = new RiskBandService(repository, version);
        assertEquals(RiskBands.defaults(RiskBands.BLOOD_PRESSURE), service.effective(RiskBands.BLOOD_PRESSURE));
    }

    @Test
    void aSaveWritesThenBumpsOnceAndTheSameSaveAgainDoesNothing() {
        Map<String, Object> edited = new LinkedHashMap<>(RiskBands.defaults(RiskBands.BLOOD_PRESSURE));
        edited.put("raisedSystolic", 130);

        service.update(RiskBands.BLOOD_PRESSURE, edited);

        assertEquals(2, bp.getVersion());
        InOrder order = inOrder(repository, version);
        order.verify(repository).save(bp);
        order.verify(version).bump();
        org.mockito.Mockito.clearInvocations(repository, version);

        service.update(RiskBands.BLOOD_PRESSURE, new LinkedHashMap<>(edited));

        verify(repository, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void sevenAndSevenPointZeroAreTheSameThreshold() {
        Map<String, Object> same = new LinkedHashMap<>(RiskBands.defaults(RiskBands.BLOOD_PRESSURE));
        same.put("raisedSystolic", 140.0);

        service.update(RiskBands.BLOOD_PRESSURE, same);

        verify(repository, never()).save(any());
    }

    @Test
    void anInvalidSaveChangesNothing() {
        Map<String, Object> bad = new LinkedHashMap<>(RiskBands.defaults(RiskBands.BLOOD_PRESSURE));
        bad.put("crisisSystolic", 120);

        assertThrows(BadRequestException.class, () -> service.update(RiskBands.BLOOD_PRESSURE, bad));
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
        var riskBandsInput = RiskBands.defaults(RiskBands.BLOOD_PRESSURE);
        assertThrows(ForbiddenException.class, () -> service.update(RiskBands.BLOOD_PRESSURE, riskBandsInput));
        verify(repository, never()).save(any());
    }
}
