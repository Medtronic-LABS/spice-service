package com.mdtlabs.coreplatform.adminservice.apiinterface;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;

import static org.assertj.core.api.Assertions.assertThat;

/** The fhir-mapper client: the SPICE lookups go to fhir-mapper's {@code /spice-link} endpoints, never to fhir-server. */
class FhirServiceApiInterfaceTest {

    private static String path(String method) {
        for (Method candidate : FhirServiceApiInterface.class.getMethods()) {
            if (candidate.getName().equals(method)) {
                return candidate.getAnnotation(PostMapping.class).value()[0];
            }
        }
        throw new AssertionError(method + " is missing");
    }

    @Test
    void theSpiceLookupsAreFhirMappersEndpoints() {
        assertThat(FhirServiceApiInterface.class.getAnnotation(FeignClient.class).url()).isEqualTo("${app.fhir-service}");
        assertThat(path("spicePatientsByBaseEntityId")).isEqualTo(SimpleAppSpiceLinkConstants.FHIR_MAPPER_SPICE_PATIENTS_PATH)
                .isEqualTo("/spice-link/patients-by-base-entity-id");
        assertThat(path("spiceLiveOrganizations")).isEqualTo(SimpleAppSpiceLinkConstants.FHIR_MAPPER_SPICE_ORGANIZATIONS_PATH)
                .isEqualTo("/spice-link/live-organizations");
        assertThat(path("spiceMembersById")).isEqualTo(SimpleAppSpiceLinkConstants.FHIR_MAPPER_SPICE_MEMBERS_PATH)
                .isEqualTo("/spice-link/members-by-id");
    }
}
