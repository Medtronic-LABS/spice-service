package com.mdtlabs.coreplatform.adminservice.service;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppOutboxStatusRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppOutboxServiceImpl;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOutboxClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SimpleAppOutboxServiceTest {

    @Test
    void theImplementationIsTheService() {
        SimpleAppOutboxService service = new SimpleAppOutboxServiceImpl(mock(SimpleAppOutboxClient.class),
                mock(SimpleAppOutboxStatusRepository.class), new ObjectMapper());

        assertThat(service).isInstanceOf(SimpleAppOutboxService.class);
    }
}
