package com.mdtlabs.coreplatform.adminservice.service;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppFacilityRegistrationRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppFacilityRegistrationServiceImpl;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SimpleAppFacilityRegistrationServiceTest {

    @Test
    void theImplementationIsTheService() {
        SimpleAppFacilityRegistrationService service = new SimpleAppFacilityRegistrationServiceImpl(
                mock(SimpleAppFacilityRegistrationRepository.class), new ObjectMapper(), mock(PlatformTransactionManager.class),
                mock(SimpleAppAuditLogger.class), false);

        assertThat(service).isInstanceOf(SimpleAppFacilityRegistrationService.class);
    }
}
