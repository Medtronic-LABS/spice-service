package com.mdtlabs.coreplatform.adminservice.service;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceFacilityServiceImpl;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceUploadSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SimpleAppSpiceFacilityServiceTest {

    @Test
    void theImplementationIsTheService() {
        SimpleAppSpiceFacilityService service = new SimpleAppSpiceFacilityServiceImpl(mock(SimpleAppSpiceFacilityRepository.class),
                mock(SimpleAppSpiceUploadSupport.class), mock(com.mdtlabs.coreplatform.adminservice.service.impl.SpiceFacilityLinkProcessor.class),
                new ObjectMapper(), 10);

        assertThat(service).isInstanceOf(SimpleAppSpiceFacilityService.class);
    }
}
