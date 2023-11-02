package com.mdtlabs.coreplatform.spiceservice.mentalhealth.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.modelmapper.internal.InheritingConfiguration;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.model.dto.spice.MentalHealthDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealth;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealthDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientAssessment;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.spiceservice.assessment.repository.PatientAssessmentRepository;
import com.mdtlabs.coreplatform.spiceservice.common.mapper.MentalHealthMapper;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.repository.MentalHealthRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

/**
 * <p>
 * MentalHealthServiceImplTest class used to test all possible positive
 * and negative cases for all methods and conditions used in
 * MentalHealthServiceImpl class.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 9, 2023
 */
@ExtendWith(MockitoExtension.class)
public class MentalHealthServiceImplTest {

    @InjectMocks
    private MentalHealthServiceImpl mentalHealthServiceImpl;

    @Mock
    private PatientTrackerService patientTrackerService;
    @Mock
    private MentalHealthRepository mentalHealthRepository;
    @Mock
    private MentalHealthMapper mentalHealthMapper;
    @Mock
    private ModelMapper mapper;
    @Mock
    private PatientAssessmentRepository assessmentRepository;

    @Test
    @DisplayName("MentalHealthCreate BadRequest Test")
    void createOrUpdateMentalHealthBadRequest() {
        // given
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        mentalHealth.setPatientTrackId(null);

        // then
        Assertions.assertThrows(BadRequestException.class, () -> {
            mentalHealthServiceImpl.createOrUpdateMentalHealth(mentalHealth);
        });
    }

    @Test
    @DisplayName("MentalHealthCreate DataNotFound Test")
    void createOrUpdateMentalHealthDataNotFound() {
        // given
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(mentalHealth.getPatientTrackId()))
                .thenReturn(patientTracker);
        when(mentalHealthRepository.findByIdAndIsDeleted(1L, false)).thenReturn(null);
        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());

        // then
        Assertions.assertThrows(DataNotFoundException.class, () -> {
            mentalHealthServiceImpl.createOrUpdateMentalHealth(mentalHealth);
        });
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("MentalHealthCreate Test")
    void createOrUpdateMentalHealth() {
        // given
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        mentalHealth.setLatest(false);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(mentalHealth.getPatientTrackId()))
                .thenReturn(patientTracker);
        when(mentalHealthRepository.findByIdAndIsDeleted(1L, false)).thenReturn(mentalHealth);
        when(mentalHealthRepository.save(mentalHealth)).thenReturn(mentalHealth);
        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());

        // then
        MentalHealth mentalHealthResponse = mentalHealthServiceImpl.createOrUpdateMentalHealth(mentalHealth);
        Assertions.assertNotNull(mentalHealthResponse);
        Assertions.assertEquals(mentalHealth, mentalHealthResponse);
        Assertions.assertFalse(mentalHealthResponse.isLatest());
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("MentalHealthCreate Null mentalhealth Id")
    void createOrUpdateMentalHealthNullMentalHealthId() {
        // given
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        mentalHealth.setId(null);
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(mentalHealth.getPatientTrackId()))
                .thenReturn(patientTracker);
        when(mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(1L, false, true))
                .thenReturn(mentalHealth);
        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        doNothing().when(mapper).map(mentalHealth, mentalHealth);
        when(mentalHealthRepository.save(mentalHealth)).thenReturn(mentalHealth);
        when(assessmentRepository.save(new PatientAssessment(null, null, Constants.FREQUENCY_MEDICAL_REVIEW, mentalHealth.getTenantId(), mentalHealth.getPatientTrackId(), mentalHealth.getAssessmentTenantId(), mentalHealth.getId())))
                .thenReturn(assessment);

        // then
        MentalHealth mentalHealthResponse = mentalHealthServiceImpl.createOrUpdateMentalHealth(mentalHealth);
        Assertions.assertNotNull(mentalHealthResponse);
        Assertions.assertEquals(mentalHealth, mentalHealthResponse);
        Assertions.assertTrue(mentalHealthResponse.isLatest());
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("MentalHealthCreate Null Old Mental health")
    void createOrUpdateMentalHealthNullOldMentalHeatlth() {
        // given
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        mentalHealth.setId(null);
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(mentalHealth.getPatientTrackId()))
                .thenReturn(patientTracker);
        when(mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(1L, false, true))
                .thenReturn(null);
        when(mentalHealthRepository.save(mentalHealth)).thenReturn(mentalHealth);
        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(assessmentRepository.save(new PatientAssessment(null, null, Constants.FREQUENCY_MEDICAL_REVIEW, mentalHealth.getTenantId(), mentalHealth.getPatientTrackId(), mentalHealth.getAssessmentTenantId(), mentalHealth.getId())))
                .thenReturn(assessment);

        // then
        MentalHealth mentalHealthResponse = mentalHealthServiceImpl.createOrUpdateMentalHealth(mentalHealth);
        Assertions.assertNotNull(mentalHealthResponse);
        Assertions.assertEquals(mentalHealth, mentalHealthResponse);
        Assertions.assertTrue(mentalHealthResponse.isLatest());
        TestDataProvider.cleanUp();
    }

    @ParameterizedTest
    @MethodSource("mentalHealthData")
    void createOrUpdateMentalHealthQuestionNullTest(int order) {
        // given
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        MentalHealthDetails mentalHealthDetails = new MentalHealthDetails();
        mentalHealthDetails.setDisplayOrder(order);
        List<MentalHealthDetails> mentalHealthList = new ArrayList<MentalHealthDetails>();
        mentalHealth.setId(null);
        mentalHealthList.add(mentalHealthDetails);
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(mentalHealth.getPatientTrackId()))
                .thenReturn(patientTracker);
        when(mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(1L, false, true))
                .thenReturn(null);
        when(mentalHealthRepository.save(mentalHealth)).thenReturn(mentalHealth);
        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        mentalHealth.setPhq4MentalHealth(mentalHealthList);
        when(assessmentRepository.save(new PatientAssessment(null, null, Constants.FREQUENCY_MEDICAL_REVIEW, mentalHealth.getTenantId(), mentalHealth.getPatientTrackId(), mentalHealth.getAssessmentTenantId(), mentalHealth.getId())))
                .thenReturn(assessment);

        // then
        MentalHealth mental = mentalHealthServiceImpl.createOrUpdateMentalHealth(mentalHealth);
        Assertions.assertNotNull(mental);
        Assertions.assertEquals(mentalHealth, mental);
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("createMentalHealth Test")
    void createMentalHealthTest() {
        // given
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        mentalHealth.setLatest(true);

        List<MentalHealthDetails> mentalHealthList = new ArrayList<MentalHealthDetails>();
        mentalHealth.setPhq4MentalHealth(mentalHealthList);
        mentalHealth.setPhq9MentalHealth(mentalHealthList);
        mentalHealth.setGad7MentalHealth(mentalHealthList);

        MentalHealth newMentalHealth = TestDataProvider.getMentalHealth();
        newMentalHealth.setLatest(true);

        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();

        // when
        TestDataProvider.getStaticMock();
        when(mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(1L, false, true))
                .thenReturn(mentalHealth);
        when(mentalHealthRepository.save(mentalHealth)).thenReturn(newMentalHealth);

        // then
        MentalHealth mentalHealthResponse = mentalHealthServiceImpl.createMentalHealth(mentalHealth, patientTracker,
                true);
        Assertions.assertNotNull(mentalHealthResponse);
        Assertions.assertFalse(mentalHealth.isLatest());
        Assertions.assertTrue(mentalHealthResponse.isLatest());
        TestDataProvider.cleanUp();
    }

    @Test
    void createMentalHealthWithoutAssessmentId() {
        // given
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        mentalHealth.setAssessmentTenantId(null);
        mentalHealth.setLatest(true);

        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        List<MentalHealthDetails> mentalHealthList = new ArrayList<MentalHealthDetails>();

        mentalHealth.setPhq4MentalHealth(mentalHealthList);
        mentalHealth.setPhq9MentalHealth(mentalHealthList);
        mentalHealth.setGad7MentalHealth(mentalHealthList);

        MentalHealth newMentalHealth = TestDataProvider.getMentalHealth();
        newMentalHealth.setLatest(true);
        TestDataProvider.init();

        // when
        TestDataProvider.getStaticMock();
        when(mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(1L, false, true))
                .thenReturn(mentalHealth);
        when(mentalHealthRepository.save(mentalHealth)).thenReturn(newMentalHealth);

        // then
        MentalHealth mentalHealthResponse = mentalHealthServiceImpl.createMentalHealth(mentalHealth, patientTracker,
                true);
        Assertions.assertNotNull(mentalHealthResponse);
        Assertions.assertFalse(mentalHealth.isLatest());
        Assertions.assertTrue(mentalHealthResponse.isLatest());
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("createMentalHealth Null Test")
    void createMentalHealthNullTest() {
        // given
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        List<MentalHealthDetails> mentalHealthList = new ArrayList<MentalHealthDetails>();
        TestDataProvider.init();

        // when
        TestDataProvider.getStaticMock();
        when(mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(1L, false, true))
                .thenReturn(null);
        when(mentalHealthRepository.save(mentalHealth)).thenReturn(mentalHealth);
        mentalHealth.setPhq4MentalHealth(mentalHealthList);
        mentalHealth.setPhq9MentalHealth(mentalHealthList);
        mentalHealth.setGad7MentalHealth(mentalHealthList);

        // then
        MentalHealth mentalHealthResponse = mentalHealthServiceImpl.createMentalHealth(mentalHealth, patientTracker,
                true);
        Assertions.assertNotNull(mentalHealthResponse);
        Assertions.assertEquals(mentalHealth, mentalHealthResponse);
        Assertions.assertTrue(mentalHealthResponse.isLatest());
        TestDataProvider.cleanUp();
    }

    public static Stream<Arguments> mentalHealthData() {
        return Stream.of(
                Arguments.of(1),
                Arguments.of(2),
                Arguments.of(3),
                Arguments.of(4),
                Arguments.of(5));
    }

    @Test
    @MethodSource("mentalHealthDTOData")
    void getMentalHealthDetailsTest() {
        // given
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        RequestDTO requestData = TestDataProvider.getRequestDto();
        MentalHealthDTO mentalHealthDTO = TestDataProvider.getMentalHealthDto();
        MentalHealthDTO mentalHealthDto = new MentalHealthDTO();
        mentalHealthDTO.setPhq4FirstScore(6);

        // when
        when(mentalHealthRepository
                .findByPatientTrackIdAndIsDeletedAndIsLatest(requestData.getPatientTrackId(),
                        false, true))
                .thenReturn(mentalHealth);
        when(mentalHealthMapper.setMentalHealthDTO(mentalHealthDto, requestData, mentalHealth))
                .thenReturn(mentalHealthDTO);

        // then
        MentalHealthDTO response = mentalHealthServiceImpl.getMentalHealthDetails(requestData);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(mentalHealthDTO.getId(), response.getId());
        Assertions.assertEquals(mentalHealthDTO.getPhq4FirstScore(), response.getPhq4FirstScore());
    }

    @Test
    @MethodSource("getMentalHealthDetailsTest Null Test")
    void getMentalHealthDetailsTestNullTest() {
        // given
        RequestDTO requestData = TestDataProvider.getRequestDto();

        // when
        when(mentalHealthRepository
                .findByPatientTrackIdAndIsDeletedAndIsLatest(requestData.getPatientTrackId(),
                        false, true))
                .thenReturn(null);

        // then
        MentalHealthDTO response = mentalHealthServiceImpl.getMentalHealthDetails(requestData);
        Assertions.assertNotNull(response);
        Assertions.assertNull(response.getId());
    }

    @Test
    @DisplayName("MentalHealthCreate DataNotFound check")
    void getMentalHealthDetailsTestNullCheck() {
        // given
        RequestDTO requestData = TestDataProvider.getRequestDto();
        requestData.setPatientTrackId(null);

        // then
        Assertions.assertThrows(DataNotAcceptableException.class, () -> {
            mentalHealthServiceImpl.getMentalHealthDetails(requestData);
        });
    }

    @Test
    @DisplayName("Get mental health by patient tracker id test.")
    void getMentalHealthByPatientTrackerId() {
        // given
        Long patientTrackerId = 1L;
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();

        // when
        when(mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(anyLong(), eq(Boolean.FALSE),
                eq(Boolean.TRUE))).thenReturn(mentalHealth);

        // then
        MentalHealth mentalHealthResponse =
                mentalHealthServiceImpl.getMentalHealthByPatientTrackerId(patientTrackerId);
        Assertions.assertNotNull(mentalHealthResponse);
        Assertions.assertEquals(patientTrackerId, mentalHealthResponse.getId());
    }

    @Test
    @DisplayName("Get mental health by patient tracker id and latest  test.")
    void findByPatientTrackIdAndIsDeletedAndIsLatest() {
        // given
        Long patientTrackerId = 1L;
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        mentalHealth.setDeleted(Constants.BOOLEAN_FALSE);
        mentalHealth.setLatest(Constants.BOOLEAN_TRUE);

        // when
        when(mentalHealthRepository.findByPatientTrackIdAndIsDeletedAndIsLatest(anyLong(), eq(Constants.BOOLEAN_FALSE),
                eq(Constants.BOOLEAN_TRUE))).thenReturn(mentalHealth);

        // then
        MentalHealth mentalHealthResponse = mentalHealthServiceImpl.findByPatientTrackIdAndIsDeletedAndIsLatest
                (patientTrackerId, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_TRUE);
        Assertions.assertNotNull(mentalHealthResponse);
        Assertions.assertEquals(mentalHealth.isDeleted(), mentalHealthResponse.isDeleted());
        Assertions.assertEquals(mentalHealth.isLatest(), mentalHealthResponse.isLatest());
    }

    @Test
    void mapExistingMentalHealth() {
        //given
        MentalHealth existingMentalHealth = TestDataProvider.getMentalHealth();
        existingMentalHealth.setPhq4MentalHealth(List.of(TestDataProvider.getMentalHealthDetails()));
        existingMentalHealth.setPhq9MentalHealth(List.of(TestDataProvider.getMentalHealthDetails()));
        existingMentalHealth.setGad7MentalHealth(List.of(TestDataProvider.getMentalHealthDetails()));
        MentalHealth mentalHealth = new MentalHealth();
        mentalHealth.setPhq4Score(Constants.ONE);
        mentalHealth.setPhq4FirstScore(Constants.ONE);
        mentalHealth.setPhq4SecondScore(Constants.ONE);
        mentalHealth.setPhq4RiskLevel(Constants.RISK_LEVEL);
        mentalHealth.setPhq9MentalHealth(null);
        mentalHealth.setPhq9Score(Constants.ONE);
        mentalHealth.setPhq9RiskLevel(Constants.RISK_LEVEL);
        mentalHealth.setGad7MentalHealth(null);
        mentalHealth.setGad7Score(Constants.ONE);
        mentalHealth.setGad7RiskLevel(Constants.RISK_LEVEL);

        //then
        MentalHealth response = mentalHealthServiceImpl.mapExistingMentalHealth(mentalHealth, existingMentalHealth);
        Assertions.assertNotNull(response);
    }
}
