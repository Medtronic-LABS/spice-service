package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;

import static org.mockito.Mockito.when;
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

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.CountryCustomization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Program;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.WorkflowCustomization;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiseaseCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewStaticDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaFormDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObstetricExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PresentingComplaintsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticMetaDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SystemicExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Comorbidity;
import com.mdtlabs.coreplatform.spiceservice.common.model.Complaints;
import com.mdtlabs.coreplatform.spiceservice.common.model.Complication;
import com.mdtlabs.coreplatform.spiceservice.common.model.CurrentMedication;
import com.mdtlabs.coreplatform.spiceservice.common.model.Diagnosis;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;
import com.mdtlabs.coreplatform.spiceservice.common.model.DosageForm;
import com.mdtlabs.coreplatform.spiceservice.common.model.DosageFrequency;
import com.mdtlabs.coreplatform.spiceservice.common.model.Examination;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMetaUi;
import com.mdtlabs.coreplatform.spiceservice.common.model.Frequency;
import com.mdtlabs.coreplatform.spiceservice.common.model.FrequencyType;
import com.mdtlabs.coreplatform.spiceservice.common.model.Lifestyle;
import com.mdtlabs.coreplatform.spiceservice.common.model.MedicalCompliance;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.common.model.Meta;
import com.mdtlabs.coreplatform.spiceservice.common.model.Message;
import com.mdtlabs.coreplatform.spiceservice.common.model.ModelQuestions;
import com.mdtlabs.coreplatform.spiceservice.common.model.NutritionLifestyle;
import com.mdtlabs.coreplatform.spiceservice.common.model.ObstetricExamination;
import com.mdtlabs.coreplatform.spiceservice.common.model.PhysicalExamination;
import com.mdtlabs.coreplatform.spiceservice.common.model.PresentingComplaints;
import com.mdtlabs.coreplatform.spiceservice.common.model.Reason;
import com.mdtlabs.coreplatform.spiceservice.common.model.RiskAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.common.model.SystemicExaminations;
import com.mdtlabs.coreplatform.spiceservice.common.model.Unit;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ComorbidityRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ComplaintsRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ComplicationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CultureRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CurrentMedicationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DiagnosisRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DiseaseCategoryRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DosageFormRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DosageFrequencyRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormMetaRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FrequencyRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FrequencyTypeRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.LifestyleRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MedicalComplianceRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MenuRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MetaRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ModelQuestionsRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.NutritionLifestyleRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ObstetricExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.PhysicalExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.PresentingComplaintsRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ReasonRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.RiskAlgorithmRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.SymptomRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.SystemicExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.UnitRepository;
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
    private FrequencyTypeRepository frequencyTypeRepository;
    @Mock
    private ComorbidityRepository comorbidityRepository;
    @Mock
    private ComplaintsRepository complaintsRepository;
    @Mock
    private ComplicationRepository complicationRepository;
    @Mock
    private CultureRepository cultureRepository;
    @Mock
    private CurrentMedicationRepository currentMedicationRepository;
    @Mock
    private DosageFormRepository dosageFormRepository;
    @Mock
    private FrequencyRepository frequencyRepository;
    @Mock
    private LifestyleRepository lifestyleRepository;
    @Mock
    private MedicalComplianceRepository medicalComplianceRepository;
    @Mock
    private ModelQuestionsRepository modelQuestionsRepository;
    @Mock
    private NutritionLifestyleRepository nutritionLifestyleRepository;
    @Mock
    private PhysicalExaminationRepository physicalExaminationRepository;
    @Mock
    private ReasonRepository reasonRepository;
    @Mock
    private RiskAlgorithmRepository riskAlgorithmRepository;
    @Mock
    private UnitRepository unitRepository;
    @Mock
    private DiagnosisRepository diagnosisRepository;
    @Mock
    private RedisTemplate<String, Map<String, List<MetaDataDTO>>> redisTemplate;
    @Mock
    private DosageFrequencyRepository dosageFrequencyRepository;
    @Mock
    private FormMetaService formMetaService;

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
        when(menuRepository.findByRoleName(UserContextHolder.getUserDto().getRoles().get(0).getName())).thenReturn(menu);
        when(metaRepository.findByCategory(Constants.MEDICATION_FREQUENCY)).thenReturn(List.of(new Meta()));
        List<HealthFacilityDTO> healthFacilityDTOs = List.of(TestDataProvider.getHealthFacilityDTO());
        ResponseEntity<UserResponseDTO> userResponse = new ResponseEntity<UserResponseDTO>(TestDataProvider.getUserResponseDTO(), HttpStatus.OK);
        List<Culture> cultures = List.of(new Culture());
        List<Program> programs = List.of(new Program());
        Menu menu = TestDataProvider.getMenu();

        when(adminServiceApiInterface.getHealthFacilitiesByTenants(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(),
            TestDataProvider.getSetOrganizations().stream().map(BaseEntity::getId).toList())).thenReturn(healthFacilityDTOs);
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdom(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), mockResponse.getDefaultHealthFacility().getChiefdom().getId())).thenReturn(healthFacilityDTOs);
        when(cultureRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(cultures);
        when(userServiceApiInterface.getUserVillages(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), UserContextHolder.getUserDto().getId())).thenReturn(userResponse);
        when(menuRepository.getMenuByRole(UserContextHolder.getUserDto().getRoles().get(0).getName(), null)).thenReturn(List.of(menu));
        when(adminServiceApiInterface.getPrograms(CommonUtil.getAuthToken(), CommonUtil.getClient(), healthFacilityDTOs.stream().map(HealthFacilityDTO::getId).toList())).thenReturn(programs);

        StaticUserDataResponseDTO actualResponse = staticDataService.getUserStaticData();
        assertNotNull(actualResponse);
        TestDataProvider.cleanUp();
    }

    @Test
    void testGetWorkflowFormDataForStaticData() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        List<FormMeta> formMetas = null;
        List<Long> ids = List.of(1l);
        List<FormMetaDTO> formMetaDTOs = List.of(new FormMetaDTO());
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        Culture culture = new Culture();
        Long cultureId = 1l;
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        List<CountryCustomization> countryCustomizations = TestDataProvider.getCountryCustomizations();
        List<WorkflowCustomization> workflowCustomizations = TestDataProvider.getWorkflowCustomizations();
        SearchRequestDTO request = new SearchRequestDTO();

        when(cultureRepository.findByNameIgnoreCase(Constants.DEFAULT_CULTURE_VALUE)).thenReturn(culture);
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        MetaDTO response = staticDataService.getWorkflowFormDataForStaticData(request);
        assertNotNull(response);

        healthFacility.setCustomizedWorkflows(new ArrayList<>());
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        when(adminServiceApiInterface.getCountryCustomizations(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), cultureId)).thenReturn(countryCustomizations);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        assertNotNull(response);

        SearchRequestDTO requestDTO = new SearchRequestDTO();
        requestDTO.setDistrictId(healthFacility.getDistrict().getId());
        requestDTO.setWorkflowIds(List.of(2l));
        healthFacility.setCustomizedWorkflows(TestDataProvider.getCustomizedWorkflows());
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        when(adminServiceApiInterface.getCountryCustomizations(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), cultureId)).thenReturn(countryCustomizations);
        when(adminServiceApiInterface.getWorkflowCustomization(CommonUtil.getAuthToken(), cultureId, request)).thenReturn(workflowCustomizations);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        assertNotNull(response);

        healthFacility.setCustomizedWorkflows(new ArrayList<>());
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        assertNotNull(response);

        request.setNonNcdWorkflowEnabled(true);
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        assertNotNull(response);

        formMetas = new ArrayList<>();
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        assertNotNull(response);

        formMetas.add(new FormMeta());
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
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
        assertNotNull(formMetaDTO1);
        when(formMetaRepository.getFormMetaByFormTypeAndClinicalWorkflowName(any(), any())).thenReturn(null);
        FormMetaDTO formMetaDTO2 = staticDataService.getFormDataByFormTypeAndWorkflow("", "");
        assertNull(formMetaDTO2);
    }

    @Test
    void getFormDataByFormType() {
        FormMeta formMeta = new FormMeta();
        FormMetaDTO formMetaDTO = new FormMetaDTO();
        when(formMetaRepository.getFormMetaByFormType(any())).thenReturn(formMeta);
        when(modelMapper.map(any(), any())).thenReturn(formMetaDTO);
        FormMetaDTO formMetaDTO1 = staticDataService.getFormDataByFormType("");
        assertNotNull(formMetaDTO1);
        when(formMetaRepository.getFormMetaByFormType(any())).thenReturn(null);
        FormMetaDTO formMetaDTO2 = staticDataService.getFormDataByFormType("");
        assertNull(formMetaDTO2);
    }

//    @Test
    void getMetadata() {
        List<Symptom> symptoms = List.of(new Symptom());
        Map<String, List<MetaDataDTO>> valuesMap = new HashMap<>();
        valuesMap.put("key", List.of(TestDataProvider.getMetaDataDTO()));
        Long cultureId = 1l;
        List<PresentingComplaints> presentingComplaints = List.of(new PresentingComplaints());
        List<SystemicExaminations> systemicExaminations = List.of(new SystemicExaminations());
        List<DiseaseCategory> diseaseCategories = List.of(new DiseaseCategory());
        List<ObstetricExamination> obstetricExaminations = List.of(new ObstetricExamination());
        List<Examination> examinations = List.of(new Examination());
        when(symptomRepository.findAll()).thenReturn(symptoms);
        when(presentingComplaintsRepository.findByType(any())).thenReturn(presentingComplaints);
        when(systemicExaminationRepository.findByType(any())).thenReturn(systemicExaminations);
        when(diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(diseaseCategories);
        when(obstetricExaminationRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(obstetricExaminations);
        when(examinationRepository.findByType(any())).thenReturn(examinations);
        when(symptomRepository.findByCategory(any())).thenReturn(symptoms);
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
        StaticMetaDataResponseDTO staticMetaDataResponseDTO = staticDataService.getNonNCDMetaData(List.of(TestConstants.SYMPTOMS,
                TestConstants.PRESENTING_COMPLAINTS_ICCM,
                TestConstants.SYSTEMIC_EXAMINATION_ABOVE_5Y,
                TestConstants.SYSTEMIC_EXAMINATION_UNDER_5Y,
                TestConstants.DIAGNOSIS,
                TestConstants.MEDICAL_SUPPLIES,
                TestConstants.COUNSELLED_ON,
                TestConstants.EXAMINATION_UNDER_2M,
                TestConstants.EXAMINATION_UNDER_5Y,
                TestConstants.SYSTEMIC_EXAMINATION_PNC_MOTHER,
                TestConstants.SYSTEMIC_EXAMINATION_PNC_BABY,
                TestConstants.PRESENTING_COMPLAINTS_ANC,
                TestConstants.PRESENTING_COMPLAINTS_PNC_BABY,
                TestConstants.PRESENTING_COMPLAINTS_PNC_MOTHER,
                TestConstants.OBSTETRIC_EXAMINATION_ANC,
                TestConstants.PREGNANCY_HISTORY), Constants.ANC);
        assertNotNull(staticMetaDataResponseDTO);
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
        assertNotNull(result);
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
        assertNotNull(result);
        assertEquals(Collections.emptyList(), result.getMobileUsers());
        assertEquals(Collections.emptyList(), result.getHealthFacilities());
    }

//    @Test
    void getAllDiagnosis() {
        //given
        List<DiseaseCategory> diseaseCategories = List.of(TestDataProvider.getDiseaseCategory());

        //when
        when(diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(diseaseCategories);
        //then
        List<DiseaseCategoryDTO> response = staticDataService.getAllDiagnosis();
        Assertions.assertNotNull(response);
    }
    
    @Test
    void testGetMetaData() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        List<String> metaNames = List.of(Constants.META_DOSAGE_FORM,Constants.META_NUTRITION_LIFESTYLE,Constants.META_SYMPTOMS,Constants.META_MEDICAL_COMPLIANCES,Constants.META_DIAGNOSIS,Constants.META_REASONS,Constants.META_UNIT,Constants.META_DOSAGE_FREQUENCY,Constants.META_RISK_ALGORITHM);
        Map<String, List<MetaDataDTO>> valuesMap = TestDataProvider.getSaticDataCache();

        List<PresentingComplaints> presentingComplaints = List.of(new PresentingComplaints());
        List<SystemicExaminations> systemicExaminations = List.of(new SystemicExaminations());
        List<DiseaseCategory> diseaseCategories = List.of(new DiseaseCategory());
        List<ObstetricExamination> obstetricExaminations = List.of(new ObstetricExamination());
        List<Examination> examinations = List.of(new Examination());
        List<DosageForm> dosageForms = new ArrayList<>();
        dosageForms.add(TestDataProvider.getDosageForm());
        List<NutritionLifestyle> nutritionLifestyles = new ArrayList<>();
        nutritionLifestyles.add(TestDataProvider.getNutritionLifestyle());
        List<Symptom> symptoms = new ArrayList<>();
        symptoms.add(TestDataProvider.getSymptom());
        List<MedicalCompliance> medicalCompliances = new ArrayList<>();
        medicalCompliances.add(TestDataProvider.getMedicalCompliance());
        List<Diagnosis> diagnosisList = new ArrayList<>();
        diagnosisList.add(TestDataProvider.getDiagnosis());
        List<Reason> reasons = new ArrayList<>();
        reasons.add(TestDataProvider.getReason());
        List<DosageFrequency> dosageFrequencies = new ArrayList<>();
        dosageFrequencies.add(TestDataProvider.getDosageFrequency());
        List<ModelQuestions> modelQuestionsList = new ArrayList<>();
        modelQuestionsList.add(TestDataProvider.getModelQuestions());
        List<Comorbidity> comorbidities = new ArrayList<>();
        comorbidities.add(TestDataProvider.getComorbidity());
        List<Complaints> complaintsList = new ArrayList<>();
        complaintsList.add(TestDataProvider.getComplaints());
        List<Complication> complications = new ArrayList<>();
        complications.add(TestDataProvider.getComplication());
        List<PhysicalExamination> physicalExaminations = new ArrayList<>();
        physicalExaminations.add(TestDataProvider.getPhysicalExamination());
        List<Lifestyle> lifestyles = new ArrayList<>();
        lifestyles.add(TestDataProvider.getLifestyle());
        List<Frequency> frequencies = new ArrayList<>();
        frequencies.add(TestDataProvider.getFrequency());
        List<FrequencyType> frequencyTypes = List.of(TestDataProvider.getFrequencyType());
        List<RiskAlgorithm> riskAlgorithms = new ArrayList<>();
        riskAlgorithms.add(TestDataProvider.getMetaRiskAlgorithm());
        List<Message> messages = new ArrayList<>();
        messages.add(new Message());

        List<CurrentMedication> currentMedications = new ArrayList<>();
        List<Unit> units = new ArrayList<>();
        ValueOperations valueOperations = mock(ValueOperations.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(Constants.META)).thenReturn(valuesMap);
        when(comorbidityRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(comorbidities);
        when(complaintsRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(complaintsList);
        when(complicationRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(complications);
        when(currentMedicationRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(currentMedications);
        when(dosageFormRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(dosageForms);
        when(dosageFrequencyRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(dosageFrequencies);
        when(frequencyRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(frequencies);
        when(frequencyTypeRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(frequencyTypes);
        when(lifestyleRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(lifestyles);
        when(modelQuestionsRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(modelQuestionsList);
        when(nutritionLifestyleRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(nutritionLifestyles);
        when(physicalExaminationRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(physicalExaminations);
        when(reasonRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(reasons);
        when(unitRepository.findByNameNotLike(Constants.OTHER)).thenReturn(units);
        when(riskAlgorithmRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(riskAlgorithms);
        when(medicalComplianceRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(medicalCompliances);
        when(symptomRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(symptoms);
        when(diagnosisRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(diagnosisList);

        when(symptomRepository.findAll()).thenReturn(symptoms);
        when(presentingComplaintsRepository.findByType(any())).thenReturn(presentingComplaints);
        when(systemicExaminationRepository.findByType(any())).thenReturn(systemicExaminations);
        when(diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(diseaseCategories);
        when(obstetricExaminationRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(obstetricExaminations);
        when(examinationRepository.findByType(any())).thenReturn(examinations);
        when(symptomRepository.findByCategory(any())).thenReturn(symptoms);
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

        StaticMetaDataResponseDTO response = staticDataService.getMetadata(metaNames);
        assertNotNull(response);

        when(valueOperations.get(Constants.META)).thenReturn(valuesMap);
        response = staticDataService.getMetadata(metaNames);
        assertNotNull(response);
    }

    @Test
    void testGetNCDMedicalReviewStaticData() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        Map<String, List<MetaDataDTO>> valuesMap = TestDataProvider.getSaticDataCache();

        ValueOperations valueOperations = mock(ValueOperations.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(Constants.META)).thenReturn(valuesMap);

        MedicalReviewStaticDataDTO response = staticDataService.getNCDMedicalReviewStaticData();
        assertNotNull(response);
    }

    @Test
    void getMetaFormData() {
        //given
        FormMetaUi formMetaUi = new FormMetaUi();
        formMetaUi.setFormName(Constants.FORM);
        formMetaUi.setId(TestConstants.ONE);

        //when
        when(formMetaService.getMetaForms(Constants.FORM)).thenReturn(formMetaUi);

        //then
        MetaFormDTO response = staticDataService.getMetaFormData(Constants.FORM);
        assertEquals(TestConstants.ONE, response.getId());
        assertNotNull(response);
    }

    @Test
    void getMetaFormDataWithNull() {
        //when
        when(formMetaService.getMetaForms(Constants.FORM)).thenReturn(null);

        //then
        MetaFormDTO response = staticDataService.getMetaFormData(Constants.FORM);
        assertNull(response);
    }

    @Test
    void getMenu() {
        //given
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDTO();
        searchRequestDTO.setCountryId(1L);
        Menu menu = TestDataProvider.getMenu();
        MenuDTO expectedMenuDTO = TestDataProvider.getMenuDTO();
        TestDataProvider.init();

        //when
        TestDataProvider.getStaticMock();
        when(menuRepository.getMenuByRole(anyString(), anyLong())).thenReturn(List.of(menu));
        when(modelMapper.map(any(), eq(MenuDTO.class))).thenReturn(expectedMenuDTO);

        //then
        MenuDTO actualMenuDTO = staticDataService.getMenu(searchRequestDTO);

        assertNotNull(actualMenuDTO);
        assertEquals(expectedMenuDTO, actualMenuDTO);
        TestDataProvider.cleanUp();
    }

    @Test
    void getMenuWithNull() {
        //given
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDTO();
        searchRequestDTO.setCountryId(1L);
        TestDataProvider.init();

        //when
        TestDataProvider.getStaticMock();
        when(menuRepository.getMenuByRole(anyString(), anyLong())).thenReturn(Collections.emptyList());

        //then
        MenuDTO actualMenuDTO = staticDataService.getMenu(searchRequestDTO);
        TestDataProvider.cleanUp();
        assertNotNull(actualMenuDTO);
    }
}
