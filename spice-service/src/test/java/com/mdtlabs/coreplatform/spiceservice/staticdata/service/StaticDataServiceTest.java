package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.*;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RegionCustomizationDTO;

import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.AdminServiceApiResponse;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaKormiUserSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.CountryCustomization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.common.model.DosageFrequency;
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
import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaFormDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObstetricExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PresentingComplaintsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticMetaDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NearestHealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO.DistrictDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SystemicExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Comorbidity;
import com.mdtlabs.coreplatform.spiceservice.common.model.Complaints;
import com.mdtlabs.coreplatform.spiceservice.common.model.Complication;
import com.mdtlabs.coreplatform.spiceservice.common.model.CurrentMedication;
import com.mdtlabs.coreplatform.spiceservice.common.model.Diagnosis;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;
import com.mdtlabs.coreplatform.spiceservice.common.model.DosageForm;
import com.mdtlabs.coreplatform.spiceservice.common.model.Examination;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMetaUi;
import com.mdtlabs.coreplatform.spiceservice.common.model.Frequency;
import com.mdtlabs.coreplatform.spiceservice.common.model.FrequencyType;
import com.mdtlabs.coreplatform.spiceservice.common.model.Lifestyle;
import com.mdtlabs.coreplatform.spiceservice.common.model.MedicalCompliance;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.common.model.Message;
import com.mdtlabs.coreplatform.spiceservice.common.model.Meta;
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
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl.StaticDataServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.featureflag.FeatureFlag;
import com.mdtlabs.coreplatform.spiceservice.featureflag.FeatureFlagService;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StaticDataServiceTest {

    @InjectMocks
    private StaticDataServiceImpl staticDataService;

    @Mock
    private FeatureFlagService featureFlagService;

    @Mock
    private FormMetaRepository formMetaRepository;

    @Mock
    private ClinicalWorkflowManifestRepository clinicalWorkflowManifestRepository;

    @Mock
    RiskBandService riskBandService;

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
    @Mock
    private MessageRepository messageRepository;



    private StaticMetaDataResponseDTO staticData;
    private Map<String, List<MetaDataDTO>> metaDatas;


    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(staticDataService, "retryAttempts", 7);
        ReflectionTestUtils.setField(staticDataService, "screeningRetryAttempts", 3);
        ReflectionTestUtils.setField(staticDataService, "overdueRetryAttempts", 4);
        ReflectionTestUtils.setField(staticDataService, "missedVisitRetryAttempts", 5);
        ReflectionTestUtils.setField(staticDataService, "lostToRetryAttempts", 6);
        TestDataProvider.init();
        staticData = new StaticMetaDataResponseDTO();
        metaDatas = new HashMap<>();
        metaDatas.put(Constants.META, List.of(new MetaDataDTO(Constants.MEDICAL_SUPPLIES), new MetaDataDTO(Constants.COUNSELLED_ON),
                new MetaDataDTO(Constants.PREGNANCY_HISTORY), new MetaDataDTO(Constants.COST), new MetaDataDTO(Constants.BLOOD_GROUP),
                new MetaDataDTO(Constants.PATIENT_STATUS), new MetaDataDTO(Constants.DELIVERY_AT), new MetaDataDTO(Constants.DELIVERY_BY),
                new MetaDataDTO(Constants.DELIVERY_STATUS), new MetaDataDTO(Constants.DELIVERY_TYPE), new MetaDataDTO(Constants.MOTHER_DELIVERY_STATUS),
                new MetaDataDTO(Constants.RISK_FACTORS), new MetaDataDTO(Constants.CONDITION_OF_MOTHER), new MetaDataDTO(Constants.NEONATE_OUTCOME),
                new MetaDataDTO(Constants.IMMUNISATION_STATUS), new MetaDataDTO(Constants.MUAC)));
    }

    @Test
    void testSetMedicalSupplies() {
        String meta = Constants.MEDICAL_SUPPLIES;
        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.MEDICAL_SUPPLIES, staticData.getMedicalSupplies().getFirst().getCategory());
    }

    @Test
    void testSetCounselledOn() {
        String meta = Constants.COUNSELLED_ON;

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.COUNSELLED_ON, staticData.getCounselledOn().getFirst().getCategory());
    }

    @Test
    void testSetRiskFactors() {
        String meta = Constants.RISK_FACTORS;
        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.RISK_FACTORS, staticData.getRiskFactors().getFirst().getCategory());
    }

    @Test
    void testSetCost() {
        String meta = Constants.COST;

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.COST, staticData.getCost().getFirst().getCategory());
    }

    @Test
    void testSetBloodGroups() {
        String meta = Constants.BLOOD_GROUP;
        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.BLOOD_GROUP, staticData.getBloodGroup().getFirst().getCategory());
    }

    @Test
    void testSetPregnancyHistories() {
        String meta = Constants.PREGNANCY_HISTORY;
        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.PREGNANCY_HISTORY, staticData.getPregnancyHistories().getFirst().getCategory());
    }

    @Test
    void testSetPatientStatus() {
        String meta = Constants.PATIENT_STATUS;

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.PATIENT_STATUS, staticData.getPatientStatus().getFirst().getCategory());
    }

    @Test
    void testSetDeliveryAt() {
        String meta = Constants.DELIVERY_AT;

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.DELIVERY_AT, staticData.getDeliveryAt().getFirst().getCategory());
    }

    @Test
    void testSetDeliveryBy() {
        String meta = Constants.DELIVERY_BY;

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.DELIVERY_BY, staticData.getDeliveryBy().getFirst().getCategory());
    }

    @Test
    void testSetDeliveryStatus() {
        String meta = Constants.DELIVERY_STATUS;

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.DELIVERY_STATUS, staticData.getDeliveryStatus().getFirst().getCategory());
    }

    @Test
    void testSetMotherDeliveryStatus() {
        String meta = Constants.MOTHER_DELIVERY_STATUS;

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.MOTHER_DELIVERY_STATUS, staticData.getMotherDeliveryStatus().getFirst().getCategory());
    }

    @Test
    void testSetConditionOfMother() {
        String meta = Constants.CONDITION_OF_MOTHER;

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.CONDITION_OF_MOTHER, staticData.getConditionOfMother().getFirst().getCategory());
    }

    @Test
    void testSetNeonate() {
        String meta = Constants.NEONATE_OUTCOME;

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.NEONATE_OUTCOME, staticData.getNeonateOutcome().getFirst().getCategory());
    }

    @Test
    void testSetImmunisationStatus() {
        String meta = Constants.IMMUNISATION_STATUS;
        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.IMMUNISATION_STATUS, staticData.getImmunisationStatus().getFirst().getCategory());
    }

    @Test
    void testSetMuac() {
        String meta = Constants.MUAC;
        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.MUAC, staticData.getMuac().getFirst().getCategory());
    }

    @Test
    void testSetDeliveryType() {
        String meta = Constants.DELIVERY_TYPE;
        MetaDataDTO metaDataDTO = new MetaDataDTO();
        metaDataDTO.setCategory("Delivery Type 1");

        metaDatas.put(Constants.DELIVERY_TYPE, Arrays.asList(metaDataDTO));

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        assertEquals(Constants.DELIVERY_TYPE, staticData.getDeliveryType().getFirst().getCategory());
    }

    @Test
    void testSetUnknownMeta() {
        String meta = "UNKNOWN_META";

        staticDataService.setOtherMetas(staticData, meta, metaDatas);

        // Assert that no changes were made to staticData for an unknown meta key
        assertEquals(null, staticData.getMedicalSupplies());
        assertEquals(null, staticData.getCounselledOn());
    }

    @AfterEach
    void wrapUp() {
        TestDataProvider.cleanUp();
    }


    @Test
    void getUserStaticData() {
        TestDataProvider.getStaticMock();
        StaticUserDataResponseDTO mockResponse = TestDataProvider.getStaticUserDataResponseDTO();
        HealthFacilityDTO healthFacilityDTO = TestDataProvider.getHealthFacilityDTO();
        healthFacilityDTO.setLinkedVillages(List.of(TestDataProvider.getVillage()));
        healthFacilityDTO.setCustomizedWorkflows(TestDataProvider.getCustomizedWorkflows());
        healthFacilityDTO.setClinicalWorkflows(List.of(TestDataProvider.getClinicalWorkflow()));
        healthFacilityDTO.setTenantId(TestConstants.ONE);
        List<HealthFacilityDTO> healthFacilityDTOs = List.of(healthFacilityDTO);
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        userResponseDTO.setVillages(List.of(TestDataProvider.getVillage()));
        ResponseEntity<UserResponseDTO> userResponse = new ResponseEntity<UserResponseDTO>(userResponseDTO, HttpStatus.OK);
        Menu menu = TestDataProvider.getMenu();
        Culture culture = new Culture();
        culture.setAppTypes(List.of(""));
        List<Culture> cultures = List.of(culture);
        List<Program> programs = List.of(new Program());
        mockResponse.setCultures(cultures);
        mockResponse.setDefaultHealthFacility(healthFacilityDTO);
        RegionCustomizationDTO regionCustomizationDTO = new RegionCustomizationDTO();
        regionCustomizationDTO.setCategory(Constants.CONSENT_FORM);
        regionCustomizationDTO.setType("");
        regionCustomizationDTO.setFormInput("");
        Country staticCountry = TestDataProvider.getCountry();
        Division staticDivision = new Division();
        DistrictDTO staticDistrict = new DistrictDTO();


        Menu menu1 = new Menu();
        menu1.setMenus(new ArrayList<>(Arrays.asList(new HashMap<>(), new HashMap<>())));
        when(menuRepository.findByRoleNameInAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(List.of(menu1));

        when(adminServiceApiInterface.getHealthFacilitiesByTenants(
                CommonUtil.getAuthToken(), "mob",
                UserContextHolder.getUserDto().getOrganizationIds().stream().toList())).thenReturn(healthFacilityDTOs);
        when(adminServiceApiInterface.getHealthFacilitiesByTenants(
                CommonUtil.getAuthToken(), "mob",
                List.of(UserSelectedTenantContextHolder.get()))).thenReturn(healthFacilityDTOs);
        when(adminServiceApiInterface.getVillageByIds(any(), any(), anyList()))
                .thenReturn(List.of(TestDataProvider.getVillage()));
        when(adminServiceApiInterface.getDistrictsByIds(any(), any(), any(), anyList()))
                .thenReturn(new ArrayList<>());
        when(adminServiceApiInterface.getChiefdomsByIds(any(), any(), any(), anyList()))
                .thenReturn(new ArrayList<>());
        when(adminServiceApiInterface.getVillagesByCountryId(any(), any(), any()))
                .thenReturn(List.of(TestDataProvider.getVillage()));
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(
                CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), List.of(TestConstants.ONE)))
                .thenReturn(healthFacilityDTOs);
        when(cultureRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(cultures);
        when(userServiceApiInterface.getUserVillages(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), UserContextHolder.getUserDto().getId())).thenReturn(userResponse);
        when(adminServiceApiInterface.getPrograms(CommonUtil.getAuthToken(), CommonUtil.getClient(), healthFacilityDTOs.stream().map(HealthFacilityDTO::getId).toList())).thenReturn(programs);
        when(adminServiceApiInterface.getRegionCustomizationsByCategory(CommonUtil.getAuthToken(),
                UserContextHolder.getUserDto().getClient(), Constants.CONSENT_FORM)).thenReturn(new ArrayList<>(Arrays.asList(regionCustomizationDTO)));
        when(adminServiceApiInterface.getHealthFacilitiesByCountry(
                CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), TestConstants.ONE))
                .thenReturn(healthFacilityDTOs);
        when(adminServiceApiInterface.getCountryById(
                CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), TestConstants.ONE))
                .thenReturn(staticCountry);
        when(adminServiceApiInterface.getDivisionByCountryId(
                CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), TestConstants.ONE))
                .thenReturn(List.of(staticDivision));
        when(adminServiceApiInterface.getDistrictsByCountryId(
                CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), TestConstants.ONE))
                .thenReturn(List.of(staticDistrict));
        when(adminServiceApiInterface.getSubVillagesByVillageIds(any(), any(), anyList()))
                .thenReturn(Collections.emptyMap());
        when(userServiceApiInterface.getPeerSupervisorsByUserId(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(),
                UserContextHolder.getUserDto().getId())).thenReturn(new UserResponseDTO());

        when(menuRepository.findByRoleNameAndIsActiveTrueAndIsDeletedFalse(UserContextHolder.getUserDto().getRoles().get(0).getName())).thenReturn(menu);
        when(featureFlagService.getEnabledFeatures(any())).thenReturn(List.of(FeatureFlag.FOLLOW_UP_LIST_V2.name()));
        StaticUserDataResponseDTO actualResponse = staticDataService.getUserStaticData();
        Assertions.assertEquals(List.of(FeatureFlag.FOLLOW_UP_LIST_V2.name()), actualResponse.getFeatures());
        Assertions.assertNotNull(actualResponse);
        Assertions.assertEquals(Map.of(Constants.SCREENED, 3, Constants.OVERDUE, 4,
                        Constants.MISSED_VISIT, 5, Constants.LTF, 6),
                actualResponse.getRemainingAttemptsCountByType());
    }

    /**
     * getUserStaticData()'s admin-service/user-service calls run on
     * CompletableFuture.supplyAsync's fixed/common pool, not the calling thread, so
     * InternalAssertionContextHolder - set here on the test/"request" thread - must be captured and
     * re-set on each worker thread for FeignConfig's internalAssertionHeaderInterceptor to see it and
     * skip the legacy full-auth round trip to auth-service.
     */
    @Test
    void getUserStaticData_forwardsInternalAssertionOntoAsyncAdminAndUserServiceCalls() {
        String internalAssertion = "test-internal-assertion";
        InternalAssertionContextHolder.set(internalAssertion);
        try {
            TestDataProvider.getStaticMock();
            StaticUserDataResponseDTO mockResponse = TestDataProvider.getStaticUserDataResponseDTO();
            HealthFacilityDTO healthFacilityDTO = TestDataProvider.getHealthFacilityDTO();
            healthFacilityDTO.setLinkedVillages(List.of(TestDataProvider.getVillage()));
            healthFacilityDTO.setCustomizedWorkflows(TestDataProvider.getCustomizedWorkflows());
            healthFacilityDTO.setClinicalWorkflows(List.of(TestDataProvider.getClinicalWorkflow()));
            healthFacilityDTO.setTenantId(TestConstants.ONE);
            List<HealthFacilityDTO> healthFacilityDTOs = List.of(healthFacilityDTO);
            UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
            userResponseDTO.setVillages(List.of(TestDataProvider.getVillage()));
            ResponseEntity<UserResponseDTO> userResponse = new ResponseEntity<>(userResponseDTO, HttpStatus.OK);
            Culture culture = new Culture();
            culture.setAppTypes(List.of(""));
            List<Culture> cultures = List.of(culture);
            List<Program> programs = List.of(new Program());
            mockResponse.setCultures(cultures);
            mockResponse.setDefaultHealthFacility(healthFacilityDTO);
            Menu menu1 = new Menu();
            menu1.setMenus(new ArrayList<>(Arrays.asList(new HashMap<>(), new HashMap<>())));
            when(menuRepository.findByRoleNameInAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(List.of(menu1));

            java.util.concurrent.atomic.AtomicReference<String> assertionOnTenantHfCallThread = new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.atomic.AtomicReference<String> assertionOnUserVillagesCallThread = new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.atomic.AtomicReference<String> assertionOnProgramsCallThread = new java.util.concurrent.atomic.AtomicReference<>();

            when(adminServiceApiInterface.getHealthFacilitiesByTenants(any(), any(), anyList())).thenAnswer(invocation -> {
                assertionOnTenantHfCallThread.set(InternalAssertionContextHolder.get());
                return healthFacilityDTOs;
            });
            when(userServiceApiInterface.getUserVillages(any(), any(), any())).thenAnswer(invocation -> {
                assertionOnUserVillagesCallThread.set(InternalAssertionContextHolder.get());
                return userResponse;
            });
            when(adminServiceApiInterface.getVillageByIds(any(), any(), anyList()))
                    .thenReturn(List.of(TestDataProvider.getVillage()));
            when(adminServiceApiInterface.getDistrictsByIds(any(), any(), any(), anyList()))
                    .thenReturn(new ArrayList<>());
            when(adminServiceApiInterface.getChiefdomsByIds(any(), any(), any(), anyList()))
                    .thenReturn(new ArrayList<>());
            when(adminServiceApiInterface.getVillagesByCountryId(any(), any(), any()))
                    .thenReturn(List.of(TestDataProvider.getVillage()));
            when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(any(), any(), anyList()))
                    .thenReturn(healthFacilityDTOs);
            when(cultureRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(cultures);
            when(adminServiceApiInterface.getPrograms(any(), any(), anyList())).thenAnswer(invocation -> {
                assertionOnProgramsCallThread.set(InternalAssertionContextHolder.get());
                return programs;
            });
            when(adminServiceApiInterface.getRegionCustomizationsByCategory(any(), any(), any()))
                    .thenReturn(new ArrayList<>());
            when(adminServiceApiInterface.getHealthFacilitiesByCountry(any(), any(), any()))
                    .thenReturn(healthFacilityDTOs);
            Country staticCountry = TestDataProvider.getCountry();
            Division staticDivision = new Division();
            DistrictDTO staticDistrict = new DistrictDTO();
            when(adminServiceApiInterface.getCountryById(any(), any(), anyLong()))
                    .thenReturn(staticCountry);
            when(adminServiceApiInterface.getDivisionByCountryId(any(), any(), anyLong()))
                    .thenReturn(List.of(staticDivision));
            when(adminServiceApiInterface.getDistrictsByCountryId(any(), any(), any()))
                    .thenReturn(List.of(staticDistrict));
            when(adminServiceApiInterface.getSubVillagesByVillageIds(any(), any(), anyList()))
                    .thenReturn(Collections.emptyMap());
            when(userServiceApiInterface.getPeerSupervisorsByUserId(any(), any(), any()))
                    .thenReturn(new UserResponseDTO());
            Menu menu = TestDataProvider.getMenu();
            when(menuRepository.findByRoleNameAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(menu);

            StaticUserDataResponseDTO actualResponse = staticDataService.getUserStaticData();

            Assertions.assertNotNull(actualResponse);
            assertEquals(internalAssertion, assertionOnTenantHfCallThread.get());
            assertEquals(internalAssertion, assertionOnUserVillagesCallThread.get());
            assertEquals(internalAssertion, assertionOnProgramsCallThread.get());
        } finally {
            InternalAssertionContextHolder.clear();
        }
    }

    private StaticUserDataResponseDTO invokeGetUserStaticDataWithHealthFacilityWorkflows(
            List<ClinicalWorkflow> clinicalWorkflows) {
        HealthFacilityDTO healthFacilityDTO = TestDataProvider.getHealthFacilityDTO();
        healthFacilityDTO.setLinkedVillages(List.of(TestDataProvider.getVillage()));
        healthFacilityDTO.setCustomizedWorkflows(TestDataProvider.getCustomizedWorkflows());
        healthFacilityDTO.setClinicalWorkflows(clinicalWorkflows);
        healthFacilityDTO.setTenantId(TestConstants.ONE);
        List<HealthFacilityDTO> healthFacilityDTOs = List.of(healthFacilityDTO);
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        userResponseDTO.setVillages(List.of(TestDataProvider.getVillage()));

        stubGetUserStaticDataSharedMocks(healthFacilityDTOs, userResponseDTO);
        when(adminServiceApiInterface.getVillageByIds(any(), any(), anyList()))
                .thenReturn(List.of(TestDataProvider.getVillage()));
        when(adminServiceApiInterface.getDistrictsByIds(any(), any(), any(), anyList()))
                .thenReturn(new ArrayList<>());
        when(adminServiceApiInterface.getChiefdomsByIds(any(), any(), any(), anyList()))
                .thenReturn(new ArrayList<>());
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(any(), any(), anyList()))
                .thenReturn(healthFacilityDTOs);

        return staticDataService.getUserStaticData();
    }

    @Test
    void getUserStaticData_otherServicesFilteredFromHealthFacilities_forNonShasthyaKormi() {
        TestDataProvider.getStaticMock();
        ClinicalWorkflow otherServices = new ClinicalWorkflow();
        otherServices.setId(104L);
        otherServices.setWorkflowName(Constants.OTHER_SERVICES_WORKFLOW_NAME);
        ClinicalWorkflow anc = new ClinicalWorkflow();
        anc.setId(4L);
        anc.setWorkflowName("anc");

        StaticUserDataResponseDTO response = invokeGetUserStaticDataWithHealthFacilityWorkflows(
                new ArrayList<>(List.of(otherServices, anc)));

        Assertions.assertNotNull(response.getDefaultHealthFacility());
        Assertions.assertEquals(1, response.getDefaultHealthFacility().getClinicalWorkflows().size());
        Assertions.assertEquals("anc",
                response.getDefaultHealthFacility().getClinicalWorkflows().get(0).getWorkflowName());
        response.getUserHealthFacilities().forEach(healthFacility ->
                Assertions.assertTrue(healthFacility.getClinicalWorkflows().stream()
                        .noneMatch(workflow -> Constants.OTHER_SERVICES_WORKFLOW_NAME.equals(workflow.getWorkflowName()))));
        Assertions.assertFalse(response.getWorkflowIds().contains(104L));
        Assertions.assertTrue(response.getWorkflowIds().contains(4L));
    }

    @Test
    void getUserStaticData_otherServicesKeptInHealthFacilities_forShasthyaKormi() {
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SHASTIYA_KORMI);
        ClinicalWorkflow otherServices = new ClinicalWorkflow();
        otherServices.setId(104L);
        otherServices.setWorkflowName(Constants.OTHER_SERVICES_WORKFLOW_NAME);
        ClinicalWorkflow anc = new ClinicalWorkflow();
        anc.setId(4L);
        anc.setWorkflowName("anc");

        StaticUserDataResponseDTO response = invokeGetUserStaticDataWithHealthFacilityWorkflows(
                new ArrayList<>(List.of(otherServices, anc)));

        Assertions.assertNotNull(response.getDefaultHealthFacility());
        Assertions.assertEquals(2, response.getDefaultHealthFacility().getClinicalWorkflows().size());
        Assertions.assertTrue(response.getWorkflowIds().contains(104L));
        Assertions.assertTrue(response.getWorkflowIds().contains(4L));
    }

    private void stubGetUserStaticDataSharedMocks(List<HealthFacilityDTO> tenantHealthFacilities,
                                                  UserResponseDTO userResponseDTO) {
        Culture culture = new Culture();
        culture.setAppTypes(List.of(""));
        List<Culture> cultures = List.of(culture);
        List<Program> programs = List.of(new Program());
        RegionCustomizationDTO regionCustomizationDTO = new RegionCustomizationDTO();
        regionCustomizationDTO.setCategory(Constants.CONSENT_FORM);
        regionCustomizationDTO.setType("");
        regionCustomizationDTO.setFormInput("");
        Country staticCountry = TestDataProvider.getCountry();
        Division staticDivision = new Division();
        DistrictDTO staticDistrict = new DistrictDTO();
        Menu menu1 = new Menu();
        menu1.setMenus(new ArrayList<>(Arrays.asList(new HashMap<>(), new HashMap<>())));
        Menu menu = TestDataProvider.getMenu();
        ResponseEntity<UserResponseDTO> userResponse =
                new ResponseEntity<>(userResponseDTO, HttpStatus.OK);

        when(menuRepository.findByRoleNameInAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(List.of(menu1));
        when(adminServiceApiInterface.getHealthFacilitiesByTenants(
                CommonUtil.getAuthToken(), "mob",
                UserContextHolder.getUserDto().getOrganizationIds().stream().toList()))
                .thenReturn(tenantHealthFacilities);
        when(adminServiceApiInterface.getHealthFacilitiesByTenants(
                CommonUtil.getAuthToken(), "mob",
                List.of(UserSelectedTenantContextHolder.get()))).thenReturn(tenantHealthFacilities);
        when(cultureRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(cultures);
        when(userServiceApiInterface.getUserVillages(
                CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(),
                UserContextHolder.getUserDto().getId())).thenReturn(userResponse);
        when(adminServiceApiInterface.getPrograms(any(), any(), any())).thenReturn(programs);
        when(adminServiceApiInterface.getRegionCustomizationsByCategory(
                CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), Constants.CONSENT_FORM))
                .thenReturn(new ArrayList<>(List.of(regionCustomizationDTO)));
        when(adminServiceApiInterface.getHealthFacilitiesByCountry(
                CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), TestConstants.ONE))
                .thenReturn(tenantHealthFacilities);
        when(adminServiceApiInterface.getCountryById(
                CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), TestConstants.ONE))
                .thenReturn(staticCountry);
        when(adminServiceApiInterface.getDivisionByCountryId(
                CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), TestConstants.ONE))
                .thenReturn(List.of(staticDivision));
        when(adminServiceApiInterface.getDistrictsByCountryId(
                CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), TestConstants.ONE))
                .thenReturn(List.of(staticDistrict));
        when(adminServiceApiInterface.getSubVillagesByVillageIds(any(), any(), anyList()))
                .thenReturn(Collections.emptyMap());
        when(userServiceApiInterface.getPeerSupervisorsByUserId(any(), any(), any()))
                .thenReturn(new UserResponseDTO());
        when(menuRepository.findByRoleNameAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(menu);
        when(metaRepository.findByCategoryAndIsDeletedFalseAndIsActiveTrue(any())).thenReturn(new ArrayList<>());
    }

    // ---- UHIS-3524: Nurse static data covers every upazila of the district ----

    private static HealthFacilityDTO.ChiefdomDTO nurseChiefdom(Long id, String name, Long districtId) {
        HealthFacilityDTO.ChiefdomDTO chiefdom = new HealthFacilityDTO.ChiefdomDTO();
        chiefdom.setId(id);
        chiefdom.setName(name);
        chiefdom.setCode("C" + id);
        chiefdom.setCountryId(TestConstants.ONE);
        chiefdom.setDistrictId(districtId);
        chiefdom.setIsDistrictChiefdom(Boolean.FALSE);
        return chiefdom;
    }

    private StaticUserDataResponseDTO invokeNurseGeoData(HealthFacilityDTO.ChiefdomDTO ownChiefdom) {
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE);
        HealthFacilityDTO defaultHealthFacility = new HealthFacilityDTO();
        defaultHealthFacility.setChiefdom(ownChiefdom);
        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();
        response.setDefaultHealthFacility(defaultHealthFacility);
        ReflectionTestUtils.invokeMethod(staticDataService, "populateFacilityChiefdomGeoDataForNurse",
                response, UserContextHolder.getUserDto());
        return response;
    }

    @Test
    void nurseGeoData_returnsAllDistrictUpazilasWithOwnFirstAndDefault() {
        HealthFacilityDTO.ChiefdomDTO own = nurseChiefdom(1L, "Mymensingh Sadar", 10L);
        when(adminServiceApiInterface.getChiefdomsByDistrictIds(any(), any(), eq(TestConstants.ONE), eq(List.of(10L))))
                .thenReturn(List.of(nurseChiefdom(3L, "trishal", 10L), nurseChiefdom(1L, "Mymensingh Sadar", 10L),
                        nurseChiefdom(2L, "Bhaluka", 10L)));
        List<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> unions =
                List.of(new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO());
        List<SubVillageDTO> villages = List.of(new SubVillageDTO());
        when(adminServiceApiInterface.getVillageByDistrict(any(), any(), eq(Map.of(Constants.DISTRICT_ID, 10L))))
                .thenReturn(unions);
        when(adminServiceApiInterface.getSubVillageByDistrict(any(), any(), eq(Map.of(Constants.DISTRICT_ID, 10L))))
                .thenReturn(villages);

        StaticUserDataResponseDTO response = invokeNurseGeoData(own);

        Assertions.assertEquals(List.of(1L, 2L, 3L),
                response.getChiefdoms().stream().map(HealthFacilityDTO.ChiefdomDTO::getId).toList());
        Assertions.assertEquals(List.of(true, false, false),
                response.getChiefdoms().stream().map(HealthFacilityDTO.ChiefdomDTO::getIsDefault).toList());
        Assertions.assertEquals("C1", response.getChiefdoms().getFirst().getCode());
        Assertions.assertEquals(10L, response.getChiefdoms().getFirst().getDistrictId());
        Assertions.assertSame(unions, response.getVillages());
        Assertions.assertSame(villages, response.getSubVillages());
        Assertions.assertNull(response.getDefaultHealthFacility().getChiefdom().getIsDefault(),
                "defaultHealthFacility.chiefdom must not carry the isDefault flag");
        verify(adminServiceApiInterface, never()).getVillageByDistrict(any(), any(), eq(Map.of(Constants.CHIEFDOM_ID, 1L)));
    }

    @Test
    void nurseGeoData_withoutDistrict_fallsBackToOwnUpazila() {
        HealthFacilityDTO.ChiefdomDTO own = nurseChiefdom(1L, "Mymensingh Sadar", null);
        when(adminServiceApiInterface.getVillageByDistrict(any(), any(), eq(Map.of(Constants.CHIEFDOM_ID, 1L))))
                .thenReturn(List.of());
        when(adminServiceApiInterface.getSubVillageByDistrict(any(), any(), eq(Map.of(Constants.CHIEFDOM_ID, 1L))))
                .thenReturn(List.of());

        StaticUserDataResponseDTO response = invokeNurseGeoData(own);

        Assertions.assertEquals(1, response.getChiefdoms().size());
        Assertions.assertEquals(1L, response.getChiefdoms().getFirst().getId());
        Assertions.assertTrue(response.getChiefdoms().getFirst().getIsDefault());
        verify(adminServiceApiInterface, never()).getChiefdomsByDistrictIds(any(), any(), any(), any());
        verify(adminServiceApiInterface).getVillageByDistrict(any(), any(), eq(Map.of(Constants.CHIEFDOM_ID, 1L)));
    }

    @Test
    void nurseGeoData_whenDistrictLookupReturnsNothing_fallsBackToOwnUpazila() {
        HealthFacilityDTO.ChiefdomDTO own = nurseChiefdom(1L, "Mymensingh Sadar", 10L);
        when(adminServiceApiInterface.getChiefdomsByDistrictIds(any(), any(), any(), any())).thenReturn(null);

        StaticUserDataResponseDTO response = invokeNurseGeoData(own);

        Assertions.assertEquals(1, response.getChiefdoms().size());
        Assertions.assertTrue(response.getChiefdoms().getFirst().getIsDefault());
        verify(adminServiceApiInterface).getSubVillageByDistrict(any(), any(), eq(Map.of(Constants.CHIEFDOM_ID, 1L)));
    }

    @Test
    void nurseGeoData_nonNurseIsUntouched() {
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);
        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();

        ReflectionTestUtils.invokeMethod(staticDataService, "populateFacilityChiefdomGeoDataForNurse",
                response, UserContextHolder.getUserDto());

        Assertions.assertNull(response.getChiefdoms());
        verify(adminServiceApiInterface, never()).getChiefdomsByDistrictIds(any(), any(), any(), any());
    }

    private static HealthFacilityDTO nurseFacility(Long id, Long chiefdomId) {
        HealthFacilityDTO healthFacility = TestDataProvider.getHealthFacilityDTO();
        healthFacility.setId(id);
        healthFacility.setTenantId(id);
        healthFacility.setChiefdom(nurseChiefdom(chiefdomId, "Upazila " + chiefdomId, 10L));
        healthFacility.setLinkedVillages(List.of(TestDataProvider.getVillage()));
        return healthFacility;
    }

    @Test
    void getUserStaticData_nurse_nearestHealthFacilitiesCoverWholeDistrict() {
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE);
        HealthFacilityDTO ownFacility = nurseFacility(TestConstants.ONE, 1L);
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        userResponseDTO.setVillages(List.of(TestDataProvider.getVillage()));
        stubGetUserStaticDataSharedMocks(List.of(ownFacility), userResponseDTO);
        when(adminServiceApiInterface.getVillageByIds(any(), any(), anyList()))
                .thenReturn(List.of(TestDataProvider.getVillage()));
        when(adminServiceApiInterface.getDistrictsByIds(any(), any(), any(), anyList())).thenReturn(new ArrayList<>());
        when(adminServiceApiInterface.getChiefdomsByIds(any(), any(), any(), anyList()))
                .thenReturn(new ArrayList<>(List.of(nurseChiefdom(1L, "Upazila 1", 10L))));
        when(adminServiceApiInterface.getChiefdomsByDistrictIds(any(), any(), any(), eq(List.of(10L))))
                .thenReturn(List.of(nurseChiefdom(1L, "Upazila 1", 10L), nurseChiefdom(2L, "Upazila 2", 10L),
                        nurseChiefdom(3L, "Upazila 3", 10L)));
        when(adminServiceApiInterface.getVillageByDistrict(any(), any(), any())).thenReturn(List.of());
        when(adminServiceApiInterface.getSubVillageByDistrict(any(), any(), any())).thenReturn(List.of());
        // Own-upazila-only lookup (the old behaviour) returns just the own facility.
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(any(), any(), anyList()))
                .thenReturn(List.of(ownFacility));
        List<HealthFacilityDTO> districtFacilities = List.of(ownFacility, nurseFacility(2L, 2L), nurseFacility(3L, 3L));
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(any(), any(), eq(List.of(1L, 2L, 3L))))
                .thenReturn(districtFacilities);

        StaticUserDataResponseDTO response = staticDataService.getUserStaticData();

        Assertions.assertEquals(List.of(1L, 2L, 3L),
                response.getChiefdoms().stream().map(HealthFacilityDTO.ChiefdomDTO::getId).toList());
        Assertions.assertEquals(List.of(1L, 2L, 3L),
                response.getNearestHealthFacilities().stream().map(NearestHealthFacilityDTO::getChiefdomId).toList());
    }

    @Test
    void chiefdomIsDefaultIsOmittedFromJsonWhenUnset() throws Exception {
        tools.jackson.databind.ObjectMapper objectMapper = new tools.jackson.databind.ObjectMapper();
        HealthFacilityDTO.ChiefdomDTO chiefdom = nurseChiefdom(1L, "x", 10L);

        Assertions.assertFalse(objectMapper.writeValueAsString(chiefdom).contains("isDefault"));
        chiefdom.setIsDefault(Boolean.TRUE);
        Assertions.assertTrue(objectMapper.writeValueAsString(chiefdom).contains("\"isDefault\":true"));
    }

    @Test
    void getUserStaticData_heUser_usesChiefdomScopedVillages_notCountryWide() {
        com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder.set("NON_COMMUNITY");
        try {
            TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);

            com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO chiefdom =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO();
            chiefdom.setId(7L);
            chiefdom.setName("Assigned Chiefdom");
            UserResponseDTO userResponseDTO = new UserResponseDTO();
            userResponseDTO.setVillages(null);
            userResponseDTO.setChiefdoms(List.of(chiefdom));

            com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO scopedVillage =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
            scopedVillage.setId(42L);
            scopedVillage.setChiefdomId(7L);
            scopedVillage.setDistrictId(3L);
            scopedVillage.setCountryId(TestConstants.ONE);

            stubGetUserStaticDataSharedMocks(Collections.emptyList(), userResponseDTO);
            when(adminServiceApiInterface.getVillagesByChiefdomIds(
                    any(), any(), eq(TestConstants.ONE), eq(List.of(7L))))
                    .thenReturn(List.of(scopedVillage));
            when(adminServiceApiInterface.getVillageByIds(any(), any(), eq(List.of(42L))))
                    .thenReturn(List.of(scopedVillage));
            when(adminServiceApiInterface.getDistrictsByIds(any(), any(), any(), anyList()))
                    .thenReturn(new ArrayList<>());
            when(adminServiceApiInterface.getChiefdomsByIds(any(), any(), any(), anyList()))
                    .thenReturn(new ArrayList<>());

            StaticUserDataResponseDTO response = staticDataService.getUserStaticData();

            Assertions.assertNotNull(response);
            Assertions.assertNotNull(response.getVillages());
            Assertions.assertEquals(1, response.getVillages().size());
            Assertions.assertEquals(42L, response.getVillages().get(0).getId());
            Assertions.assertNotNull(response.getNearestHealthFacilities());
            Assertions.assertTrue(response.getNearestHealthFacilities().isEmpty());
            verify(adminServiceApiInterface).getVillagesByChiefdomIds(
                    any(), any(), eq(TestConstants.ONE), eq(List.of(7L)));
            verify(adminServiceApiInterface, never()).getVillagesByCountryId(any(), any(), any());
        } finally {
            com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder.clear();
        }
    }

    @Test
    void getUserStaticData_heUserWithoutDefaultHealthFacility_doesNotThrow() {
        com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder.set("NON_COMMUNITY");
        try {
            TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);
            com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO chiefdom =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO();
            chiefdom.setId(7L);
            UserResponseDTO userResponseDTO = new UserResponseDTO();
            userResponseDTO.setVillages(null);
            userResponseDTO.setChiefdoms(List.of(chiefdom));

            stubGetUserStaticDataSharedMocks(Collections.emptyList(), userResponseDTO);
            when(adminServiceApiInterface.getVillagesByChiefdomIds(
                    any(), any(), eq(TestConstants.ONE), eq(List.of(7L))))
                    .thenReturn(List.of());

            StaticUserDataResponseDTO response = staticDataService.getUserStaticData();

            Assertions.assertNotNull(response);
            Assertions.assertTrue(response.getVillages() == null || response.getVillages().isEmpty());
            verify(adminServiceApiInterface, never()).getVillagesByCountryId(any(), any(), any());
        } finally {
            com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder.clear();
        }
    }

    @Test
    void getUserStaticData_chcpUser_usesHealthFacilityLinkedVillages_notCountryWide() {
        com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder.set("NON_COMMUNITY");
        try {
            TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);

            com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO linkedVillage =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
            linkedVillage.setId(55L);
            linkedVillage.setChiefdomId(TestConstants.ONE);
            linkedVillage.setDistrictId(TestConstants.ONE);
            linkedVillage.setCountryId(TestConstants.ONE);
            HealthFacilityDTO healthFacilityDTO = TestDataProvider.getHealthFacilityDTO();
            healthFacilityDTO.setTenantId(TestConstants.ONE);
            healthFacilityDTO.setLinkedVillages(List.of(linkedVillage));
            List<HealthFacilityDTO> healthFacilityDTOs = List.of(healthFacilityDTO);

            UserResponseDTO userResponseDTO = new UserResponseDTO();
            userResponseDTO.setVillages(null);
            userResponseDTO.setChiefdoms(null);

            stubGetUserStaticDataSharedMocks(healthFacilityDTOs, userResponseDTO);
            when(adminServiceApiInterface.getVillageByIds(any(), any(), eq(List.of(55L))))
                    .thenReturn(List.of(linkedVillage));
            when(adminServiceApiInterface.getDistrictsByIds(any(), any(), any(), anyList()))
                    .thenReturn(new ArrayList<>());
            when(adminServiceApiInterface.getChiefdomsByIds(any(), any(), any(), anyList()))
                    .thenReturn(new ArrayList<>());
            when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(any(), any(), anyList()))
                    .thenReturn(Collections.emptyList());

            StaticUserDataResponseDTO response = staticDataService.getUserStaticData();

            Assertions.assertNotNull(response);
            Assertions.assertNotNull(response.getVillages());
            Assertions.assertEquals(1, response.getVillages().size());
            Assertions.assertEquals(55L, response.getVillages().get(0).getId());
            verify(adminServiceApiInterface, never()).getVillagesByCountryId(any(), any(), any());
            verify(adminServiceApiInterface, never()).getVillagesByChiefdomIds(any(), any(), any(), anyList());
        } finally {
            com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder.clear();
        }
    }

    @Test
    void getUserStaticData_telecounselorUser_populatesDistrictsDivisionsChiefdoms_withoutHealthFacility() {
        TestDataProvider.getStaticMock(
                com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR);

        com.mdtlabs.coreplatform.commonservice.common.model.dto.DistrictSummaryDTO assignedDistrict =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.DistrictSummaryDTO();
        assignedDistrict.setId(9L);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.DivisionSummaryDTO assignedDivision =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.DivisionSummaryDTO();
        assignedDivision.setId(4L);

        UserResponseDTO userResponseDTO = new UserResponseDTO();
        userResponseDTO.setVillages(null);
        userResponseDTO.setChiefdoms(null);
        userResponseDTO.setDistricts(List.of(assignedDistrict));
        userResponseDTO.setDivisions(List.of(assignedDivision));

        stubGetUserStaticDataSharedMocks(Collections.emptyList(), userResponseDTO);

        DistrictDTO districtDTO = new DistrictDTO();
        districtDTO.setId(9L);
        HealthFacilityDTO.ChiefdomDTO chiefdomDTO = new HealthFacilityDTO.ChiefdomDTO();
        chiefdomDTO.setId(21L);
        chiefdomDTO.setDistrictId(9L);

        when(adminServiceApiInterface.getDistrictsByIds(any(), any(), any(), eq(List.of(9L))))
                .thenReturn(List.of(districtDTO));
        when(adminServiceApiInterface.getChiefdomsByDistrictIds(any(), any(), any(), eq(List.of(9L))))
                .thenReturn(List.of(chiefdomDTO));

        when(featureFlagService.getEnabledFeatures(any())).thenReturn(List.of(FeatureFlag.FOLLOW_UP_LIST_V2.name()));
        StaticUserDataResponseDTO response = staticDataService.getUserStaticData();
        Assertions.assertEquals(List.of(FeatureFlag.FOLLOW_UP_LIST_V2.name()), response.getFeatures());

        Assertions.assertNotNull(response);
        Assertions.assertNull(response.getDefaultHealthFacility());
        Assertions.assertEquals(1, response.getDistricts().size());
        Assertions.assertEquals(9L, response.getDistricts().get(0).getId());
        Assertions.assertEquals(1, response.getChiefdoms().size());
        Assertions.assertEquals(21L, response.getChiefdoms().get(0).getId());
        Assertions.assertEquals(1, response.getDivisions().size());
        Assertions.assertEquals(4L, response.getDivisions().get(0).getId());
        Assertions.assertNotNull(response.getUserProfile());
        verify(adminServiceApiInterface, never()).getVillageByIds(any(), any(), anyList());
        verify(adminServiceApiInterface, never()).getVillagesByCountryId(any(), any(), any());
        verify(adminServiceApiInterface, never()).getVillagesByChiefdomIds(any(), any(), any(), anyList());
        verify(adminServiceApiInterface, never()).getPrograms(any(), any(), any());
        verify(adminServiceApiInterface, never()).getHealthFacilitiesByChiefdomIds(any(), any(), anyList());
    }

    @Test
    void getUserStaticData_telecounselorUserWithNoDistrictAssignments_returnsEmptyGeoLists() {
        TestDataProvider.getStaticMock(
                com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_TECHNICAL_TELECOUNSELOR);

        UserResponseDTO userResponseDTO = new UserResponseDTO();
        userResponseDTO.setVillages(null);
        userResponseDTO.setChiefdoms(null);
        userResponseDTO.setDistricts(null);
        userResponseDTO.setDivisions(null);

        stubGetUserStaticDataSharedMocks(Collections.emptyList(), userResponseDTO);

        StaticUserDataResponseDTO response = staticDataService.getUserStaticData();

        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.getDistricts().isEmpty());
        Assertions.assertTrue(response.getChiefdoms().isEmpty());
        Assertions.assertTrue(response.getDivisions().isEmpty());
        verify(adminServiceApiInterface, never()).getDistrictsByIds(any(), any(), any(), anyList());
        verify(adminServiceApiInterface, never()).getChiefdomsByDistrictIds(any(), any(), any(), anyList());
    }

    @Test
    void getUserStaticData_populatesShasthyaKormiUsersForProgramOrganizer() {
        TestDataProvider.getStaticMock("PO");
        HealthFacilityDTO healthFacilityDTO = TestDataProvider.getHealthFacilityDTO();
        healthFacilityDTO.setLinkedVillages(List.of(TestDataProvider.getVillage()));
        healthFacilityDTO.setCustomizedWorkflows(TestDataProvider.getCustomizedWorkflows());
        healthFacilityDTO.setClinicalWorkflows(List.of(TestDataProvider.getClinicalWorkflow()));
        healthFacilityDTO.setTenantId(TestConstants.ONE);
        List<HealthFacilityDTO> healthFacilityDTOs = List.of(healthFacilityDTO);
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        userResponseDTO.setVillages(List.of(TestDataProvider.getVillage()));
        ResponseEntity<UserResponseDTO> userResponse = new ResponseEntity<>(userResponseDTO, HttpStatus.OK);
        Culture culture = new Culture();
        culture.setAppTypes(List.of(""));
        List<Culture> cultures = List.of(culture);
        List<Program> programs = List.of(new Program());
        RegionCustomizationDTO regionCustomizationDTO = new RegionCustomizationDTO();
        regionCustomizationDTO.setCategory(Constants.CONSENT_FORM);
        regionCustomizationDTO.setType("");
        regionCustomizationDTO.setFormInput("");
        Menu menu1 = new Menu();
        menu1.setMenus(new ArrayList<>(Arrays.asList(new HashMap<>(), new HashMap<>())));
        Country staticCountry = TestDataProvider.getCountry();
        Division staticDivision = new Division();
        DistrictDTO staticDistrict = new DistrictDTO();

        when(menuRepository.findByRoleNameInAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(List.of(menu1));
        when(adminServiceApiInterface.getHealthFacilitiesByTenants(
                CommonUtil.getAuthToken(), "mob",
                UserContextHolder.getUserDto().getOrganizationIds().stream().toList())).thenReturn(healthFacilityDTOs);
        when(adminServiceApiInterface.getHealthFacilitiesByTenants(
                CommonUtil.getAuthToken(), "mob",
                List.of(UserSelectedTenantContextHolder.get()))).thenReturn(healthFacilityDTOs);
        when(adminServiceApiInterface.getVillageByIds(any(), any(), anyList()))
                .thenReturn(List.of(TestDataProvider.getVillage()));
        when(adminServiceApiInterface.getDistrictsByIds(any(), any(), any(), anyList())).thenReturn(new ArrayList<>());
        when(adminServiceApiInterface.getChiefdomsByIds(any(), any(), any(), anyList())).thenReturn(new ArrayList<>());
        when(adminServiceApiInterface.getVillagesByCountryId(any(), any(), any()))
                .thenReturn(List.of(TestDataProvider.getVillage()));
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(
                CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), List.of(TestConstants.ONE)))
                .thenReturn(healthFacilityDTOs);
        when(cultureRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(cultures);
        when(userServiceApiInterface.getUserVillages(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(),
                UserContextHolder.getUserDto().getId())).thenReturn(userResponse);
        ShasthyaKormiUserSummaryDTO kormi = new ShasthyaKormiUserSummaryDTO();
        kormi.setId(99L);
        when(userServiceApiInterface.getShasthyaKormiUsersByVillageIds(
                eq(CommonUtil.getAuthToken()), eq(1L), anyList()))
                .thenReturn(ResponseEntity.ok(List.of(kormi)));
        ShasthyaShebikaDTO scopedShebika = new ShasthyaShebikaDTO();
        scopedShebika.setId(501L);
        scopedShebika.setShasthyaKormiId(99L);
        SubVillageDTO scopedSubVillage = new SubVillageDTO();
        scopedSubVillage.setId(9001L);
        scopedSubVillage.setVillageId(TestDataProvider.getVillage().getId());
        scopedShebika.setSubVillages(List.of(scopedSubVillage));
        AdminServiceApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> ssBatch = new AdminServiceApiResponse<>();
        ssBatch.setData(Map.of(99L, List.of(scopedShebika)));
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiIds(any(), any(), anyList())).thenReturn(ssBatch);
        when(adminServiceApiInterface.getPrograms(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                healthFacilityDTOs.stream().map(HealthFacilityDTO::getId).toList())).thenReturn(programs);
        when(adminServiceApiInterface.getRegionCustomizationsByCategory(CommonUtil.getAuthToken(),
                UserContextHolder.getUserDto().getClient(), Constants.CONSENT_FORM))
                .thenReturn(new ArrayList<>(List.of(regionCustomizationDTO)));
        Menu menu = TestDataProvider.getMenu();
        when(menuRepository.findByRoleNameAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(menu);
        when(adminServiceApiInterface.getHealthFacilitiesByCountry(
                CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), TestConstants.ONE))
                .thenReturn(healthFacilityDTOs);
        when(adminServiceApiInterface.getCountryById(
                CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), TestConstants.ONE))
                .thenReturn(staticCountry);
        when(adminServiceApiInterface.getDivisionByCountryId(
                CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), TestConstants.ONE))
                .thenReturn(List.of(staticDivision));
        when(adminServiceApiInterface.getDistrictsByCountryId(
                CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), TestConstants.ONE))
                .thenReturn(List.of(staticDistrict));
        when(adminServiceApiInterface.getSubVillagesByVillageIds(any(), any(), anyList()))
                .thenReturn(Collections.emptyMap());
        when(userServiceApiInterface.getPeerSupervisorsByUserId(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(),
                UserContextHolder.getUserDto().getId())).thenReturn(new UserResponseDTO());

        StaticUserDataResponseDTO actualResponse = staticDataService.getUserStaticData();

        Assertions.assertNotNull(actualResponse.getShasthyaKormis());
        Assertions.assertEquals(1, actualResponse.getShasthyaKormis().size());
        Assertions.assertEquals(99L, actualResponse.getShasthyaKormis().get(0).getId());
    }

    @Test
    void filterOrganizerShasthyaHierarchyByAllowedVillages_scopesShebikasAndKormisToPoUnions() {
        TestDataProvider.getStaticMock("PO");

        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();
        List<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> poUnions = List.of(
                villageWithId(1L), villageWithId(2L));
        response.setVillages(new ArrayList<>(List.of(
                villageWithId(1L), villageWithId(2L), villageWithId(3L))));

        UserResponseDTO userResponse = new UserResponseDTO();
        userResponse.setVillages(poUnions);

        SubVillageDTO scopedSubVillageUnion1 = new SubVillageDTO();
        scopedSubVillageUnion1.setId(301L);
        scopedSubVillageUnion1.setVillageId(1L);
        SubVillageDTO scopedSubVillageUnion3 = new SubVillageDTO();
        scopedSubVillageUnion3.setId(801L);
        scopedSubVillageUnion3.setVillageId(3L);
        response.setSubVillages(new ArrayList<>(List.of(scopedSubVillageUnion1, scopedSubVillageUnion3)));

        ShasthyaKormiUserSummaryDTO sk3 = new ShasthyaKormiUserSummaryDTO();
        sk3.setId(3L);
        sk3.setVillages(List.of(villageWithId(1L), villageWithId(3L)));
        response.setShasthyaKormis(List.of(sk3));

        ShasthyaShebikaDTO ss4 = shebikaWithSubVillages(4L, 3L, subVillage(401L, 3L));
        ShasthyaShebikaDTO ss5 = shebikaWithSubVillages(5L, 3L, subVillage(501L, 3L));
        ShasthyaShebikaDTO ss6 = shebikaWithSubVillages(6L, 3L, subVillage(301L, 1L), subVillage(801L, 3L));
        response.setShasthyaShebikas(new ArrayList<>(List.of(ss4, ss5, ss6)));

        invokePrivate("filterOrganizerShasthyaHierarchyByAllowedVillages", 3,
                response, UserContextHolder.getUserDto(), userResponse);

        Assertions.assertEquals(2, response.getVillages().size());
        Assertions.assertTrue(response.getVillages().stream().noneMatch(v -> Long.valueOf(3L).equals(v.getId())));

        Assertions.assertEquals(1, response.getSubVillages().size());
        Assertions.assertEquals(301L, response.getSubVillages().get(0).getId());
        Assertions.assertEquals(1L, response.getSubVillages().get(0).getVillageId());

        Assertions.assertEquals(1, response.getShasthyaKormis().size());
        Assertions.assertEquals(3L, response.getShasthyaKormis().get(0).getId());
        Assertions.assertEquals(1, response.getShasthyaKormis().get(0).getVillages().size());
        Assertions.assertEquals(1L, response.getShasthyaKormis().get(0).getVillages().get(0).getId());

        Assertions.assertEquals(1, response.getShasthyaShebikas().size());
        ShasthyaShebikaDTO scopedSs6 = response.getShasthyaShebikas().get(0);
        Assertions.assertEquals(6L, scopedSs6.getId());
        Assertions.assertEquals(1, scopedSs6.getSubVillages().size());
        Assertions.assertEquals(301L, scopedSs6.getSubVillages().get(0).getId());
    }

    private static SubVillageDTO subVillage(Long id, Long villageId) {
        SubVillageDTO subVillage = new SubVillageDTO();
        subVillage.setId(id);
        subVillage.setVillageId(villageId);
        return subVillage;
    }

    private static com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO villageWithId(Long id) {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO village =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        village.setId(id);
        return village;
    }

    private static ShasthyaShebikaDTO shebikaWithSubVillages(Long ssId, Long kormiId, SubVillageDTO... subVillages) {
        ShasthyaShebikaDTO shebika = new ShasthyaShebikaDTO();
        shebika.setId(ssId);
        shebika.setShasthyaKormiId(kormiId);
        shebika.setSubVillages(List.of(subVillages));
        return shebika;
    }

    @Test
    void testGetWorkflowFormDataForStaticData() {
        TestDataProvider.getStaticMock();
        List<FormMeta> formMetas = new ArrayList<>();
        formMetas.add(new FormMeta());
        List<Long> ids = List.of(1L);
        TestDataProvider.getStaticMock();
        Culture culture = new Culture();
        Long cultureId = 1l;
        ClinicalWorkflow clinicalWorkflow = new ClinicalWorkflow();
        clinicalWorkflow.setWorkflowName("sample");

        Map<String, List<MetaDataDTO>> valuesMap = new HashMap<>();
        valuesMap.put("key", List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.SYMPTOM, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.DIAGNOSIS, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.PRESENTING_COMPLAINTS, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.SYSTEMIC_EXAMINATION, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.EXAMINATION, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.DISEASE, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.SYMPTOMS_BY_CATEGORY, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.OBSTETRIC_EXAMINATION, List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.META, List.of(TestDataProvider.getMetaDataDTO()));
        MetaDataDTO metaDataDTO = TestDataProvider.getMetaDataDTO();

        metaDataDTO.setWorkflow(clinicalWorkflow.getWorkflowName());
        valuesMap.put(Constants.META_MODEL_QUESTIONS, new ArrayList<>(Arrays.asList(metaDataDTO)));

        ValueOperations operations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(operations);
        when(operations.get(Constants.META)).thenReturn(valuesMap);
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();

        healthFacility.setClinicalWorkflows(new ArrayList<>(Arrays.asList(clinicalWorkflow)));
        List<CountryCustomization> countryCustomizations = TestDataProvider.getCountryCustomizations();
        List<WorkflowCustomization> workflowCustomizations = TestDataProvider.getWorkflowCustomizations();
        SearchRequestDTO request = new SearchRequestDTO();

        when(adminServiceApiInterface.getUnSelectedClinicalWorkFlows(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(),
                healthFacility.getClinicalWorkflows().stream().map(BaseEntity::getId).toList())).thenReturn(List.of(clinicalWorkflow));
        when(cultureRepository.findByNameIgnoreCase(Constants.DEFAULT_CULTURE_VALUE)).thenReturn(culture);
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        MetaDTO response = staticDataService.getWorkflowFormDataForStaticData(request);
        Assertions.assertNotNull(response);

        healthFacility.setCustomizedWorkflows(new ArrayList<>());
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        when(adminServiceApiInterface.getCountryCustomizations(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), cultureId)).thenReturn(countryCustomizations);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        Assertions.assertNotNull(response);

        SearchRequestDTO requestDTO = new SearchRequestDTO();
        requestDTO.setDistrictId(healthFacility.getDistrict().getId());
        requestDTO.setWorkflowIds(List.of(2l));
        healthFacility.setCustomizedWorkflows(TestDataProvider.getCustomizedWorkflows());
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        when(adminServiceApiInterface.getCountryCustomizations(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), cultureId)).thenReturn(countryCustomizations);
        when(adminServiceApiInterface.getWorkflowCustomization(eq(CommonUtil.getAuthToken()), any(), any())).thenReturn(workflowCustomizations);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        Assertions.assertNotNull(response);

        healthFacility.setCustomizedWorkflows(new ArrayList<>());
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        Assertions.assertNotNull(response);

        request.setNonNcdWorkflowEnabled(true);
        String[] stringArray = new String[] {};
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS, stringArray)).thenReturn(formMetas);
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        Assertions.assertNotNull(response);

        formMetas = new ArrayList<>();
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS, stringArray)).thenReturn(formMetas);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        Assertions.assertNotNull(response);

        formMetas.add(new FormMeta());
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS, stringArray)).thenReturn(formMetas);
        response = staticDataService.getWorkflowFormDataForStaticData(request);
        Assertions.assertNotNull(response);
    }

    private MetaDTO invokeGetWorkflowFormDataForStaticDataWithClinicalTools(List<ClinicalWorkflow> clinicalTools) {
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        healthFacility.setCustomizedWorkflows(TestDataProvider.getCustomizedWorkflows());
        List<CountryCustomization> countryCustomizations = TestDataProvider.getCountryCustomizations();
        List<WorkflowCustomization> workflowCustomizations = TestDataProvider.getWorkflowCustomizations();
        SearchRequestDTO request = new SearchRequestDTO();
        request.setDistrictId(healthFacility.getDistrict().getId());
        Culture culture = new Culture();
        ValueOperations operations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(operations);

        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(),
                UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get())).thenReturn(healthFacility);
        when(cultureRepository.findByNameIgnoreCase(Constants.DEFAULT_CULTURE_VALUE)).thenReturn(culture);
        when(adminServiceApiInterface.getUnSelectedClinicalWorkFlows(eq(CommonUtil.getAuthToken()), any(), any()))
                .thenReturn(new ArrayList<>());
        when(adminServiceApiInterface.getCountryCustomizations(CommonUtil.getAuthToken(),
                UserSelectedTenantContextHolder.get(), TestConstants.ONE)).thenReturn(countryCustomizations);
        when(adminServiceApiInterface.getWorkflowCustomization(eq(CommonUtil.getAuthToken()), any(), any()))
                .thenReturn(workflowCustomizations);
        when(adminServiceApiInterface.getClinicalWorkflows(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request.getWorkflowIds())).thenReturn(clinicalTools);

        return staticDataService.getWorkflowFormDataForStaticData(request);
    }

    @Test
    void testGetWorkflowFormDataForStaticData_otherServicesFilteredForNonShasthyaKormi() {
        TestDataProvider.getStaticMock();
        ClinicalWorkflow otherServices = new ClinicalWorkflow();
        otherServices.setWorkflowName(Constants.OTHER_SERVICES_WORKFLOW_NAME);
        ClinicalWorkflow anc = new ClinicalWorkflow();
        anc.setWorkflowName("anc");

        MetaDTO response = invokeGetWorkflowFormDataForStaticDataWithClinicalTools(
                new ArrayList<>(List.of(otherServices, anc)));

        Assertions.assertEquals(1, response.getClinicalTools().size());
        Assertions.assertEquals("anc", response.getClinicalTools().get(0).getWorkflowName());
    }

    @Test
    void testGetWorkflowFormDataForStaticData_otherServicesKeptForShasthyaKormi() {
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SHASTIYA_KORMI);
        ClinicalWorkflow otherServices = new ClinicalWorkflow();
        otherServices.setWorkflowName(Constants.OTHER_SERVICES_WORKFLOW_NAME);
        ClinicalWorkflow anc = new ClinicalWorkflow();
        anc.setWorkflowName("anc");

        MetaDTO response = invokeGetWorkflowFormDataForStaticDataWithClinicalTools(
                new ArrayList<>(List.of(otherServices, anc)));

        Assertions.assertEquals(2, response.getClinicalTools().size());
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
        assertNull(formMetaDTO2);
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
        assertNull(formMetaDTO2);
    }

    @Test
    void getMetadata() {
        TestDataProvider.getStaticMock();
        List<Symptom> symptoms = List.of(new Symptom());
        Map<String, List<MetaDataDTO>> valuesMap = new HashMap<>();
        valuesMap.put("key", List.of(TestDataProvider.getMetaDataDTO()));
        valuesMap.put(Constants.SYMPTOM, List.of(TestDataProvider.getMetaDataDTO()));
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
        List<Message> messages = new ArrayList<>();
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
        when(modelMapper.map(diseaseCategories, new TypeToken<List<PresentingComplaintsDTO>>() {
        }.getType()))
                .thenReturn(List.of(new DiseaseCategoryDTO()));
        when(modelMapper.map(systemicExaminations, new TypeToken<List<PresentingComplaintsDTO>>() {
        }.getType()))
                .thenReturn(List.of(new SystemicExaminationDTO()));
        when(modelMapper.map(examinations, new TypeToken<List<PresentingComplaintsDTO>>() {
        }.getType()))
                .thenReturn(List.of(new ExaminationDTO()));
        when(modelMapper.map(obstetricExaminations, new TypeToken<List<PresentingComplaintsDTO>>() {
        }.getType()))
                .thenReturn(List.of(new ObstetricExaminationDTO()));

        when(redisTemplate.opsForValue()).thenReturn(operations);
        when(operations.get(Constants.META)).thenReturn(null);
        List<Symptom> symptomList = List.of(new Symptom());
        when(symptomRepository.findAll()).thenReturn(symptomList);
        when(modelMapper.map(symptomList, new TypeToken<List<MetaDataDTO>>() {
        }.getType())).thenReturn(List.of(TestDataProvider.getMetaDataDTO()));
        List<PresentingComplaints> presentingCompliants = List.of(new PresentingComplaints());
        when(presentingComplaintsRepository.findAll()).thenReturn(presentingCompliants);
        when(modelMapper.map(presentingCompliants, new TypeToken<List<MetaDataDTO>>() {
        }.getType())).thenReturn(presentingCompliants);
        List<SystemicExaminations> systemicExamination = List.of(new SystemicExaminations());
        when(systemicExaminationRepository.findAll()).thenReturn(systemicExamination);
        when(modelMapper.map(systemicExamination, new TypeToken<List<MetaDataDTO>>() {
        }.getType())).thenReturn(systemicExamination);
        List<DiseaseCategory> diseaseCategory = List.of(new DiseaseCategory());
        when(diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(diseaseCategory);
        when(modelMapper.map(diseaseCategory, new TypeToken<List<MetaDataDTO>>() {
        }.getType())).thenReturn(diseaseCategory);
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
        when(messageRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(messages);

        StaticMetaDataResponseDTO staticMetaDataResponseDTO = staticDataService.getNonNCDMetaData(List.of(TestConstants.SYMPTOMS,
                TestConstants.PRESENTING_COMPLAINTS_ICCM,
                TestConstants.SYSTEMIC_EXAMINATION_ABOVE_5Y,
                TestConstants.SYSTEMIC_EXAMINATION_UNDER_5Y,
                TestConstants.DIAGNOSIS,
                Constants.EXAMINATION,
                Constants.OBSTETRIC_EXAMINATION,
                Constants.DOSAGE_FREQUENCY,
                Constants.SYMPTOMS_BY_CATEGORY,
                TestConstants.EXAMINATION_UNDER_5Y,
                Constants.PRESENTING_COMPLAINTS,
                Constants.SYSTEMIC_EXAMINATION,
                Constants.DISEASE,
                TestConstants.SYSTEMIC_EXAMINATION_PNC_MOTHER,
                TestConstants.SYSTEMIC_EXAMINATION_PNC_BABY,
                TestConstants.PRESENTING_COMPLAINTS_ANC,
                TestConstants.PRESENTING_COMPLAINTS_PNC_BABY,
                TestConstants.PRESENTING_COMPLAINTS_PNC_MOTHER,
                TestConstants.OBSTETRIC_EXAMINATION_ANC,
                TestConstants.PREGNANCY_HISTORY), Constants.ANC);
        Assertions.assertNotNull(staticMetaDataResponseDTO);
        staticMetaDataResponseDTO = staticDataService.getMetadata(List.of(TestConstants.SYMPTOMS,
                Constants.SYMPTOMS_BY_CATEGORY,
                Constants.PRESENTING_COMPLAINTS,
                Constants.SYSTEMIC_EXAMINATION,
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
                Constants.MUAC, Constants.ANC));
        Assertions.assertNotNull(staticMetaDataResponseDTO);
        staticMetaDataResponseDTO = staticDataService.getMetadata(List.of(TestConstants.SYMPTOMS,
                Constants.SYMPTOMS_BY_CATEGORY, Constants.ANC));
        Assertions.assertNotNull(staticMetaDataResponseDTO);

    }

    @Test
    void shouldReturnMobileUsersAndFacilities() {
        // Given
        TestDataProvider.getStaticMock();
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

        TestDataProvider.getStaticMock();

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

    @Test
    void testGetMetaData() {
        TestDataProvider.getStaticMock();
        List<String> metaNames = List.of(Constants.META_DOSAGE_FORM, Constants.META_NUTRITION_LIFESTYLE, Constants.META_MEDICAL_COMPLIANCES, Constants.META_DIAGNOSIS, Constants.META_REASONS, Constants.META_UNIT, Constants.META_DOSAGE_FREQUENCY, Constants.META_RISK_ALGORITHM);
        Map<String, List<MetaDataDTO>> valuesMap = TestDataProvider.getSaticDataCache();
        MetaDataDTO metaDataDTO = TestDataProvider.getMetaDataDTO();
        metaDataDTO.setCvdRiskAlgorithm(new HashMap<>());
        metaDataDTO.setCountryId(1L);
        valuesMap.put(Constants.META_RISK_ALGORITHM, new ArrayList<>(Arrays.asList(metaDataDTO)));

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
        when(dosageFrequencyRepository.findByNameInAndIsActiveTrueAndIsDeletedFalseOrderByDisplayOrderAsc(Constants.DEFAULT_DOSAGE_FREQUENCIES)).thenReturn(dosageFrequencies);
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
        when(presentingComplaintsRepository.findByTypeAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(presentingComplaints);
        when(systemicExaminationRepository.findByTypeAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(systemicExaminations);
        when(diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(diseaseCategories);
        when(obstetricExaminationRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(obstetricExaminations);
        when(examinationRepository.findByTypeAndIsActiveTrueAndIsDeletedFalse(any())).thenReturn(examinations);
        when(symptomRepository.findByCategoryAndIsDeletedFalseAndIsActiveTrue(any())).thenReturn(symptoms);
        when(modelMapper.map(presentingComplaints, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new PresentingComplaintsDTO()));
        when(modelMapper.map(diseaseCategories, new TypeToken<List<PresentingComplaintsDTO>>() {
        }.getType()))
                .thenReturn(List.of(new DiseaseCategoryDTO()));
        when(modelMapper.map(systemicExaminations, new TypeToken<List<PresentingComplaintsDTO>>() {
        }.getType()))
                .thenReturn(List.of(new SystemicExaminationDTO()));
        when(modelMapper.map(examinations, new TypeToken<List<PresentingComplaintsDTO>>() {
        }.getType()))
                .thenReturn(List.of(new ExaminationDTO()));
        when(modelMapper.map(obstetricExaminations, new TypeToken<List<PresentingComplaintsDTO>>() {
        }.getType()))
                .thenReturn(List.of(new ObstetricExaminationDTO()));

        StaticMetaDataResponseDTO response = staticDataService.getMetadata(metaNames);
        Assertions.assertNotNull(response);

        when(valueOperations.get(Constants.META)).thenReturn(valuesMap);
        response = staticDataService.getMetadata(metaNames);
        Assertions.assertNotNull(response);
    }

    @Test
    void setMetaDateCacheLimitsDosageFrequenciesToDefaultsInDisplayOrder() {
        //given
        List<DosageFrequency> dosageFrequencies = new ArrayList<>();
        List<MetaDataDTO> dosageFrequencyDTOs = new ArrayList<>();
        for (String name : List.of("OD", "BD", "TDS")) {
            DosageFrequency dosageFrequency = new DosageFrequency();
            dosageFrequency.setName(name);
            dosageFrequencies.add(dosageFrequency);
            MetaDataDTO dto = new MetaDataDTO();
            dto.setName(name);
            dosageFrequencyDTOs.add(dto);
        }
        ValueOperations valueOperations = mock(ValueOperations.class);

        //when
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(Constants.META)).thenReturn(null);
        when(modelMapper.getConfiguration()).thenReturn(new ModelMapper().getConfiguration());
        when(dosageFrequencyRepository.findByNameInAndIsActiveTrueAndIsDeletedFalseOrderByDisplayOrderAsc(
                Constants.DEFAULT_DOSAGE_FREQUENCIES)).thenReturn(dosageFrequencies);
        when(modelMapper.map(eq(dosageFrequencies), any(java.lang.reflect.Type.class))).thenReturn(dosageFrequencyDTOs);

        //then
        Map<String, List<MetaDataDTO>> response = staticDataService.setMetaDateCache();
        verify(dosageFrequencyRepository)
                .findByNameInAndIsActiveTrueAndIsDeletedFalseOrderByDisplayOrderAsc(Constants.DEFAULT_DOSAGE_FREQUENCIES);
        assertEquals(List.of("OD", "BD", "TDS"), Constants.DEFAULT_DOSAGE_FREQUENCIES);
        assertEquals(List.of("OD", "BD", "TDS"),
                response.get(Constants.META_DOSAGE_FREQUENCY).stream().map(MetaDataDTO::getName).toList());
        verify(valueOperations).set(Constants.META, response);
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
        Assertions.assertNotNull(response);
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
        searchRequestDTO.setRoleName("sample");
        Menu menu = TestDataProvider.getMenu();
        menu.setCountryId(searchRequestDTO.getCountryId());
        MenuDTO expectedMenuDTO = TestDataProvider.getMenuDTO();

        //when
        TestDataProvider.getStaticMock();
        when(modelMapper.map(menu, MenuDTO.class)).thenReturn(expectedMenuDTO);

        //then
        MenuDTO actualMenuDTO = staticDataService.getMenu(searchRequestDTO);

        Assertions.assertNotNull(actualMenuDTO);
    }

    @Test
    void theMenuShowsWorkflowsOnlyWhileTheWorkflowBuilderIsOn() {
        SearchRequestDTO request = TestDataProvider.getSearchRequestDTO();
        request.setRoleName("SUPER_ADMIN");
        request.setCountryId(null);
        Map<String, Object> region = Map.of("name", "REGION");
        Map<String, Object> workflows = Map.of("name", "WORKFLOWS");
        List<Map<String, Object>> stored = List.of(Map.of("BY_REGION", List.of(region, workflows)));
        TestDataProvider.getStaticMock();
        Menu menu = new Menu();
        menu.setMenus(stored);
        when(menuRepository.getMenuByRole(eq("SUPER_ADMIN"), any(), any())).thenReturn(List.of(menu));

        ReflectionTestUtils.setField(staticDataService, "workflowBuilder", new WorkflowBuilderFeature(false));
        assertEquals(List.of(Map.of("BY_REGION", List.of(region))), staticDataService.getMenu(request).getMenus());

        ReflectionTestUtils.setField(staticDataService, "workflowBuilder", new WorkflowBuilderFeature(true));
        assertEquals(stored, staticDataService.getMenu(request).getMenus());
    }

    @Test
    void getMenuWithNull() {
        //given
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDTO();
        searchRequestDTO.setCountryId(1L);

        //when
        TestDataProvider.getStaticMock();

        //then
        MenuDTO actualMenuDTO = staticDataService.getMenu(searchRequestDTO);
        Assertions.assertNotNull(actualMenuDTO);
    }

    @Test
    void testFindCulture() {
        Culture culture = new Culture();
        culture.setName("sample");
        when(cultureRepository.findByNameIgnoreCase("sample")).thenReturn(culture);
        Culture result = staticDataService.findCulture("sample");
        assertEquals("sample", result.getName());
    }

    @Test
    void getLifestyles() {
        TestDataProvider.getStaticMock();
        Map<String, List<MetaDataDTO>> valuesMap = TestDataProvider.getSaticDataCache();

        ValueOperations valueOperations = mock(ValueOperations.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(Constants.META)).thenReturn(valuesMap);
        List<MetaDataDTO> response = staticDataService.getLifestyles();
        Assertions.assertNotNull(response);
    }

    @Test
    void getAllFrequencies() {
        List<Frequency> frequencies = new ArrayList<>();
        when(frequencyRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(frequencies);
        List<Frequency> result = staticDataService.getAllFrequencies();
        Assertions.assertNotNull(result);
    }

    @Test
    void getSymptoms() {
        List<Symptom> symptoms = new ArrayList<>();
        when(symptomRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(symptoms);
        List<Symptom> result = staticDataService.getSymptoms();
        Assertions.assertNotNull(result);
    }

    @Test
    void getMessageMetaData(){
        TestDataProvider.getStaticMock();
        Map<String, List<MetaDataDTO>> valuesMap = TestDataProvider.getSaticDataCache();

        ValueOperations valueOperations = mock(ValueOperations.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(Constants.META)).thenReturn(valuesMap);
        List<MetaDataDTO> response = staticDataService.getMessageMetaData();
        Assertions.assertNotNull(response);
    }

    @Test
    void getShasthyaShebikaPrefixSuccess() {
        //given
        List<com.mdtlabs.coreplatform.spiceservice.common.model.Meta> metaList = new ArrayList<>();
        com.mdtlabs.coreplatform.spiceservice.common.model.Meta meta1 = new com.mdtlabs.coreplatform.spiceservice.common.model.Meta();
        meta1.setId(1L);
        meta1.setName("SS01");
        meta1.setType("Shasthya Shebika Prefix");
        meta1.setDisplayOrder(1);
        meta1.setActive(true);
        meta1.setDeleted(false);
        metaList.add(meta1);

        com.mdtlabs.coreplatform.spiceservice.common.model.Meta meta2 = new com.mdtlabs.coreplatform.spiceservice.common.model.Meta();
        meta2.setId(2L);
        meta2.setName("SS02");
        meta2.setType("Shasthya Shebika Prefix");
        meta2.setDisplayOrder(2);
        meta2.setActive(true);
        meta2.setDeleted(false);
        metaList.add(meta2);

        List<MetaDataDTO> metaDataList = new ArrayList<>();
        MetaDataDTO metaData1 = new MetaDataDTO();
        metaData1.setId(1L);
        metaData1.setName("SS01");
        metaData1.setType("Shasthya Shebika Prefix");
        metaData1.setDisplayOrder(1);
        metaDataList.add(metaData1);

        MetaDataDTO metaData2 = new MetaDataDTO();
        metaData2.setId(2L);
        metaData2.setName("SS02");
        metaData2.setType("Shasthya Shebika Prefix");
        metaData2.setDisplayOrder(2);
        metaDataList.add(metaData2);

        //when
        when(metaRepository.findByTypeAndIsActiveTrueAndIsDeletedFalse("Shasthya Shebika Prefix")).thenReturn(metaList);
        when(modelMapper.map(any(), any())).thenReturn(metaDataList);

        //then
        List<MetaDataDTO> response = staticDataService.getShasthyaShebikaPrefix();
        Assertions.assertNotNull(response);
        Assertions.assertEquals(2, response.size());
        Assertions.assertEquals("SS01", response.get(0).getName());
        Assertions.assertEquals("SS02", response.get(1).getName());
    }

    @Test
    void getShasthyaShebikaPrefixEmptyList() {
        //given
        List<com.mdtlabs.coreplatform.spiceservice.common.model.Meta> emptyList = new ArrayList<>();
        List<MetaDataDTO> emptyDtoList = new ArrayList<>();

        //when
        when(metaRepository.findByTypeAndIsActiveTrueAndIsDeletedFalse("Shasthya Shebika Prefix")).thenReturn(emptyList);
        when(modelMapper.map(any(), any())).thenReturn(emptyDtoList);

        //then
        List<MetaDataDTO> response = staticDataService.getShasthyaShebikaPrefix();
        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.isEmpty());
    }

    @Test
    void getShasthyaShebikaPrefixSortedByDisplayOrder() {
        //given - Create meta list with unsorted displayOrder
        List<com.mdtlabs.coreplatform.spiceservice.common.model.Meta> metaList = new ArrayList<>();
        com.mdtlabs.coreplatform.spiceservice.common.model.Meta meta3 = new com.mdtlabs.coreplatform.spiceservice.common.model.Meta();
        meta3.setId(3L);
        meta3.setName("SS03");
        meta3.setType("Shasthya Shebika Prefix");
        meta3.setDisplayOrder(3);
        meta3.setActive(true);
        meta3.setDeleted(false);
        metaList.add(meta3);

        com.mdtlabs.coreplatform.spiceservice.common.model.Meta meta1 = new com.mdtlabs.coreplatform.spiceservice.common.model.Meta();
        meta1.setId(1L);
        meta1.setName("SS01");
        meta1.setType("Shasthya Shebika Prefix");
        meta1.setDisplayOrder(1);
        meta1.setActive(true);
        meta1.setDeleted(false);
        metaList.add(meta1);

        com.mdtlabs.coreplatform.spiceservice.common.model.Meta meta2 = new com.mdtlabs.coreplatform.spiceservice.common.model.Meta();
        meta2.setId(2L);
        meta2.setName("SS02");
        meta2.setType("Shasthya Shebika Prefix");
        meta2.setDisplayOrder(2);
        meta2.setActive(true);
        meta2.setDeleted(false);
        metaList.add(meta2);

        List<MetaDataDTO> metaDataList = new ArrayList<>();
        MetaDataDTO metaData3 = new MetaDataDTO();
        metaData3.setId(3L);
        metaData3.setName("SS03");
        metaData3.setType("Shasthya Shebika Prefix");
        metaData3.setDisplayOrder(3);
        metaDataList.add(metaData3);

        MetaDataDTO metaData1 = new MetaDataDTO();
        metaData1.setId(1L);
        metaData1.setName("SS01");
        metaData1.setType("Shasthya Shebika Prefix");
        metaData1.setDisplayOrder(1);
        metaDataList.add(metaData1);

        MetaDataDTO metaData2 = new MetaDataDTO();
        metaData2.setId(2L);
        metaData2.setName("SS02");
        metaData2.setType("Shasthya Shebika Prefix");
        metaData2.setDisplayOrder(2);
        metaDataList.add(metaData2);

        //when
        when(metaRepository.findByTypeAndIsActiveTrueAndIsDeletedFalse("Shasthya Shebika Prefix")).thenReturn(metaList);
        when(modelMapper.map(any(), any())).thenReturn(metaDataList);

        //then
        List<MetaDataDTO> response = staticDataService.getShasthyaShebikaPrefix();
        Assertions.assertNotNull(response);
        Assertions.assertEquals(3, response.size());
        // Verify sorting - should be sorted by displayOrder
        Assertions.assertEquals(1, response.get(0).getDisplayOrder());
        Assertions.assertEquals(2, response.get(1).getDisplayOrder());
        Assertions.assertEquals(3, response.get(2).getDisplayOrder());
    }

    // -----------------------------------------------------------------------
    // distinctNonNullVillageIds
    // -----------------------------------------------------------------------

    @Test
    void distinctNonNullVillageIds_nullCollection_returnsEmpty() {
        List<Long> result = ReflectionTestUtils.invokeMethod(staticDataService,
                "distinctNonNullVillageIds", (Object) null);
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void distinctNonNullVillageIds_emptyCollection_returnsEmpty() {
        List<Long> result = ReflectionTestUtils.invokeMethod(staticDataService,
                "distinctNonNullVillageIds", new ArrayList<>());
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void distinctNonNullVillageIds_filtersNullIdsAndDeduplicates() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v1.setId(1L);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v2 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v2.setId(2L);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO vDup =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        vDup.setId(1L); // duplicate of v1
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO vNull =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        vNull.setId(null);

        List<Long> result = ReflectionTestUtils.invokeMethod(staticDataService,
                "distinctNonNullVillageIds", List.of(v1, v2, vDup, vNull));

        Assertions.assertNotNull(result);
        Assertions.assertEquals(2, result.size());
        Assertions.assertTrue(result.containsAll(List.of(1L, 2L)));
    }

    // -----------------------------------------------------------------------
    // deduplicateVillagesById
    // -----------------------------------------------------------------------

    @Test
    void deduplicateVillagesById_nullInput_returnsEmpty() {
        List<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> result =
                ReflectionTestUtils.invokeMethod(staticDataService,
                        "deduplicateVillagesById", (Object) null, (Object) null);
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void deduplicateVillagesById_emptyInput_returnsEmpty() {
        List<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> result =
                ReflectionTestUtils.invokeMethod(staticDataService,
                        "deduplicateVillagesById", new ArrayList<>(), (Object) null);
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void deduplicateVillagesById_withVillageIds_preservesOrderAndDeduplicates() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v1.setId(1L);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v2 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v2.setId(2L);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1Dup =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v1Dup.setId(1L); // duplicate

        List<Long> orderedIds = List.of(2L, 1L); // desired order: v2 first
        List<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> result =
                ReflectionTestUtils.invokeMethod(staticDataService,
                        "deduplicateVillagesById", List.of(v1, v2, v1Dup), orderedIds);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals(2L, result.get(0).getId()); // v2 comes first per orderedIds
        Assertions.assertEquals(1L, result.get(1).getId());
    }

    @Test
    void deduplicateVillagesById_noVillageIds_returnsFallbackWithoutOrder() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v1.setId(10L);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v2 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v2.setId(20L);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1Dup =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v1Dup.setId(10L); // duplicate

        List<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> result =
                ReflectionTestUtils.invokeMethod(staticDataService,
                        "deduplicateVillagesById", List.of(v1, v2, v1Dup), (Object) null);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(2, result.size());
        Assertions.assertTrue(result.stream().anyMatch(v -> v.getId().equals(10L)));
        Assertions.assertTrue(result.stream().anyMatch(v -> v.getId().equals(20L)));
    }

    @Test
    void deduplicateVillagesById_skipsVillagesWithNullId() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO vNull =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        vNull.setId(null);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v1.setId(5L);

        List<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> result =
                ReflectionTestUtils.invokeMethod(staticDataService,
                        "deduplicateVillagesById", List.of(vNull, v1), (Object) null);

        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals(5L, result.get(0).getId());
    }

    // -----------------------------------------------------------------------
    // resolveVillageIds(UserResponseDTO, Set<VillageDTO>)
    // ReflectionTestUtils cannot locate this method when a HashSet is passed
    // because it resolves by runtime type (HashSet != Set). Use getDeclaredMethods
    // to find it explicitly by name and parameter count, then invoke directly.
    // -----------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private List<Long> invokeResolveVillageIds(
            UserResponseDTO userResponse,
            Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages) {
        try {
            java.lang.reflect.Method m = Arrays.stream(
                    com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl.StaticDataServiceImpl.class
                            .getDeclaredMethods())
                    .filter(method -> "resolveVillageIds".equals(method.getName())
                            && method.getParameterCount() == 2)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("resolveVillageIds not found"));
            m.setAccessible(true);
            return (List<Long>) m.invoke(staticDataService, userResponse, villages);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw new RuntimeException(e.getCause());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void resolveVillageIds_nullUserResponse_returnsEmpty() {
        List<Long> result = invokeResolveVillageIds(null, new HashSet<>());
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void resolveVillageIds_userResponseWithNoVillages_returnsEmpty() {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setVillages(null);
        List<Long> result = invokeResolveVillageIds(dto, new HashSet<>());
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void resolveVillageIds_userResponseWithVillages_returnsDistinctIds() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v1.setId(3L);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v2 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v2.setId(4L);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO vDup =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        vDup.setId(3L);
        UserResponseDTO dto = new UserResponseDTO();
        dto.setVillages(List.of(v1, v2, vDup));

        List<Long> result = invokeResolveVillageIds(dto, new HashSet<>());

        Assertions.assertEquals(2, result.size());
        Assertions.assertTrue(result.containsAll(List.of(3L, 4L)));
    }

    // -----------------------------------------------------------------------
    // setVillagesAndSubVillages – COMMUNITY branch
    // -----------------------------------------------------------------------

    @Test
    void setVillagesAndSubVillages_communityApp_fetchesByIdsAndDoesNotPopulateSubVillages() {
        com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder
                .set(com.mdtlabs.coreplatform.spiceservice.common.Constants.COMMUNITY);
        try {
            TestDataProvider.getStaticMock();

            com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1 =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
            v1.setId(7L);
            List<Long> villageIds = List.of(7L);

            UserResponseDTO userResponse = new UserResponseDTO();
            // No villages yet — the method should back-fill them from API result
            userResponse.setVillages(null);

            StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();

            com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO userDTO =
                    UserContextHolder.getUserDto();

            when(adminServiceApiInterface.getVillageByIds(any(), any(), eq(villageIds)))
                    .thenReturn(List.of(v1));

            ReflectionTestUtils.invokeMethod(staticDataService, "setVillagesAndSubVillages",
                    response, userDTO, userResponse, villageIds);

            Assertions.assertNotNull(response.getVillages());
            Assertions.assertEquals(1, response.getVillages().size());
            Assertions.assertEquals(7L, response.getVillages().get(0).getId());
            // userResponse.villages should have been back-filled
            Assertions.assertNotNull(userResponse.getVillages());
        } finally {
            com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder.clear();
        }
    }

    @Test
    void setVillagesAndSubVillages_communityApp_fetchesSubVillagesByVillageIds() {
        com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder
                .set(com.mdtlabs.coreplatform.spiceservice.common.Constants.COMMUNITY);
        try {
            TestDataProvider.getStaticMock();

            com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1 =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
            v1.setId(10L);
            com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v2 =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
            v2.setId(20L);
            List<Long> villageIds = List.of(10L, 20L);

            UserResponseDTO userResponse = new UserResponseDTO();
            StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();
            com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO userDTO =
                    UserContextHolder.getUserDto();

            when(adminServiceApiInterface.getVillageByIds(any(), any(), any()))
                    .thenReturn(List.of(v1, v2));
            SubVillageDTO sub1 = new SubVillageDTO();
            sub1.setId(100L);
            when(adminServiceApiInterface.getSubVillagesByVillageIds(any(), any(), eq(villageIds)))
                    .thenReturn(Map.of(10L, List.of(sub1), 20L, List.of()));

            ReflectionTestUtils.invokeMethod(staticDataService, "setVillagesAndSubVillages",
                    response, userDTO, userResponse, villageIds);

            Assertions.assertEquals(2, response.getVillages().size());
            Assertions.assertNotNull(response.getSubVillages());
            Assertions.assertEquals(1, response.getSubVillages().size());
            Assertions.assertEquals(100L, response.getSubVillages().get(0).getId());
            verify(adminServiceApiInterface).getSubVillagesByVillageIds(any(), any(), eq(villageIds));
        } finally {
            com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder.clear();
        }
    }

    @Test
    void setVillagesAndSubVillages_communityApp_userResponseAlreadyHasVillages_notOverwritten() {
        com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder
                .set(com.mdtlabs.coreplatform.spiceservice.common.Constants.COMMUNITY);
        try {
            TestDataProvider.getStaticMock();

            com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO existing =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
            existing.setId(99L);
            com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO apiVillage =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
            apiVillage.setId(77L);

            UserResponseDTO userResponse = new UserResponseDTO();
            userResponse.setVillages(List.of(existing)); // already has villages

            StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();
            com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO userDTO =
                    UserContextHolder.getUserDto();

            when(adminServiceApiInterface.getVillageByIds(any(), any(), any()))
                    .thenReturn(List.of(apiVillage));

            ReflectionTestUtils.invokeMethod(staticDataService, "setVillagesAndSubVillages",
                    response, userDTO, userResponse, List.of(77L));

            // response.villages is set from API
            Assertions.assertEquals(1, response.getVillages().size());
            Assertions.assertEquals(77L, response.getVillages().get(0).getId());
            // userResponse.villages must NOT have been overwritten
            Assertions.assertEquals(1, userResponse.getVillages().size());
            Assertions.assertEquals(99L, userResponse.getVillages().get(0).getId());
        } finally {
            com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder.clear();
        }
    }

    // -----------------------------------------------------------------------
    // setVillagesAndSubVillages – non-COMMUNITY branch
    // -----------------------------------------------------------------------

    @Test
    void setVillagesAndSubVillages_nonCommunityApp_fetchesByCountryAndDeduplicates() {
        com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder
                .set("NON_COMMUNITY");
        try {
            TestDataProvider.getStaticMock();

            com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1 =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
            v1.setId(11L);
            com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO vDup =
                    new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
            vDup.setId(11L);

            UserResponseDTO userResponse = new UserResponseDTO();
            StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();
            com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO userDTO =
                    UserContextHolder.getUserDto();

            when(adminServiceApiInterface.getVillagesByCountryId(any(), any(), any()))
                    .thenReturn(List.of(v1, vDup));
            SubVillageDTO sub = new SubVillageDTO();
            sub.setId(200L);
            when(adminServiceApiInterface.getSubVillagesByVillageIds(any(), any(), eq(List.of(11L))))
                    .thenReturn(Map.of(11L, List.of(sub)));

            ReflectionTestUtils.invokeMethod(staticDataService, "setVillagesAndSubVillages",
                    response, userDTO, userResponse, List.of());

            Assertions.assertNotNull(response.getVillages());
            Assertions.assertEquals(1, response.getVillages().size());
            Assertions.assertEquals(11L, response.getVillages().get(0).getId());
            Assertions.assertNotNull(response.getSubVillages());
            Assertions.assertEquals(1, response.getSubVillages().size());
            Assertions.assertEquals(200L, response.getSubVillages().get(0).getId());
            verify(adminServiceApiInterface).getSubVillagesByVillageIds(any(), any(), eq(List.of(11L)));
        } finally {
            com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder.clear();
        }
    }

    // -----------------------------------------------------------------------
    // Helper to invoke private methods with Set parameters. ReflectionTestUtils
    // resolves overloads by runtime type, so we look the method up by name and
    // parameter count.
    // -----------------------------------------------------------------------
    @SuppressWarnings("unchecked")
    private <T> T invokePrivate(String name, int paramCount, Object... args) {
        try {
            java.lang.reflect.Method m = Arrays.stream(
                    com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl.StaticDataServiceImpl.class
                            .getDeclaredMethods())
                    .filter(method -> name.equals(method.getName())
                            && method.getParameterCount() == paramCount)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(name + " not found"));
            m.setAccessible(true);
            return (T) m.invoke(staticDataService, args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw new RuntimeException(e.getCause());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // -----------------------------------------------------------------------
    // userHasNoVillagesYet(UserResponseDTO, Set<VillageDTO>)
    // -----------------------------------------------------------------------

    @Test
    void userHasNoVillagesYet_villagesAlreadyPopulated_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v.setId(1L);
        Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages = new HashSet<>();
        villages.add(v);

        boolean result = invokePrivate("userHasNoVillagesYet", 2, new UserResponseDTO(), villages);

        Assertions.assertFalse(result);
    }

    @Test
    void userHasNoVillagesYet_nullUserResponse_returnsTrue() {
        boolean result = invokePrivate("userHasNoVillagesYet", 2, null,
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>());
        Assertions.assertTrue(result);
    }

    @Test
    void userHasNoVillagesYet_userResponseWithNullVillages_returnsTrue() {
        UserResponseDTO userResponse = new UserResponseDTO();
        userResponse.setVillages(null);
        boolean result = invokePrivate("userHasNoVillagesYet", 2, userResponse,
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>());
        Assertions.assertTrue(result);
    }

    @Test
    void userHasNoVillagesYet_userResponseWithEmptyVillages_returnsTrue() {
        UserResponseDTO userResponse = new UserResponseDTO();
        userResponse.setVillages(new ArrayList<>());
        boolean result = invokePrivate("userHasNoVillagesYet", 2, userResponse,
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>());
        Assertions.assertTrue(result);
    }

    @Test
    void userHasNoVillagesYet_userResponseWithVillages_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v.setId(1L);
        UserResponseDTO userResponse = new UserResponseDTO();
        userResponse.setVillages(List.of(v));
        boolean result = invokePrivate("userHasNoVillagesYet", 2, userResponse,
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>());
        Assertions.assertFalse(result);
    }

    // -----------------------------------------------------------------------
    // populateChiefdomScopedVillagesIfNeeded(UserContextDTO, UserResponseDTO, Set<VillageDTO>)
    // -----------------------------------------------------------------------

    private com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO buildUserContext(String roleName) {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO();
        Country country = new Country();
        country.setId(1L);
        ctx.setCountry(country);
        ctx.setClient("mob");
        com.mdtlabs.coreplatform.commonservice.common.model.entity.Role role =
                new com.mdtlabs.coreplatform.commonservice.common.model.entity.Role();
        role.setName(roleName);
        role.setChiefdomScoped(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE.equals(roleName));
        role.setTelecounselor(
                com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_TECHNICAL_TELECOUNSELOR.equals(roleName)
                        || com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR
                                .equals(roleName));
        ctx.setRoles(List.of(role));
        return ctx;
    }

    @Test
    void populateChiefdomScopedVillagesIfNeeded_villagesAlreadyPopulated_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);
        UserResponseDTO userResponse = new UserResponseDTO();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO existing =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        existing.setId(1L);
        Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages = new HashSet<>();
        villages.add(existing);

        boolean result = invokePrivate("populateChiefdomScopedVillagesIfNeeded", 3,
                ctx, userResponse, villages);

        Assertions.assertFalse(result);
    }

    @Test
    void populateChiefdomScopedVillagesIfNeeded_nullUserResponse_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);

        boolean result = invokePrivate("populateChiefdomScopedVillagesIfNeeded", 3,
                ctx, null,
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>());

        Assertions.assertFalse(result);
    }

    @Test
    void populateChiefdomScopedVillagesIfNeeded_noChiefdomAssignments_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);
        UserResponseDTO userResponse = new UserResponseDTO();
        userResponse.setChiefdoms(null);

        boolean result = invokePrivate("populateChiefdomScopedVillagesIfNeeded", 3,
                ctx, userResponse,
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>());

        Assertions.assertFalse(result);
    }

    @Test
    void populateChiefdomScopedVillagesIfNeeded_chiefdomsWithoutIds_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);
        UserResponseDTO userResponse = new UserResponseDTO();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO blank =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO();
        blank.setId(null);
        userResponse.setChiefdoms(List.of(blank));

        boolean result = invokePrivate("populateChiefdomScopedVillagesIfNeeded", 3,
                ctx, userResponse,
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>());

        Assertions.assertFalse(result);
    }

    @Test
    void populateChiefdomScopedVillagesIfNeeded_nullCountry_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);
        ctx.setCountry(null);
        UserResponseDTO userResponse = new UserResponseDTO();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO c =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO();
        c.setId(7L);
        userResponse.setChiefdoms(List.of(c));

        boolean result = invokePrivate("populateChiefdomScopedVillagesIfNeeded", 3,
                ctx, userResponse,
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>());

        Assertions.assertFalse(result);
    }

    @Test
    void populateChiefdomScopedVillagesIfNeeded_nonHeWithChiefdoms_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext("OTHER");
        UserResponseDTO userResponse = new UserResponseDTO();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO c =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO();
        c.setId(7L);
        userResponse.setChiefdoms(List.of(c));

        boolean result = invokePrivate("populateChiefdomScopedVillagesIfNeeded", 3,
                ctx, userResponse,
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>());

        Assertions.assertFalse(result);
    }

    @Test
    void populateChiefdomScopedVillagesIfNeeded_heWithEmptyApiResponse_usesScopedPath() {
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                UserContextHolder.getUserDto();
        UserResponseDTO userResponse = new UserResponseDTO();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO c =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO();
        c.setId(7L);
        userResponse.setChiefdoms(List.of(c));

        when(adminServiceApiInterface.getVillagesByChiefdomIds(any(), any(), eq(1L), eq(List.of(7L))))
                .thenReturn(List.of());

        Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages =
                new HashSet<>();
        boolean result = invokePrivate("populateChiefdomScopedVillagesIfNeeded", 3,
                ctx, userResponse, villages);

        Assertions.assertTrue(result);
        Assertions.assertTrue(villages.isEmpty());
    }

    @Test
    void populateChiefdomScopedVillagesIfNeeded_apiReturnsVillages_populatesAndReturnsTrue() {
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                UserContextHolder.getUserDto();
        UserResponseDTO userResponse = new UserResponseDTO();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO c =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO();
        c.setId(7L);
        userResponse.setChiefdoms(List.of(c));

        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v.setId(42L);
        when(adminServiceApiInterface.getVillagesByChiefdomIds(any(), any(), eq(1L), eq(List.of(7L))))
                .thenReturn(List.of(v));

        Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages = new HashSet<>();
        boolean result = invokePrivate("populateChiefdomScopedVillagesIfNeeded", 3,
                ctx, userResponse, villages);

        Assertions.assertTrue(result);
        Assertions.assertEquals(1, villages.size());
        Assertions.assertEquals(42L, villages.iterator().next().getId());
    }

    // -----------------------------------------------------------------------
    // populateHealthFacilityScopedVillagesIfNeeded
    // (UserContextDTO, UserResponseDTO, Set<VillageDTO>, List<HealthFacilityDTO>)
    // -----------------------------------------------------------------------

    @Test
    void populateHealthFacilityScopedVillagesIfNeeded_villagesAlreadyPopulated_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages = new HashSet<>();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO existing =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        existing.setId(1L);
        villages.add(existing);

        boolean result = invokePrivate("populateHealthFacilityScopedVillagesIfNeeded", 4,
                ctx, new UserResponseDTO(), villages, List.of());

        Assertions.assertFalse(result);
    }

    @Test
    void populateHealthFacilityScopedVillagesIfNeeded_userHasChiefdoms_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        UserResponseDTO userResponse = new UserResponseDTO();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO c =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.ChiefdomSummaryDTO();
        c.setId(7L);
        userResponse.setChiefdoms(List.of(c));

        boolean result = invokePrivate("populateHealthFacilityScopedVillagesIfNeeded", 4,
                ctx, userResponse,
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>(),
                List.of());

        Assertions.assertFalse(result);
    }

    @Test
    void populateHealthFacilityScopedVillagesIfNeeded_notChcp_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);

        boolean result = invokePrivate("populateHealthFacilityScopedVillagesIfNeeded", 4,
                ctx, new UserResponseDTO(),
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>(),
                List.of());

        Assertions.assertFalse(result);
    }

    @Test
    void populateHealthFacilityScopedVillagesIfNeeded_emptyTenantHealthFacilities_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);

        boolean result = invokePrivate("populateHealthFacilityScopedVillagesIfNeeded", 4,
                ctx, new UserResponseDTO(),
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>(),
                new ArrayList<HealthFacilityDTO>());

        Assertions.assertFalse(result);
    }

    @Test
    void populateHealthFacilityScopedVillagesIfNeeded_nullTenantHealthFacilities_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);

        boolean result = invokePrivate("populateHealthFacilityScopedVillagesIfNeeded", 4,
                ctx, new UserResponseDTO(),
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>(),
                null);

        Assertions.assertFalse(result);
    }

    @Test
    void populateHealthFacilityScopedVillagesIfNeeded_healthFacilityWithNullLinkedVillages_usesScopedPath() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        HealthFacilityDTO hf = new HealthFacilityDTO();
        hf.setLinkedVillages(null);

        boolean result = invokePrivate("populateHealthFacilityScopedVillagesIfNeeded", 4,
                ctx, new UserResponseDTO(),
                new HashSet<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO>(),
                List.of(hf));

        Assertions.assertTrue(result);
    }

    @Test
    void populateHealthFacilityScopedVillagesIfNeeded_healthFacilityWithLinkedVillages_populates() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v.setId(11L);
        HealthFacilityDTO hf = new HealthFacilityDTO();
        hf.setLinkedVillages(List.of(v));

        Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages = new HashSet<>();
        boolean result = invokePrivate("populateHealthFacilityScopedVillagesIfNeeded", 4,
                ctx, new UserResponseDTO(), villages, List.of(hf));

        Assertions.assertTrue(result);
        Assertions.assertEquals(1, villages.size());
        Assertions.assertEquals(11L, villages.iterator().next().getId());
    }

    // -----------------------------------------------------------------------
    // setScopedVillagesAndSubVillages
    // -----------------------------------------------------------------------

    @Test
    void setScopedVillagesAndSubVillages_emptyVillageIds_doesNotFetchSubVillages() {
        TestDataProvider.getStaticMock();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                UserContextHolder.getUserDto();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v.setId(1L);
        Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages = new HashSet<>();
        villages.add(v);

        UserResponseDTO userResponse = new UserResponseDTO();
        userResponse.setVillages(null);
        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();

        invokePrivate("setScopedVillagesAndSubVillages", 5,
                response, ctx, userResponse, villages, List.of());

        Assertions.assertNotNull(response.getVillages());
        Assertions.assertEquals(1, response.getVillages().size());
        Assertions.assertEquals(1L, response.getVillages().get(0).getId());
        assertNull(response.getSubVillages());
        org.mockito.Mockito.verify(adminServiceApiInterface,
                        org.mockito.Mockito.never())
                .getSubVillagesByVillageIds(any(), any(), any());
        Assertions.assertNotNull(userResponse.getVillages());
    }

    @Test
    void setScopedVillagesAndSubVillages_withVillageIds_fetchesSubVillages() {
        TestDataProvider.getStaticMock();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                UserContextHolder.getUserDto();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v1 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v1.setId(10L);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v2 =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v2.setId(20L);
        Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages = new HashSet<>();
        villages.add(v1);
        villages.add(v2);

        UserResponseDTO userResponse = new UserResponseDTO();
        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();

        SubVillageDTO sub = new SubVillageDTO();
        sub.setId(101L);
        when(adminServiceApiInterface.getSubVillagesByVillageIds(any(), any(), anyList()))
                .thenReturn(Map.of(10L, List.of(sub), 20L, List.of()));

        invokePrivate("setScopedVillagesAndSubVillages", 5,
                response, ctx, userResponse, villages, List.of(10L, 20L));

        Assertions.assertNotNull(response.getVillages());
        Assertions.assertEquals(2, response.getVillages().size());
        Assertions.assertNotNull(response.getSubVillages());
        Assertions.assertEquals(1, response.getSubVillages().size());
        Assertions.assertEquals(101L, response.getSubVillages().get(0).getId());
    }

    @Test
    void setScopedVillagesAndSubVillages_userResponseAlreadyHasVillages_notOverwritten() {
        TestDataProvider.getStaticMock();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                UserContextHolder.getUserDto();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO existing =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        existing.setId(99L);
        UserResponseDTO userResponse = new UserResponseDTO();
        userResponse.setVillages(List.of(existing));

        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO scoped =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        scoped.setId(33L);
        Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages = new HashSet<>();
        villages.add(scoped);
        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();

        invokePrivate("setScopedVillagesAndSubVillages", 5,
                response, ctx, userResponse, villages, List.of());

        Assertions.assertEquals(1, response.getVillages().size());
        Assertions.assertEquals(33L, response.getVillages().get(0).getId());
        Assertions.assertEquals(1, userResponse.getVillages().size());
        Assertions.assertEquals(99L, userResponse.getVillages().get(0).getId());
    }

    @Test
    void setScopedVillagesAndSubVillages_subVillagesApiReturnsEmptyMap_responseUntouched() {
        TestDataProvider.getStaticMock();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                UserContextHolder.getUserDto();
        com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO v =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO();
        v.setId(1L);
        Set<com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO> villages = new HashSet<>();
        villages.add(v);
        UserResponseDTO userResponse = new UserResponseDTO();
        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();

        when(adminServiceApiInterface.getSubVillagesByVillageIds(any(), any(), eq(List.of(1L))))
                .thenReturn(Map.of());

        invokePrivate("setScopedVillagesAndSubVillages", 5,
                response, ctx, userResponse, villages, List.of(1L));

        Assertions.assertNotNull(response.getVillages());
        assertNull(response.getSubVillages());
    }

    // -----------------------------------------------------------------------
    // isHe / isChcp role helpers
    // -----------------------------------------------------------------------

    @Test
    void isHe_userWithHeRole_returnsTrue() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);
        boolean result = invokePrivate("isHe", 1, ctx);
        Assertions.assertTrue(result);
    }

    @Test
    void isHe_userWithOtherRole_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext("OTHER");
        boolean result = invokePrivate("isHe", 1, ctx);
        Assertions.assertFalse(result);
    }

    @Test
    void isChcp_userWithChcpRole_returnsTrue() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        boolean result = invokePrivate("isChcp", 1, ctx);
        Assertions.assertTrue(result);
    }

    @Test
    void isChcp_userWithOtherRole_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext("OTHER");
        boolean result = invokePrivate("isChcp", 1, ctx);
        Assertions.assertFalse(result);
    }

    @Test
    void isHe_userWithNullRoles_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO();
        ctx.setRoles(null);
        boolean result = invokePrivate("isHe", 1, ctx);
        Assertions.assertFalse(result);
    }

    // -----------------------------------------------------------------------
    // isTelecounselor role helper
    // -----------------------------------------------------------------------

    @Test
    void isTelecounselor_userWithTechnicalTelecounselorRole_returnsTrue() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_TECHNICAL_TELECOUNSELOR);
        boolean result = invokePrivate("isTelecounselor", 1, ctx);
        Assertions.assertTrue(result);
    }

    @Test
    void isTelecounselor_userWithNonTechnicalTelecounselorRole_returnsTrue() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR);
        boolean result = invokePrivate("isTelecounselor", 1, ctx);
        Assertions.assertTrue(result);
    }

    @Test
    void isTelecounselor_userWithOtherRole_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                buildUserContext(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE);
        boolean result = invokePrivate("isTelecounselor", 1, ctx);
        Assertions.assertFalse(result);
    }

    @Test
    void isTelecounselor_userWithNullRoles_returnsFalse() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO ctx =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO();
        ctx.setRoles(null);
        boolean result = invokePrivate("isTelecounselor", 1, ctx);
        Assertions.assertFalse(result);
    }

}
