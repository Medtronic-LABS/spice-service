package com.mdtlabs.coreplatform.adminservice.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import com.fasterxml.jackson.databind.JsonNode;
import com.mdtlabs.coreplatform.adminservice.model.entity.Category;
import com.mdtlabs.coreplatform.adminservice.model.entity.Classification;
import com.mdtlabs.coreplatform.adminservice.model.entity.Group;
import com.mdtlabs.coreplatform.adminservice.model.entity.Medication;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Program;

/**
 * Endpoint cases of the open-in-view disablement (plan sections 3.1.1 - 3.1.4, tests T-ADM-1/2/3 and T-W).
 * Every case calls the real controller, with {@code open-in-view=false}, and asserts the serialized response
 * (non-empty nested collections) and/or the resulting database state.
 */
abstract class OpenInViewApiCases extends OpenInViewItBase {

    private static final int HTTP_OK = 200;
    private static final int HTTP_CREATED = 201;
    private static final int LINKED_VILLAGES = 2;

    @BeforeEach
    void stubRemoteServices() {
        resetMocks();
        when(userServiceApiInterface.getPeerSupervisors(any(), any(), any(), any()))
                .thenReturn(ResponseEntity.ok(new ArrayList<UserResponseDTO>()));
        when(userServiceApiInterface.removeAdmin(any(), any(), any(), any()))
                .thenReturn(ResponseEntity.ok(new UserResponseDTO()));
        when(userServiceApiInterface.deactivateHealthFacilityUser(any(), any(), any(), any()))
                .thenReturn(ResponseEntity.ok(new UserResponseDTO()));
        when(userServiceApiInterface.activateHealthFacilityUser(any(), any(), any(), any()))
                .thenReturn(ResponseEntity.ok(new UserResponseDTO()));
        when(userServiceApiInterface.validatePeerSupervisors(any(), any(), any(), any()))
                .thenReturn(ResponseEntity.ok(Boolean.TRUE));
    }

    private JsonNode okJson(MvcResult result) throws Exception {
        assertEquals(HTTP_OK, result.getResponse().getStatus(), describe(result));
        return json(result);
    }

    /** Response body plus the root cause of the resolved exception, to tell lazy-loading failures apart. */
    private String describe(MvcResult result) throws Exception {
        Throwable cause = result.getResolvedException();
        while (cause != null && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return result.getResponse().getContentAsString() + " | root cause: " + cause;
    }

    private void assertFullFacility(JsonNode facility) {
        assertEquals(LINKED_VILLAGES, facility.get("linkedVillages").size(), "linkedVillages");
        assertEquals(1, facility.get("clinicalWorkflows").size(), "clinicalWorkflows");
        assertEquals(1, facility.get("customizedWorkflows").size(), "customizedWorkflows");
        assertNotNull(facility.get("culture"));
        assertFalse(facility.get("culture").isNull(), "culture");
        assertFalse(facility.get("culture").get("name").asText().isEmpty());
    }

    private SearchRequestDTO facilityRequest(HealthFacility facility) {
        SearchRequestDTO request = new SearchRequestDTO();
        request.setId(facility.getId());
        request.setTenantId(facility.getTenantId());
        return request;
    }

    // ---------------------------------------------------------------- T-ADM-1: HealthFacility reads

    @Test
    void facilityDetailsReturnsNestedAssociations() throws Exception {
        HealthFacility facility = createFacility(createGeo(LINKED_VILLAGES), true);
        JsonNode body = okJson(post("/healthfacility/details", facilityRequest(facility)));
        assertFullFacility(body.get("entity"));
    }

    @Test
    void facilityListFullReturnsNestedAssociationsForEveryRow() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        createFacility(geo, true);
        createFacility(geo, true);
        SearchRequestDTO request = new SearchRequestDTO();
        request.setCountryId(geo.country.getId());
        request.setSearchTerm("");
        JsonNode body = okJson(post("/healthfacility/list-full", request));
        assertEquals(2, body.get("totalCount").asLong());
        assertEquals(2, body.get("entityList").size());
        body.get("entityList").forEach(this::assertFullFacility);
    }

    @Test
    void facilityListByCountryChiefdomAndIdsReturnNestedAssociations() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        createFacility(geo, true);
        for (JsonNode list : List.of(
                okJson(post("/healthfacility/country-list/" + geo.country.getId(), null)),
                okJson(post("/healthfacility/chiefdom-list/" + geo.chiefdom.getId(), null)),
                okJson(post("/healthfacility/chiefdom-list-by-ids", List.of(geo.chiefdom.getId()))),
                okJson(post("/healthfacility/district-list-by-ids", List.of(geo.district.getId()))))) {
            assertEquals(1, list.size());
            assertFullFacility(list.get(0));
        }
    }

    @Test
    void facilityListByTenantsAndDistrictFacilitiesReturnNestedAssociations() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        HealthFacility facility = createFacility(geo, true);
        JsonNode byTenants = okJson(post("/healthfacility/tenants-list", List.of(facility.getTenantId())));
        assertEquals(1, byTenants.size());
        assertFullFacility(byTenants.get(0));
        JsonNode byDistrict = okJson(post("/health-facility/all/" + facility.getTenantId(), null));
        assertEquals(1, byDistrict.size());
        assertFullFacility(byDistrict.get(0));
    }

    @Test
    void villagesOfFacilitiesAndVillageIdsAreReturned() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        HealthFacility facility = createFacility(geo, true);
        SearchRequestDTO request = new SearchRequestDTO();
        request.setTenantIds(List.of(facility.getTenantId()));
        JsonNode villages = okJson(post("/healthfacility/villages-list", request));
        assertEquals(LINKED_VILLAGES, villages.get("entity").size());
        UserSelectedTenantContextHolder.set(facility.getTenantId());
        JsonNode ids = okJson(post("/healthfacility/villages/id", null));
        assertEquals(LINKED_VILLAGES, ids.size());
    }

    @Test
    void facilityByFhirIdReturnsCulture() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        HealthFacility facility = createFacility(geo, true);
        String fhirId = uniqueName("fhir");
        inTransaction(() -> {
            entityManager.find(HealthFacility.class, facility.getId()).setFhirId(fhirId);
            return null;
        });
        JsonNode body = okJson(post("/healthfacility/details-by-fhir-id", java.util.Map.of("fhirId", fhirId)));
        assertEquals(geo.culture.getId(), body.get("cultureId").get("id").asLong());
    }

    @Test
    void facilityReturnedAsEntityHasEveryAssociation() throws Exception {
        HealthFacility facility = createFacility(createGeo(LINKED_VILLAGES), true);
        assertFullFacility(okJson(post("/healthfacility/" + facility.getTenantId(), null)));
        assertFullFacility(okJson(post("/healthfacility-by-id/" + facility.getId(), null)));
    }

    @Test
    void userRemoveSendsLinkedVillageIdsToTheUserService() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        HealthFacility facility = createFacility(geo, true);
        SearchRequestDTO request = new SearchRequestDTO();
        request.setId(1L);
        request.setTenantIds(List.of(facility.getTenantId()));
        okJson(post("/healthfacility/user-remove", request));
        ArgumentCaptor<SearchRequestDTO> captor = ArgumentCaptor.forClass(SearchRequestDTO.class);
        verify(userServiceApiInterface).removeAdmin(any(), any(), anyString(), captor.capture());
        assertEquals(new HashSet<>(geo.villages.stream().map(BaseEntity::getId).toList()),
                new HashSet<>(captor.getValue().getHealthFacilityLinkedVillages()));
    }

    @Test
    void validateReadsLinkedVillagesWithoutASession() throws Exception {
        HealthFacility facility = createFacility(createGeo(LINKED_VILLAGES), true);
        SearchRequestDTO request = facilityRequest(facility);
        request.setHealthFacilityId(facility.getId());
        request.setLinkedVillageIds(new ArrayList<>(facility.getLinkedVillages().stream().map(v -> v.getId()).toList()));
        okJson(post("/healthfacility/validate", request));
        verify(userServiceApiInterface).validatePeerSupervisors(any(), any(), any(), any());
    }

    @Test
    void filterListMapsFacilitiesWithoutASession() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        createFacility(geo, true);
        SearchRequestDTO request = new SearchRequestDTO();
        request.setCountryId(geo.country.getId());
        request.setSearchTerm("");
        JsonNode body = okJson(post("/healthfacility/filter-list", request));
        assertEquals(1, body.get("entityList").size());
    }

    @Test
    void updateChangesLinkedVillagesAndKeepsTheRest() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        HealthFacility facility = createFacility(geo, true);
        Long keptVillage = geo.villages.get(0).getId();
        java.util.Map<String, Object> request = map("id", facility.getId(), "tenantId", facility.getTenantId(),
                "address", "new address", "linkedVillageIds", List.of(keptVillage));
        okJson(put("/healthfacility/update", request));
        assertEquals(1, countRows("select count(*) from health_facility_village where health_facility_id = ?1",
                facility.getId()));
        assertEquals(keptVillage, ((Number) inTransaction(() -> entityManager.createNativeQuery(
                "select village_id from health_facility_village where health_facility_id = ?1")
                .setParameter(1, facility.getId()).getSingleResult())).longValue());
        assertEquals("new address", inTransaction(() -> entityManager.find(HealthFacility.class, facility.getId())
                .getAddress()));
        assertEquals(1, countRows("select count(*) from health_facility_clinical_workflow where health_facility_id = ?1",
                facility.getId()));
    }

    @Test
    void deleteMarksFacilityDeleted() throws Exception {
        HealthFacility facility = createFacility(createGeo(LINKED_VILLAGES), true);
        okJson(post("/healthfacility/delete", facilityRequest(facility)));
        HealthFacility stored = inTransaction(() -> entityManager.find(HealthFacility.class, facility.getId()));
        assertTrue(stored.isDeleted());
        assertFalse(stored.isActive());
    }

    // ---------------------------------------------------------------- T-W: writes

    @Test
    void deactivatePersistsOrganizationFacilityAndClearsVillages() throws Exception {
        HealthFacility facility = createFacility(createGeo(LINKED_VILLAGES), true);
        okJson(post("/healthfacility/deactivate", facilityRequest(facility)));
        assertFalse(findOrganization(facility.getTenantId()).isActive(), "organization.active");
        assertFalse(inTransaction(() -> entityManager.find(HealthFacility.class, facility.getId())).isActive());
        assertEquals(0, countRows("select count(*) from health_facility_village where health_facility_id = ?1",
                facility.getId()));
    }

    @Test
    void activatePersistsOrganizationFacilityAndRelinksVillages() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        HealthFacility facility = createFacility(geo, false);
        SearchRequestDTO request = facilityRequest(facility);
        request.setLinkedVillageIds(List.of(geo.villages.get(0).getId()));
        okJson(post("/healthfacility/activate", request));
        assertTrue(findOrganization(facility.getTenantId()).isActive(), "organization.active");
        assertTrue(inTransaction(() -> entityManager.find(HealthFacility.class, facility.getId())).isActive());
        assertEquals(1, countRows("select count(*) from health_facility_village where health_facility_id = ?1",
                facility.getId()));
    }

    @Test
    void createPersistsFacilityWithCascadedWorkflowsAndLinkedVillages() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        Long clinicalWorkflowId = inTransaction(() -> persistWorkflow(geo.country.getId(), "clinical")).getId();
        Long customizedWorkflowId = inTransaction(() -> persistWorkflow(geo.country.getId(), "customized")).getId();
        Long tenantId = inTransaction(() -> {
            com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization organization =
                    new com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization();
            organization.setName(uniqueName("organization"));
            entityManager.persist(organization);
            return organization.getId();
        });
        String name = uniqueName("created");
        java.util.Map<String, Object> request = map("name", name, "type", "PHU", "tenantId", tenantId,
                "country", map("id", geo.country.getId()), "district", map("id", geo.district.getId()),
                "chiefdom", map("id", geo.chiefdom.getId()),
                "linkedVillageIds", geo.villages.stream().map(v -> v.getId()).toList(),
                "clinicalWorkflowIds", List.of(clinicalWorkflowId),
                "customizedWorkflowIds", List.of(customizedWorkflowId));
        MvcResult result = post("/healthfacility/create", request);
        JsonNode body = okJson(result);
        Long id = body.get("id").asLong();
        assertEquals(1, countRows("select count(*) from health_facility where id = ?1 and name = ?2", id, name));
        assertEquals(LINKED_VILLAGES, countRows("select count(*) from health_facility_village where health_facility_id = ?1", id));
        assertEquals(1, countRows("select count(*) from health_facility_clinical_workflow where health_facility_id = ?1 and clinical_workflow_id = ?2",
                id, clinicalWorkflowId));
        assertEquals(1, countRows("select count(*) from health_facility_customized_workflow where health_facility_id = ?1 and customized_workflow_id = ?2",
                id, customizedWorkflowId));
    }

    @Test
    void programCreatePersistsProgramWithHealthFacilities() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        HealthFacility first = createFacility(geo, true);
        HealthFacility second = createFacility(geo, true);
        String name = uniqueName("program");
        MvcResult result = post("/program/create", map("name", name, "tenantId", 1,
                "country", map("id", geo.country.getId()),
                "healthFacilities", List.of(first.getId(), second.getId())));
        assertEquals(HTTP_CREATED, result.getResponse().getStatus(), describe(result));
        Long programId = ((Number) inTransaction(() -> entityManager.createNativeQuery(
                "select id from program where name = ?1").setParameter(1, name).getSingleResult())).longValue();
        assertEquals(2, countRows("select count(*) from health_facility_program where program_id = ?1", programId));
    }

    @Test
    void programUpdateReplacesHealthFacilities() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        HealthFacility first = createFacility(geo, true);
        HealthFacility second = createFacility(geo, true);
        Program program = createProgram(geo, Set.of(first), Set.of());
        MvcResult result = perform(MockMvcRequestBuilders.patch("/program/update"),
                map("id", program.getId(), "tenantId", 1, "healthFacilities", List.of(second.getId()),
                        "deletedHealthFacilities", List.of(first.getId()), "active", true));
        assertEquals(HTTP_OK, result.getResponse().getStatus(), describe(result));
        assertEquals(1, countRows("select count(*) from health_facility_program where program_id = ?1 and health_facility_id = ?2",
                program.getId(), second.getId()));
        assertEquals(1, countRows("select count(*) from deleted_health_facility_program where program_id = ?1 and health_facility_id = ?2",
                program.getId(), first.getId()));
    }

    @Test
    void medicationCreatePersistsMedicationWithGroups() throws Exception {
        Geo geo = createGeo(0);
        Category category = createCategory();
        Group group = createGroup();
        String name = uniqueName("created-medication");
        MvcResult result = post("/medication/create", List.of(map("name", name, "countryId", geo.country.getId(),
                "classificationId", 1, "brandId", 1, "dosageFormId", 1,
                "codeDetails", map("code", "A1,A2", "url", "http://system"),
                "category", map("id", category.getId(), "name", category.getName()),
                "groups", List.of(map("id", group.getId(), "name", group.getName())))));
        assertEquals(HTTP_CREATED, result.getResponse().getStatus(), describe(result));
        Long medicationId = ((Number) inTransaction(() -> entityManager.createNativeQuery(
                "select id from medication where name = ?1").setParameter(1, name).getSingleResult())).longValue();
        assertEquals(1, countRows("select count(*) from medication_group where medication_id = ?1 and group_id = ?2",
                medicationId, group.getId()));
    }

    @Test
    void medicationRemoveSoftDeletesAndKeepsGroups() throws Exception {
        Geo geo = createGeo(0);
        Group group = createGroup();
        Medication medication = createMedication(geo, createCategory(), Set.of(group));
        SearchRequestDTO request = new SearchRequestDTO();
        request.setId(medication.getId());
        MvcResult result = post("/medication/remove", request);
        assertEquals(HTTP_OK, result.getResponse().getStatus(), describe(result));
        Medication stored = inTransaction(() -> entityManager.find(Medication.class, medication.getId()));
        assertTrue(stored.isDeleted());
        assertEquals(1, countRows("select count(*) from medication_group where medication_id = ?1", medication.getId()));
    }

    // ---------------------------------------------------------------- T-ADM-2: Program

    @Test
    void programDetailsListsOnlyActiveFacilitiesAndLeavesTheJoinTablesUnchanged() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        HealthFacility active = createFacility(geo, true);
        HealthFacility inactive = createFacility(geo, false);
        HealthFacility deleted = createFacility(geo, true);
        Program program = createProgram(geo, Set.of(active, inactive), Set.of(deleted));
        long before = countRows("select count(*) from health_facility_program where program_id = ?1", program.getId());
        assertEquals(2, before);
        SearchRequestDTO request = new SearchRequestDTO();
        request.setId(program.getId());
        request.setTenantId(1L);
        JsonNode body = okJson(post("/program/details", request));
        JsonNode details = body.get("entity");
        assertEquals(1, details.get("healthFacilities").size());
        assertFullFacility(details.get("healthFacilities").get(0));
        assertEquals(active.getId(), details.get("healthFacilities").get(0).get("id").asLong());
        assertEquals(1, details.get("deletedHealthFacilities").size());
        assertEquals(deleted.getId(), details.get("deletedHealthFacilities").get(0).asLong());
        assertEquals(geo.country.getName(), details.get("country").get("name").asText());
        assertEquals(before, countRows("select count(*) from health_facility_program where program_id = ?1", program.getId()),
                "the inactive facility link must not be removed by a read");
        assertEquals(1, countRows("select count(*) from deleted_health_facility_program where program_id = ?1", program.getId()));
    }

    @Test
    void programsByHealthFacilityIdsReturnsEachProgramOnceWithNestedFacilities() throws Exception {
        Geo geo = createGeo(LINKED_VILLAGES);
        HealthFacility first = createFacility(geo, true);
        HealthFacility second = createFacility(geo, true);
        HealthFacility deleted = createFacility(geo, true);
        Program program = createProgram(geo, Set.of(first, second), Set.of(deleted));
        JsonNode body = okJson(post("/program/get-by-healthfacility-ids", List.of(first.getId(), second.getId())));
        assertEquals(1, body.size(), "the program matches two facilities but must be returned once");
        assertEquals(program.getId(), body.get(0).get("id").asLong());
        assertEquals(2, body.get(0).get("healthFacilities").size());
        body.get(0).get("healthFacilities").forEach(this::assertFullFacility);
        assertEquals(1, body.get(0).get("deletedHealthFacilities").size());
        assertFullFacility(body.get(0).get("deletedHealthFacilities").get(0));
    }

    // ---------------------------------------------------------------- T-ADM-3: Medication / Classification

    private void assertFullMedication(JsonNode medication, int groups) {
        assertFalse(medication.get("category").isNull(), "category");
        assertFalse(medication.get("category").get("name").asText().isEmpty());
        assertEquals(groups, medication.get("groups").size(), "groups");
    }

    @Test
    void medicationDetailsAndByNameReturnCategoryAndGroups() throws Exception {
        Geo geo = createGeo(0);
        Medication medication = createMedication(geo, createCategory(), Set.of(createGroup(), createGroup()));
        SearchRequestDTO byId = new SearchRequestDTO();
        byId.setId(medication.getId());
        assertFullMedication(okJson(post("/medication/details", byId)).get("entity"), 2);
        SearchRequestDTO byName = new SearchRequestDTO();
        byName.setName(medication.getName());
        assertFullMedication(okJson(post("/medication/getByName", byName)), 2);
    }

    @Test
    void medicationListSearchAndIdsReturnCategoryAndGroups() throws Exception {
        Geo geo = createGeo(0);
        Category category = createCategory();
        Medication first = createMedication(geo, category, Set.of(createGroup(), createGroup()));
        Medication second = createMedication(geo, category, Set.of(createGroup()));
        SearchRequestDTO list = new SearchRequestDTO();
        list.setCountryId(geo.country.getId());
        list.setSearchTerm("");
        list.setLimit(10);
        JsonNode listed = okJson(post("/medication/list", list));
        assertEquals(2, listed.get("totalCount").asLong());
        assertEquals(2, listed.get("entityList").size());
        listed.get("entityList").forEach(medication -> assertFullMedication(medication,
                medication.get("id").asLong() == first.getId() ? 2 : 1));

        UserContextHolder.getUserDto().setCountry(geo.country);
        SearchRequestDTO search = new SearchRequestDTO();
        search.setSearchTerm("medication");
        JsonNode searched = okJson(post("/medication/search", search));
        assertEquals(2, searched.get("entityList").size());

        JsonNode byIds = okJson(post("/medication/search-by-ids", List.of(first.getId(), second.getId())));
        assertEquals(2, byIds.size());
        byIds.forEach(medication -> assertFullMedication(medication, medication.get("id").asLong() == first.getId() ? 2 : 1));

        JsonNode details = okJson(post("/medication/details-by-ids", List.of(first.getId())));
        assertEquals(2, details.get(String.valueOf(first.getId())).get("groups").size());
        assertFalse(details.get(String.valueOf(first.getId())).get("category").isNull());
    }

    @Test
    void recommendedMedicationsReturnCategoryAndGroups() throws Exception {
        Geo geo = createGeo(0);
        Medication medication = createMedication(geo, createCategory(), Set.of(createGroup()));
        inTransaction(() -> {
            entityManager.find(Medication.class, medication.getId()).setRecommended(true);
            return null;
        });
        SearchRequestDTO request = new SearchRequestDTO();
        request.setCountryId(geo.country.getId());
        JsonNode body = okJson(post("/medication/recommendation", request));
        assertEquals(1, body.get("entityList").size());
        assertFullMedication(body.get("entityList").get(0), 1);
    }

    @Test
    void classificationListReturnsBrandsAndCountry() throws Exception {
        Geo geo = createGeo(0);
        Classification classification = createClassification(geo, 2);
        SearchRequestDTO request = new SearchRequestDTO();
        request.setCountryId(geo.country.getId());
        JsonNode body = okJson(post("/medication/classification-list", request));
        assertEquals(1, body.get("entityList").size());
        assertEquals(classification.getId(), body.get("entityList").get(0).get("id").asLong());
        assertEquals(2, body.get("entityList").get(0).get("brands").size());
    }

    // ---------------------------------------------------------------- T-Q: statement counts

    private long statementsFor(String url, Object body) throws Exception {
        org.hibernate.stat.Statistics statistics = entityManager.getEntityManagerFactory()
                .unwrap(org.hibernate.SessionFactory.class).getStatistics();
        okJson(post(url, body));
        statistics.clear();
        okJson(post(url, body));
        return statistics.getPrepareStatementCount();
    }

    @Test
    void medicationListStatementsDoNotGrowPerRow() throws Exception {
        Geo small = createGeo(0);
        Category category = createCategory();
        createMedication(small, category, Set.of(createGroup()));
        Geo large = createGeo(0);
        for (int i = 0; i < 8; i++) {
            createMedication(large, category, Set.of(createGroup()));
        }
        SearchRequestDTO smallRequest = new SearchRequestDTO();
        smallRequest.setCountryId(small.country.getId());
        smallRequest.setSearchTerm("");
        smallRequest.setLimit(20);
        SearchRequestDTO largeRequest = new SearchRequestDTO();
        largeRequest.setCountryId(large.country.getId());
        largeRequest.setSearchTerm("");
        largeRequest.setLimit(20);
        long one = statementsFor("/medication/list", smallRequest);
        long eight = statementsFor("/medication/list", largeRequest);
        assertTrue(eight <= one + 1, "statements for 8 rows (" + eight + ") must not grow per row vs 1 row (" + one + ")");
    }

    @Test
    void facilityByFhirIdDoesNotLoadLinkedVillages() throws Exception {
        HealthFacility facility = createFacility(createGeo(LINKED_VILLAGES), true);
        String fhirId = uniqueName("fhir");
        inTransaction(() -> {
            entityManager.find(HealthFacility.class, facility.getId()).setFhirId(fhirId);
            return null;
        });
        org.hibernate.stat.Statistics statistics = entityManager.getEntityManagerFactory()
                .unwrap(org.hibernate.SessionFactory.class).getStatistics();
        statistics.clear();
        JsonNode body = okJson(post("/healthfacility/details-by-fhir-id", java.util.Map.of("fhirId", fhirId)));
        assertFalse(body.get("chiefdom").isNull(), "chiefdom");
        assertFalse(body.get("district").isNull(), "district");
        assertEquals(0, statistics.getCollectionStatistics(HealthFacility.class.getName() + ".linkedVillages")
                .getLoadCount(), "health_facility_village must not be read");
    }

    @Test
    void facilityListFullStatementsDoNotGrowPerRow() throws Exception {
        Geo small = createGeo(LINKED_VILLAGES);
        createFacility(small, true);
        Geo large = createGeo(LINKED_VILLAGES);
        for (int i = 0; i < 8; i++) {
            createFacility(large, true);
        }
        SearchRequestDTO smallRequest = new SearchRequestDTO();
        smallRequest.setCountryId(small.country.getId());
        smallRequest.setSearchTerm("");
        smallRequest.setLimit(20);
        SearchRequestDTO largeRequest = new SearchRequestDTO();
        largeRequest.setCountryId(large.country.getId());
        largeRequest.setSearchTerm("");
        largeRequest.setLimit(20);
        long one = statementsFor("/healthfacility/list-full", smallRequest);
        long eight = statementsFor("/healthfacility/list-full", largeRequest);
        assertTrue(eight <= one + 1, "statements for 8 rows (" + eight + ") must not grow per row vs 1 row (" + one + ")");
    }
}
