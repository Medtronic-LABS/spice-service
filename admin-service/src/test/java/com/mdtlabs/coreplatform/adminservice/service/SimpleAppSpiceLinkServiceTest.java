package com.mdtlabs.coreplatform.adminservice.service;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceLinkServiceImpl;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceUploadSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SimpleAppSpiceLinkServiceTest {

    @Test
    void theImplementationIsTheService() {
        SimpleAppSpiceLinkService service = new SimpleAppSpiceLinkServiceImpl(mock(SimpleAppSpiceUploadSupport.class),
                mock(com.mdtlabs.coreplatform.adminservice.service.impl.SpicePatientLinkProcessor.class), new ObjectMapper(), 10);

        assertThat(service).isInstanceOf(SimpleAppSpiceLinkService.class);
    }
}
