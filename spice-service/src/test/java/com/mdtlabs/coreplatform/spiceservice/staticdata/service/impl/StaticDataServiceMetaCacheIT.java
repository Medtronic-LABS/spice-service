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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.DiseaseConditionDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.DiseaseCategoryJpaTestConfiguration;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCondition;
import com.mdtlabs.coreplatform.spiceservice.common.model.ModelAnswers;
import com.mdtlabs.coreplatform.spiceservice.common.model.ModelQuestions;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DiseaseCategoryRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ModelQuestionsRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * <p>
 * Drives the real {@link StaticDataServiceImpl#setMetaDateCache()} against a real PostgreSQL database with no Open
 * Session In View and no surrounding transaction, i.e. the cold Redis cache rebuild behind
 * {@code POST /static-data/form-data}. Redis is replaced by an in-memory stand-in and every repository other than
 * {@link DiseaseCategoryRepository} and {@link ModelQuestionsRepository} returns empty results, so the tests isolate
 * the disease category and model question (with their lazy {@code modelAnswers}) mapping.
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
    private static final String FIRST_QUESTION = "First question";
    private static final String SECOND_QUESTION = "Second question";
    private static final String OTHER_WORKFLOW_QUESTION = "Other workflow question";
    private static final String OTHER_COUNTRY_QUESTION = "Other country question";
    private static final String INACTIVE_QUESTION = "Inactive question";
    private static final String DELETED_QUESTION = "Deleted question";
    private static final String ANSWER_PREFIX = "answer-";
    private static final String QUESTION_TYPE = "PHQ4";
    private static final String WORKFLOW = "Community";
    private static final String OTHER_WORKFLOW = "Facility";
    private static final long COUNTRY_ID = 1L;
    private static final long OTHER_COUNTRY_ID = 2L;
    private static final long CULTURE_ID = 1L;
    private static final long USER_ID = 1L;
    private static final String NAME = "name";
    private static final String MODEL_ANSWERS = "modelAnswers";

    @Autowired
    private DiseaseCategoryRepository diseaseCategoryRepository;

    @Autowired
    private ModelQuestionsRepository modelQuestionsRepository;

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
        UserContextHolder.clear();
        jdbcTemplate.update("delete from " + TableConstants.DISEASE_CONDITION);
        jdbcTemplate.update("delete from " + TableConstants.DISEASE_CATEGORY);
        jdbcTemplate.update("delete from " + TableConstants.MODEL_ANSWERS);
        jdbcTemplate.update("delete from " + TableConstants.MODEL_QUESTIONS);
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

    @Test
    void coldCacheRebuildMapsActiveModelQuestionsWithTheirAnswersWithoutOpenSession() {
        seedModelQuestions();
        StaticDataServiceImpl service = newService(diseaseCategoryRepository, modelQuestionsRepository);

        Map<String, List<MetaDataDTO>> metaData = service.setMetaDateCache();

        List<MetaDataDTO> questions = metaData.get(Constants.META_MODEL_QUESTIONS);
        assertEquals(Set.of(FIRST_QUESTION, SECOND_QUESTION, OTHER_WORKFLOW_QUESTION, OTHER_COUNTRY_QUESTION),
                questions.stream().map(MetaDataDTO::getName).collect(Collectors.toSet()),
                "inactive and deleted questions are not cached");
        assertEquals(4, questions.size(), "a fetched collection must not duplicate the owning question");
        assertEquals(Set.of(ANSWER_PREFIX + FIRST_QUESTION + 1, ANSWER_PREFIX + FIRST_QUESTION + 2,
                ANSWER_PREFIX + FIRST_QUESTION + 3), answerNames(questions, FIRST_QUESTION));
        assertEquals(Set.of(ANSWER_PREFIX + SECOND_QUESTION + 1), answerNames(questions, SECOND_QUESTION));
        verify(valueOperations, times(1)).set(eq(Constants.META), any());
        assertSame(metaData, redisStore.get(Constants.META), "the rebuilt metadata is what gets cached");
    }

    @Test
    void getModelQuestionsRebuildsAColdCacheAndKeepsFilteringAndOrdering() throws JsonProcessingException {
        seedModelQuestions();
        // entities stamp the request user on construction and MetaDataDTO resolves its display value from the caller's
        // culture, so a request user must exist
        UserContextDTO user = new UserContextDTO();
        user.setId(USER_ID);
        UserContextHolder.setUserDto(user);
        StaticDataServiceImpl service = newService(diseaseCategoryRepository, modelQuestionsRepository);

        List<Map<String, String>> response = service.getModelQuestions(COUNTRY_ID, CULTURE_ID, List.of(WORKFLOW));

        assertEquals(1, response.size());
        assertEquals(QUESTION_TYPE, response.get(0).get(Constants.TYPE));
        List<Map<String, Object>> questions = new ObjectMapper().readValue(response.get(0).get(Constants.QUESTIONS),
                new TypeReference<>() {
                });
        assertEquals(List.of(SECOND_QUESTION, FIRST_QUESTION),
                questions.stream().map(question -> (String) question.get(NAME)).toList(),
                "only the user's country and workflows, ordered by display order");
        questions.forEach(question -> assertFalse(((List<?>) question.get(MODEL_ANSWERS)).isEmpty(),
                question.get(NAME) + " must be served with its answers"));
        assertEquals(3, ((List<?>) questions.get(1).get(MODEL_ANSWERS)).size());
        assertTrue(redisStore.containsKey(Constants.META), "the rebuild seeds the cache");
    }

    @Test
    void warmCacheIsServedWithoutTouchingTheModelQuestionsRepository() {
        Map<String, List<MetaDataDTO>> cached = new HashMap<>();
        cached.put(Constants.META_MODEL_QUESTIONS, new ArrayList<>());
        redisStore.put(Constants.META, cached);
        ModelQuestionsRepository failingRepository = mock(ModelQuestionsRepository.class);
        when(failingRepository.findByIsDeletedFalseAndIsActiveTrue())
                .thenThrow(new DataAccessResourceFailureException(DATABASE_DOWN));

        Map<String, List<MetaDataDTO>> metaData = newService(diseaseCategoryRepository, failingRepository)
                .setMetaDateCache();

        assertSame(cached, metaData);
        verify(failingRepository, never()).findByIsDeletedFalseAndIsActiveTrue();
        verify(valueOperations, never()).set(any(), any());
    }

    private Set<String> answerNames(List<MetaDataDTO> questions, String questionName) {
        return questions.stream().filter(dto -> questionName.equals(dto.getName())).findFirst().orElseThrow()
                .getModelAnswers().stream().map(MetaDataDTO::getName).collect(Collectors.toSet());
    }

    private Set<String> conditionNames(List<MetaDataDTO> diseases, String categoryName) {
        List<DiseaseConditionDTO> conditions = diseases.stream().filter(dto -> categoryName.equals(dto.getName()))
                .findFirst().orElseThrow().getDiseaseCondition();
        return conditions.stream().map(DiseaseConditionDTO::getName).collect(Collectors.toSet());
    }

    /**
     * Builds the real service, wiring the given disease category and model question repositories and the in-memory
     * Redis stand-in; every other collaborator is a Mockito mock that returns empty results.
     */
    private StaticDataServiceImpl newService(DiseaseCategoryRepository repository) {
        return newService(repository, mock(ModelQuestionsRepository.class));
    }

    private StaticDataServiceImpl newService(DiseaseCategoryRepository repository,
            ModelQuestionsRepository questionsRepository) {
        try {
            Constructor<?> constructor = StaticDataServiceImpl.class.getConstructors()[0];
            Object[] arguments = Arrays.stream(constructor.getParameterTypes()).map(type -> {
                if (DiseaseCategoryRepository.class.equals(type)) {
                    return repository;
                }
                if (ModelQuestionsRepository.class.equals(type)) {
                    return questionsRepository;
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

    /**
     * Seeds two questions the user can see (display orders deliberately the reverse of insertion order) plus one in
     * another workflow, one in another country, one inactive and one deleted.
     */
    private void seedModelQuestions() {
        persistQuestion(FIRST_QUESTION, 2, COUNTRY_ID, WORKFLOW, true, false, 3);
        persistQuestion(SECOND_QUESTION, 1, COUNTRY_ID, WORKFLOW, true, false, 1);
        persistQuestion(OTHER_WORKFLOW_QUESTION, 1, COUNTRY_ID, OTHER_WORKFLOW, true, false, 1);
        persistQuestion(OTHER_COUNTRY_QUESTION, 1, OTHER_COUNTRY_ID, WORKFLOW, true, false, 1);
        persistQuestion(INACTIVE_QUESTION, 1, COUNTRY_ID, WORKFLOW, false, false, 1);
        persistQuestion(DELETED_QUESTION, 1, COUNTRY_ID, WORKFLOW, true, true, 1);
    }

    private void persistQuestion(String name, int displayOrder, long countryId, String workflow, boolean isActive,
            boolean isDeleted, int answerCount) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            List<ModelAnswers> answers = new ArrayList<>();
            for (int index = 1; index <= answerCount; index++) {
                ModelAnswers answer = new ModelAnswers();
                answer.setName(ANSWER_PREFIX + name + index);
                answer.setDisplayOrder(index);
                answer.setValue(index);
                answers.add(answer);
            }
            ModelQuestions question = new ModelQuestions();
            question.setCountryId(countryId);
            question.setName(name);
            question.setDisplayOrder(displayOrder);
            question.setType(QUESTION_TYPE);
            question.setWorkflow(workflow);
            question.setActive(isActive);
            question.setDeleted(isDeleted);
            question.setModelAnswers(answers);
            entityManager.persist(question);
        });
    }
}
