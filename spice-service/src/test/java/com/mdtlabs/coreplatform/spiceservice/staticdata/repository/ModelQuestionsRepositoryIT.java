package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import org.modelmapper.TypeToken;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.DiseaseCategoryJpaTestConfiguration;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;
import com.mdtlabs.coreplatform.spiceservice.common.model.ModelAnswers;
import com.mdtlabs.coreplatform.spiceservice.common.model.ModelQuestions;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * <p>
 * Runs {@link ModelQuestionsRepository#findByIsDeletedFalseAndIsActiveTrue()} against a real PostgreSQL database with no
 * surrounding transaction and no Open Session In View, so a lazy {@code modelAnswers} collection that the query does not
 * fetch fails exactly as it does in production when {@code StaticDataServiceImpl#setNcdMetaDataCache} maps the result.
 * </p>
 * <p>
 * This is a Testcontainers based integration test and therefore needs a Docker daemon. Surefire does not pick up
 * {@code *IT} classes by default, run it with {@code mvn test -Dtest=ModelQuestionsRepositoryIT}.
 * </p>
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = DiseaseCategoryJpaTestConfiguration.class)
class ModelQuestionsRepositoryIT {

    private static final String SECOND_QUESTION = "Second question";
    private static final String FIRST_QUESTION = "First question";
    private static final String UNANSWERED_QUESTION = "Unanswered question";
    private static final String INACTIVE_QUESTION = "Inactive question";
    private static final String DELETED_QUESTION = "Deleted question";
    private static final String ANSWER_PREFIX = "answer-";
    private static final String QUESTION_TYPE = "PHQ4";
    private static final String WORKFLOW = "Community";
    private static final long COUNTRY_ID = 1L;
    private static final int FIRST_ORDER = 1;
    private static final int SECOND_ORDER = 2;
    private static final int THIRD_ORDER = 3;

    @Autowired
    private ModelQuestionsRepository modelQuestionsRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    @BeforeEach
    void seed() {
        persistQuestion(SECOND_QUESTION, SECOND_ORDER, true, false, 2);
        persistQuestion(FIRST_QUESTION, FIRST_ORDER, true, false, 3);
        persistQuestion(UNANSWERED_QUESTION, THIRD_ORDER, true, false, 0);
        persistQuestion(INACTIVE_QUESTION, FIRST_ORDER, false, false, 1);
        persistQuestion(DELETED_QUESTION, FIRST_ORDER, true, true, 1);
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from " + TableConstants.MODEL_ANSWERS);
        jdbcTemplate.update("delete from " + TableConstants.MODEL_QUESTIONS);
    }

    @Test
    void activeQuestionsAreReturnedWithAnswersInitializedOutsideASession() {
        List<ModelQuestions> questions = modelQuestionsRepository.findByIsDeletedFalseAndIsActiveTrue();

        assertEquals(Set.of(FIRST_QUESTION, SECOND_QUESTION, UNANSWERED_QUESTION),
                questions.stream().map(ModelQuestions::getName).collect(Collectors.toSet()),
                "inactive and deleted questions are filtered out");
        assertEquals(3, questions.size(), "a fetched collection must not duplicate the owning question");
        questions.forEach(question -> assertTrue(Hibernate.isInitialized(question.getModelAnswers()),
                question.getName() + " must have its answers loaded by the query itself"));
        assertEquals(3, answersOf(questions, FIRST_QUESTION).size());
        assertEquals(2, answersOf(questions, SECOND_QUESTION).size());
        assertTrue(answersOf(questions, UNANSWERED_QUESTION).isEmpty());
    }

    @Test
    void activeQuestionsMapToMetaDataWithoutLazyInitializationFailure() {
        List<ModelQuestions> questions = modelQuestionsRepository.findByIsDeletedFalseAndIsActiveTrue();

        List<MetaDataDTO> metaData = newModelMapper().map(questions, new TypeToken<List<MetaDataDTO>>() {
        }.getType());

        assertEquals(3, metaData.size());
        MetaDataDTO first = metaData.stream().filter(dto -> FIRST_QUESTION.equals(dto.getName())).findFirst()
                .orElseThrow();
        assertEquals(FIRST_ORDER, first.getDisplayOrder());
        assertEquals(QUESTION_TYPE, first.getType());
        assertEquals(WORKFLOW, first.getWorkflow());
        assertEquals(COUNTRY_ID, first.getCountryId());
        assertEquals(Set.of(ANSWER_PREFIX + FIRST_QUESTION + FIRST_ORDER, ANSWER_PREFIX + FIRST_QUESTION + SECOND_ORDER,
                ANSWER_PREFIX + FIRST_QUESTION + THIRD_ORDER),
                first.getModelAnswers().stream().map(MetaDataDTO::getName).collect(Collectors.toSet()));
        first.getModelAnswers().forEach(answer -> assertEquals(answer.getDisplayOrder(), answer.getValue()));
        MetaDataDTO unanswered = metaData.stream().filter(dto -> UNANSWERED_QUESTION.equals(dto.getName()))
                .findFirst().orElseThrow();
        assertTrue(unanswered.getModelAnswers().isEmpty());
        assertFalse(metaData.stream().anyMatch(dto -> INACTIVE_QUESTION.equals(dto.getName())
                || DELETED_QUESTION.equals(dto.getName())));
    }

    /**
     * Control: proves this test has no ambient session. A query that does not fetch the association still fails with
     * the exception from the reported defect, so the passing tests above are attributable to the
     * {@code @EntityGraph} and not to a leaked session.
     */
    @Test
    void controlQueryWithoutFetchStillFailsOutsideASession() {
        List<ModelQuestions> unfetched = modelQuestionsRepository.findAll();

        ModelMapper modelMapper = newModelMapper();
        Type metaDataListType = new TypeToken<List<MetaDataDTO>>() {
        }.getType();

        MappingException failure = assertThrows(MappingException.class,
                () -> modelMapper.map(unfetched, metaDataListType));

        assertTrue(failure.getErrorMessages().stream()
                .anyMatch(message -> message.getCause() instanceof LazyInitializationException));
    }

    private ModelMapper newModelMapper() {
        ModelMapper modelMapper = new ModelMapper();
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        return modelMapper;
    }

    private List<ModelAnswers> answersOf(List<ModelQuestions> questions, String name) {
        return questions.stream().filter(question -> name.equals(question.getName())).findFirst().orElseThrow()
                .getModelAnswers();
    }

    private void persistQuestion(String name, int displayOrder, boolean isActive, boolean isDeleted, int answerCount) {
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
            question.setCountryId(COUNTRY_ID);
            question.setName(name);
            question.setDisplayOrder(displayOrder);
            question.setType(QUESTION_TYPE);
            question.setWorkflow(WORKFLOW);
            question.setActive(isActive);
            question.setDeleted(isDeleted);
            question.setModelAnswers(answers);
            entityManager.persist(question);
        });
    }
}
