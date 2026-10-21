package com.mdtlabs.coreplatform.adminservice.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.AdminServiceApplication;
import com.mdtlabs.coreplatform.adminservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.model.entity.Brand;
import com.mdtlabs.coreplatform.adminservice.model.entity.Category;
import com.mdtlabs.coreplatform.adminservice.model.entity.Classification;
import com.mdtlabs.coreplatform.adminservice.model.entity.Group;
import com.mdtlabs.coreplatform.adminservice.model.entity.Medication;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.OrganizationUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Program;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Real-Postgres integration base for the open-in-view (OIV) disablement of admin-service.
 * <p>
 * The context runs with {@code spring.jpa.open-in-view=false}; the concrete subclasses pick
 * {@code hibernate.enable_lazy_load_no_trans} (S1 = true, S2 = false). The tests go through the real
 * controllers with MockMvc, so the response is serialized by the real message converters after the
 * service has returned, exactly where a lazy association would fail. Run with Docker available:
 * {@code mvn -B test -Dtest=OpenInView*IT -Dsurefire.failIfNoSpecifiedTests=false}.
 * </p>
 */
@SpringBootTest(classes = AdminServiceApplication.class, properties = {
        "spring.jpa.open-in-view=false",
        "spring.jpa.hibernate.ddl-auto=create",
        "spring.jpa.properties.hibernate.dialect=com.mdtlabs.coreplatform.adminservice.integration.JsonbPostgreSQLDialect",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "spring.main.allow-bean-definition-overriding=true",
        "REDIS_HOST=localhost", "REDIS_PORT=6379", "spring.redis.pool.min-idle=0",
        "USER_SERVICE=http://localhost:1", "AUTH_SERVICE=http://localhost:1", "FHIR_SERVICE=http://localhost:1",
        "DOMAIN_NAME=localhost", "ENVIRONMENT=test", "API_KEY_PATH=none",
        "AWS_ENVIRONMENT=test", "SERVER_REGION=us-east-1"})
@AutoConfigureMockMvc(addFilters = false)
abstract class OpenInViewItBase {

    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final List<String> SCHEMA_PATCH = List.of(
            "ALTER TABLE user_village ADD COLUMN IF NOT EXISTS is_active boolean DEFAULT true",
            "ALTER TABLE user_village ADD COLUMN IF NOT EXISTS is_deleted boolean DEFAULT false",
            "CREATE TABLE IF NOT EXISTS insight_user_organization (user_id bigint, organization_id bigint)",
            "CREATE TABLE IF NOT EXISTS report_user_organization (user_id bigint, organization_id bigint)");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("DATABASE_URL", POSTGRES::getJdbcUrl);
        registry.add("DATABASE_USERNAME", POSTGRES::getUsername);
        registry.add("DATABASE_PASSWORD", POSTGRES::getPassword);
    }

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected TransactionTemplate transactionTemplate;

    @PersistenceContext
    protected EntityManager entityManager;

    @MockitoBean
    protected UserServiceApiInterface userServiceApiInterface;

    @MockitoBean
    protected FhirServiceApiInterface fhirServiceApiInterface;

    @MockitoBean
    protected OrganizationUtil organizationUtil;

    /**
     * Production columns of the user-service tables read by native queries of the village repository, which
     * Hibernate's schema generation of the admin-service entities does not create.
     */
    @BeforeEach
    void patchSchema() {
        for (String statement : SCHEMA_PATCH) {
            jdbcTemplate.execute(statement);
        }
    }

    @BeforeEach
    void setUpUserContext() {
        Role superAdmin = new Role();
        superAdmin.setName(Constants.ROLE_SUPER_ADMIN);
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setClient(Constants.CLIENT_WEB);
        user.setRoles(List.of(superAdmin));
        UserContextHolder.setUserDto(user);
    }

    @AfterEach
    void clearUserContext() {
        UserContextHolder.clear();
        UserSelectedTenantContextHolder.clear();
    }

    protected <T> T inTransaction(Supplier<T> work) {
        return transactionTemplate.execute(status -> work.get());
    }

    protected String uniqueName(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }

    protected MvcResult post(String url, Object body) throws Exception {
        return perform(MockMvcRequestBuilders.post(url), body);
    }

    protected MvcResult perform(MockHttpServletRequestBuilder builder, Object body) throws Exception {
        MockHttpServletRequestBuilder request = builder.contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            request.content(objectMapper.writeValueAsString(body));
        }
        return mockMvc.perform(request).andReturn();
    }

    protected MvcResult put(String url, Object body) throws Exception {
        return perform(MockMvcRequestBuilders.put(url), body);
    }

    protected com.fasterxml.jackson.databind.JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    /** Persisted reference data shared by the fixtures of one test. */
    protected static final class Geo {
        Country country;
        District district;
        Chiefdom chiefdom;
        Culture culture;
        List<Village> villages = new ArrayList<>();
    }

    protected Geo createGeo(int villageCount) {
        return inTransaction(() -> {
            Geo geo = new Geo();
            geo.country = new Country();
            geo.country.setName(uniqueName("country"));
            entityManager.persist(geo.country);
            geo.district = new District();
            geo.district.setName(uniqueName("district"));
            geo.district.setCountryId(geo.country.getId());
            entityManager.persist(geo.district);
            geo.chiefdom = new Chiefdom();
            geo.chiefdom.setName(uniqueName("chiefdom"));
            geo.chiefdom.setCountryId(geo.country.getId());
            geo.chiefdom.setDistrictId(geo.district.getId());
            entityManager.persist(geo.chiefdom);
            geo.culture = new Culture();
            geo.culture.setName(uniqueName("culture"));
            geo.culture.setCode("EN");
            geo.culture.setAppTypes(List.of("COMMUNITY"));
            entityManager.persist(geo.culture);
            for (int i = 0; i < villageCount; i++) {
                Village village = new Village();
                village.setName(uniqueName("village"));
                village.setCountryId(geo.country.getId());
                village.setDistrictId(geo.district.getId());
                village.setChiefdomId(geo.chiefdom.getId());
                entityManager.persist(village);
                geo.villages.add(village);
            }
            return geo;
        });
    }

    protected ClinicalWorkflow persistWorkflow(Long countryId, String moduleType) {
        ClinicalWorkflow workflow = new ClinicalWorkflow();
        workflow.setName(uniqueName("workflow"));
        workflow.setModuleType(moduleType);
        workflow.setCountryId(countryId);
        workflow.setViewScreens(List.of("screen"));
        entityManager.persist(workflow);
        return workflow;
    }

    /** Facility with its own organization (tenant), two linked villages, one clinical and one customized workflow. */
    protected HealthFacility createFacility(Geo geo, boolean active) {
        return inTransaction(() -> {
            Organization organization = new Organization();
            organization.setName(uniqueName("organization"));
            organization.setFormName("healthfacility");
            organization.setActive(active);
            entityManager.persist(organization);
            HealthFacility facility = new HealthFacility();
            facility.setName(uniqueName("facility"));
            facility.setType("PHU");
            facility.setCountry(geo.country);
            facility.setDistrict(geo.district);
            facility.setChiefdom(geo.chiefdom);
            facility.setCulture(geo.culture);
            facility.setTenantId(organization.getId());
            facility.setActive(active);
            facility.setLinkedVillages(new ArrayList<>(geo.villages));
            facility.setClinicalWorkflows(new ArrayList<>(List.of(persistWorkflow(geo.country.getId(), Constants.CLINICAL))));
            facility.setCustomizedWorkflows(new ArrayList<>(List.of(persistWorkflow(geo.country.getId(), Constants.CUSTOMIZED))));
            entityManager.persist(facility);
            return facility;
        });
    }

    protected Organization findOrganization(Long id) {
        return inTransaction(() -> entityManager.find(Organization.class, id));
    }

    protected long countRows(String sql, Object... params) {
        return inTransaction(() -> {
            var query = entityManager.createNativeQuery(sql);
            for (int i = 0; i < params.length; i++) {
                query.setParameter(i + 1, params[i]);
            }
            return ((Number) query.getSingleResult()).longValue();
        });
    }

    protected Program createProgram(Geo geo, Set<HealthFacility> active, Set<HealthFacility> deleted) {
        return inTransaction(() -> {
            Program program = new Program(uniqueName("program"), 1L, geo.country);
            program.setHealthFacilities(managed(HealthFacility.class, active));
            program.setDeletedHealthFacilities(managed(HealthFacility.class, deleted));
            entityManager.persist(program);
            return program;
        });
    }

    /** Re-reads detached fixtures inside the running transaction, as the entities are cascade-persisted. */
    private <T extends BaseEntity> Set<T> managed(Class<T> type, Set<T> detached) {
        Set<T> managed = new java.util.HashSet<>();
        detached.forEach(entity -> managed.add(entityManager.find(type, entity.getId())));
        return managed;
    }

    protected Medication createMedication(Geo geo, Category category, Set<Group> groups) {
        return inTransaction(() -> {
            Medication medication = new Medication();
            medication.setName(uniqueName("medication"));
            medication.setCountryId(geo.country.getId());
            medication.setCategory(category);
            medication.setGroups(managed(Group.class, groups));
            medication.setBrandName("brand");
            medication.setDosageFormName("tablet");
            medication.setClassificationName("classification");
            Medication.Code code = new Medication.Code();
            code.setCode("C1");
            code.setSystem("http://system");
            code.setDisplay("display");
            medication.setCodes(List.of(code));
            entityManager.persist(medication);
            return medication;
        });
    }

    protected Category createCategory() {
        return inTransaction(() -> {
            Category category = new Category();
            category.setName(uniqueName("category"));
            entityManager.persist(category);
            return category;
        });
    }

    protected Group createGroup() {
        return inTransaction(() -> {
            Group group = new Group();
            group.setName(uniqueName("group"));
            entityManager.persist(group);
            return group;
        });
    }

    protected Classification createClassification(Geo geo, int brandCount) {
        return inTransaction(() -> {
            Classification classification = new Classification();
            classification.setName(uniqueName("classification"));
            classification.setCountry(geo.country);
            List<Brand> brands = new ArrayList<>();
            for (int i = 0; i < brandCount; i++) {
                Brand brand = new Brand();
                brand.setName(uniqueName("brand"));
                entityManager.persist(brand);
                brands.add(brand);
            }
            classification.setBrands(brands);
            entityManager.persist(classification);
            return classification;
        });
    }

    protected static Map<String, Object> map(Object... keyValues) {
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            result.put((String) keyValues[i], keyValues[i + 1]);
        }
        return result;
    }

    protected void resetMocks() {
        Mockito.reset(userServiceApiInterface, fhirServiceApiInterface);
    }
}
