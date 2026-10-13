package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.DiseaseConditionDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.DiseaseCategoryJpaTestConfiguration;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCondition;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DiseaseCategoryRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * <p>
 * Drives the real {@link StaticDataServiceImpl#setMetaDateCache()} against a real PostgreSQL database with no Open
 * Session In View and no surrounding transaction, i.e. the cold Redis cache rebuild behind
 * {@code POST /static-data/form-data}. Redis is replaced by an in-memory stand-in and every repository other than
 * {@link DiseaseCategoryRepository} returns empty results, so the test isolates the disease category mapping.
 * </p>
 * <p>
 * This is a Testcontainers based integration test and therefore needs a Docker daemon. Surefire does not pick up
 * {@code *IT} classes by default, run it with {@code mvn test -Dtest=StaticDataServiceMetaCacheIT}.
 * </p>
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = DiseaseCategoryJpaTestConfiguration.class)
class StaticDataServiceMetaCacheIT {

    private static final String DIABETES = "Diabetes";
    private static final String HYPERTENSION = "Hypertension";
    private static final String CATEGORY_TYPE = "NCD";
    private static final String CONDITION_PREFIX = "condition-";
    private static final String DATABASE_DOWN = "database is down";
    private static final String CACHE_DOWN = "cache is down";

    @Autowired
    private DiseaseCategoryRepository diseaseCategoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    private RedisTemplate<String, Map<String, List<MetaDataDTO>>> redisTemplate;

    private ValueOperations<String, Map<String, List<MetaDataDTO>>> valueOperations;

    private Map<String, Map<String, List<MetaDataDTO>>> redisStore;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void seed() {
        persistCategory(DIABETES, 2);
        persistCategory(HYPERTENSION, 1);
        redisStore = new HashMap<>();
        redisTemplate = mock(RedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(any())).thenAnswer(invocation -> redisStore.get((String) invocation.getArgument(0)));
        doAnswer(invocation -> redisStore.put(invocation.getArgument(0), invocation.getArgument(1)))
                .when(valueOperations).set(any(), any());
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from " + TableConstants.DISEASE_CONDITION);
        jdbcTemplate.update("delete from " + TableConstants.DISEASE_CATEGORY);
    }

    @Test
    void coldCacheRebuildSucceedsWithoutOpenSessionAndPopulatesTheCache() {
        StaticDataServiceImpl service = newService(diseaseCategoryRepository);

        Map<String, List<MetaDataDTO>> metaData = service.setMetaDateCache();

        List<MetaDataDTO> diseases = metaData.get(Constants.DISEASE);
        assertEquals(Set.of(DIABETES, HYPERTENSION),
                diseases.stream().map(MetaDataDTO::getName).collect(Collectors.toSet()));
        assertEquals(Set.of(CONDITION_PREFIX + DIABETES + 1, CONDITION_PREFIX + DIABETES + 2),
                conditionNames(diseases, DIABETES));
        assertEquals(Set.of(CONDITION_PREFIX + HYPERTENSION + 1), conditionNames(diseases, HYPERTENSION));
        verify(valueOperations, times(1)).set(eq(Constants.META), any());
        assertSame(metaData, redisStore.get(Constants.META), "the rebuilt metadata is what gets cached");
    }

    @Test
    void warmCacheIsServedWithoutTouchingTheDatabaseOrRewritingTheCache() {
        Map<String, List<MetaDataDTO>> cached = new HashMap<>();
        cached.put(Constants.DISEASE, new ArrayList<>());
        redisStore.put(Constants.META, cached);
        DiseaseCategoryRepository failingRepository = mock(DiseaseCategoryRepository.class);
        when(failingRepository.findAllByIsActiveTrueAndIsDeletedFalse())
                .thenThrow(new DataAccessResourceFailureException(DATABASE_DOWN));

        Map<String, List<MetaDataDTO>> metaData = newService(failingRepository).setMetaDateCache();

        assertSame(cached, metaData);
        verify(failingRepository, never()).findAllByIsActiveTrueAndIsDeletedFalse();
        verify(valueOperations, never()).set(any(), any());
    }

    @Test
    void secondRequestAfterColdRebuildIsServedFromTheCache() {
        StaticDataServiceImpl service = newService(diseaseCategoryRepository);
        Map<String, List<MetaDataDTO>> rebuilt = service.setMetaDateCache();
        jdbcTemplate.update("delete from " + TableConstants.DISEASE_CONDITION);
        jdbcTemplate.update("delete from " + TableConstants.DISEASE_CATEGORY);

        Map<String, List<MetaDataDTO>> repeated = service.setMetaDateCache();

        assertSame(rebuilt, repeated, "the second call must read the cache, not rebuild from the (now empty) tables");
        assertEquals(2, repeated.get(Constants.DISEASE).size());
        verify(valueOperations, times(1)).set(eq(Constants.META), any());
    }

    @Test
    void databaseFailureDuringRebuildPropagatesAndNothingIsCached() {
        DiseaseCategoryRepository failingRepository = mock(DiseaseCategoryRepository.class);
        when(failingRepository.findAllByIsActiveTrueAndIsDeletedFalse())
                .thenThrow(new DataAccessResourceFailureException(DATABASE_DOWN));
        StaticDataServiceImpl service = newService(failingRepository);

        DataAccessResourceFailureException failure = assertThrows(DataAccessResourceFailureException.class,
                service::setMetaDateCache);

        assertEquals(DATABASE_DOWN, failure.getMessage());
        assertFalse(redisStore.containsKey(Constants.META));
        verify(valueOperations, never()).set(any(), any());
    }

    @Test
    void cacheWriteFailureAfterRebuildPropagates() {
        doThrow(new RedisSystemException(CACHE_DOWN, new IllegalStateException(CACHE_DOWN))).when(valueOperations)
                .set(any(), any());
        StaticDataServiceImpl service = newService(diseaseCategoryRepository);

        RedisSystemException failure = assertThrows(RedisSystemException.class, service::setMetaDateCache);

        assertTrue(failure.getMessage().contains(CACHE_DOWN));
        assertFalse(redisStore.containsKey(Constants.META));
    }

    private Set<String> conditionNames(List<MetaDataDTO> diseases, String categoryName) {
        List<DiseaseConditionDTO> conditions = diseases.stream().filter(dto -> categoryName.equals(dto.getName()))
                .findFirst().orElseThrow().getDiseaseCondition();
        return conditions.stream().map(DiseaseConditionDTO::getName).collect(Collectors.toSet());
    }

    /**
     * Builds the real service, wiring the given disease category repository and the in-memory Redis stand-in; every
     * other collaborator is a Mockito mock that returns empty results.
     */
    private StaticDataServiceImpl newService(DiseaseCategoryRepository repository) {
        try {
            Constructor<?> constructor = StaticDataServiceImpl.class.getConstructors()[0];
            Object[] arguments = Arrays.stream(constructor.getParameterTypes()).map(type -> {
                if (DiseaseCategoryRepository.class.equals(type)) {
                    return repository;
                }
                return RedisTemplate.class.equals(type) ? redisTemplate : mock(type);
            }).toArray();
            return (StaticDataServiceImpl) constructor.newInstance(arguments);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void persistCategory(String name, int conditionCount) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            List<DiseaseCondition> conditions = new ArrayList<>();
            for (int index = 1; index <= conditionCount; index++) {
                DiseaseCondition condition = new DiseaseCondition();
                condition.setName(CONDITION_PREFIX + name + index);
                condition.setDisplayOrder(index);
                condition.setValue(CONDITION_PREFIX + name + index);
                entityManager.persist(condition);
                conditions.add(condition);
            }
            DiseaseCategory category = new DiseaseCategory();
            category.setName(name);
            category.setDisplayOrder(conditionCount);
            category.setValue(name);
            category.setType(CATEGORY_TYPE);
            category.setDiseaseCondition(conditions);
            entityManager.persist(category);
            entityManager.flush();
            conditions.forEach(condition -> condition.setDiseaseId(category.getId()));
        });
    }
}
