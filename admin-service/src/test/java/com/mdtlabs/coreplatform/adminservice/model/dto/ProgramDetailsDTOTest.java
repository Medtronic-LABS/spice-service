package com.mdtlabs.coreplatform.adminservice.model.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryDTO;

class ProgramDetailsDTOTest {

    @Test
    void carriesOnlyDtosAndKeepsTheJsonShape() throws Exception {
        HealthFacilityDTO facility = new HealthFacilityDTO();
        facility.setId(2L);
        CountryDTO country = new CountryDTO();
        country.setName("country");
        ProgramDetailsDTO dto = new ProgramDetailsDTO();
        dto.setId(1L);
        dto.setActive(true);
        dto.setName("program");
        dto.setCountry(country);
        dto.setHealthFacilities(Set.of(facility));
        dto.setDeletedHealthFacilities(Set.of(3L));

        JsonNode json = JsonMapper.builder().build().valueToTree(dto);

        assertEquals(1L, json.get("id").asLong());
        assertEquals("program", json.get("name").asString());
        assertTrue(json.get("active").asBoolean());
        assertFalse(json.get("deleted").asBoolean());
        assertEquals("country", json.get("country").get("name").asString());
        assertEquals(2L, json.get("healthFacilities").get(0).get("id").asLong());
        assertEquals(3L, json.get("deletedHealthFacilities").get(0).asLong());
    }
}
