package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.common.model.dto.spice.StaticDataDTO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.modelmapper.internal.InheritingConfiguration;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicalReviewStaticDataDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MetaFormDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.SiteResponseDTO;
import com.mdtlabs.coreplatform.common.model.entity.Account;
import com.mdtlabs.coreplatform.common.model.entity.Country;
import com.mdtlabs.coreplatform.common.model.entity.County;
import com.mdtlabs.coreplatform.common.model.entity.Culture;
import com.mdtlabs.coreplatform.common.model.entity.Program;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.model.entity.Subcounty;
import com.mdtlabs.coreplatform.common.model.entity.spice.AccountCustomization;
import com.mdtlabs.coreplatform.common.model.entity.spice.AccountWorkflow;
import com.mdtlabs.coreplatform.common.model.entity.spice.Comorbidity;
import com.mdtlabs.coreplatform.common.model.entity.spice.Complaints;
import com.mdtlabs.coreplatform.common.model.entity.spice.Complication;
import com.mdtlabs.coreplatform.common.model.entity.spice.CurrentMedication;
import com.mdtlabs.coreplatform.common.model.entity.spice.Diagnosis;
import com.mdtlabs.coreplatform.common.model.entity.spice.DosageForm;
import com.mdtlabs.coreplatform.common.model.entity.spice.DosageFrequency;
import com.mdtlabs.coreplatform.common.model.entity.spice.FormMetaUi;
import com.mdtlabs.coreplatform.common.model.entity.spice.Frequency;
import com.mdtlabs.coreplatform.common.model.entity.spice.FrequencyType;
import com.mdtlabs.coreplatform.common.model.entity.spice.Lifestyle;
import com.mdtlabs.coreplatform.common.model.entity.spice.MedicalCompliance;
import com.mdtlabs.coreplatform.common.model.entity.spice.Message;
import com.mdtlabs.coreplatform.common.model.entity.spice.ModelQuestions;
import com.mdtlabs.coreplatform.common.model.entity.spice.NutritionLifestyle;
import com.mdtlabs.coreplatform.common.model.entity.spice.PhysicalExamination;
import com.mdtlabs.coreplatform.common.model.entity.spice.Reason;
import com.mdtlabs.coreplatform.common.model.entity.spice.RegionCustomization;
import com.mdtlabs.coreplatform.common.model.entity.spice.RiskAlgorithm;
import com.mdtlabs.coreplatform.common.model.entity.spice.SideMenu;
import com.mdtlabs.coreplatform.common.model.entity.spice.Symptom;
import com.mdtlabs.coreplatform.common.model.entity.spice.Unit;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.frequency.service.FrequencyService;
import com.mdtlabs.coreplatform.spiceservice.frequencytype.service.FrequencyTypeService;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.UnitRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.ComorbidityService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.ComplaintsService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.ComplicationService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.CultureService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.CurrentMedicationService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.DiagnosisService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.DosageFormService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.DosageFrequencyService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.FormMetaService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.LifestyleService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.MedicalComplianceService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.ModelQuestionsService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.NutritionLifestyleService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.PhysicalExaminationService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.ReasonService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.RiskAlgorithmService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.SideMenuService;
import com.mdtlabs.coreplatform.spiceservice.symptom.service.SymptomService;
import com.mdtlabs.coreplatform.spiceservice.util.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StaticDataServiceImplTest {

    @InjectMocks
    private static StaticDataServiceImpl staticDataService;

    public static ModelMapper modelMapper;

    @Mock
    private CultureService cultureService;

    @Mock
    private AdminApiInterface adminApiInterface;

    @Mock
    private SideMenuService sideMenuService;

    @Mock
    private UnitRepository unitRepository;

    @Mock
    private DosageFormService dosageFormService;

    @Mock
    private DosageFrequencyService dosageFrequencyService;

    @Mock
    private NutritionLifestyleService nutritionLifestyleService;

    @Mock
    private SymptomService symptomService;

    @Mock
    private MedicalComplianceService medicalComplianceService;

    @Mock
    private DiagnosisService diagnosisService;

    @Mock
    private ReasonService reasonService;

    @Mock
    private RiskAlgorithmService riskAlgorithmService;

    @Mock
    private ModelQuestionsService modelQuestionsService;

    @Mock
    private ComorbidityService comorbidityService;

    @Mock
    private ComplaintsService complaintsService;

    @Mock
    private CurrentMedicationService currentMedicationService;

    @Mock
    private ComplicationService complicationService;

    @Mock
    private PhysicalExaminationService physicalExaminationService;

    @Mock
    private FrequencyService frequencyService;

    @Mock
    private LifestyleService lifestyleService;

    @Mock
    private FormMetaService formMetaService;

    @Mock
    private FrequencyTypeService frequencyTypeService;

    @BeforeEach
    void init() throws NoSuchFieldException, IllegalAccessException {
        modelMapper = TestDataProvider.setUp(StaticDataServiceImpl.class, "mapper", staticDataService);
    }

    private void setUpCultureDependencies() {
        // given
        Culture culture = TestDataProvider.getCulture();

        // when
        when(cultureService.getCultureByName(anyString())).thenReturn(culture);
    }

    private void setUpCultureDependenciesWithEmptyCultureValuesMap() {
        // given
        Map<Long, Map<String, Map<Long, String>>> tempCulturalValueMap = Constants.CULTURE_VALUES_MAP;
        Constants.CULTURE_VALUES_MAP = Map.of();
        Culture culture = TestDataProvider.getCulture();

        // when
        when(cultureService.getCultureByName(anyString())).thenReturn(culture);
        doAnswer(invocation -> Constants.CULTURE_VALUES_MAP = tempCulturalValueMap)
                .when(cultureService).getCultureValues();
    }

    private void setUpSiteDependencies() {
        // given
        Site site = TestDataProvider.getSite();
        site.setAccountId(1L);
        List<Site> sites = List.of(site);
        sites.get(0).setTenantId(1L);
        List<SiteResponseDTO> siteResponseDTOS = TestDataProvider.getSiteResponseDTOs();
        siteResponseDTOS.get(0).setCountryId(1L);
        siteResponseDTOS.get(0).setCountyId(1L);
        siteResponseDTOS.get(0).setSubCountyId(1L);

        // when
        when(modelMapper.map(sites, new TypeToken<List<SiteResponseDTO>>() {
        }.getType())).thenReturn(siteResponseDTOS);
        when(adminApiInterface.getSitesByOperatingUnitId(anyString(), anyLong(), anyLong())).thenReturn(sites);
        when(adminApiInterface.getSitesByTenantIds(anyString(), anyLong(), any())).thenReturn(sites);
    }

    private void setUpSiteDependenciesWithOtherSiteId() {
        // given
        Site site = TestDataProvider.getSite();
        site.setAccountId(1L);
        List<Site> sites = List.of(site);
        sites.get(0).setTenantId(2L);     // wrong site id.
        List<SiteResponseDTO> siteResponseDTOS = TestDataProvider.getSiteResponseDTOs();
        siteResponseDTOS.get(0).setCountryId(1L);
        siteResponseDTOS.get(0).setCountyId(1L);
        siteResponseDTOS.get(0).setSubCountyId(1L);

        // when
        when(modelMapper.map(sites, new TypeToken<List<SiteResponseDTO>>() {
        }.getType())).thenReturn(siteResponseDTOS);
        when(adminApiInterface.getSitesByOperatingUnitId(anyString(), anyLong(), anyLong())).thenReturn(sites);
        when(adminApiInterface.getSitesByTenantIds(anyString(), anyLong(), any())).thenReturn(sites);
    }

    private void setUpModelQuestions() {
        // given
        ModelQuestions modelQuestion = TestDataProvider.getModelQuestions();
        modelQuestion.setId(1L);
        modelQuestion.setType("Test");
        List<ModelQuestions> modelQuestions = List.of(modelQuestion);

        // when
        when(modelQuestionsService.getModelQuestionsByWorkflow(anyLong(), Set.of())).thenReturn(modelQuestions);
    }

    private void setUpEmptyModelQuestions() {
        // given
        List<ModelQuestions> modelQuestions = List.of();
        ModelQuestions modelQuestion = TestDataProvider.getModelQuestions();
        modelQuestion.setId(1L);
        modelQuestion.setType("Test");
        List<ModelQuestions> newModelQuestions = List.of(modelQuestion);

        // when
        when(modelQuestionsService.getModelQuestionsByWorkflow(anyLong(), Set.of())).thenReturn(modelQuestions);
        doAnswer(invocation -> newModelQuestions).when(modelQuestionsService).getModelQuestionsByIsDefault();
    }

    private void setUpAccount() {
        // given
        Account account = TestDataProvider.getAccount();
        account.setCustomizedWorkflows(TestDataProvider.getClinicalWorKflows());

        // when
        when(adminApiInterface.getAccountById(anyString(), anyLong(), anyLong())).thenReturn(account);
    }

    private void setUpAccountCustomization() {
        // given
        AccountCustomization accountCustomization = TestDataProvider.getAccountCustomization();
        accountCustomization.setCategory("Consent_form");
        accountCustomization.setAccountId(1L);
        accountCustomization.setType(Constants.MODULE);
        accountCustomization.setClinicalWorkflowId(1L);
        List<AccountCustomization> accountCustomizations = List.of(accountCustomization);

        // when
        when(adminApiInterface.getAccountCustomization(anyString(), anyLong(), anyMap()))
                .thenReturn(accountCustomizations);
    }

    private void setUpAccountWorkFlow() {
        // given
        ReflectionTestUtils.setField(staticDataService, "workflow", "phq4,suicideScreener,substanceAbuse");
        ReflectionTestUtils.setField(staticDataService, "workflowEnabledSites", "213,227,211,207");
        List<AccountWorkflow> workflows = TestDataProvider.getClinicalWorKflows();
        workflows.get(0).setWorkflow(null);
        workflows.get(0).setViewScreens(List.of("test_screen"));

        // when
        when(adminApiInterface.getAllAccountWorkFlows(anyString(), anyLong())).thenReturn(workflows);
    }

    private void setUpRegionCustomizationsWithScreeningType() {
        // given
        RegionCustomization regionCustomization = TestDataProvider.getRegionCustomization();
        regionCustomization.setCategory(Constants.INPUT_FORM);
        regionCustomization.setType(Constants.SCREENING);
        List<RegionCustomization> regionCustomizations = List.of(regionCustomization);

        // when
        when(adminApiInterface.getRegionCustomizations(anyString(), anyLong(), anyLong()))
                .thenReturn(regionCustomizations);
    }

    private void setUpRegionCustomizationsWithEnrollmentType() {
        // given
        RegionCustomization regionCustomization = TestDataProvider.getRegionCustomization();
        regionCustomization.setCategory(Constants.INPUT_FORM);
        regionCustomization.setType(Constants.ENROLLMENT);
        List<RegionCustomization> regionCustomizations = List.of(regionCustomization);

        // when
        when(adminApiInterface.getRegionCustomizations(anyString(), anyLong(), anyLong()))
                .thenReturn(regionCustomizations);
    }

    private void setUpRegionCustomizationsWithAssessmentType() {
        // given
        RegionCustomization regionCustomization = TestDataProvider.getRegionCustomization();
        regionCustomization.setCategory(Constants.INPUT_FORM);
        regionCustomization.setType(Constants.ASSESSMENT);
        List<RegionCustomization> regionCustomizations = List.of(regionCustomization);

        // when
        when(adminApiInterface.getRegionCustomizations(anyString(), anyLong(), anyLong()))
                .thenReturn(regionCustomizations);
    }

    private void setUpRegionCustomizationsWithOtherType() {
        // given
        RegionCustomization regionCustomization = TestDataProvider.getRegionCustomization();
        regionCustomization.setCategory(Constants.MODULE);
        regionCustomization.setType(Constants.MODULE);
        List<RegionCustomization> regionCustomizations = List.of(regionCustomization);

        // when
        when(adminApiInterface.getRegionCustomizations(anyString(), anyLong(), anyLong()))
                .thenReturn(regionCustomizations);
    }

    private void setUpCountryDependencies() {
        // given
        Country country = TestDataProvider.getCountry();
        List<Country> countries = List.of(country);

        // when
        when(adminApiInterface.getCountryById(anyString(), anyLong(), anyLong())).thenReturn(country);
        when(adminApiInterface.getCountries(anyString(), anyLong(), anySet())).thenReturn(countries);
    }

    private void setUpCountyDependencies() {
        // given
        County county = TestDataProvider.getCounty();
        List<County> counties = List.of(county);

        // when
        when(adminApiInterface.getAllCountyByCountryId(anyString(), anyLong(), anyLong())).thenReturn(counties);
        when(adminApiInterface.getCounties(anyString(), anyLong(), anySet())).thenReturn(counties);
    }

    private void setUpSubCountyDependencies() {
        // given
        Subcounty subcounty = TestDataProvider.getSubCounty();
        subcounty.setId(1L);
        List<Subcounty> subCounties = List.of(subcounty);

        // when
        when(adminApiInterface.getAllSubCountyByCountryId(anyString(), anyLong(), anyLong())).thenReturn(subCounties);
        when(adminApiInterface.getSubcounties(anyString(), anyLong(), anySet())).thenReturn(subCounties);
    }

    private void setup() {
        // given
        List<FrequencyType> freTypeList = TestDataProvider.getFrequencyTypeList();
        List<Program> programs = TestDataProvider.getPrograms();
        List<SideMenu> sideMenus = List.of(TestDataProvider.getSideMenu());
        List<Unit> units = List.of(TestDataProvider.getUnit());
        List<DosageForm> dosageForms = List.of(TestDataProvider.getDosageForm());
        List<DosageFrequency> dosageFrequencies = List.of(TestDataProvider.getDosageFrequency());
        Set<NutritionLifestyle> nutritionLifestyleSet = Set.of(TestDataProvider.getNutritionLifestyle());
        List<Symptom> symptoms = List.of(TestDataProvider.getSymptomData());
        List<MedicalCompliance> medicalComplianceList = List.of(TestDataProvider.getMedicalCompliance());
        List<Diagnosis> diagnoses = List.of(TestDataProvider.getDiagnosis());
        List<Reason> reasons = List.of(TestDataProvider.getReason());
        RiskAlgorithm riskAlgorithm = new RiskAlgorithm();
        List<Comorbidity> comorbidityList = List.of(TestDataProvider.getComorbidity());

        List<Complaints> complaints = List.of(TestDataProvider.getComplaints());
        List<CurrentMedication> currentMedications = List.of(TestDataProvider.getCurrentMedication());
        List<Complication> complications = List.of(TestDataProvider.getComplication());
        List<PhysicalExamination> physicalExaminations = List.of(TestDataProvider.getPhysicalExamination());
        List<Frequency> frequencies = List.of(TestDataProvider.getFrequency());
        List<Lifestyle> lifestyles = List.of(TestDataProvider.getLifestyle());
        lifestyles.get(0).setId(1L);
        List<FrequencyType> frequencyTypes = List.of(TestDataProvider.getFrequencyType());

        Map<String, Map<Long, Object>> jsonCultureValuesMap = new HashMap<>();
        Map<Long, Object> sideMenuMap = new HashMap<>();
        sideMenuMap.put(1L, null);
        jsonCultureValuesMap.put(Constants.CULTURE_VALUE_SIDE_MENU, sideMenuMap);
        Constants.JSON_CULTURE_VALUES_MAP = Map.of(1L, jsonCultureValuesMap);

        Map<String, Map<Long, String>> cultureValuesMap = new HashMap<>();
        Map<Long, String> cultureMap = new HashMap<>();
        cultureMap.put(1L, null);
        cultureValuesMap.put(Constants.DOSAGE_FORM, cultureMap);

        Map<Long, String> nutritionLifestyleMap = new HashMap<>();
        nutritionLifestyleMap.put(1L, null);
        cultureValuesMap.put(Constants.NUTRITION_LIFESTYLE, nutritionLifestyleMap);

        Map<Long, String> symptomsMap = new HashMap<>();
        symptomsMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_SYMPTOMS, symptomsMap);

        Map<Long, String> medicalComplianceMap = new HashMap<>();
        medicalComplianceMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_MEDICAL_COMPLIANCES, medicalComplianceMap);

        Map<Long, String> diagnosisMap = new HashMap<>();
        diagnosisMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_DIAGNOSIS, diagnosisMap);

        Map<Long, String> reasonsMap = new HashMap<>();
        reasonsMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_REASONS, reasonsMap);

        Map<Long, String> modelQuestionsMap = new HashMap<>();
        modelQuestionsMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_MODEL_QUESTIONS, modelQuestionsMap);

        Map<Long, String> comorbidityMap = new HashMap<>();
        comorbidityMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_COMORBIDITIES, comorbidityMap);

        Map<Long, String> compalintsMap = new HashMap<>();
        compalintsMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_COMPLAINTS, compalintsMap);

        Map<Long, String> currentMedicationMap = new HashMap<>();
        currentMedicationMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_CURRENT_MEDICATION, currentMedicationMap);

        Map<Long, String> complicationsMap = new HashMap<>();
        compalintsMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_COMPLICATIONS, complicationsMap);

        Map<Long, String> examinationMap = new HashMap<>();
        examinationMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_PHYSICAL_EXAMINATION, examinationMap);

        Map<Long, String> lifestyleLifestyleQuestionsMap = new HashMap<>();
        lifestyleLifestyleQuestionsMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_LIFESTYLE_QUESTIONS, lifestyleLifestyleQuestionsMap);

        Map<Long, String> lifestyleAnswersMap = new HashMap<>();
        lifestyleAnswersMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_LIFESTYLE_ANSWERS, lifestyleAnswersMap);

        Map<Long, Object> lifestyleAnswerMap = new HashMap<>();
        lifestyleAnswersMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_LIFESTYLE_ANSWERS, lifestyleAnswersMap);

        jsonCultureValuesMap.put(Constants.CULTURE_VALUE_LIFESTYLE_ANSWERS, lifestyleAnswerMap);

        Map<Long, String> frequencyMap = new HashMap<>();
        frequencyMap.put(1L, null);
        cultureValuesMap.put(Constants.CULTURE_VALUE_FREQUENCY, frequencyMap);

        Constants.CULTURE_VALUES_MAP = Map.of(1L, cultureValuesMap);

        // when
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());

        when(adminApiInterface.getPrograms(anyString(), anyLong(), any())).thenReturn(programs);
        when(sideMenuService.getSideMenus(any())).thenReturn(sideMenus);

        when(comorbidityService.getComorbidities()).thenReturn(comorbidityList);

        when(unitRepository.findByNameNotLike(Constants.OTHER)).thenReturn(units);
        when(dosageFormService.getDosageFormNotOther()).thenReturn(dosageForms);
        when(dosageFrequencyService.getDosageFrequency(any())).thenReturn(dosageFrequencies);
        when(nutritionLifestyleService.getNutritionLifestyleByIds(any())).thenReturn(nutritionLifestyleSet);
        when(symptomService.getSymptoms()).thenReturn(symptoms);
        when(medicalComplianceService.getMedicalCompliances()).thenReturn(medicalComplianceList);
        when(diagnosisService.getDiagnosis()).thenReturn(diagnoses);
        when(reasonService.getReasons()).thenReturn(reasons);
        when(riskAlgorithmService.getRiskAlogorithms(anyLong())).thenReturn(riskAlgorithm);

        when(complaintsService.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(complaints);
        when(currentMedicationService.getCurrentMedicationByIds(any())).thenReturn(currentMedications);
        when(complicationService.getComplications()).thenReturn(complications);
        when(physicalExaminationService.getPhysicalExamination()).thenReturn(physicalExaminations);
        when(frequencyService.getFrequencies()).thenReturn(frequencies);
        when(lifestyleService.getLifestyles()).thenReturn(lifestyles);
        when(frequencyTypeService.getFrequencyTypesByCultureId(1L)).thenReturn(frequencyTypes);
    }

    @Test
    @DisplayName("get static data with region customization with screening type")
    void getStaticData() {
        setup();
        setUpAccount();
        setUpAccountWorkFlow();
        setUpRegionCustomizationsWithScreeningType();
        setUpAccountCustomization();
        setUpCultureDependencies();
        setUpSiteDependencies();
        setUpModelQuestions();

        setUpCountryDependencies();
        setUpCountyDependencies();
        setUpSubCountyDependencies();

        // then
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        StaticDataDTO staticData = staticDataService.getStaticData(1L);
        assertNotNull(staticData);
        assertNotNull(staticData.getScreening().get("Input_form"));
        assertNull(staticData.getAssessment().get("Input_form"));
        assertNull(staticData.getEnrollment().get("Input_form"));
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("get static data with region customization with enrollment type")
    void getStaticDataWithRegionCustomizationWithEnrollmentType() {
        setup();
        setUpAccount();
        setUpAccountWorkFlow();
        setUpRegionCustomizationsWithEnrollmentType();
        setUpAccountCustomization();
        setUpCultureDependencies();
        setUpSiteDependencies();
        setUpModelQuestions();

        setUpCountryDependencies();
        setUpCountyDependencies();
        setUpSubCountyDependencies();

        // then
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        StaticDataDTO staticData = staticDataService.getStaticData(1L);
        assertNotNull(staticData);
        assertNull(staticData.getScreening().get("Input_form"));
        assertNull(staticData.getAssessment().get("Input_form"));
        assertNotNull(staticData.getEnrollment().get("Input_form"));
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("get static data with region customization with assessment type")
    void getStaticDataWithRegionCustomizationWithAssessmentType() {
        setup();
        setUpAccount();
        setUpAccountWorkFlow();
        setUpRegionCustomizationsWithAssessmentType();
        setUpAccountCustomization();
        setUpCultureDependencies();
        setUpSiteDependencies();
        setUpModelQuestions();

        setUpCountryDependencies();
        setUpCountyDependencies();
        setUpSubCountyDependencies();

        // then
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        StaticDataDTO staticData = staticDataService.getStaticData(1L);
        assertNotNull(staticData);
        assertNull(staticData.getScreening().get("Input_form"));
        assertNotNull(staticData.getAssessment().get("Input_form"));
        assertNull(staticData.getEnrollment().get("Input_form"));
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("get static data with region customization with other type")
    void getStaticDataWithRegionCustomizationWithOtherType() {
        setup();
        setUpAccount();
        setUpAccountWorkFlow();
        setUpRegionCustomizationsWithOtherType();
        setUpAccountCustomization();
        setUpCultureDependencies();
        setUpSiteDependencies();
        setUpModelQuestions();

        setUpCountryDependencies();
        setUpCountyDependencies();
        setUpSubCountyDependencies();

        // then
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        assertNotNull(staticDataService.getStaticData(1L));
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("get static data with culture id null")
    void getStaticDataWithCultureIdNull() {
        setup();
        setUpAccount();
        setUpCultureDependencies();
        setUpSiteDependencies();
        setUpModelQuestions();

        setUpCountryDependencies();
        setUpCountyDependencies();
        setUpSubCountyDependencies();

        // then
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        assertNotNull(staticDataService.getStaticData(null));
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("get static data with get default sites return null")
    void getDefaultSiteWithNull() {
        setup();
        setUpAccount();
        setUpCultureDependencies();
        setUpSiteDependenciesWithOtherSiteId();
        setUpModelQuestions();

        setUpCountryDependencies();
        setUpCountyDependencies();
        setUpSubCountyDependencies();

        // then
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        StaticDataDTO staticData = staticDataService.getStaticData(1L);
        assertNotNull(staticData);
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("get static data with empty model questions")
    void getStaticDataWithEmptyModelQuestions() {
        setup();
        setUpAccount();
        setUpCultureDependenciesWithEmptyCultureValuesMap();
        setUpSiteDependenciesWithOtherSiteId();
        setUpEmptyModelQuestions();

        setUpCountryDependencies();
        setUpCountyDependencies();
        setUpSubCountyDependencies();

        // then
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        assertNotNull(staticDataService.getStaticData(1L));
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("get static data with empty culture values map")
    void getStaticDataWithEmptyCultureValuesMap() {
        setup();
        setUpAccount();
        setUpCultureDependenciesWithEmptyCultureValuesMap();
        setUpSiteDependenciesWithOtherSiteId();
        setUpModelQuestions();

        setUpCountryDependencies();
        setUpCountyDependencies();
        setUpSubCountyDependencies();

        // then
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        assertNotNull(staticDataService.getStaticData(1L));
        TestDataProvider.cleanUp();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {1})
    void getMedicalReviewStaticData(Long cultureId) {
        //given
        MedicalReviewStaticDataDTO medicalReviewStaticDataDTO = TestDataProvider.getMedicalReviewStaticDataDTO();
        Map<Long, String> comorbitityMap = new HashMap<>();
        comorbitityMap.put(1L, Constants.CULTURE_VALUE_COMORBIDITIES);
        Map<Long, String> complaintMap = new HashMap<>();
        complaintMap.put(1L, Constants.CATEGORY);
        Map<Long, String> medicationMap = new HashMap<>();
        medicationMap.put(1L, Constants.MEDICATION_UNIQUE_KEY);
        Map<Long, String> complicationMap = new HashMap<>();
        complicationMap.put(1L, Constants.HBA1C_CHECK_FREQUENCY);
        Map<Long, String> physicalMap = new HashMap<>();
        physicalMap.put(1L, Constants.BP_CHECK_FREQUENCY);
        Map<Long, String> lifeStyleMap = new HashMap<>();
        lifeStyleMap.put(1L, Constants.NUTRITION_LIFESTYLE);
        Map<Long, String> frequencyMap = new HashMap<>();
        frequencyMap.put(1L, Constants.FREQUENCY_MEDICAL_REVIEW);

        Map<String,  Map<Long, String>> cultureMap = new HashMap<>();
        cultureMap.put(Constants.CULTURE_VALUE_COMORBIDITIES, comorbitityMap);
        cultureMap.put(Constants.CULTURE_VALUE_COMPLAINTS, complaintMap);
        cultureMap.put(Constants.CULTURE_VALUE_CURRENT_MEDICATION, medicationMap);
        cultureMap.put(Constants.CULTURE_VALUE_COMPLICATIONS, complicationMap);
        cultureMap.put(Constants.CULTURE_VALUE_PHYSICAL_EXAMINATION, physicalMap);
        cultureMap.put(Constants.CULTURE_VALUE_LIFESTYLE_QUESTIONS, lifeStyleMap);
        cultureMap.put(Constants.CULTURE_VALUE_FREQUENCY, frequencyMap);

        Constants.CULTURE_VALUES_MAP = Map.of(1L, cultureMap);

        Constants.JSON_CULTURE_VALUES_MAP = Map.of(1L, Map.of(Constants.CULTURE_VALUE_LIFESTYLE_ANSWERS, Map.of(1L, Constants.NUTRITION_LIFESTYLE)));

        Comorbidity comorbidity = TestDataProvider.getComorbidity();
        comorbidity.setCultureValue(Constants.CULTURE_VALUE_COMORBIDITIES);
        List<Comorbidity> comorbidities = List.of(comorbidity);
        Complaints complaints = TestDataProvider.getComplaints();
        complaints.setCultureValue(Constants.CULTURE_VALUE);
        List<Complaints> complaintsList = List.of(complaints);
        CurrentMedication currentMedication = TestDataProvider.getCurrentMedication();
        currentMedication.setCultureValue(Constants.MEDICATION_UNIQUE_KEY);
        List<CurrentMedication> currentMedications = List.of(currentMedication);
        Complication complication = TestDataProvider.getComplication();
        complication.setCultureValue(Constants.HBA1C_CHECK_FREQUENCY);
        List<Complication> complications = List.of(complication);
        PhysicalExamination physicalExamination = TestDataProvider.getPhysicalExamination();
        physicalExamination.setCultureValue(Constants.BP_CHECK_FREQUENCY);
        List<PhysicalExamination> physicalExaminations = List.of(physicalExamination);
        Lifestyle lifestyle = TestDataProvider.getLifestyle();
        lifestyle.setCultureValue(Constants.NUTRITION_LIFESTYLE);
        lifestyle.setCultureValueAnswers(Constants.NUTRITION_LIFESTYLE);
        List<Lifestyle> lifestyles = List.of(lifestyle);
        Frequency frequency = TestDataProvider.getFrequency();
        frequency.setType(Constants.DEFAULT);
        frequency.setDisplayOrder(Constants.ONE);
        frequency.setCultureValue(Constants.FREQUENCY_MEDICAL_REVIEW);
        List<Frequency> frequencies = List.of(frequency);

        medicalReviewStaticDataDTO.setComorbidity(comorbidities);
        medicalReviewStaticDataDTO.setComplaints(complaintsList);
        medicalReviewStaticDataDTO.setCurrentMedication(currentMedications);
        medicalReviewStaticDataDTO.setComplications(complications);
        medicalReviewStaticDataDTO.setPhysicalExamination(physicalExaminations);
        medicalReviewStaticDataDTO.setLifestyle(lifestyles);

        Map<String, String> formLables = new HashMap<>();
        formLables.put(Constants.LABLE_NAME, "Medical Review Frequency");
        formLables.put(Constants.FREQ_KEY, "medicalReviewFrequency");

        Map<String,String> bpMap = Map.of(Constants.LABLE_NAME, "Blood Pressure Check Frequency", Constants.FREQ_KEY, "bpCheckFrequency");
        Map<String,String> bgMap = Map.of(Constants.LABLE_NAME, "Blood Glucose Check Frequency", Constants.FREQ_KEY, "bgCheckFrequency");
        Map<String,String> hbA1Map = Map.of(Constants.LABLE_NAME, "Hba1c Check Frequency", Constants.FREQ_KEY, "hba1cCheckFrequency");
        Map<String,String> chpMap = Map.of(Constants.LABLE_NAME, Constants.CHO_CHECK_FREQUENCY, Constants.FREQ_KEY, "choCheckFrequency");

        List<Map<String, String>> forms = Arrays.asList(hbA1Map, formLables, bpMap, bgMap, chpMap);
        Constants.FREQUENCY_LIST = frequencies;
        List<String> options = List.of(Constants.FREQUENCY_MEDICAL_REVIEW);
        medicalReviewStaticDataDTO.setTreatmentPlanFormData(Map.of(Constants.FORMS, forms, Constants.OPTIONS, options));
        FrequencyType frequencyType = TestDataProvider.getFrequencyType("Medical Review", Constants.MEDICAL_REVIEW_FREQUENCY, Constants.ONE);
        FrequencyType secondFrequencyType = TestDataProvider.getFrequencyType(Constants.FREQUENCY_HBA1C_CHECK, Constants.HBA1C_CHECK_FREQUENCY, Constants.TWO);
        FrequencyType thirdFrequencyType = TestDataProvider.getFrequencyType(Constants.FREQUENCY_BG_CHECK, Constants.BG_CHECK_FREQUENCY, Constants.TWO);
        FrequencyType fourthFrequencyType = TestDataProvider.getFrequencyType(Constants.FREQUENCY_BP_CHECK, Constants.BP_CHECK_FREQUENCY, Constants.FOUR);
        FrequencyType frequencyTypeTestData = TestDataProvider.getFrequencyType(Constants.FREQUENCY_CHO_CHECK, Constants.CHO_CHECK_FREQUENCY, Constants.FOUR);

        List<FrequencyType> frequencyTypes = new ArrayList<>();
        frequencyTypes.add(frequencyType);
        frequencyTypes.add(secondFrequencyType);
        frequencyTypes.add(thirdFrequencyType);
        frequencyTypes.add(fourthFrequencyType);
        frequencyTypes.add(frequencyTypeTestData);
        Culture defaultCulture = new Culture();
        defaultCulture.setId(1L);

        //when
        when(cultureService.getCultureByName(Constants.DEFAULT_CULTURE_VALUE)).thenReturn(defaultCulture);
        when(comorbidityService.getComorbidities()).thenReturn(comorbidities);
        when(currentMedicationService.getCurrentMedicationByIds(Set.of(1L))).thenReturn(currentMedications);
        when(complicationService.getComplications()).thenReturn(complications);
        when(physicalExaminationService.getPhysicalExamination()).thenReturn(physicalExaminations);
        when(lifestyleService.getLifestyles()).thenReturn(lifestyles);
        when(frequencyService.getFrequencies()).thenReturn(frequencies);
        when(frequencyTypeService.getFrequencyTypesByCultureId(1L)).thenReturn(frequencyTypes);

        // empty culture value map set
        setUpCultureDependenciesWithEmptyCultureValuesMap();

        //then
        MedicalReviewStaticDataDTO actualMedicalReviewStaticDataDTO = staticDataService.getMedicalReviewStaticData(cultureId);
        assertNotNull(actualMedicalReviewStaticDataDTO);
        assertEquals(medicalReviewStaticDataDTO.getCurrentMedication(), actualMedicalReviewStaticDataDTO.getCurrentMedication());
        assertEquals(medicalReviewStaticDataDTO.getLifestyle(), actualMedicalReviewStaticDataDTO.getLifestyle());
        assertEquals(medicalReviewStaticDataDTO.getComorbidity(), actualMedicalReviewStaticDataDTO.getComorbidity());
    }

    @Test
    void getMetaFormData() {
        //given
        FormMetaUi formMetaUi = new FormMetaUi();
        formMetaUi.setFormName(Constants.FORM);
        formMetaUi.setId(1L);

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
        Assertions.assertNull(response);
    }

    @Test
    void testClearStaticData() {
        //given
        List<DosageForm> dosageForms = new ArrayList<>();
        dosageForms.add(TestDataProvider.getDosageForm());
        List<SideMenu> sideMenus = new ArrayList<>();
        sideMenus.add(TestDataProvider.getSideMenu());
        List<NutritionLifestyle> nutritionLifestyles = new ArrayList<>();
        nutritionLifestyles.add(TestDataProvider.getNutritionLifestyle());
        List<Symptom> symptoms = new ArrayList<>();
        symptoms.add(TestDataProvider.getSymptomData());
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
        List<RiskAlgorithm> riskAlgorithms = new ArrayList<>();
        riskAlgorithms.add(TestDataProvider.getMetaRiskAlgorithm());
        List<FormMetaUi> formMetaUISs = new ArrayList<>();
        formMetaUISs.add(TestDataProvider.getFormMetaUi());
        Map<Long, String> frequencyMap = new HashMap<>();
        frequencyMap.put(1L, Constants.FREQUENCY_MEDICAL_REVIEW);
        Map<String, Map<Long, String>> cultureMap = new HashMap<>();
        cultureMap.put(Constants.CULTURE_VALUE_FREQUENCY, frequencyMap);
        List<Message> messages = new ArrayList<>();
        messages.add(new Message());

        Constants.CULTURE_VALUES_MAP = new HashMap<>();
        Constants.CULTURE_VALUES_MAP.put(1L, cultureMap);
        Constants.JSON_CULTURE_VALUES_MAP = new HashMap<>();
        Constants.JSON_CULTURE_VALUES_MAP.put(1L, Map.of(Constants.CULTURE_VALUE_LIFESTYLE_ANSWERS, Map.of(1L, Constants.NUTRITION_LIFESTYLE)));
        Constants.COMPLAINTS = complaintsList;
        Constants.NUTRITION_LIFESTYLES = nutritionLifestyles;
        Constants.PHYSICALEXAMINATIONS = physicalExaminations;
        Constants.FREQUENCY_LIST = frequencies;
        Constants.LIFESTYLES = lifestyles;
        Constants.DOSAGE_FORMS = dosageForms;
        Constants.DIAGNOSIS = diagnosisList;
        Constants.DOSAGE_FREQUENCIES = dosageFrequencies;
        Constants.MEDICAL_COMPLIANCES = medicalCompliances;
        Constants.MODEL_QUESTIONS = modelQuestionsList;
        Constants.RISK_ALGORITHMS = riskAlgorithms;
        Constants.REASONS = reasons;
        Constants.SYMPTOMS = symptoms;
        Constants.SIDE_MENUS = sideMenus;
        Constants.COMORBIDITIES = comorbidities;
        Constants.COMPLICATIONS = complications;
        Constants.FORM_META_UIS = formMetaUISs;
        Constants.MESSAGES = messages;

        //then
        staticDataService.clearStaticData();
        Assertions.assertTrue(Constants.PHYSICALEXAMINATIONS.isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"1.0,1.0,true", "1.0,,false", "1.0,2.0,false"})
    void checkAppVersion(String version, String request, boolean expectedValue) {
        //given
        ReflectionTestUtils.setField(staticDataService, "appVersion", version);

        //then
        boolean response = staticDataService.checkAppVersion(request);
        assertEquals(expectedValue, response);
    }
}