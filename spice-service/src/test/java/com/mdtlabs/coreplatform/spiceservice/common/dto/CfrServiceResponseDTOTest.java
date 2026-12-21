package com.mdtlabs.coreplatform.spiceservice.common.dto;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class CfrServiceResponseDTOTest {

    @Test
    void readsACfrSuccessResponse() throws Exception {
        String json = """
                {"message":"Got Tele Support Dashboard Count.","status":true,"responseCode":200,
                 "entity":{"totalCalls":3,"averageCallDuration":"00:03"},"entityList":null,"totalCount":null}""";

        CfrServiceResponseDTO<TeleSupportDashboardCountDTO> response = JsonMapper.builder().build().readValue(json,
                new TypeReference<CfrServiceResponseDTO<TeleSupportDashboardCountDTO>>() { });

        Assertions.assertTrue(response.getStatus());
        Assertions.assertEquals(200, response.getResponseCode());
        Assertions.assertEquals("Got Tele Support Dashboard Count.", response.getMessage());
        Assertions.assertEquals(3, response.getEntity().getTotalCalls());
        Assertions.assertEquals("00:03", response.getEntity().getAverageCallDuration());
    }
}
