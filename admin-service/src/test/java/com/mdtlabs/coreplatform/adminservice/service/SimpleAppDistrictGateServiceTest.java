package com.mdtlabs.coreplatform.adminservice.service;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppDistrictGateServiceImpl;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The service contract is implemented by {@link SimpleAppDistrictGateServiceImpl}; its rules are tested in
 * {@code SimpleAppDistrictGateServiceImplTest}.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
class SimpleAppDistrictGateServiceTest {

    @Test
    void isImplementedByTheServiceImpl() {
        assertThat(SimpleAppDistrictGateService.class).isAssignableFrom(SimpleAppDistrictGateServiceImpl.class);
    }
}
