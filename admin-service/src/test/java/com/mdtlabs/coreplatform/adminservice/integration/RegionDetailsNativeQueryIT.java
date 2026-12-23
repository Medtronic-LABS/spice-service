package com.mdtlabs.coreplatform.adminservice.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MvcResult;

import tools.jackson.databind.JsonNode;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;

/**
 * UHIS-4036: the region-details search is native SQL, so it must run on real Postgres. The Spring Boot 4
 * migration wrote {@code cast(:searchTerm as string)} there; {@code string} is an HQL type, Postgres answers
 * {@code type "string" does not exist} and the Region page returned HTTP 500 on every open.
 */
class RegionDetailsNativeQueryIT extends OpenInViewItBase {

    private static final int PAGE_SIZE = 10;
    private static final List<Long> NO_IDS = List.of(-1L);

    @Autowired
    private VillageRepository villageRepository;

    private MvcResult regionDetails(Long countryId, String searchTerm) throws Exception {
        SearchRequestDTO request = new SearchRequestDTO();
        request.setCountryId(countryId);
        request.setSearchTerm(searchTerm);
        request.setLimit(PAGE_SIZE);
        request.setSkip(0);
        return post("/region-details", request);
    }

    @Test
    void regionDetailsEndpointListsTheVillagesWithoutASearchTerm() throws Exception {
        Geo geo = createGeo(2);
        MvcResult result = regionDetails(geo.country.getId(), "");
        assertEquals(200, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        assertEquals(2, json(result).get("totalCount").asLong());
    }

    @Test
    void regionDetailsEndpointSearchMatchesOnlyTheNamedVillage() throws Exception {
        Geo geo = createGeo(2);
        String villageName = geo.villages.get(0).getName();
        MvcResult result = regionDetails(geo.country.getId(), villageName);
        assertEquals(200, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        JsonNode body = json(result);
        assertEquals(1, body.get("totalCount").asLong());
        assertEquals(villageName, body.get("entityList").get(0).get("villagename").asString());
    }

    @Test
    void everyNativeRegionDetailsQueryRunsWithAndWithoutASearchTerm() {
        Geo geo = createGeo(2);
        Long countryId = geo.country.getId();
        String term = geo.villages.get(0).getName();
        for (String searchTerm : new String[] {null, term}) {
            long expected = searchTerm == null ? 2 : 1;
            assertEquals(expected, villageRepository.getRegionDetailsByCountry(countryId, searchTerm,
                    false, NO_IDS, false, NO_IDS, false, NO_IDS, false, NO_IDS, PageRequest.of(0, PAGE_SIZE))
                    .getTotalElements());
            assertEquals(expected, villageRepository.getRegionDetailsByCountryAndDistrictIds(countryId, searchTerm,
                    List.of(geo.district.getId()), false, NO_IDS, false, NO_IDS, false, NO_IDS, false, NO_IDS,
                    PageRequest.of(0, PAGE_SIZE)).getTotalElements());
            assertEquals(expected, villageRepository.getRegionDetailsByCountryAndChiefdomIds(countryId, searchTerm,
                    List.of(geo.chiefdom.getId()), false, NO_IDS, false, NO_IDS, false, NO_IDS, false, NO_IDS,
                    PageRequest.of(0, PAGE_SIZE)).getTotalElements());
            // the unpaged variant behind the Region download
            List<Map<String, Object>> rows = villageRepository.getRegionDetails(countryId, searchTerm,
                    false, NO_IDS, false, NO_IDS, false, NO_IDS, false, NO_IDS);
            assertEquals(expected, rows.size());
        }
    }
}
