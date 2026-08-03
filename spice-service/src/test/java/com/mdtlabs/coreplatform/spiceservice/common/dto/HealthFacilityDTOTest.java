package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * <p>
 * Tests for {@link HealthFacilityDTO.DistrictDTO}'s {@code countyId}/{@code divisionId} field
 * aliasing: admin-service's inbound JSON field is {@code divisionId} (mapped onto the local
 * {@code countyId} field via {@link HealthFacilityDTO.DistrictDTO#setDivisionId(Long)}), while
 * the outbound response additionally exposes it as {@code divisionId} via
 * {@link HealthFacilityDTO.DistrictDTO#getDivisionId()} so client field naming stays correct.
 * </p>
 */
class HealthFacilityDTOTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void districtDTO_deserializesInboundDivisionIdIntoCountyId() throws Exception {
        HealthFacilityDTO.DistrictDTO district = objectMapper.readValue(
                "{\"id\":1,\"name\":\"LALMONIRHAT\",\"code\":\"52\",\"countryId\":1,\"divisionId\":9}",
                HealthFacilityDTO.DistrictDTO.class);

        Assertions.assertEquals(9L, district.getCountyId());
    }

    @Test
    void districtDTO_serializesBothCountyIdAndDivisionId() throws Exception {
        HealthFacilityDTO.DistrictDTO district = new HealthFacilityDTO.DistrictDTO();
        district.setId(1L);
        district.setCountyId(9L);

        String json = objectMapper.writeValueAsString(district);

        Assertions.assertTrue(json.contains("\"countyId\":9"));
        Assertions.assertTrue(json.contains("\"divisionId\":9"));
    }

    @Test
    void districtDTO_getDivisionId_mirrorsCountyId() {
        HealthFacilityDTO.DistrictDTO district = new HealthFacilityDTO.DistrictDTO();
        district.setCountyId(4L);

        Assertions.assertEquals(4L, district.getDivisionId());
    }
}
