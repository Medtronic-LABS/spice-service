package com.mdtlabs.coreplatform.adminservice.constants;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleAppIntegrationConstantsTest {

    @Test
    void errorCodesAreDistinctMachineReadableCodes() {
        List<String> codes = List.of(SimpleAppIntegrationConstants.ERR_INVALID_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_JSON,
                SimpleAppIntegrationConstants.ERR_NOT_AN_OBJECT, SimpleAppIntegrationConstants.ERR_BODY_TOO_LARGE,
                SimpleAppIntegrationConstants.ERR_UNSUPPORTED_MEDIA_TYPE, SimpleAppIntegrationConstants.ERR_NOT_FOUND,
                SimpleAppIntegrationConstants.ERR_FORBIDDEN, SimpleAppIntegrationConstants.ERR_INTERNAL);

        assertThat(codes).doesNotHaveDuplicates().allMatch(code -> code.matches("[A-Z_]+"));
        assertThat(SimpleAppIntegrationConstants.MSG_INTERNAL).isNotBlank();
    }
}
