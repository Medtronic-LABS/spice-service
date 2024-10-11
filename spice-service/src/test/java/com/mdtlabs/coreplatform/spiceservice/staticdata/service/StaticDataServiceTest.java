package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.DosageFrequency;
import static org.junit.Assert.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DosageFrequencyRepository;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserTenantsContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiseaseCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObstetricExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PresentingComplaintsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticMetaDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SystemicExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;
import com.mdtlabs.coreplatform.spiceservice.common.model.Examination;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.common.model.Meta;
import com.mdtlabs.coreplatform.spiceservice.common.model.ObstetricExamination;
import com.mdtlabs.coreplatform.spiceservice.common.model.PresentingComplaints;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.common.model.SystemicExaminations;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.FormMetaRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.SymptomRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DiseaseCategoryRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MenuRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MetaRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ObstetricExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.PresentingComplaintsRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.SystemicExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl.StaticDataServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class StaticDataServiceTest {

    @InjectMocks
    private StaticDataServiceImpl staticDataService;

    @Mock
    private FormMetaRepository formMetaRepository;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @Mock
    private MenuRepository menuRepository;

    @Mock
    private SymptomRepository symptomRepository;

    @Mock
    private PresentingComplaintsRepository presentingComplaintsRepository;

    @Mock
    private SystemicExaminationRepository systemicExaminationRepository;

    @Mock
    private DiseaseCategoryRepository diseaseCategoryRepository;

    @Mock
    private ExaminationRepository examinationRepository;

    @Mock
    private ObstetricExaminationRepository obstetricExaminationRepository;

    @Mock
    private MetaRepository metaRepository;

    @Mock
    private RedisTemplate<String, Map<String, List<MetaDataDTO>>> redisTemplate;

    @Mock
    private DosageFrequencyRepository dosageFrequencyRepository;

    @Test
    void getUserStaticData() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        StaticUserDataResponseDTO mockResponse = TestDataProvider.getStaticUserDataResponseDTO();
        HealthFacilityDTO healthFacilityDTO = TestDataProvider.getHealthFacilityDTO();
        healthFacilityDTO.setLinkedVillages(List.of(TestDataProvider.getVillage()));
        List<HealthFacilityDTO> healthFacilityDTOs = List.of(healthFacilityDTO);
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        userResponseDTO.setVillages(List.of(TestDataProvider.getVillage()));
        ResponseEntity<UserResponseDTO> userResponse = new ResponseEntity<UserResponseDTO>(userResponseDTO, HttpStatus.OK);
        Menu menu = TestDataProvider.getMenu();
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdom(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), mockResponse.getDefaultHealthFacility().getChiefdom().getId())).thenReturn(healthFacilityDTOs);
        when(adminServiceApiInterface.getHealthFacilitiesByTenants(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), UserTenantsContextHolder.get())).thenReturn(healthFacilityDTOs);
        when(userServiceApiInterface.getUserVillages(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), UserContextHolder.getUserDto().getId())).thenReturn(userResponse);
        when(menuRepository.findByRoleNameAndIsActiveTrueAndIsDeletedFalse(UserContextHolder.getUserDto().getRoles().get(0).getName())).thenReturn(menu);
        when(metaRepository.findByCategoryAndIsDeletedFalseAndIsActiveTrue(Constants.MEDICATION_FREQUENCY)).thenReturn(List.of(new Meta()));
        StaticUserDataResponseDTO actualResponse = staticDataService.getUserStaticData();
        assertNotNull(actualResponse);
        TestDataProvider.cleanUp();
    }

    @Test
    void testGetWorkflowFormDataForStaticData() {
        List<FormMeta> formMetas = null;
        List<Long> ids = List.of(1l);
        List<FormMetaDTO> formMetaDTOs = List.of(new FormMetaDTO());
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        MetaDTO response = staticDataService.getWorkflowFormDataForStaticData(ids);
        assertNotNull(response);

        formMetas = new ArrayList<>();
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        response = staticDataService.getWorkflowFormDataForStaticData(ids);
        assertNotNull(response);

        formMetas.add(new FormMeta());
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        response = staticDataService.getWorkflowFormDataForStaticData(ids);
        assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getFormDataByFormTypeAndWorkflow() {
        FormMeta formMeta = new FormMeta();
        FormMetaDTO formMetaDTO = new FormMetaDTO();
        when(formMetaRepository.getFormMetaByFormTypeAndClinicalWorkflowName(any(), any())).thenReturn(formMeta);
        when(modelMapper.map(any(), any())).thenReturn(formMetaDTO);
        FormMetaDTO formMetaDTO1 = staticDataService.getFormDataByFormTypeAndWorkflow("", "");
        Assertions.assertNotNull(formMetaDTO1);
        when(formMetaRepository.getFormMetaByFormTypeAndClinicalWorkflowName(any(), any())).thenReturn(null);
        FormMetaDTO formMetaDTO2 = staticDataService.getFormDataByFormTypeAndWorkflow("", "");
        Assertions.assertNull(formMetaDTO2);
    }

    @Test
    void getFormDataByFormType() {
        FormMeta formMeta = new FormMeta();
        FormMetaDTO formMetaDTO = new FormMetaDTO();
        when(formMetaRepository.getFormMetaByFormType(any())).thenReturn(formMeta);
        when(modelMapper.map(any(), any())).thenReturn(formMetaDTO);
        FormMetaDTO formMetaDTO1 = staticDataService.getFormDataByFormType("");
        Assertions.assertNotNull(formMetaDTO1);
        when(formMetaRepository.getFormMetaByFormType(any())).thenReturn(null);
        FormMetaDTO formMetaDTO2 = staticDataService.getFormDataByFormType("");
        Assertions.assertNull(formMetaDTO2);
    }

    @Test
    void getMetadata() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        List<Symptom> symptoms = List.of(new Symptom());
        Map<String, List<MetaDataDTO>> valuesMap = new HashMap<>();
        valuesMap.put(Constants.SYMPTOMS, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.DIAGNOSIS, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.PRESENTING_COMPLAINTS, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.SYSTEMIC_EXAMINATION, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.EXAMINATION, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.OBSTETRIC_EXAMINATION, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.META, List.of(TestDataProvider.getMetaDataDTO()));
        List<PresentingComplaints> presentingComplaints = List.of(new PresentingComplaints());
        List<SystemicExaminations> systemicExaminations = List.of(new SystemicExaminations());
        List<DiseaseCategory> diseaseCategories = List.of(new DiseaseCategory());
        List<ObstetricExamination> obstetricExaminations = List.of(new ObstetricExamination());
        List<Examination> examinations = List.of(new Examination());
        ValueOperations operations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(operations);
        when(operations.get(Constants.META)).thenReturn(valuesMap);
        when(symptomRepository.findAll()).thenReturn(symptoms);
        when(presentingComplaintsRepository.findByTypeAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(presentingComplaints);
        when(systemicExaminationRepository.findByTypeAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(systemicExaminations);
        when(diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(diseaseCategories);
        when(obstetricExaminationRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(obstetricExaminations);
        when(examinationRepository.findByTypeAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(examinations);
        when(symptomRepository.findByCategoryAndIsDeletedFalseAndIsActiveTrue(any())).thenReturn(symptoms);
        when(modelMapper.map(presentingComplaints, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new PresentingComplaintsDTO()));
        when(modelMapper.map(diseaseCategories, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new DiseaseCategoryDTO()));
        when(modelMapper.map(systemicExaminations, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new SystemicExaminationDTO()));
        when(modelMapper.map(examinations, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new ExaminationDTO()));
        when(modelMapper.map(obstetricExaminations, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new ObstetricExaminationDTO()));
        StaticMetaDataResponseDTO staticMetaDataResponseDTO = staticDataService.getMetadata(List.of(TestConstants.SYMPTOMS,
                Constants.SYMPTOMS_BY_CATEGORY,
                Constants.PRESENTING_COMPLAINTS,
                Constants.SYSTEMIC_EXAMINATION,
                TestConstants.DIAGNOSIS,
                Constants.EXAMINATION,
                Constants.OBSTETRIC_EXAMINATION,
                Constants.DOSAGE_FREQUENCY,
                TestConstants.EXAMINATION_UNDER_5Y,
                Constants.MEDICAL_SUPPLIES,
                Constants.COUNSELLED_ON,
                Constants.PREGNANCY_HISTORY,
                Constants.COST,
                Constants.BLOOD_GROUP,
                Constants.PATIENT_STATUS,
                Constants.DELIVERY_AT,
                Constants.DELIVERY_BY,
                Constants.DELIVERY_STATUS,
                Constants.DELIVERY_TYPE,
                Constants.MOTHER_DELIVERY_STATUS,
                Constants.RISK_FACTORS,
                Constants.CONDITION_OF_MOTHER,
                Constants.NEONATE_OUTCOME,
                Constants.IMMUNISATION_STATUS,
                Constants.MUAC), Constants.ANC);
        Assertions.assertNotNull(staticMetaDataResponseDTO);

        when(redisTemplate.opsForValue()).thenReturn(operations);
        when(operations.get(Constants.META)).thenReturn(null);
        List<Symptom> symptomList = List.of(new Symptom());
        when(symptomRepository.findAll()).thenReturn(symptomList);
        when(modelMapper.map(symptomList, new TypeToken<List<MetaDataDTO>>() {}.getType())).thenReturn(List.of(TestDataProvider.getMetaDataDTO()));
        List<PresentingComplaints> presentingCompliants = List.of(new PresentingComplaints());
        when(presentingComplaintsRepository.findAll()).thenReturn(presentingCompliants);
        when(modelMapper.map(presentingCompliants, new TypeToken<List<MetaDataDTO>>() {}.getType())).thenReturn(presentingCompliants);
        List<SystemicExaminations> systemicExamination = List.of(new SystemicExaminations());
        when(systemicExaminationRepository.findAll()).thenReturn(systemicExamination);
        when(modelMapper.map(systemicExamination, new TypeToken<List<MetaDataDTO>>() {}.getType())).thenReturn(systemicExamination);
        List<DiseaseCategory> diseaseCategory = List.of(new DiseaseCategory());
        when(diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(diseaseCategory);
        when( modelMapper.map(diseaseCategory, new TypeToken<List<MetaDataDTO>>() {}.getType())).thenReturn(diseaseCategory);
        List<Examination> examination = List.of(new Examination());
        when(examinationRepository.findAll()).thenReturn(examination);
        when(modelMapper.map(examination, new TypeToken<List<MetaDataDTO>>() {
        }.getType())).thenReturn(examination);
        List<ObstetricExamination> obstetricExaminationsList = List.of(new ObstetricExamination());
        when(obstetricExaminationRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(obstetricExaminationsList);
        when(modelMapper.map(obstetricExaminationsList, new TypeToken<List<MetaDataDTO>>() {
                }.getType())).thenReturn(obstetricExaminationsList);
        List<Meta> metaList = List.of(new Meta());
        when(metaRepository.findAll()).thenReturn(metaList);
        when(modelMapper.map(metaList, new TypeToken<List<MetaDataDTO>>() {
        }.getType())).thenReturn(metaList);
        List<DosageFrequency> dosageFrequencyList = List.of(new DosageFrequency());
        when(dosageFrequencyRepository.findAll()).thenReturn(dosageFrequencyList);
        when(modelMapper.map(dosageFrequencyList, new TypeToken<List<MetaDataDTO>>() {
        }.getType())).thenReturn(dosageFrequencyList);
        TestDataProvider.cleanUp();
        staticMetaDataResponseDTO = staticDataService.getMetadata(List.of(TestConstants.SYMPTOMS,
                Constants.SYMPTOMS_BY_CATEGORY), Constants.ANC);
        Assertions.assertNotNull(staticMetaDataResponseDTO);

    }

    @Test
    void shouldReturnMobileUsersAndFacilities() {
        // Given
        UserDTO userDTO = new UserDTO();
        UserContextHolder.setUserDto(userDTO);
        List<UserResponseDTO> mobileUsers = Collections.singletonList(new UserResponseDTO());
        List<HealthFacilityDTO> healthFacilities = Collections.singletonList(new HealthFacilityDTO());

        when(userServiceApiInterface.getAllMobileUsers(any(), any())).thenReturn(mobileUsers);
        when(adminServiceApiInterface.getAllHealthFacilities(any(), any())).thenReturn(healthFacilities);

        // When
        StaticUserDataResponseDTO result = staticDataService.getMobileUsersAndFacilities();

        // Then
        Assertions.assertNotNull(result);
        assertEquals(mobileUsers, result.getMobileUsers());
        assertEquals(healthFacilities, result.getHealthFacilities());
    }

    @Test
    void shouldReturnEmptyListsWhenNoMobileUsersAndFacilities() {
        // Given
        UserDTO userDTO = new UserDTO();
        UserContextHolder.setUserDto(userDTO);

        when(userServiceApiInterface.getAllMobileUsers(any(), any())).thenReturn(Collections.emptyList());
        when(adminServiceApiInterface.getAllHealthFacilities(any(), any())).thenReturn(Collections.emptyList());

        // When
        StaticUserDataResponseDTO result = staticDataService.getMobileUsersAndFacilities();

        // Then
        Assertions.assertNotNull(result);
        assertEquals(Collections.emptyList(), result.getMobileUsers());
        assertEquals(Collections.emptyList(), result.getHealthFacilities());
    }

    @Test
    void getAllDiagnosis() {
        //given
        List<DiseaseCategory> diseaseCategories = List.of(TestDataProvider.getDiseaseCategory());

        //when
        when(diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(diseaseCategories);
        when(modelMapper.map(diseaseCategories, new TypeToken<List<DiseaseCategoryDTO>>() {
        }.getType())).thenReturn(diseaseCategories);
        //then
        List<DiseaseCategoryDTO> response = staticDataService.getAllDiagnosis();
        Assertions.assertNotNull(response);
    }

}
