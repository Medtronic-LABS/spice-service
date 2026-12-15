package com.mdtlabs.coreplatform.spiceservice.common.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class MedicalReviewGlucoseLogDTOTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void bindsTheUnitsSentWithTheReadings() throws Exception {
        MedicalReviewGlucoseLogDTO glucoseLog = objectMapper.readValue(
                "{\"glucoseValue\":7.5,\"glucoseUnit\":\"mmol/L\",\"hba1c\":6.8,\"hba1cUnit\":\"%\"}",
                MedicalReviewGlucoseLogDTO.class);

        assertEquals("mmol/L", glucoseLog.getGlucoseUnit());
        assertEquals("%", glucoseLog.getHba1cUnit());
    }

    @Test
    void leavesTheUnitsNullWhenTheAppDoesNotSendThem() throws Exception {
        MedicalReviewGlucoseLogDTO glucoseLog = objectMapper.readValue(
                "{\"glucoseValue\":7.5,\"hba1c\":6.8}", MedicalReviewGlucoseLogDTO.class);

        assertNull(glucoseLog.getGlucoseUnit());
        assertNull(glucoseLog.getHba1cUnit());
    }
}
