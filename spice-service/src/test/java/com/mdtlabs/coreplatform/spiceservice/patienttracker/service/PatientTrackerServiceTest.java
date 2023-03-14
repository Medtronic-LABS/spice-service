package com.mdtlabs.coreplatform.spiceservice.patienttracker.service;

import com.ctc.wstx.shaded.msv_core.verifier.jarv.Const;
import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.model.dto.spice.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MyPatientListDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientFilterDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientSortDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ResponseListDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.BpLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.util.Pagination;
import com.mdtlabs.coreplatform.spiceservice.common.mapper.PatientTrackerMapper;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.repository.PatientTrackerRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.impl.PatientTrackerServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.modelmapper.internal.InheritingConfiguration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p>
 * Patient Tracker Service Test is used to test each method by providing
 * fake value as input and verify the output value, which is
 * expected.
 * </p>
 *
 * @author JohnKennedy created on Feb 24, 2023
 */
@ExtendWith(MockitoExtension.class)
class PatientTrackerServiceTest {

    @InjectMocks
    private PatientTrackerServiceImpl patientTrackerService;

    @Mock
    private PatientTrackerRepository patientTrackerRepository;

    @Mock
    private PatientTrackerMapper patientTrackerMapper;

    @Mock
    ModelMapper modelMapper;

    @Test
    void addOrUpdatePatientTracker() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        // when
        when(patientTrackerRepository.save(patientTracker)).thenReturn(patientTracker);

        // then
        PatientTracker patientTrackerResponse = patientTrackerService.addOrUpdatePatientTracker(patientTracker);
        Assertions.assertEquals(patientTracker.getFirstName(), patientTrackerResponse.getFirstName());
    }

    @Test
    void BadRequestException() {
        // then
        assertThrows(BadRequestException.class, () -> {
            patientTrackerService.addOrUpdatePatientTracker(null);
        });
    }

    @Test
    void getPatientTrackerById() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        // when
        when(patientTrackerRepository.findByIdAndIsDeleted(1L, Boolean.FALSE)).thenReturn(patientTracker);

        // then
        PatientTracker patientTrackerResponse = patientTrackerService.getPatientTrackerById(1L);
        Assertions.assertEquals(patientTracker.getPatientId(), patientTrackerResponse.getPatientId());
    }

    @Test
    void DataNotFoundException() {
        //when
        when(patientTrackerRepository.findByIdAndIsDeleted(1L, Boolean.FALSE)).thenReturn(null);

        //then
        assertThrows(DataNotFoundException.class, () -> {
            patientTrackerService.getPatientTrackerById(1L);
        });
    }

    @Test
    void updatePatientTrackerLabtestReferral() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        // when
        when(patientTrackerRepository.findById(1L)).thenReturn(Optional.of(patientTracker));
        when(patientTrackerRepository.save(patientTracker)).thenReturn(patientTracker);

        // then
        patientTrackerService.updatePatientTrackerLabtestReferral(1L, 1L, Boolean.TRUE);
        verify(patientTrackerRepository, atLeastOnce()).save(patientTracker);
    }

    @Test
    void updatePatientTrackerForBpLog() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        BpLog bpLog = TestDataProvider.getBpLog();

        // when
        when(patientTrackerRepository.findById(1L)).thenReturn(Optional.of(patientTracker));
        when(patientTrackerMapper.setPatientTrackerFromBpLog(bpLog, new Date(2021 - 11 - 11),
                patientTracker)).thenReturn(patientTracker);
        when(patientTrackerRepository.save(patientTracker)).thenReturn(patientTracker);

        // then
        patientTrackerService.updatePatientTrackerForBpLog(1L, bpLog, new Date(2021 - 11 - 11));
        verify(patientTrackerRepository, atLeastOnce()).save(patientTracker);
    }

    @Test
    void updatePatientTrackerForGlucoseLog() {
        // given
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        // when
        when(patientTrackerRepository.save(patientTracker)).thenReturn(patientTracker);
        when(patientTrackerRepository.findById(1L)).thenReturn(Optional.of(patientTracker));
        when(patientTrackerMapper.setPatientTrackerFromGlucose(glucoseLog, patientTracker,
                new Date(2021 - 11 - 11))).thenReturn(patientTracker);

        // then
        patientTrackerService.updatePatientTrackerForGlucoseLog(1L, glucoseLog, new Date(2021 - 11 - 11));
        verify(patientTrackerRepository, atLeastOnce()).save(patientTracker);
    }

    @Test
    void findByNationalIdIgnoreCase() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        // when
        when(patientTrackerRepository.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("testNationalId", 1l,
                Boolean.FALSE)).thenReturn(patientTracker);

        // then
        PatientTracker patientTrackerResponse = patientTrackerService
                .findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("testNationalId", 1l,
                        Boolean.FALSE);
        Assertions.assertNotNull(patientTrackerResponse);
        Assertions.assertEquals(patientTracker.getPatientId(),
                patientTrackerResponse.getPatientId());
        Assertions.assertEquals(patientTracker.getAge(), patientTrackerResponse.getAge());
    }

    @Test
    void updateRedRiskPatientStatus() {
        // given
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        // when
        when(patientTrackerRepository.findById(1L)).thenReturn(Optional.of(patientTracker));
        when(patientTrackerRepository.save(patientTracker)).thenReturn(patientTracker);

        // then
        patientTrackerService.updateRedRiskPatientStatus(1L, Boolean.TRUE);
        verify(patientTrackerRepository, atLeastOnce()).save(patientTracker);
    }

    @Test
    void updateConfirmDiagnosis() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        ConfirmDiagnosisDTO confirmDiagnosisDTO = TestDataProvider.getConfirmDiagnosisDTO();

        // when
        when(patientTrackerRepository.findByIdAndIsDeleted(1L, Boolean.FALSE)).thenReturn(patientTracker);
        when(patientTrackerRepository.save(patientTracker)).thenReturn(patientTracker);

        // then
        ConfirmDiagnosisDTO confirmDiagnosisDTOResponse = patientTrackerService
                .updateConfirmDiagnosis(confirmDiagnosisDTO);
        Assertions.assertEquals(confirmDiagnosisDTO.getId(), confirmDiagnosisDTOResponse.getId());
    }

    @Test
    void updateForFillPrescription() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        // when
        when(patientTrackerRepository.findById(1L)).thenReturn(Optional.of(patientTracker));
        when(patientTrackerRepository.save(patientTracker)).thenReturn(patientTracker);

        // then
        patientTrackerService.updateForFillPrescription(1L, Boolean.TRUE, new Date(2022 - 11 - 11),
                new Date(2022 - 11 - 11));
        verify(patientTrackerRepository, atLeastOnce()).save(patientTracker);
    }

    @Test
    void getPatientTrackerByIdAndStatus() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        // when
        when(patientTrackerRepository.getPatientTracker(1L, "testStatus", 1L))
                .thenReturn(patientTracker);

        // then
        PatientTracker patientTrackerResponse = patientTrackerService.getPatientTrackerByIdAndStatus(1L,
                1L, "testStatus");
        Assertions.assertEquals(patientTracker.getPatientId(), patientTrackerResponse.getPatientId());
    }

    @Test
    void listMyPatients() {
        // given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        Page<PatientTracker> patientTrackerList = null;
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        Pageable pageable = PageRequest.of(0, 10, Sort.unsorted());
        MyPatientListDTO myPatientListDTO = new MyPatientListDTO();
        Map<String, String> filterMap = new HashMap<String, String>();
        Page<PatientTracker> patientTrackerPage = new PageImpl<>(List.of(patientTracker));

        // when
        when(patientTrackerRepository.getPatientsListWithPagination(
                filterMap.get(Constants.MEDICAL_REVIEW_START_DATE), filterMap.get(Constants.MEDICAL_REVIEW_END_DATE),
                filterMap.get(Constants.ASSESSMENT_START_DATE), filterMap.get(Constants.ASSESSMENT_END_DATE),
                filterMap.get(Constants.MEDICATION_PRESCRIBED_START_DATE), filterMap.get(Constants.MEDICATION_PRESCRIBED_END_DATE),
                filterMap.get(Constants.LABTEST_REFERRED_START_DATE), filterMap.get(Constants.LABTEST_REFERRED_END_DATE),
                (!filterMap.isEmpty() ? patientRequestDTO.getPatientFilter().getIsRedRiskPatient() : null),
                (!filterMap.isEmpty() && !Objects.isNull(patientRequestDTO.getPatientFilter().getCvdRiskLevel())
                        ? Constants.CVD_RISK.get(patientRequestDTO.getPatientFilter().getCvdRiskLevel())
                        : null),
                (!filterMap.isEmpty() ? patientRequestDTO.getPatientFilter().getScreeningReferral() : null),
                patientRequestDTO.getIsLabtestReferred(), patientRequestDTO.getIsMedicationPrescribed(),
                filterMap.get(Constants.PATIENT_STATUS_NOT_SCREENED), filterMap.get(Constants.PATIENT_STATUS_ENROLLED),
                filterMap.get(Constants.PATIENT_STATUS_NOT_ENROLLED),4L, pageable))
                .thenReturn(patientTrackerPage);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(patientTrackerPage.stream().toList(), new TypeToken<List<MyPatientListDTO>>() {
        }.getType())).thenReturn(List.of(myPatientListDTO));

        // then
        ResponseListDTO response = patientTrackerService.listMyPatients(patientRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(null, response.getTotalCount());
        Assertions.assertEquals(Constants.ONE, response.getData().size());
    }

    @Test
    void listMyPatientsWithFilter() {
        // given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        PatientFilterDTO patientFilterDTO = TestDataProvider.getPatientFilterDTO();
        patientRequestDTO.setPatientFilter(patientFilterDTO);
        Page<PatientTracker> patientTrackerList = null;
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        Pageable pageable = PageRequest.of(0, 10, Sort.unsorted());
        MyPatientListDTO myPatientListDTO = new MyPatientListDTO();
        Map<String, String> filterMap = new HashMap<String, String>();
        Page<PatientTracker> patientTrackerPage = new PageImpl<>(List.of(patientTracker));
        filterMap.put(Constants.PATIENT_STATUS_NOT_ENROLLED, Constants.ENROLLED);
        filterMap.put(Constants.PATIENT_STATUS_NOT_SCREENED, Constants.SCREENED);
        // when
        when(patientTrackerRepository.getPatientsListWithPagination(
                filterMap.get(Constants.MEDICAL_REVIEW_START_DATE), filterMap.get(Constants.MEDICAL_REVIEW_END_DATE),
                filterMap.get(Constants.ASSESSMENT_START_DATE), filterMap.get(Constants.ASSESSMENT_END_DATE),
                filterMap.get(Constants.MEDICATION_PRESCRIBED_START_DATE), filterMap.get(Constants.MEDICATION_PRESCRIBED_END_DATE),
                filterMap.get(Constants.LABTEST_REFERRED_START_DATE), filterMap.get(Constants.LABTEST_REFERRED_END_DATE),
                (!filterMap.isEmpty() ? patientRequestDTO.getPatientFilter().getIsRedRiskPatient() : null),
                (!filterMap.isEmpty() && !Objects.isNull(patientRequestDTO.getPatientFilter().getCvdRiskLevel())
                        ? Constants.CVD_RISK.get(patientRequestDTO.getPatientFilter().getCvdRiskLevel())
                        : null),
                (!filterMap.isEmpty() ? patientRequestDTO.getPatientFilter().getScreeningReferral() : null),
                patientRequestDTO.getIsLabtestReferred(), patientRequestDTO.getIsMedicationPrescribed(),
                filterMap.get(Constants.PATIENT_STATUS_NOT_SCREENED), filterMap.get(Constants.PATIENT_STATUS_ENROLLED),
                filterMap.get(Constants.PATIENT_STATUS_NOT_ENROLLED),4L, pageable))
                .thenReturn(patientTrackerPage);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(patientTrackerPage.stream().toList(), new TypeToken<List<MyPatientListDTO>>() {
        }.getType())).thenReturn(List.of(myPatientListDTO));

        // then
        ResponseListDTO response = patientTrackerService.listMyPatients(patientRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(null, response.getTotalCount());
        Assertions.assertEquals(Constants.ONE, response.getData().size());

    }

    @Test
    void listMyPatientswithSort() {
        // given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        PatientSortDTO patientSortDTO = TestDataProvider.getPatientSortDTO();
        MyPatientListDTO myPatientListDTO = new MyPatientListDTO();
        Page<PatientTracker> patientTrackerList = null;
        List<Sort.Order> sorts = new ArrayList<>();
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.IS_RED_RISK_PATIENT));
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.LAST_ASSESSMENT_DATE));
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.NEXT_MEDICAL_REVIEW_DATE));
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.AVG_SYSTOLIC));
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.GLUCOSE_VALUE));
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.NEXT_BP_ASSESSMENT_DATE));
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.UPDATED_AT));
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.CVD_RISK_SCORE));
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.ID));

        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        Pageable pageable = Pagination.setPagination(0, 10,
                sorts);
        Map<String, String> filterMap = new HashMap<String, String>();
        Page<PatientTracker> patientTrackerPage = new PageImpl<>(List.of(patientTracker));
        patientRequestDTO.setPatientSort(patientSortDTO);

        // when
        when(patientTrackerRepository.getPatientsListWithPagination(
                filterMap.get(Constants.MEDICAL_REVIEW_START_DATE), filterMap.get(Constants.MEDICAL_REVIEW_END_DATE),
                filterMap.get(Constants.ASSESSMENT_START_DATE), filterMap.get(Constants.ASSESSMENT_END_DATE),
                filterMap.get(Constants.MEDICATION_PRESCRIBED_START_DATE), filterMap.get(Constants.MEDICATION_PRESCRIBED_END_DATE),
                filterMap.get(Constants.LABTEST_REFERRED_START_DATE), filterMap.get(Constants.LABTEST_REFERRED_END_DATE),
                (!filterMap.isEmpty() ? patientRequestDTO.getPatientFilter().getIsRedRiskPatient() : null),
                (!filterMap.isEmpty() && !Objects.isNull(patientRequestDTO.getPatientFilter().getCvdRiskLevel())
                        ? Constants.CVD_RISK.get(patientRequestDTO.getPatientFilter().getCvdRiskLevel())
                        : null),
                (!filterMap.isEmpty() ? patientRequestDTO.getPatientFilter().getScreeningReferral() : null),
                patientRequestDTO.getIsLabtestReferred(), patientRequestDTO.getIsMedicationPrescribed(),
                filterMap.get(Constants.PATIENT_STATUS_NOT_SCREENED), filterMap.get(Constants.PATIENT_STATUS_ENROLLED),
                filterMap.get(Constants.PATIENT_STATUS_NOT_ENROLLED),4L, pageable))
                .thenReturn(patientTrackerPage);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(patientTrackerPage.stream().toList(), new TypeToken<List<MyPatientListDTO>>() {
        }.getType())).thenReturn(List.of(myPatientListDTO));

        // then
        ResponseListDTO response = patientTrackerService.listMyPatients(patientRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(null, response.getTotalCount());
        Assertions.assertEquals(Constants.ONE, response.getData().size());
    }

    @Test
    void listMyPatientswithSortAsec() {
        // given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        PatientSortDTO patientSortDTO = TestDataProvider.getPatientSortDTO();
        MyPatientListDTO myPatientListDTO = new MyPatientListDTO();
        patientSortDTO.setIsCvdRisk(Constants.BOOLEAN_FALSE);
        patientSortDTO.setIsRedRisk(Constants.BOOLEAN_FALSE);
        patientSortDTO.setIsLatestAssessment(Constants.BOOLEAN_FALSE);
        patientSortDTO.setIsMedicalReviewDueDate(Constants.BOOLEAN_FALSE);
        patientSortDTO.setIsHighLowBp(Constants.BOOLEAN_FALSE);
        patientSortDTO.setIsHighLowBg(Constants.BOOLEAN_FALSE);
        patientSortDTO.setIsAssessmentDueDate(Constants.BOOLEAN_FALSE);
        patientSortDTO.setIsUpdated(Constants.BOOLEAN_FALSE);
        Page<PatientTracker> patientTrackerList = null;
        List<Sort.Order> sorts = new ArrayList<>();
        sorts.add(new Sort.Order(Sort.Direction.ASC, Constants.IS_RED_RISK_PATIENT));
        sorts.add(new Sort.Order(Sort.Direction.ASC, Constants.LAST_ASSESSMENT_DATE));
        sorts.add(new Sort.Order(Sort.Direction.ASC, Constants.NEXT_MEDICAL_REVIEW_DATE));
        sorts.add(new Sort.Order(Sort.Direction.ASC, Constants.AVG_SYSTOLIC));
        sorts.add(new Sort.Order(Sort.Direction.ASC, Constants.GLUCOSE_VALUE));
        sorts.add(new Sort.Order(Sort.Direction.ASC, Constants.NEXT_BP_ASSESSMENT_DATE));
        sorts.add(new Sort.Order(Sort.Direction.ASC, Constants.UPDATED_AT));
        sorts.add(new Sort.Order(Sort.Direction.ASC, Constants.CVD_RISK_SCORE));
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.ID));

        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        Pageable pageable = Pagination.setPagination(0, 10,
                sorts);
        Map<String, String> filterMap = new HashMap<String, String>();
        Page<PatientTracker> patientTrackerPage = new PageImpl<>(List.of(patientTracker));
        patientRequestDTO.setPatientSort(patientSortDTO);

        // when
        when(patientTrackerRepository.getPatientsListWithPagination(
                filterMap.get(Constants.MEDICAL_REVIEW_START_DATE), filterMap.get(Constants.MEDICAL_REVIEW_END_DATE),
                filterMap.get(Constants.ASSESSMENT_START_DATE), filterMap.get(Constants.ASSESSMENT_END_DATE),
                filterMap.get(Constants.MEDICATION_PRESCRIBED_START_DATE), filterMap.get(Constants.MEDICATION_PRESCRIBED_END_DATE),
                filterMap.get(Constants.LABTEST_REFERRED_START_DATE), filterMap.get(Constants.LABTEST_REFERRED_END_DATE),
                (!filterMap.isEmpty() ? patientRequestDTO.getPatientFilter().getIsRedRiskPatient() : null),
                (!filterMap.isEmpty() && !Objects.isNull(patientRequestDTO.getPatientFilter().getCvdRiskLevel())
                        ? Constants.CVD_RISK.get(patientRequestDTO.getPatientFilter().getCvdRiskLevel())
                        : null),
                (!filterMap.isEmpty() ? patientRequestDTO.getPatientFilter().getScreeningReferral() : null),
                patientRequestDTO.getIsLabtestReferred(), patientRequestDTO.getIsMedicationPrescribed(),
                filterMap.get(Constants.PATIENT_STATUS_NOT_SCREENED), filterMap.get(Constants.PATIENT_STATUS_ENROLLED),
                filterMap.get(Constants.PATIENT_STATUS_NOT_ENROLLED),4L, pageable))
                .thenReturn(patientTrackerPage);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(patientTrackerPage.stream().toList(), new TypeToken<List<MyPatientListDTO>>() {
        }.getType())).thenReturn(List.of(myPatientListDTO));
        // then
        ResponseListDTO response = patientTrackerService.listMyPatients(patientRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(null, response.getTotalCount());
        Assertions.assertEquals(Constants.ONE, response.getData().size());
    }

    @Test
    void listMyPatientswithSortNull() {
        // given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSkip(Constants.ZERO);
        PatientSortDTO patientSortDTO = TestDataProvider.getPatientSortDTO();
        MyPatientListDTO myPatientListDTO = new MyPatientListDTO();
        patientSortDTO.setIsCvdRisk(null);
        patientSortDTO.setIsRedRisk(null);
        patientSortDTO.setIsLatestAssessment(null);
        patientSortDTO.setIsMedicalReviewDueDate(null);
        patientSortDTO.setIsHighLowBp(null);
        patientSortDTO.setIsHighLowBg(null);
        patientSortDTO.setIsAssessmentDueDate(null);
        patientSortDTO.setIsUpdated(null);
        Page<PatientTracker> patientTrackerList = null;
        List<Sort.Order> sorts = new ArrayList<>();
        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.UPDATED_AT));

        sorts.add(new Sort.Order(Sort.Direction.DESC, Constants.ID));

        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        Pageable pageable = Pagination.setPagination(0, 0,
                sorts);
        Map<String, String> filterMap = new HashMap<String, String>();
        Page<PatientTracker> patientTrackerPage = new PageImpl<>(List.of(patientTracker));
        patientRequestDTO.setPatientSort(patientSortDTO);

        // when
        when(patientTrackerRepository.getPatientsListWithPagination(
                filterMap.get(Constants.MEDICAL_REVIEW_START_DATE), filterMap.get(Constants.MEDICAL_REVIEW_END_DATE),
                filterMap.get(Constants.ASSESSMENT_START_DATE), filterMap.get(Constants.ASSESSMENT_END_DATE),
                filterMap.get(Constants.MEDICATION_PRESCRIBED_START_DATE), filterMap.get(Constants.MEDICATION_PRESCRIBED_END_DATE),
                filterMap.get(Constants.LABTEST_REFERRED_START_DATE), filterMap.get(Constants.LABTEST_REFERRED_END_DATE),
                (!filterMap.isEmpty() ? patientRequestDTO.getPatientFilter().getIsRedRiskPatient() : null),
                (!filterMap.isEmpty() && !Objects.isNull(patientRequestDTO.getPatientFilter().getCvdRiskLevel())
                        ? Constants.CVD_RISK.get(patientRequestDTO.getPatientFilter().getCvdRiskLevel())
                        : null),
                (!filterMap.isEmpty() ? patientRequestDTO.getPatientFilter().getScreeningReferral() : null),
                patientRequestDTO.getIsLabtestReferred(), patientRequestDTO.getIsMedicationPrescribed(),
                filterMap.get(Constants.PATIENT_STATUS_NOT_SCREENED), filterMap.get(Constants.PATIENT_STATUS_ENROLLED),
                filterMap.get(Constants.PATIENT_STATUS_NOT_ENROLLED),4L, pageable))
                .thenReturn(patientTrackerPage);

        // when
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(patientTrackerPage.stream().toList(), new TypeToken<List<MyPatientListDTO>>() {
        }.getType())).thenReturn(List.of(myPatientListDTO));

        // then
        ResponseListDTO response = patientTrackerService.listMyPatients(patientRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(Constants.ONE, response.getTotalCount());
        Assertions.assertEquals(Constants.ONE, response.getData().size());
    }

}