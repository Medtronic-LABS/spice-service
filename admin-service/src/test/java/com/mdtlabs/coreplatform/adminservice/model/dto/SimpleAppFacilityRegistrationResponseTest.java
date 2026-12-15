package com.mdtlabs.coreplatform.adminservice.model.dto;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The JSON shape of a facility's SimpleApp registration: snake_case names, unset fields left out.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 01, 2026
 */
class SimpleAppFacilityRegistrationResponseTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void aRegistrationAnswer_carriesTheStatusTheIdAndChanged() throws Exception {
        String json = mapper.writeValueAsString(new SimpleAppFacilityRegistrationResponse("888341", 200, "Dinajpur", "27",
                "SUCCESS", "CANDIDATE", "927002", false, "superuser", "created in the dashboard", "t", null, null, "wait",
                true));

        assertThat(json).contains("\"uhis_organization_id\":\"888341\"", "\"health_facility_id\":200", "\"facility_name\":\"Dinajpur\"",
                "\"district_code\":\"27\"", "\"simpleapp_registration_status\":\"SUCCESS\"", "\"mapping_status\":\"CANDIDATE\"",
                "\"simpleapp_facility_id\":\"927002\"", "\"synchronised\":false", "\"registered_by\":\"superuser\"",
                "\"registration_reason\":\"created in the dashboard\"", "\"registered_at\":\"t\"", "\"next_step\":\"wait\"", "\"changed\":true");
    }

    @Test
    void aFacilityNeverTracked_leavesOutWhatIsNotSet() throws Exception {
        String json = mapper.writeValueAsString(new SimpleAppFacilityRegistrationResponse("888341", 200, "Dinajpur", null, null, null, null,
                false, null, null, null, null, null, "register", null));

        assertThat(json).isEqualTo("{\"uhis_organization_id\":\"888341\",\"health_facility_id\":200,\"facility_name\":\"Dinajpur\","
                + "\"synchronised\":false,\"next_step\":\"register\"}");
    }
}
