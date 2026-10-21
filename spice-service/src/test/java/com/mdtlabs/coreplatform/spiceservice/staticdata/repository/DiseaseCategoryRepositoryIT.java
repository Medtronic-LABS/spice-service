package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.hibernate.Hibernate;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.modelmapper.MappingException;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.DiseaseConditionDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.DiseaseCategoryJpaTestConfiguration;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCondition;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * <p>
 * Runs {@link DiseaseCategoryRepository} against a real PostgreSQL database with no surrounding transaction and no Open
 * Session In View, so a lazy association that is not fetched by the query fails exactly as it does in production.
 * </p>
 * <p>
 * This is a Testcontainers based integration test and therefore needs a Docker daemon. Surefire does not pick up
 * {@code *IT} classes by default, run it with {@code mvn test -Dtest=DiseaseCategoryRepositoryIT}.
 * </p>
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = DiseaseCategoryJpaTestConfiguration.class)
class DiseaseCategoryRepositoryIT {

    private static final String DIABETES = "Diabetes";
    private static final String HYPERTENSION = "Hypertension";
    private static final String MENTAL_HEALTH = "Mental health";
    private static final String INACTIVE_CATEGORY = "Inactive category";
    private static final String DELETED_CATEGORY = "Deleted category";
    private static final String CATEGORY_TYPE = "NCD";
    private static final String CONDITION_PREFIX = "condition-";
    private static final int FIRST_ORDER = 1;
    private static final int SECOND_ORDER = 2;
    private static final int THIRD_ORDER = 3;

    @Autowired
    private DiseaseCategoryRepository diseaseCategoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    @BeforeEach
    void seed() {
        // display orders are deliberately the reverse of insertion order, so physical row order cannot satisfy them
        persistCategory(DIABETES, SECOND_ORDER, true, false, 2);
        persistCategory(HYPERTENSION, THIRD_ORDER, true, false, 1);
        persistCategory(MENTAL_HEALTH, FIRST_ORDER, true, false, 0);
        persistCategory(INACTIVE_CATEGORY, FIRST_ORDER, false, false, 1);
        persistCategory(DELETED_CATEGORY, FIRST_ORDER, true, true, 1);
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from " + TableConstants.DISEASE_CONDITION);
        jdbcTemplate.update("delete from " + TableConstants.DISEASE_CATEGORY);
    }

    @Test
    void activeCategoriesAreReturnedWithConditionsInitializedOutsideASession() {
        List<DiseaseCategory> categories = diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse();

        assertEquals(Set.of(DIABETES, HYPERTENSION, MENTAL_HEALTH),
                categories.stream().map(DiseaseCategory::getName).collect(Collectors.toSet()));
        assertEquals(3, categories.size(), "a fetched collection must not duplicate the owning category");
        assertEquals(List.of(MENTAL_HEALTH, DIABETES, HYPERTENSION),
                categories.stream().map(DiseaseCategory::getName).toList(), "categories are ordered by display order");
        assertEquals(List.of(CONDITION_PREFIX + DIABETES + SECOND_ORDER, CONDITION_PREFIX + DIABETES + FIRST_ORDER),
                conditionsOf(categories, DIABETES).stream().map(DiseaseCondition::getName).toList(),
                "conditions are ordered by display order");
        categories.forEach(category -> assertTrue(Hibernate.isInitialized(category.getDiseaseCondition()),
                category.getName() + " must have its conditions loaded by the query itself"));
        assertEquals(2, conditionsOf(categories, DIABETES).size());
        assertEquals(1, conditionsOf(categories, HYPERTENSION).size());
        assertTrue(conditionsOf(categories, MENTAL_HEALTH).isEmpty());
    }

    @Test
    void activeCategoriesMapToMetaDataWithoutLazyInitializationFailure() {
        ModelMapper modelMapper = new ModelMapper();
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);

        List<MetaDataDTO> metaData = modelMapper.map(diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse(),
                new TypeToken<List<MetaDataDTO>>() {
                }.getType());

        assertEquals(3, metaData.size());
        MetaDataDTO diabetes = metaData.stream().filter(dto -> DIABETES.equals(dto.getName())).findFirst()
                .orElseThrow();
        assertEquals(List.of(MENTAL_HEALTH, DIABETES, HYPERTENSION),
                metaData.stream().map(MetaDataDTO::getName).toList(), "the cached order follows display order");
        assertEquals(SECOND_ORDER, diabetes.getDisplayOrder());
        assertEquals(CATEGORY_TYPE, diabetes.getType());
        List<DiseaseConditionDTO> conditions = diabetes.getDiseaseCondition();
        assertEquals(Set.of(CONDITION_PREFIX + DIABETES + FIRST_ORDER, CONDITION_PREFIX + DIABETES + SECOND_ORDER),
                conditions.stream().map(DiseaseConditionDTO::getName).collect(Collectors.toSet()));
        conditions.forEach(condition -> assertEquals(diabetes.getId(), condition.getDiseaseId()));
        MetaDataDTO mentalHealth = metaData.stream().filter(dto -> MENTAL_HEALTH.equals(dto.getName())).findFirst()
                .orElseThrow();
        assertTrue(mentalHealth.getDiseaseCondition().isEmpty());
    }

    /**
     * Control: proves this test has no ambient session. A query that does not fetch the association still fails with the
     * exception from the defect, so the passing tests above are attributable to the fetch and not to a leaked session.
     */
    @Test
    void controlQueryWithoutFetchStillFailsOutsideASession() {
        ModelMapper modelMapper = new ModelMapper();
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        List<DiseaseCategory> unfetched = diseaseCategoryRepository.findAll();

        Type metaDataListType = new TypeToken<List<MetaDataDTO>>() {
        }.getType();

        MappingException failure = assertThrows(MappingException.class,
                () -> modelMapper.map(unfetched, metaDataListType));

        assertTrue(hasCause(failure, LazyInitializationException.class));
    }

    private void persistCategory(String name, int displayOrder, boolean isActive, boolean isDeleted,
            int conditionCount) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            List<DiseaseCondition> conditions = new ArrayList<>();
            for (int index = 1; index <= conditionCount; index++) {
                DiseaseCondition condition = new DiseaseCondition();
                condition.setName(CONDITION_PREFIX + name + index);
                condition.setDisplayOrder(conditionCount - index + 1);
                condition.setValue(CONDITION_PREFIX + name + index);
                entityManager.persist(condition);
                conditions.add(condition);
            }
            DiseaseCategory category = new DiseaseCategory();
            category.setName(name);
            category.setDisplayOrder(displayOrder);
            category.setValue(name);
            category.setType(CATEGORY_TYPE);
            category.setActive(isActive);
            category.setDeleted(isDeleted);
            category.setDiseaseCondition(conditions);
            entityManager.persist(category);
            entityManager.flush();
            conditions.forEach(condition -> condition.setDiseaseId(category.getId()));
        });
    }

    private List<DiseaseCondition> conditionsOf(List<DiseaseCategory> categories, String name) {
        return categories.stream().filter(category -> name.equals(category.getName())).findFirst().orElseThrow()
                .getDiseaseCondition();
    }

    /**
     * ModelMapper reports the underlying exceptions through its error messages rather than the cause chain.
     */
    private boolean hasCause(MappingException failure, Class<? extends Throwable> type) {
        return failure.getErrorMessages().stream().anyMatch(message -> type.isInstance(message.getCause()));
    }
}
