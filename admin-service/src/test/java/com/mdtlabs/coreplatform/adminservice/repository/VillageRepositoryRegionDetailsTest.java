package com.mdtlabs.coreplatform.adminservice.repository;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for VillageRepository region-details queries including division (Phase 2).
 * Asserts that GET_REGION_DETAILS and GET_REGION_DETAILS_BY_COUNTRY include division
 * columns and JOIN so that divisionId, divisionName, divisionCode are returned and
 * districts with null division_id are still returned (district joined on country_id).
 */
class VillageRepositoryRegionDetailsTest {

    private static String getQueryConstant(String fieldName) throws Exception {
        Field field = VillageRepository.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return (String) field.get(null);
    }

    @Test
    void getRegionDetailsQueryIncludesDivisionColumns() throws Exception {
        String selectionParams = getQueryConstant("SELECTION_PARAMS");
        assertTrue(selectionParams.contains("divisionId"), "SELECTION_PARAMS should include divisionId");
        assertTrue(selectionParams.contains("divisionName"), "SELECTION_PARAMS should include divisionName");
        assertTrue(selectionParams.contains("divisionCode"), "SELECTION_PARAMS should include divisionCode");
    }

    @Test
    void getRegionDetailsLeftJoinIncludesDivisionJoin() throws Exception {
        String leftJoin = getQueryConstant("GET_REGION_DETAILS_QUERY_LEFT_JOIN");
        assertTrue(leftJoin.contains("division"), "GET_REGION_DETAILS_QUERY_LEFT_JOIN should reference division");
        assertTrue(leftJoin.contains("district.division_id"), "Division should be joined on district.division_id");
        assertTrue(leftJoin.contains("district.country_id"), "District should remain joined on country_id (legacy districts with null division_id)");
    }

    @Test
    void getRegionDetailsByCountryQueryIncludesDivision() throws Exception {
        String fullQuery = getQueryConstant("GET_REGION_DETAILS_BY_COUNTRY");
        assertTrue(fullQuery.contains("divisionId"), "GET_REGION_DETAILS_BY_COUNTRY should return divisionId");
        assertTrue(fullQuery.contains("divisionName"), "GET_REGION_DETAILS_BY_COUNTRY should return divisionName");
        assertTrue(fullQuery.contains("divisionCode"), "GET_REGION_DETAILS_BY_COUNTRY should return divisionCode");
    }

    @Test
    void getRegionDetailsQueryIncludesDivision() throws Exception {
        String fullQuery = getQueryConstant("GET_REGION_DETAILS");
        assertTrue(fullQuery.contains("divisionId"), "GET_REGION_DETAILS should return divisionId");
        assertTrue(fullQuery.contains("LEFT JOIN district"), "GET_REGION_DETAILS should use LEFT JOIN district so rows with null division_id are returned");
    }

    @Test
    void getRegionDetailsBySearchIncludesDivisionInSearchTerm() throws Exception {
        String searchQuery = getQueryConstant("GET_REGION_DETAILS_BY_SEARCH");
        assertTrue(searchQuery.contains("division.name") && searchQuery.contains(":searchTerm"),
                "GET_REGION_DETAILS_BY_SEARCH should filter by division name when searchTerm is present");
        assertTrue(searchQuery.contains("division.code") && searchQuery.contains(":searchTerm"),
                "GET_REGION_DETAILS_BY_SEARCH should filter by division code when searchTerm is present");
    }

    @Test
    void getRegionDetailsBySearchIncludesOptionalRegionFilters() throws Exception {
        String query = getQueryConstant("GET_REGION_DETAILS_BY_SEARCH");
        assertTrue(query.contains("(:filterByDivisionIds = false OR division.id IN (:divisionIds))"));
        assertTrue(query.contains("(:filterByDistrictIds = false OR district.id IN (:filterDistrictIds))"));
        assertTrue(query.contains("(:filterByChiefdomIds = false OR chiefdom.id IN (:filterChiefdomIds))"));
        assertTrue(query.contains("(:filterByVillageIds = false OR village.id IN (:villageIds))"));
    }

    @Test
    void getRegionDetailsBySearchAndDistrictsIncludesDistrictFilter() throws Exception {
        String query = getQueryConstant("GET_REGION_DETAILS_BY_SEARCH_AND_DISTRICTS");
        assertTrue(query.contains("district.id IN (:districtIds)"),
                "GET_REGION_DETAILS_BY_SEARCH_AND_DISTRICTS should filter by assigned district IDs");
    }

    @Test
    void getRegionDetailsBySearchAndChiefdomsIncludesChiefdomFilter() throws Exception {
        String query = getQueryConstant("GET_REGION_DETAILS_BY_SEARCH_AND_CHIEFDOMS");
        assertTrue(query.contains("chiefdom.id IN (:chiefdomIds)"),
                "GET_REGION_DETAILS_BY_SEARCH_AND_CHIEFDOMS should filter by assigned chiefdom IDs");
    }
}
