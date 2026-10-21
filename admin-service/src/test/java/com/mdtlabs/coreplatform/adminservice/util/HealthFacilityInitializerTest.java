package com.mdtlabs.coreplatform.adminservice.util;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

class HealthFacilityInitializerTest {

    @Test
    void initializeReturnsNullForNull() {
        assertNull(HealthFacilityInitializer.initialize(null));
    }

    @Test
    void initializeReadsEveryAssociationAndReturnsTheSameInstance() {
        HealthFacility healthFacility = mock(HealthFacility.class);
        assertSame(healthFacility, HealthFacilityInitializer.initialize(healthFacility));
        verify(healthFacility).getCountry();
        verify(healthFacility).getDistrict();
        verify(healthFacility).getChiefdom();
        verify(healthFacility).getCulture();
        verify(healthFacility).getLinkedVillages();
        verify(healthFacility).getClinicalWorkflows();
        verify(healthFacility).getCustomizedWorkflows();
    }

    @Test
    void initializeCultureOnlyReadsTheCulture() {
        HealthFacility healthFacility = mock(HealthFacility.class);
        when(healthFacility.getCulture()).thenReturn(null);
        HealthFacilityInitializer.initializeCulture(List.of(healthFacility));
        verify(healthFacility).getCulture();
        org.mockito.Mockito.verifyNoMoreInteractions(healthFacility);
    }
}
