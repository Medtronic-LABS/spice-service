package com.mdtlabs.coreplatform.adminservice.service;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppBackfillRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppBackfillServiceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SimpleAppBackfillServiceTest {

    @Test
    void theImplementationIsTheService() {
        SimpleAppBackfillService service = new SimpleAppBackfillServiceImpl(mock(SimpleAppBackfillRepository.class), new ObjectMapper(), "Patient");

        assertThat(service).isInstanceOf(SimpleAppBackfillService.class);
    }
}
