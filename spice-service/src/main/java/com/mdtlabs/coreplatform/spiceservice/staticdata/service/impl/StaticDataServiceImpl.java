package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import java.util.*;
import tools.jackson.databind.json.JsonMapper;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_FIELD_ORGANIZER;
import static com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE;
import static com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_PROGRAM_ORGANIZER;
import static com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SHASTIYA_KORMI;
import static com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_HE;
import static com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP;
import static com.mdtlabs.coreplatform.commonservice.common.Constants.UPAZILA_HEALTH_COMPLEX;

import com.mdtlabs.coreplatform.commonservice.common.contexts.AppTypesContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.*;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RegionCustomizationDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.common.model.CultureValues;
import com.mdtlabs.coreplatform.spiceservice.common.model.Message;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MessageRepository;
import org.json.JSONArray;
import org.json.JSONObject;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.CountryCustomization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.WorkflowCustomization;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiseaseCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowManifestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FrequencyDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NearestHealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaFormDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticMetaDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO.NCDFromDTO;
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
import com.mdtlabs.coreplatform.spiceservice.common.model.HealthFacilityWorkflowItem;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.HealthFacilityWorkflowItemRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.FacilityManifestFilter;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.RiskBandService;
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
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.FormMetaService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.PublishedFormVersions;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowBuilderFeature;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import com.mdtlabs.coreplatform.spiceservice.featureflag.FeatureFlagService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuDTO;

/**
 * <p>
 * This service implements the static data service and is responsible for
 * implementing business logic needed to get meta data related to the service.
 * </p>
 */
@Service
public class StaticDataServiceImpl implements StaticDataService {

    private ModelMapper modelMapper = new ModelMapper();

    private final FormMetaRepository formMetaRepository;

    private final AdminServiceApiInterface adminServiceApiInterface;

    private final UserServiceApiInterface userServiceApiInterface;

    private final MenuRepository menuRepository;

    private final ClinicalWorkflowManifestRepository clinicalWorkflowManifestRepository;

    private final RiskBandService riskBandService;
    /** UHIS-3826: the published version of each form sent to the phone (none when not wired, e.g. in unit tests). */
    private PublishedFormVersions publishedFormVersions;

    private static final String WORKFLOWS_MENU_ITEM = "WORKFLOWS";

    /** Whether the Workflow Builder is on (not wired in unit tests). */
    private WorkflowBuilderFeature workflowBuilder;
    private HealthFacilityWorkflowItemRepository facilityItemRepository;

    private final MetaRepository metaRepository;

    private final SymptomRepository symptomRepository;

    private final PresentingComplaintsRepository presentingComplaintsRepository;

    private final SystemicExaminationRepository systemicExaminationRepository;

    private final DiseaseCategoryRepository diseaseCategoryRepository;

    private final DiagnosisRepository diagnosisRepository;

    private final ExaminationRepository examinationRepository;

    private final RedisTemplate<String, Map<String, List<MetaDataDTO>>> redisTemplate;

    private final ObstetricExaminationRepository obstetricExaminationRepository;

    private final DosageFrequencyRepository dosageFrequencyRepository;

    private final FrequencyTypeRepository frequencyTypeRepository;

    private final ComorbidityRepository comorbidityRepository;

    private final ComplaintsRepository complaintsRepository;

    private final ComplicationRepository complicationRepository;

    private final CultureRepository cultureRepository;

    private final CurrentMedicationRepository currentMedicationRepository;

    private final DosageFormRepository dosageFormRepository;

    private final FrequencyRepository frequencyRepository;

    private final LifestyleRepository lifestyleRepository;

    private final MedicalComplianceRepository medicalComplianceRepository;

    private final ModelQuestionsRepository modelQuestionsRepository;

    private final NutritionLifestyleRepository nutritionLifestyleRepository;

    private final PhysicalExaminationRepository physicalExaminationRepository;

    private final ReasonRepository reasonRepository;

    private final RiskAlgorithmRepository riskAlgorithmRepository;

    private final UnitRepository unitRepository;

    private final FormMetaService formMetaService;

    private final MessageRepository messageRepository;

    @Autowired
    public StaticDataServiceImpl(ComorbidityRepository comorbidityRepository,
                                 ComplaintsRepository complaintsRepository,
                                 ComplicationRepository complicationRepository,
                                 CultureRepository cultureRepository,
                                 CurrentMedicationRepository currentMedicationRespository,
                                 DiagnosisRepository diagnosisRepository,
                                 DosageFormRepository dosageFormRepository,
                                 DosageFrequencyRepository dosageFrequencyRepository,
                                 FrequencyRepository frequencyRepository,
                                 LifestyleRepository lifestyleRepository,
                                 MedicalComplianceRepository medicalComplianceRepository,
                                 ModelQuestionsRepository modelQuestionsRepository,
                                 NutritionLifestyleRepository nutritionLifestyleRepository,
                                 PhysicalExaminationRepository physicalExaminationRepository,
                                 ReasonRepository reasonRepository,
                                 RiskAlgorithmRepository riskAlgorithmRepository,
                                 SymptomRepository symptomRepository,
                                 UnitRepository unitRepository,
                                 FrequencyTypeRepository frequencyTypeRepository,
                                 AdminServiceApiInterface adminServiceApiInterface,
                                 FormMetaRepository formMetaRepository,
                                 UserServiceApiInterface userServiceApiInterface,
                                 MenuRepository menuRepository,
                                 ClinicalWorkflowManifestRepository clinicalWorkflowManifestRepository,
                                 PresentingComplaintsRepository presentingComplaintsRepository,
                                 SystemicExaminationRepository systemicExaminationRepository,
                                 DiseaseCategoryRepository diseaseCategoryRepository,
                                 ExaminationRepository examinationRepository,
                                 RedisTemplate<String, Map<String, List<MetaDataDTO>>> redisTemplate,
                                 ObstetricExaminationRepository obstetricExaminationRepository,
                                 MetaRepository metaRepository, FormMetaService formMetaService,
                                 MessageRepository messageRepository,
                                 RiskBandService riskBandService, FeatureFlagService featureFlagService) {
        this.riskBandService = riskBandService;
        this.featureFlagService = featureFlagService;
        this.formMetaRepository = formMetaRepository;
        this.userServiceApiInterface = userServiceApiInterface;
        this.menuRepository = menuRepository;
        this.clinicalWorkflowManifestRepository = clinicalWorkflowManifestRepository;
        this.presentingComplaintsRepository = presentingComplaintsRepository;
        this.systemicExaminationRepository = systemicExaminationRepository;
        this.diseaseCategoryRepository = diseaseCategoryRepository;
        this.examinationRepository = examinationRepository;
        this.redisTemplate = redisTemplate;
        this.obstetricExaminationRepository = obstetricExaminationRepository;
        this.comorbidityRepository = comorbidityRepository;
        this.complaintsRepository = complaintsRepository;
        this.complicationRepository = complicationRepository;
        this.cultureRepository = cultureRepository;
        this.currentMedicationRepository = currentMedicationRespository;
        this.diagnosisRepository = diagnosisRepository;
        this.dosageFormRepository = dosageFormRepository;
        this.dosageFrequencyRepository = dosageFrequencyRepository;
        this.frequencyRepository = frequencyRepository;
        this.lifestyleRepository = lifestyleRepository;
        this.medicalComplianceRepository = medicalComplianceRepository;
        this.modelQuestionsRepository = modelQuestionsRepository;
        this.nutritionLifestyleRepository = nutritionLifestyleRepository;
        this.physicalExaminationRepository = physicalExaminationRepository;
        this.reasonRepository = reasonRepository;
        this.riskAlgorithmRepository = riskAlgorithmRepository;
        this.symptomRepository = symptomRepository;
        this.unitRepository = unitRepository;
        this.frequencyTypeRepository = frequencyTypeRepository;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.metaRepository = metaRepository;
        this.formMetaService = formMetaService;
        this.messageRepository = messageRepository;
    }

    private final FeatureFlagService featureFlagService;

    @Value("${app.smart-anc}")
    private Boolean isSmartAnc;

    @Value("${app.version-code}")
    private int appVersionCode;

    @Value("${app.retry-call-attempts:5}")
    private Integer retryAttempts;

    @Value("${app.followup.retry-attempts.screening:3}")
    private int screeningRetryAttempts;

    @Value("${app.followup.retry-attempts.overdue:3}")
    private int overdueRetryAttempts;

    @Value("${app.followup.retry-attempts.missed-visit:3}")
    private int missedVisitRetryAttempts;

    @Value("${app.followup.retry-attempts.lost-to:3}")
    private int lostToRetryAttempts;

    @Value("${app.version-check-exempt-users}")
    private String versionCheckExemptUsers;

    /**
     * {@inheritDoc}
     */
    public StaticUserDataResponseDTO getUserStaticData() {
        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();
        UserContextDTO userDTO = UserContextHolder.getUserDto();
        Long tenantId = UserSelectedTenantContextHolder.get();

        // Capture ThreadLocal-based values on the calling thread before spawning async tasks.
        String authToken = CommonUtil.getAuthToken();
        String client = userDTO.getClient();
        String commonClient = CommonUtil.getClient();
        Long userId = userDTO.getId();
        Long countryId = userDTO.getCountry().getId();
        List<Long> orgIds = userDTO.getOrganizationIds().stream().toList();

        // Wave 1: fire all independent Feign calls in parallel.
        // ① tenant health facilities, ③ user villages, ⑦ peer supervisor — no dependencies on each other.
        CompletableFuture<List<HealthFacilityDTO>> tenantHfFuture = CompletableFuture.supplyAsync(
                withInternalAssertion(() -> adminServiceApiInterface.getHealthFacilitiesByTenants(authToken, client, orgIds)));
        CompletableFuture<UserResponseDTO> userVillagesFuture = CompletableFuture.supplyAsync(
                withInternalAssertion(() -> {
                    ResponseEntity<UserResponseDTO> resp = userServiceApiInterface.getUserVillages(authToken, client, userId);
                    return resp == null ? null : resp.getBody();
                }));
        CompletableFuture<UserResponseDTO> supervisorFuture = CompletableFuture.supplyAsync(
                withInternalAssertion(() -> userServiceApiInterface.getPeerSupervisorsByUserId(authToken, client, userId)));

        // Local DB work while Wave 1 Feign calls are in flight.
        List<Culture> cultures = cultureRepository.findByIsDeletedFalseAndIsActiveTrue();
        populateLocalStaticMetadata(response, userDTO);

        // Join Wave 1.
        List<HealthFacilityDTO> tenantHealthFacilities = tenantHfFuture.join();
        UserResponseDTO userResponse = userVillagesFuture.join();
        if (userResponse == null) {
            throw new SpiceValidation(1009);
        }

        // Set cultures here — needs AppTypesContextHolder which is ThreadLocal (main thread only).
        response.setCultures(cultures.stream()
                .filter(culture -> AppTypesContextHolder.get().stream().anyMatch(culture.getAppTypes()::contains))
                .toList());

        // Telecounselor roles have no health-facility/village allocation — they're scoped to
        // assigned districts/divisions instead, so the HF/village pipeline below doesn't apply.
        if (isTelecounselor(userDTO)) {
            populateGeoDataForTelecounselor(response, userResponse, authToken, client, tenantId, countryId);
            userResponse.setSupervisor(supervisorFuture.join());
            response.setUserProfile(userResponse);
            response.setSmartAncEnabled(isSmartAnc);
            response.setAppTypes(AppTypesContextHolder.get());
            response.setRemainingAttemptsCount(retryAttempts);
            response.setRemainingAttemptsCountByType(buildRemainingAttemptsCountByType());
            response.setFeatures(featureFlagService.getEnabledFeatures(userDTO));
            return response;
        }

        // Optimization: derive workflow facilities by filtering tenantHealthFacilities by tenantId,
        // eliminating the duplicate getHealthFacilitiesByTenants(selectedTenant) call.
        Set<Long> workflowIds = collectWorkflowIds(
                tenantHealthFacilities.stream().filter(hf -> tenantId.equals(hf.getTenantId())).toList(), userDTO);

        Set<VillageDTO> villages = new HashSet<>();
        populateDefaultHealthFacilityAndVillages(tenantHealthFacilities, tenantId, response, villages, userDTO);
        if (Objects.isNull(response.getDefaultHealthFacility())) {
            if (isChiefdomScopedRole(userDTO)) {
                response.setDefaultHealthFacility(
                        resolveDefaultHealthFacilityForChiefdomScopedRole(userResponse, authToken, client));
            } else {
                throw new SpiceValidation(1009);
            }
        }

        // Scoped fallbacks for roles with no direct village allocation and no HF-linked
        // villages from populateDefaultHealthFacilityAndVillages (SK/Nurse path):
        //   - chiefdom-scoped: HE users whose scope is user_chiefdom rows.
        //   - facility-scoped: CHCP users whose scope is their tenant HFs' linkedVillages.
        // Both helpers short-circuit when villages have already been populated, so
        // every other role's behavior is unchanged. When a scoped path applies but resolves
        // zero villages, the scoped setter still runs so non-COMMUNITY apps do not fall
        // back to country-wide village lists.
        boolean scopedFallback = populateChiefdomScopedVillagesIfNeeded(userDTO, userResponse, villages)
                || populateHealthFacilityScopedVillagesIfNeeded(userDTO, userResponse, villages, tenantHealthFacilities);
        List<Long> villageIds = resolveVillageIds(userResponse, villages);
        List<Long> facilityIds = tenantHealthFacilities.stream().map(HealthFacilityDTO::getId).toList();

        populateWave2GeoAndPrograms(response, new Wave2GeoContext(authToken, client, commonClient, tenantId,
                countryId, villageIds, facilityIds, workflowIds, tenantHealthFacilities));
        applyVillagesForUserScope(response, userDTO, userResponse, scopedFallback, villages, villageIds);

        populateShasthyaKormisIfProgramOrFieldOrganizer(response, userDTO, userResponse, tenantId);
        populateShasthyaShebikas(response, userDTO, userResponse, tenantId);
        filterOrganizerShasthyaHierarchyByAllowedVillages(response, userDTO, userResponse);
        populateFacilityChiefdomGeoDataForNurse(response, userDTO);
        // Must run after the nurse geo step: nearest facilities follow response.chiefdoms, which for a
        // Nurse is every upazila of the district (UHIS-3524). No step in between changes chiefdoms for other roles.
        setNearestHealthFacilitiesForUser(response, userDTO, authToken, client);
        filterOtherServicesFromHealthFacilities(response, userDTO);

        // supervisorFuture was fired in Wave 1 — by this point it is already complete.
        userResponse.setSupervisor(supervisorFuture.join());
        response.setUserProfile(userResponse);
        response.setSmartAncEnabled(isSmartAnc);
        response.setAppTypes(AppTypesContextHolder.get());
        response.setRemainingAttemptsCount(retryAttempts);
        response.setRemainingAttemptsCountByType(buildRemainingAttemptsCountByType());
        response.setFeatures(featureFlagService.getEnabledFeatures(userDTO));
        return response;
    }

    /**
     * Builds the per-follow-up-type call retry limits for the mobile app.
     *
     * @return map of follow-up list type to its retry limit, in a fixed order
     */
    private Map<String, Integer> buildRemainingAttemptsCountByType() {
        Map<String, Integer> attempts = new LinkedHashMap<>();
        attempts.put(Constants.SCREENED, screeningRetryAttempts);
        attempts.put(Constants.OVERDUE, overdueRetryAttempts);
        attempts.put(Constants.MISSED_VISIT, missedVisitRetryAttempts);
        attempts.put(Constants.LTF, lostToRetryAttempts);
        return attempts;
    }

    /**
     * Wraps {@code supplier} so the calling thread's {@link InternalAssertionContextHolder} value -
     * captured here, before handing off to the executor - is set on the pool thread that actually runs
     * it. Plain {@code ThreadLocal}s (this one included) do not propagate across the executor boundary
     * on their own, so without this every admin-service/user-service Feign call issued from inside a
     * {@code CompletableFuture.supplyAsync(...)} would silently drop {@code X-Internal-Assertion} and
     * fall back to the legacy full-token-validate path, same as {@code authToken}/{@code client} are
     * already captured into locals for the same reason.
     */
    private static <T> Supplier<T> withInternalAssertion(Supplier<T> supplier) {
        String internalAssertion = InternalAssertionContextHolder.get();
        return () -> {
            InternalAssertionContextHolder.set(internalAssertion);
            try {
                return supplier.get();
            } finally {
                InternalAssertionContextHolder.clear();
            }
        };
    }

    private void populateLocalStaticMetadata(StaticUserDataResponseDTO response, UserContextDTO userDTO) {
        response.setIdentityTypes(Constants.CLIENT_IDENTITY_TYPES);
        response.setConsentForm(getConsentForm());
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        response.setFrequency(modelMapper.map(
                metaRepository.findByCategoryAndIsDeletedFalseAndIsActiveTrue(Constants.MEDICATION_FREQUENCY),
                new TypeToken<List<FrequencyDTO>>() {}.getType()));
        List<Meta> instructionMeta = metaRepository.findByCategoryAndIsDeletedFalseAndIsActiveTrue(
                Constants.MEDICATION_INSTRUCTION);
        response.setMedicationInstructions(instructionMeta.isEmpty()
                ? new ArrayList<>()
                : instructionMeta.stream().map(Meta::getName).toList());
        response.setMenu(getUserMenus(userDTO.getRoles().stream().toList(),
                Objects.isNull(userDTO.getCountry()) ? null : userDTO.getCountry().getId()));
    }

    private record Wave2GeoContext(String authToken, String client, String commonClient, Long tenantId,
            Long countryId, List<Long> villageIds, List<Long> facilityIds, Set<Long> workflowIds,
            List<HealthFacilityDTO> tenantHealthFacilities) {
    }

    private void populateWave2GeoAndPrograms(StaticUserDataResponseDTO response, Wave2GeoContext context) {
        CompletableFuture<List<VillageDTO>> geoVillagesFuture = context.villageIds().isEmpty()
                ? CompletableFuture.completedFuture(List.of())
                : CompletableFuture.supplyAsync(
                        withInternalAssertion(() -> adminServiceApiInterface.getVillageByIds(
                                context.authToken(), context.client(), context.villageIds())));
        var programsFuture = CompletableFuture.supplyAsync(
                withInternalAssertion(() -> adminServiceApiInterface.getPrograms(
                        context.authToken(), context.commonClient(), context.facilityIds())));

        List<VillageDTO> geoVillages = geoVillagesFuture.join();
        if (geoVillages == null || geoVillages.isEmpty()) {
            response.setDistricts(List.of());
            response.setChiefdoms(List.of());
        } else {
            populateDistrictsAndChiefdomsFromGeoVillages(
                    response, context.tenantId(), context.countryId(), geoVillages);
        }
        response.setPrograms(programsFuture.join());
        response.setWorkflowIds(context.workflowIds());
        response.setUserHealthFacilities(context.tenantHealthFacilities());
    }

    private void setNearestHealthFacilitiesForUser(StaticUserDataResponseDTO response, UserContextDTO userDTO,
            String authToken, String client) {
        List<HealthFacilityDTO> healthFacilities;
        if (isHe(userDTO)) {
            healthFacilities = List.of();
        } else {
            List<Long> chiefdomIdsForNearest = resolveChiefdomIdsForNearestFacilities(response);
            healthFacilities = chiefdomIdsForNearest.isEmpty()
                    ? List.of()
                    : adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(
                            authToken, client, chiefdomIdsForNearest);
        }
        response.setNearestHealthFacilities(toNearestHealthFacilityDTOs(healthFacilities));
    }

    private void applyVillagesForUserScope(StaticUserDataResponseDTO response, UserContextDTO userDTO,
            UserResponseDTO userResponse, boolean scopedFallback, Set<VillageDTO> villages, List<Long> villageIds) {
        if (scopedFallback) {
            setScopedVillagesAndSubVillages(response, userDTO, userResponse, villages, villageIds);
        } else {
            setVillagesAndSubVillages(response, userDTO, userResponse, villageIds);
        }
    }

    /**
     * For nurse users, scopes chiefdoms (upazilas), villages (unions) and sub-villages to the
     * district of the chiefdom their default health facility is directly linked to, instead of the
     * facility's manually linked villages, so the Nurse can search other upazilas of the same
     * district in My Patient (UHIS-3524).
     * <p>
     * The Nurse's own upazila is listed first with {@code isDefault=true}; the other upazilas of the
     * district follow, sorted by name, with {@code isDefault=false}. When the district cannot be
     * resolved, only the Nurse's own upazila and its unions/villages are returned (previous behaviour).
     * </p>
     */
    private void populateFacilityChiefdomGeoDataForNurse(StaticUserDataResponseDTO response, UserContextDTO userDTO) {
        if (!isNurse(userDTO)) {
            return;
        }
        HealthFacilityDTO.ChiefdomDTO ownChiefdom = response.getDefaultHealthFacility().getChiefdom();
        if (Objects.isNull(ownChiefdom)) {
            return;
        }
        List<HealthFacilityDTO.ChiefdomDTO> districtChiefdoms = getDistrictChiefdomsForNurse(ownChiefdom, userDTO);
        Map<String, Long> geoFilter = districtChiefdoms.size() > 1
                ? Map.of(Constants.DISTRICT_ID, ownChiefdom.getDistrictId())
                : Map.of(Constants.CHIEFDOM_ID, ownChiefdom.getId());
        response.setChiefdoms(districtChiefdoms);
        response.setVillages(adminServiceApiInterface.getVillageByDistrict(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), geoFilter));
        response.setSubVillages(adminServiceApiInterface.getSubVillageByDistrict(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), geoFilter));
    }

    /**
     * Resolves every upazila of the Nurse's district, own upazila first ({@code isDefault=true}) and
     * the rest sorted by name ({@code isDefault=false}). Falls back to just the own upazila when its
     * district is unknown or the lookup returns nothing.
     * <p>
     * The own upazila is always a copy, never the default health facility's chiefdom instance, so
     * {@code defaultHealthFacility.chiefdom} in the response does not pick up the flag.
     * </p>
     */
    private List<HealthFacilityDTO.ChiefdomDTO> getDistrictChiefdomsForNurse(HealthFacilityDTO.ChiefdomDTO ownChiefdom,
            UserContextDTO userDTO) {
        List<HealthFacilityDTO.ChiefdomDTO> fetched = null;
        Long countryId = Objects.isNull(userDTO.getCountry()) ? null : userDTO.getCountry().getId();
        if (Objects.nonNull(ownChiefdom.getDistrictId()) && Objects.nonNull(countryId)) {
            fetched = adminServiceApiInterface.getChiefdomsByDistrictIds(CommonUtil.getAuthToken(),
                    UserSelectedTenantContextHolder.get(), countryId, List.of(ownChiefdom.getDistrictId()));
        }
        List<HealthFacilityDTO.ChiefdomDTO> others = Objects.isNull(fetched) ? List.of() : fetched.stream()
                .filter(Objects::nonNull)
                .filter(chiefdom -> Objects.nonNull(chiefdom.getId()) && !chiefdom.getId().equals(ownChiefdom.getId()))
                .sorted(Comparator.comparing(HealthFacilityDTO.ChiefdomDTO::getName,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
        List<HealthFacilityDTO.ChiefdomDTO> chiefdoms = new ArrayList<>();
        chiefdoms.add(copyChiefdomWithDefaultFlag(ownChiefdom, Boolean.TRUE));
        others.forEach(chiefdom -> chiefdoms.add(copyChiefdomWithDefaultFlag(chiefdom, Boolean.FALSE)));
        return chiefdoms;
    }

    private HealthFacilityDTO.ChiefdomDTO copyChiefdomWithDefaultFlag(HealthFacilityDTO.ChiefdomDTO source,
            Boolean isDefault) {
        HealthFacilityDTO.ChiefdomDTO copy = new HealthFacilityDTO.ChiefdomDTO();
        copy.setId(source.getId());
        copy.setName(source.getName());
        copy.setCode(source.getCode());
        copy.setCountryId(source.getCountryId());
        copy.setDistrictId(source.getDistrictId());
        copy.setIsDistrictChiefdom(source.getIsDistrictChiefdom());
        copy.setIsDefault(isDefault);
        return copy;
    }

    private Set<Long> collectWorkflowIds(List<HealthFacilityDTO> workflowHealthFacilities, UserContextDTO userDTO) {
        boolean isShasthyaKormi = isShasthyaKormi(userDTO);
        Set<Long> workflowIds = new HashSet<>();
        for (HealthFacilityDTO healthFacility : workflowHealthFacilities) {
            healthFacility.getClinicalWorkflows().stream()
                    .filter(workflow -> isShasthyaKormi
                            || !Constants.OTHER_SERVICES_WORKFLOW_NAME.equalsIgnoreCase(workflow.getWorkflowName()))
                    .map(BaseEntity::getId)
                    .forEach(workflowIds::add);
            if (Objects.nonNull(healthFacility.getCustomizedWorkflows())) {
                workflowIds.addAll(healthFacility.getCustomizedWorkflows().stream().map(BaseEntity::getId).toList());
            }
        }
        return workflowIds;
    }

    private void populateDefaultHealthFacilityAndVillages(List<HealthFacilityDTO> tenantHealthFacilities,
            Long tenantId, StaticUserDataResponseDTO response, Set<VillageDTO> villages, UserContextDTO userDTO) {
        for (HealthFacilityDTO healthFacility : tenantHealthFacilities) {
            if (tenantId.equals(healthFacility.getTenantId())) {
                response.setDefaultHealthFacility(healthFacility);
            }
            if (isShasthyaKormi(userDTO) || isNurse(userDTO)) {
                villages.addAll(healthFacility.getLinkedVillages());
            }
        }
    }

    private List<Long> distinctNonNullVillageIds(Collection<VillageDTO> villages) {
        if (villages == null || villages.isEmpty()) {
            return Collections.emptyList();
        }
        return villages.stream()
                .map(VillageDTO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private List<VillageDTO> deduplicateVillagesById(List<VillageDTO> villagesFromApi, List<Long> villageIds) {
        if (villagesFromApi == null || villagesFromApi.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, VillageDTO> uniqueVillageMap = new HashMap<>();
        for (VillageDTO village : villagesFromApi) {
            if (village == null || village.getId() == null) {
                continue;
            }
            uniqueVillageMap.put(village.getId(), village);
        }
        // Preserve order based on villageIds
        if (villageIds != null && !villageIds.isEmpty()) {
            return villageIds.stream()
                    .map(uniqueVillageMap::get)
                    .filter(Objects::nonNull)
                    .toList();
        }
        // Fallback if no ordering available
        return new ArrayList<>(uniqueVillageMap.values());
    }

    private List<Long> resolveVillageIds(UserResponseDTO userResponse, Set<VillageDTO> villages) {
        if (userResponse == null || userResponse.getVillages() == null || userResponse.getVillages().isEmpty()) {
            return distinctNonNullVillageIds(villages);
        }

        return distinctNonNullVillageIds(userResponse.getVillages());
    }

    /**
     * Loads districts and chiefdoms for static data from admin, limited to IDs present on the user's villages.
     */
    /**
     * Chiefdom ids for nearest-facility lookup: from user-scoped {@code response.getChiefdoms()}, else default HF chiefdom.
     */
    private List<Long> resolveChiefdomIdsForNearestFacilities(StaticUserDataResponseDTO response) {
        if (response.getChiefdoms() != null && !response.getChiefdoms().isEmpty()) {
            return response.getChiefdoms().stream()
                    .map(HealthFacilityDTO.ChiefdomDTO::getId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
        }
        HealthFacilityDTO defaultHf = response.getDefaultHealthFacility();
        if (defaultHf != null && defaultHf.getChiefdom() != null && defaultHf.getChiefdom().getId() != null) {
            return List.of(defaultHf.getChiefdom().getId());
        }
        return List.of();
    }

    private void populateDistrictsAndChiefdomsFromGeoVillages(StaticUserDataResponseDTO response, Long tenantId,
            Long countryId, List<VillageDTO> geoVillages) {
        Set<Long> districtIds = new LinkedHashSet<>();
        Set<Long> chiefdomIds = new LinkedHashSet<>();
        for (VillageDTO v : geoVillages) {
            if (v == null) {
                continue;
            }
            if (v.getDistrictId() != null) {
                districtIds.add(v.getDistrictId());
            }
            if (v.getChiefdomId() != null) {
                chiefdomIds.add(v.getChiefdomId());
            }
        }
        response.setDistricts(adminServiceApiInterface.getDistrictsByIds(
                CommonUtil.getAuthToken(), tenantId, countryId, new ArrayList<>(districtIds)));
        response.setChiefdoms(adminServiceApiInterface.getChiefdomsByIds(
                CommonUtil.getAuthToken(), tenantId, countryId, new ArrayList<>(chiefdomIds)));
    }

    /**
     * Telecounselor roles are scoped to assigned districts and divisions rather than a health
     * facility or village allocation — sets exactly the districts/divisions assigned to the user
     * plus all chiefdoms under those districts, and resolves the default health facility as the
     * first District Hospital in the assigned districts.
     */
    private void populateGeoDataForTelecounselor(StaticUserDataResponseDTO response, UserResponseDTO userResponse,
            String authToken, String client, Long tenantId, Long countryId) {
        List<Long> districtIds = userResponse.getDistricts() == null
                ? List.of()
                : userResponse.getDistricts().stream()
                        .filter(Objects::nonNull)
                        .map(DistrictSummaryDTO::getId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList();

        response.setDistricts(districtIds.isEmpty()
                ? List.of()
                : adminServiceApiInterface.getDistrictsByIds(authToken, tenantId, countryId, districtIds));
        response.setChiefdoms(districtIds.isEmpty()
                ? List.of()
                : adminServiceApiInterface.getChiefdomsByDistrictIds(authToken, tenantId, countryId, districtIds));
        response.setDivisions(userResponse.getDivisions() == null ? List.of() : userResponse.getDivisions());
        response.setDefaultHealthFacility(
                resolveDefaultHealthFacilityForTelecounselor(authToken, client, districtIds));
    }

    /**
     * Resolves the default health facility for a Telecounselor user: picks the first District
     * Hospital found among the facilities in the user's assigned districts. Returns {@code null}
     * if no districts are assigned or none of the facilities matches.
     */
    private HealthFacilityDTO resolveDefaultHealthFacilityForTelecounselor(String authToken, String client,
            List<Long> districtIds) {
        if (districtIds.isEmpty()) {
            return null;
        }
        return adminServiceApiInterface.getHealthFacilitiesByDistrictIds(authToken, client, districtIds).stream()
                .filter(facility -> UPAZILA_HEALTH_COMPLEX.equalsIgnoreCase(facility.getType()))
                .findFirst()
                .orElse(null);
    }

    private void setVillagesAndSubVillages(StaticUserDataResponseDTO response, UserContextDTO userDTO,
                                           UserResponseDTO userResponse, List<Long> villageIds) {

        if (isProgramOrFieldOrganizer(userDTO)) {
            setOrganizerScopedVillagesAndSubVillages(response, userDTO, userResponse);
            return;
        }

        if (Constants.COMMUNITY.equals(SelectedAppTypeContextHolder.get())) {

            // Fetch villages by IDs
            List<VillageDTO> villagesFromApi = adminServiceApiInterface.getVillageByIds(
                    CommonUtil.getAuthToken(),
                    userDTO.getClient(),
                    villageIds
            );
            // Deduplicate and preserve order
            List<VillageDTO> uniqueVillages = deduplicateVillagesById(villagesFromApi, villageIds);
            response.setVillages(uniqueVillages);
            // Ensure userResponse has villages
            if (userResponse.getVillages() == null || userResponse.getVillages().isEmpty()) {
                userResponse.setVillages(uniqueVillages);
            }

        } else {

            // Fetch all villages by country
            List<VillageDTO> villagesFromApi = adminServiceApiInterface.getVillagesByCountryId(
                    CommonUtil.getAuthToken(),
                    userDTO.getClient(),
                    userDTO.getCountry().getId()
            );
            // Deduplicate (no ordering requirement here)
            List<VillageDTO> uniqueVillages = deduplicateVillagesById(villagesFromApi, null);
            response.setVillages(uniqueVillages);

            villageIds = uniqueVillages.stream().map(VillageDTO::getId).filter(Objects::nonNull).distinct().toList();
        }

        // Fetch sub villages by village IDs
        Map<Long, List<SubVillageDTO>> subVillagesFromApi = adminServiceApiInterface.getSubVillagesByVillageIds(
                CommonUtil.getAuthToken(),
                userDTO.getClient(),
                villageIds);
        if (Objects.nonNull(subVillagesFromApi) && !subVillagesFromApi.isEmpty()) {
            response.setSubVillages(subVillagesFromApi.values().stream().flatMap(List::stream).distinct().toList());
        }
    }

    /**
     * PO/FO users are scoped strictly to unions in {@code user_village}, regardless of app type.
     * The generic non-COMMUNITY path loads country-wide villages and would leak out-of-scope geo data.
     */
    private void setOrganizerScopedVillagesAndSubVillages(StaticUserDataResponseDTO response,
            UserContextDTO userDTO, UserResponseDTO userResponse) {
        List<Long> organizerVillageIds = distinctNonNullVillageIds(
                userResponse != null ? userResponse.getVillages() : null);
        if (organizerVillageIds.isEmpty()) {
            response.setVillages(Collections.emptyList());
            response.setSubVillages(Collections.emptyList());
            return;
        }
        List<VillageDTO> villagesFromApi = adminServiceApiInterface.getVillageByIds(
                CommonUtil.getAuthToken(),
                userDTO.getClient(),
                organizerVillageIds);
        List<VillageDTO> uniqueVillages = deduplicateVillagesById(villagesFromApi, organizerVillageIds);
        response.setVillages(uniqueVillages);
        if (userResponse != null
                && (userResponse.getVillages() == null || userResponse.getVillages().isEmpty())) {
            userResponse.setVillages(uniqueVillages);
        }
        Map<Long, List<SubVillageDTO>> subVillagesFromApi = adminServiceApiInterface.getSubVillagesByVillageIds(
                CommonUtil.getAuthToken(),
                userDTO.getClient(),
                organizerVillageIds);
        if (Objects.nonNull(subVillagesFromApi) && !subVillagesFromApi.isEmpty()) {
            response.setSubVillages(subVillagesFromApi.values().stream()
                    .flatMap(List::stream).distinct().toList());
        } else {
            response.setSubVillages(Collections.emptyList());
        }
    }

    /**
     * True when the user has no villages collected yet — neither from HF linkedVillages
     * (SK/Nurse path in {@link #populateDefaultHealthFacilityAndVillages}) nor from
     * direct {@code user_village} rows. Common precondition for scoped fallbacks.
     */
    private boolean userHasNoVillagesYet(UserResponseDTO userResponse, Set<VillageDTO> villages) {
        if (!villages.isEmpty()) {
            return false;
        }
        return userResponse == null
                || userResponse.getVillages() == null
                || userResponse.getVillages().isEmpty();
    }

    /**
     * Populates {@code villages} from the HE user's chiefdom-level assignments when the
     * user has no other source of villages (no direct {@code user_village} rows and
     * no HF-linked villages from {@link #populateDefaultHealthFacilityAndVillages}).
     * <p>
     * Returns {@code true} when this HE scoped path applies (chiefdom ids present),
     * including when the admin API returns no villages, so the caller uses
     * {@link #setScopedVillagesAndSubVillages} instead of the country-wide fallback.
     * Non-HE roles with {@code user_chiefdom} rows are not handled here.
     */
    private boolean populateChiefdomScopedVillagesIfNeeded(UserContextDTO userDTO, UserResponseDTO userResponse,
                                                           Set<VillageDTO> villages) {
        if (!userHasNoVillagesYet(userResponse, villages)) {
            return false;
        }
        if (!isHe(userDTO)) {
            return false;
        }
        List<ChiefdomSummaryDTO> chiefdomAssignments = userResponse == null ? null : userResponse.getChiefdoms();
        if (chiefdomAssignments == null || chiefdomAssignments.isEmpty()) {
            return false;
        }
        List<Long> chiefdomIds = chiefdomAssignments.stream()
                .filter(Objects::nonNull)
                .map(ChiefdomSummaryDTO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (chiefdomIds.isEmpty()) {
            return false;
        }
        Long countryId = userDTO.getCountry() == null ? null : userDTO.getCountry().getId();
        if (countryId == null) {
            return false;
        }
        List<VillageDTO> chiefdomVillages = adminServiceApiInterface.getVillagesByChiefdomIds(
                CommonUtil.getAuthToken(),
                UserSelectedTenantContextHolder.get(),
                countryId,
                chiefdomIds);
        if (chiefdomVillages != null && !chiefdomVillages.isEmpty()) {
            villages.addAll(chiefdomVillages);
        }
        return true;
    }

    /**
     * Populates {@code villages} from the user's tenant health-facility links when the
     * user has no other source of villages. Used for facility-bound roles such as
     * CHCP that have no {@code user_village} and no {@code user_chiefdom} rows but
     * are linked to a health facility whose {@code linkedVillages} define the scope.
     * <p>
     * Returns {@code true} when this CHCP scoped path applies (tenant HFs present),
     * including when no linked villages were added, so the caller uses
     * {@link #setScopedVillagesAndSubVillages} instead of the country-wide fallback.
     * <p>
     * Strict guards keep this a no-op for every other path:
     * <ul>
     *   <li>{@code villages} already populated (SK/Nurse via HF linked villages).</li>
     *   <li>User has direct {@code user_village} rows.</li>
     *   <li>User has {@code user_chiefdom} rows (covered by the chiefdom fallback).</li>
     *   <li>User isn't CHCP (other roles preserve their legacy behavior).</li>
     *   <li>No tenant health facilities.</li>
     * </ul>
     */
    private boolean populateHealthFacilityScopedVillagesIfNeeded(UserContextDTO userDTO, UserResponseDTO userResponse,
                                                                  Set<VillageDTO> villages,
                                                                  List<HealthFacilityDTO> tenantHealthFacilities) {
        if (!userHasNoVillagesYet(userResponse, villages)) {
            return false;
        }
        if (userResponse != null && userResponse.getChiefdoms() != null
                && !userResponse.getChiefdoms().isEmpty()) {
            return false;
        }
        if (!isChcp(userDTO)) {
            return false;
        }
        if (tenantHealthFacilities == null || tenantHealthFacilities.isEmpty()) {
            return false;
        }
        for (HealthFacilityDTO healthFacility : tenantHealthFacilities) {
            if (healthFacility == null || healthFacility.getLinkedVillages() == null) {
                continue;
            }
            villages.addAll(healthFacility.getLinkedVillages());
        }
        return true;
    }

    /**
     * Variant of {@link #setVillagesAndSubVillages} for scoped fallbacks (HE via
     * chiefdom, CHCP via health facility).
     * <p>
     * Uses the pre-populated {@code villages} working set as the authoritative scope
     * (instead of the legacy country-wide fetch used in the non-COMMUNITY branch of
     * {@code setVillagesAndSubVillages}). Sub-villages are loaded for exactly those
     * villages when {@code villageIds} is non-empty.
     */
    private void setScopedVillagesAndSubVillages(StaticUserDataResponseDTO response,
                                                         UserContextDTO userDTO,
                                                         UserResponseDTO userResponse,
                                                         Set<VillageDTO> villages,
                                                         List<Long> villageIds) {
        List<VillageDTO> uniqueVillages = deduplicateVillagesById(new ArrayList<>(villages), villageIds);
        response.setVillages(uniqueVillages);
        if (userResponse.getVillages() == null || userResponse.getVillages().isEmpty()) {
            userResponse.setVillages(uniqueVillages);
        }
        if (villageIds != null && !villageIds.isEmpty()) {
            Map<Long, List<SubVillageDTO>> subVillagesFromApi = adminServiceApiInterface.getSubVillagesByVillageIds(
                    CommonUtil.getAuthToken(),
                    userDTO.getClient(),
                    villageIds);
            if (Objects.nonNull(subVillagesFromApi) && !subVillagesFromApi.isEmpty()) {
                response.setSubVillages(subVillagesFromApi.values().stream()
                        .flatMap(List::stream).distinct().toList());
            }
        }
    }


    private void populateShasthyaShebikas(StaticUserDataResponseDTO response, UserContextDTO userDTO,
            UserResponseDTO userResponse, Long tenantId) {
        if (userDTO.getRoles() == null) {
            return;
        }
        try {
            if (isShasthyaKormi(userDTO)) {
                List<ShasthyaShebikaDTO> ssList =
                        adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(
                                CommonUtil.getAuthToken(), tenantId, userDTO.getId());
                response.setShasthyaShebikas(ssList != null ? ssList : Collections.emptyList());
                return;
            }
            if (isProgramOrFieldOrganizer(userDTO)) {
                OrganizerScope scope = resolveOrganizerScope(response, userResponse);
                List<ShasthyaShebikaDTO> shebikas = fetchShebikasForLinkedKormis(response, tenantId);
                response.setShasthyaShebikas(filterShebikasByOrganizerScope(shebikas, scope));
            }
        } catch (Exception e) {
            Logger.logError("Error fetching Shasthya Shebikas for user: " + userDTO.getId(), e);
            response.setShasthyaShebikas(Collections.emptyList());
        }
    }

    private record OrganizerScope(Set<Long> villageIds, Set<Long> subVillageIds) {
    }

    private OrganizerScope resolveOrganizerScope(StaticUserDataResponseDTO response, UserResponseDTO userResponse) {
        Set<Long> villageIds = resolveOrganizerAssignedVillageIds(userResponse);
        return new OrganizerScope(villageIds, resolveOrganizerAssignedSubVillageIds(response, villageIds));
    }

    /**
     * For PO/FO: load SS for each Shasthya Kormi already listed on {@code response#getShasthyaKormis()}, deduped by SS id.
     */
    /**
     * Restricts PO/FO Shasthya Kormi and Shebika lists to villages (unions) assigned to the logged-in organizer.
     * SS sub-villages outside that scope are removed; SS/SK with no remaining scope are dropped.
     */
    private void filterOrganizerShasthyaHierarchyByAllowedVillages(StaticUserDataResponseDTO response,
            UserContextDTO userDTO, UserResponseDTO userResponse) {
        if (!isProgramOrFieldOrganizer(userDTO)) {
            return;
        }
        OrganizerScope scope = resolveOrganizerScope(response, userResponse);
        if (scope.villageIds().isEmpty()) {
            response.setShasthyaKormis(Collections.emptyList());
            response.setShasthyaShebikas(Collections.emptyList());
            response.setSubVillages(Collections.emptyList());
            return;
        }

        if (response.getVillages() != null) {
            response.setVillages(response.getVillages().stream()
                    .filter(village -> village != null
                            && village.getId() != null
                            && scope.villageIds().contains(village.getId()))
                    .toList());
        }
        if (response.getSubVillages() != null) {
            response.setSubVillages(filterSubVillagesByOrganizerScope(response.getSubVillages(), scope));
        }

        List<ShasthyaShebikaDTO> filteredShebikas = filterShebikasByOrganizerScope(
                response.getShasthyaShebikas(), scope);
        response.setShasthyaShebikas(filteredShebikas);

        Set<Long> kormiIdsWithScopedShebikas = filteredShebikas.stream()
                .map(ShasthyaShebikaDTO::getShasthyaKormiId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        response.setShasthyaKormis(filterKormisByAllowedVillagesAndShebikas(
                response.getShasthyaKormis(), scope.villageIds(), kormiIdsWithScopedShebikas));
    }

    private Set<Long> resolveOrganizerAssignedVillageIds(UserResponseDTO userResponse) {
        if (userResponse == null || userResponse.getVillages() == null || userResponse.getVillages().isEmpty()) {
            return Collections.emptySet();
        }
        return userResponse.getVillages().stream()
                .filter(Objects::nonNull)
                .map(VillageDTO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private Set<Long> resolveOrganizerAssignedSubVillageIds(StaticUserDataResponseDTO response, Set<Long> villageIds) {
        if (villageIds.isEmpty() || response.getSubVillages() == null || response.getSubVillages().isEmpty()) {
            return Collections.emptySet();
        }
        return response.getSubVillages().stream()
                .filter(subVillage -> subVillage != null
                        && subVillage.getId() != null
                        && subVillage.getVillageId() != null
                        && villageIds.contains(subVillage.getVillageId()))
                .map(SubVillageDTO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private List<ShasthyaShebikaDTO> filterShebikasByOrganizerScope(List<ShasthyaShebikaDTO> shebikas,
            OrganizerScope scope) {
        if (shebikas == null || shebikas.isEmpty()) {
            return Collections.emptyList();
        }
        List<ShasthyaShebikaDTO> filtered = new ArrayList<>();
        for (ShasthyaShebikaDTO shebika : shebikas) {
            if (shebika != null) {
                List<SubVillageDTO> scopedSubVillages = filterSubVillagesByOrganizerScope(
                        shebika.getSubVillages(), scope);
                if (!scopedSubVillages.isEmpty()) {
                    shebika.setSubVillages(scopedSubVillages);
                    filtered.add(shebika);
                }
            }
        }
        return filtered;
    }

    private List<SubVillageDTO> filterSubVillagesByOrganizerScope(List<SubVillageDTO> subVillages,
            OrganizerScope scope) {
        if (subVillages == null || subVillages.isEmpty()) {
            return Collections.emptyList();
        }
        return subVillages.stream()
                .filter(subVillage -> isSubVillageInOrganizerScope(subVillage, scope))
                .toList();
    }

    private boolean isSubVillageInOrganizerScope(SubVillageDTO subVillage, OrganizerScope scope) {
        if (subVillage == null) {
            return false;
        }
        if (!scope.subVillageIds().isEmpty()) {
            return subVillage.getId() != null && scope.subVillageIds().contains(subVillage.getId());
        }
        return subVillage.getVillageId() != null && scope.villageIds().contains(subVillage.getVillageId());
    }

    private List<ShasthyaKormiUserSummaryDTO> filterKormisByAllowedVillagesAndShebikas(
            List<ShasthyaKormiUserSummaryDTO> kormis, Set<Long> allowedVillageIds,
            Set<Long> kormiIdsWithScopedShebikas) {
        if (kormis == null || kormis.isEmpty()) {
            return Collections.emptyList();
        }
        List<ShasthyaKormiUserSummaryDTO> filtered = new ArrayList<>();
        for (ShasthyaKormiUserSummaryDTO kormi : kormis) {
            if (kormi == null || kormi.getId() == null || !kormiIdsWithScopedShebikas.contains(kormi.getId())) {
                continue;
            }
            if (kormi.getVillages() != null) {
                kormi.setVillages(kormi.getVillages().stream()
                        .filter(village -> village != null
                                && village.getId() != null
                                && allowedVillageIds.contains(village.getId()))
                        .toList());
            }
            filtered.add(kormi);
        }
        return filtered;
    }

    private List<ShasthyaShebikaDTO> fetchShebikasForLinkedKormis(StaticUserDataResponseDTO response, Long tenantId) {
        List<ShasthyaKormiUserSummaryDTO> kormis = response.getShasthyaKormis();
        if (kormis == null || kormis.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> kormiIds = kormis.stream()
                .map(ShasthyaKormiUserSummaryDTO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (kormiIds.isEmpty()) {
            return Collections.emptyList();
        }
        AdminServiceApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> apiResponse =
                adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiIds(
                        CommonUtil.getAuthToken(), tenantId, kormiIds);
        if (apiResponse == null || apiResponse.getData() == null || apiResponse.getData().isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, ShasthyaShebikaDTO> bySsId = new LinkedHashMap<>();
        for (List<ShasthyaShebikaDTO> list : apiResponse.getData().values()) {
            if (list == null) {
                continue;
            }
            for (ShasthyaShebikaDTO ss : list) {
                if (ss != null && ss.getId() != null) {
                    bySsId.putIfAbsent(ss.getId(), ss);
                }
            }
        }
        return new ArrayList<>(bySsId.values());
    }

    private boolean userMatchesAnyRoleName(UserContextDTO userDTO, List<String> roleNames) {
        if (userDTO.getRoles() == null || roleNames == null || roleNames.isEmpty()) {
            return false;
        }
        return userDTO.getRoles().stream()
                .map(RoleDTO::getName)
                .filter(Objects::nonNull)
                .anyMatch(roleNames::contains);
    }

    private boolean isProgramOrFieldOrganizer(UserContextDTO userDTO) {
        return userMatchesAnyRoleName(userDTO, List.of(ROLE_PROGRAM_ORGANIZER, ROLE_FIELD_ORGANIZER));
    }

    private boolean isShasthyaKormi(UserContextDTO userDTO) {
        return userMatchesAnyRoleName(userDTO, List.of(ROLE_SHASTIYA_KORMI));
    }

    /**
     * "Other Services" (workflow_name = other_services) is an SK-only workflow for this
     * release — every other role's clinical-tools list has it stripped out here since
     * {@link com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow}
     * has no role-scoping of its own.
     */
    private List<ClinicalWorkflow> filterOtherServicesForNonShasthyaKormi(List<ClinicalWorkflow> workflows,
            UserContextDTO userDTO) {
        if (isShasthyaKormi(userDTO)) {
            return workflows;
        }
        return removeOtherServicesWorkflow(workflows);
    }

    /**
     * Strips the SK-only "Other Services" workflow out of every health facility's
     * clinicalWorkflows (defaultHealthFacility and userHealthFacilities) for non-SK
     * roles — those DTOs come straight from admin-service's per-facility workflow
     * assignment and are not covered by {@link #filterOtherServicesForNonShasthyaKormi}.
     */
    private void filterOtherServicesFromHealthFacilities(StaticUserDataResponseDTO response, UserContextDTO userDTO) {
        if (isShasthyaKormi(userDTO)) {
            return;
        }
        if (!Objects.isNull(response.getDefaultHealthFacility())) {
            response.getDefaultHealthFacility().setClinicalWorkflows(
                    removeOtherServicesWorkflow(response.getDefaultHealthFacility().getClinicalWorkflows()));
        }
        if (!Objects.isNull(response.getUserHealthFacilities())) {
            response.getUserHealthFacilities().forEach(healthFacility -> healthFacility.setClinicalWorkflows(
                    removeOtherServicesWorkflow(healthFacility.getClinicalWorkflows())));
        }
    }

    private List<ClinicalWorkflow> removeOtherServicesWorkflow(List<ClinicalWorkflow> workflows) {
        if (Objects.isNull(workflows)) {
            return workflows;
        }
        return workflows.stream()
                .filter(workflow -> !Constants.OTHER_SERVICES_WORKFLOW_NAME.equalsIgnoreCase(workflow.getWorkflowName()))
                .toList();
    }

    private boolean isNurse(UserContextDTO userDTO) {
        return userMatchesAnyRoleName(userDTO, List.of(ROLE_NURSE));
    }

    private boolean isHe(UserContextDTO userDTO) {
        return userMatchesAnyRoleName(userDTO, List.of(ROLE_HE));
    }

    /**
     * True for chiefdom-scoped roles (e.g. HE, flagged via {@code role.is_chiefdom_scoped}) —
     * allocated to a chiefdom (upazila) rather than linked to a tenant health facility directly.
     */
    private boolean isChiefdomScopedRole(UserContextDTO userDTO) {
        return userDTO.getRoles() != null && userDTO.getRoles().stream().anyMatch(RoleDTO::isChiefdomScoped);
    }

    /**
     * True for Technical/Non-Technical Telecounselor roles (flagged via
     * {@code role.is_telecounselor}) — scoped to assigned districts and divisions rather than a
     * tenant health facility or village allocation.
     */
    private boolean isTelecounselor(UserContextDTO userDTO) {
        return userDTO.getRoles() != null && userDTO.getRoles().stream().anyMatch(RoleDTO::isTelecounselor);
    }

    /**
     * Chiefdom-scoped roles (see {@link #isChiefdomScopedRole}) are allocated to a chiefdom
     * (upazila) rather than linked to a tenant health facility directly — resolve the Upazila
     * Health Complex linked to their allocated chiefdom(s) and use it as their effective health
     * facility.
     */
    private HealthFacilityDTO resolveDefaultHealthFacilityForChiefdomScopedRole(UserResponseDTO userResponse,
            String authToken, String client) {
        List<Long> chiefdomIds = userResponse == null || userResponse.getChiefdoms() == null
                ? List.of()
                : userResponse.getChiefdoms().stream()
                        .filter(Objects::nonNull)
                        .map(ChiefdomSummaryDTO::getId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList();
        if (chiefdomIds.isEmpty()) {
            return null;
        }
        return adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(authToken, client, chiefdomIds).stream()
                .filter(facility -> UPAZILA_HEALTH_COMPLEX.equalsIgnoreCase(facility.getType()))
                .findFirst()
                .orElse(null);
    }

    private boolean isChcp(UserContextDTO userDTO) {
        return userMatchesAnyRoleName(userDTO, List.of(ROLE_CHCP));
    }

    private void populateShasthyaKormisIfProgramOrFieldOrganizer(StaticUserDataResponseDTO response,
            UserContextDTO userDTO, UserResponseDTO userResponse, Long tenantId) {
        if (!isProgramOrFieldOrganizer(userDTO)) {
            return;
        }
        List<Long> villageIdsForQuery = distinctNonNullVillageIds(
                userResponse != null ? userResponse.getVillages() : null);
        if (villageIdsForQuery.isEmpty()) {
            response.setShasthyaKormis(Collections.emptyList());
            return;
        }
        try {
            ResponseEntity<List<ShasthyaKormiUserSummaryDTO>> entity = userServiceApiInterface.getShasthyaKormiUsersByVillageIds(
                    CommonUtil.getAuthToken(), tenantId, villageIdsForQuery);
            List<ShasthyaKormiUserSummaryDTO> body = entity != null ? entity.getBody() : null;
            response.setShasthyaKormis(body != null ? body : Collections.emptyList());
        } catch (Exception e) {
            Logger.logError("Error fetching Shasthya Kormi users for organizer: " + userDTO.getId(), e);
            response.setShasthyaKormis(Collections.emptyList());
        }
    }

    /**
     * Get User Menus
     *
     * @param roles List of Roles
     * @param countryId the user's country, null when the user has none
     * @return Menu
     */
    private Menu getUserMenus(List<RoleDTO> roles, Long countryId) {
        List<String> roleNames = roles.stream().map(RoleDTO::getName).toList();
        List<Menu> rows = menuRepository.findByRoleNameInAndIsActiveTrueAndIsDeletedFalse(roleNames);
        return resolveUserMenu(rows, roleNames, countryId, AppTypesContextHolder.get());
    }

    /**
     * UHIS-3209: picks, per role, the row for the user's country (a country row beats a null-country row) and
     * app type, then merges the items across roles by name. Metadata ({@code meta}, {@code metaForms}) is the
     * union over the picked rows instead of whichever row sorted first. A null or empty {@code appTypes}
     * (or a row without app types) does not filter.
     */
    static Menu resolveUserMenu(List<Menu> rows, List<String> roleNames, Long countryId, List<String> appTypes) {
        if (Objects.isNull(rows)) {
            return null;
        }
        List<Menu> picked = new ArrayList<>();
        for (String roleName : roleNames) {
            rows.stream()
                    .filter(row -> roleName.equals(row.getRoleName()))
                    .filter(row -> Objects.isNull(row.getCountryId()) || row.getCountryId().equals(countryId))
                    .filter(row -> Objects.isNull(appTypes) || appTypes.isEmpty() || Objects.isNull(row.getAppTypes())
                            || row.getAppTypes().isEmpty() || row.getAppTypes().stream().anyMatch(appTypes::contains))
                    .max(Comparator.comparing(row -> Objects.nonNull(row.getCountryId())))
                    .ifPresent(picked::add);
        }
        if (picked.isEmpty()) {
            return null;
        }
        Menu menu = picked.getFirst();
        List<Map<String, Object>> mergedMenus = new ArrayList<>();
        Set<Object> menuNames = new HashSet<>();
        Set<String> meta = new LinkedHashSet<>();
        Set<String> metaForms = new LinkedHashSet<>();
        picked.forEach(value -> {
            value.getMenus().forEach(menuItem -> {
                if (menuNames.add(menuItem.get(Constants.NAME))) {
                    mergedMenus.add(menuItem);
                }
            });
            Optional.ofNullable(value.getMeta()).ifPresent(meta::addAll);
            Optional.ofNullable(value.getMetaForms()).ifPresent(metaForms::addAll);
        });
        menu.setMenus(mergedMenus);
        menu.setMeta(meta.isEmpty() ? menu.getMeta() : new ArrayList<>(meta));
        menu.setMetaForms(metaForms.isEmpty() ? menu.getMetaForms() : new ArrayList<>(metaForms));
        return menu;
    }

    @Autowired(required = false)
    void setWorkflowBuilder(WorkflowBuilderFeature workflowBuilder) {
        this.workflowBuilder = workflowBuilder;
    }

    @Autowired(required = false)
    void setPublishedFormVersions(PublishedFormVersions publishedFormVersions) {
        this.publishedFormVersions = publishedFormVersions;
    }

    /** UHIS-3826: marks each form with the published version it is, so the phone can send it back with records. */
    private void attachVersions(List<FormMetaDTO> forms) {
        if (Objects.nonNull(publishedFormVersions)) {
            publishedFormVersions.attach(forms);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public FormMetaDTO getFormDataByFormTypeAndWorkflow(String workflowName, String formType) {
        FormMeta formMeta = formMetaRepository.getFormMetaByFormTypeAndClinicalWorkflowName(workflowName, formType);
        if (null == formMeta) {
            return null;
        }
        FormMetaDTO form = modelMapper.map(formMeta, FormMetaDTO.class);
        attachVersions(List.of(form));
        return form;
    }

    /**
     * {@inheritDoc}
     */
    public FormMetaDTO getFormDataByFormType(String formType) {
        FormMeta formMeta = formMetaRepository.getFormMetaByFormType(formType);
        if (null == formMeta) {
            return null;
        }
        FormMetaDTO form = modelMapper.map(formMeta, FormMetaDTO.class);
        attachVersions(List.of(form));
        return form;
    }

    /**
     * Get Consent Form
     *
     * @return Map of Consent Form
     */
    private Map<String, String> getConsentForm() {
        UserContextDTO userDTO = UserContextHolder.getUserDto();
        Map<String, String> consentForm = new HashMap<>();
        List<RegionCustomizationDTO> regionCustomizations = adminServiceApiInterface.getRegionCustomizationsByCategory(CommonUtil.getAuthToken(),
                userDTO.getClient(), Constants.CONSENT_FORM);
        if (!Objects.isNull(regionCustomizations) && !regionCustomizations.isEmpty()) {
            for (RegionCustomizationDTO customization : regionCustomizations) {
                if (Constants.CONSENT_FORM.equals(customization.getCategory())) {
                    consentForm.put(customization.getType(), customization.getFormInput());
                }
            }
        }
        return consentForm;
    }

    /**
     * {@inheritDoc}
     */
    public MetaDTO getWorkflowFormDataForStaticData(SearchRequestDTO request) {
        ModelMapper mapper = new ModelMapper();
        HealthFacility healthFacility = adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(),
                UserSelectedTenantContextHolder.get(), UserSelectedTenantContextHolder.get());
        MetaDTO response = getNCDForms(healthFacility, UserContextHolder.getUserDto().getCulture().getId());
        List<FormMeta> formMetas = formMetaRepository.getFormMetaByClinicalWorkflowIds(request.getWorkflowIds(),
                Constants.DEFAULT_FORMS, AppTypesContextHolder.get().toArray(new String[]{}));
        List<FormMetaDTO> responseForms = new ArrayList<>();
        if (!Objects.isNull(formMetas) && !formMetas.isEmpty()) {
            formMetas.forEach(formMeta -> responseForms.add(toFormDto(mapper, formMeta)));
        }
        attachVersions(responseForms);
        response.setFormData(responseForms);
        List<ClinicalWorkflow> tools = adminServiceApiInterface.getClinicalWorkflows(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request.getWorkflowIds());
        List<ClinicalWorkflow> visibleTools = filterOtherServicesForNonShasthyaKormi(tools,
                UserContextHolder.getUserDto());
        response.setClinicalTools(visibleTools);
        response.setWorkflowManifests(getWorkflowManifests(visibleTools, healthFacility.getId()));
        response.setRiskBands(riskBandService.storedForHandset());
        return response;
    }

    /** UHIS-3403: the form as sent to the handset, with its last-changed time as {@code version}. */
    static FormMetaDTO toFormDto(ModelMapper mapper, FormMeta formMeta) {
        FormMetaDTO dto = mapper.map(formMeta, FormMetaDTO.class);
        dto.setVersion(Objects.nonNull(formMeta.getUpdatedAt()) ? formMeta.getUpdatedAt().getTime() : null);
        return dto;
    }

    /**
     * Manifests of the given workflows. A workflow without a row simply has no manifest, so the handset behaves as
     * before for it. The cards and filters unchecked at the user's facility are left out (UHIS-3825).
     */
    private List<WorkflowManifestDTO> getWorkflowManifests(List<ClinicalWorkflow> workflows, Long healthFacilityId) {
        return manifestsFor(clinicalWorkflowManifestRepository, workflows, unselectedItemsOf(healthFacilityId),
                Objects.nonNull(workflowBuilder) && workflowBuilder.isEnabled());
    }

    private List<String> unselectedItemsOf(Long healthFacilityId) {
        if (Objects.isNull(facilityItemRepository) || Objects.isNull(workflowBuilder) || !workflowBuilder.isEnabled()) {
            return List.of();
        }
        HealthFacilityWorkflowItem row = facilityItemRepository.findByHealthFacilityId(healthFacilityId);
        return Objects.isNull(row) || Objects.isNull(row.getUnselectedItems()) ? List.of() : row.getUnselectedItems();
    }

    @Autowired(required = false)
    void setFacilityItemRepository(HealthFacilityWorkflowItemRepository facilityItemRepository) {
        this.facilityItemRepository = facilityItemRepository;
    }

    static List<WorkflowManifestDTO> manifestsFor(ClinicalWorkflowManifestRepository repository,
            List<ClinicalWorkflow> workflows, List<String> unselectedItems) {
        return manifestsFor(repository, workflows, unselectedItems, true);
    }

    static List<WorkflowManifestDTO> manifestsFor(ClinicalWorkflowManifestRepository repository,
            List<ClinicalWorkflow> workflows, List<String> unselectedItems, boolean builderOn) {
        if (Objects.isNull(workflows) || workflows.isEmpty()) {
            return List.of();
        }
        return repository
                .findByClinicalWorkflowIdInAndIsDeletedFalseAndIsActiveTrue(
                        workflows.stream().map(BaseEntity::getId).toList())
                .stream()
                .map(m -> new WorkflowManifestDTO(m.getClinicalWorkflowId(),
                        FacilityManifestFilter.apply(m.getManifest(), unselectedItems, builderOn),
                        m.getManifestVersion()))
                .toList();
    }

    /**
     * Gets a country wise NCD meta forms for screening, enrollment and assessment based on health facility and culture.
     *
     * @param healthFacility user's healthfacility
     * @param cultureId user's culture values
     * @return MetaDTO
     */
    private MetaDTO getNCDForms(HealthFacility healthFacility, Long cultureId) {
        MetaDTO response = new MetaDTO();
        cultureId = (Objects.isNull(cultureId) || Constants.ZERO == cultureId)
                ? cultureRepository.findByNameIgnoreCase(Constants.DEFAULT_CULTURE_VALUE).getId()
                : cultureId;

        List<ClinicalWorkflow> selectedClinicalWorkflows = healthFacility.getClinicalWorkflows();
        List<ClinicalWorkflow> customizedWorkflows = Objects.isNull(healthFacility.getCustomizedWorkflows()) ?
                new ArrayList<>() : healthFacility.getCustomizedWorkflows();
        Map<String, String> consentForms = new HashMap<>();
            SearchRequestDTO request = new SearchRequestDTO();
            Map<Long, ClinicalWorkflow> customizedWorkflowMap = new HashMap<>();
            customizedWorkflows.forEach(workflow -> {
                customizedWorkflowMap.put(workflow.getId(), workflow);
            });
            request.setWorkflowIds(customizedWorkflows.isEmpty() ? null : customizedWorkflows.stream().map(BaseEntity::getId).toList());
            request.setDistrictId(healthFacility.getDistrict().getId());

            List<WorkflowCustomization> workflowCustomizations = adminServiceApiInterface.getWorkflowCustomization(
                    CommonUtil.getAuthToken(),
                    UserSelectedTenantContextHolder.get(), request);
            List<Map<String, Object>> customizedModules = new ArrayList<>();
            for (WorkflowCustomization workflowCustomization : workflowCustomizations) {
                if (Constants.MODULE.equals(workflowCustomization.getType())) {
                    if (customizedWorkflowMap.keySet().contains(workflowCustomization.getClinicalWorkflowId())) {
                        Map<String, Object> customForm = new HashMap<>();
                        customForm.put(Constants.VIEW_SCREENS, customizedWorkflowMap
                                .get(workflowCustomization.getClinicalWorkflowId()).getViewScreens());
                        customForm.put(Constants.FORM_INPUT, workflowCustomization.getFormInput());
                        customForm.put(Constants.ID, workflowCustomization.getClinicalWorkflowId());
                        customizedModules.add(customForm);
                    }
                } else {
                    consentForms.put(workflowCustomization.getType(), workflowCustomization.getFormInput());
                }
            }
            response.setCustomizedWorkflow(customizedModules);
        List<ClinicalWorkflow> unSelectedClinicalWorkflows = adminServiceApiInterface.getUnSelectedClinicalWorkFlows(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(),
                selectedClinicalWorkflows.stream().map(BaseEntity::getId).toList());

        List<String> unselectedWorkflowNames = unSelectedClinicalWorkflows.stream().map(ClinicalWorkflow::getWorkflowName).toList();

        List<CountryCustomization> countryCustomizations = adminServiceApiInterface
                .getCountryCustomizations(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), cultureId);
        NCDFromDTO assessment = new NCDFromDTO();
        NCDFromDTO enrollment = new NCDFromDTO();
        NCDFromDTO screening = new NCDFromDTO();

        if (!Objects.isNull(countryCustomizations) && !countryCustomizations.isEmpty()) {
            for (CountryCustomization customization : countryCustomizations) {
                if (Constants.INPUT_FORM.equals(customization.getCategory())) {
                    constructInputFormJSON(unselectedWorkflowNames, customization);
                } else {
                    customization.setFormInput(consentForms.keySet().contains(customization.getType())
                            ? consentForms.get(customization.getType())
                            : customization.getFormInput());
                }
                setScreening(assessment, enrollment, screening, customization);
            }
        }
        response.setEnrollment(enrollment);
        response.setAssessment(assessment);
        response.setScreening(screening);
        response.setModelQuestions(getModelQuestions(UserContextHolder.getUserDto().getCountry().getId(), cultureId,
                selectedClinicalWorkflows.stream().map(ClinicalWorkflow::getWorkflowName).toList()));
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public StaticMetaDataResponseDTO getMetadata(List<String> metaNames) {
        StaticMetaDataResponseDTO response = new StaticMetaDataResponseDTO();
        Map<String, List<MetaDataDTO>> dataMap = setMetaDateCache();
        for (String metaName : metaNames) {
            switch (metaName) {
                case Constants.META_DOSAGE_FORM:
                    response.setDosageForm(dataMap.get(Constants.META_DOSAGE_FORM));
                    break;
                case Constants.META_NUTRITION_LIFESTYLE:
                    response.setNutritionLifestyle(dataMap.get(Constants.META_NUTRITION_LIFESTYLE));
                    break;
                case Constants.META_SYMPTOMS:
                    response.setSymptoms(dataMap.get(Constants.META_SYMPTOMS));
                    break;
                case Constants.META_MEDICAL_COMPLIANCES:
                    response.setMedicalCompliances(dataMap.get(Constants.META_MEDICAL_COMPLIANCES));
                    break;
                case Constants.META_DIAGNOSIS:
                    response.setDiagnosis(dataMap.get(Constants.META_DIAGNOSIS));
                    break;
                case Constants.META_REASONS:
                    response.setReasons(dataMap.get(Constants.META_REASONS));
                    break;
                case Constants.META_UNIT:
                    response.setUnits(dataMap.get(Constants.META_UNIT));
                    break;
                case Constants.META_DOSAGE_FREQUENCY:
                    response.setDosageFrequencies(dataMap.get(Constants.META_DOSAGE_FREQUENCY));
                    break;
                case Constants.META_RISK_ALGORITHM:
                    response.setCvdRiskAlgorithms(getCvdRiskAlgorithms(dataMap.get(Constants.META_RISK_ALGORITHM)));
                    break;

                default:
                    break;
            }
        }
        return response;
    }

    /**
     * Get CVD Risk Algorithms
     *
     * @param riskAlgorithms List of MetaDataDTO
     * @return Map<String, Object>
     */
    private Map<String, Object> getCvdRiskAlgorithms(List<MetaDataDTO> riskAlgorithms) {
        if (riskAlgorithms == null || riskAlgorithms.isEmpty()) {
            return new HashMap<>();
        }

        MetaDataDTO selectedMeta = null;

        if (UserContextHolder.getUserDto() != null
                && UserContextHolder.getUserDto().getCountry() != null
                && UserContextHolder.getUserDto().getCountry().getId() != null) {
            final Long countryId = UserContextHolder.getUserDto().getCountry().getId();
            selectedMeta = riskAlgorithms.stream()
                    .filter(risk -> Objects.equals(risk.getCountryId(), countryId))
                    .findFirst()
                    .orElse(null);
        }

        if (selectedMeta == null) {
            selectedMeta = riskAlgorithms.stream().findFirst().orElse(null);
        }

        Map<String, Object> cvdRiskAlgorithms =
                selectedMeta != null ? selectedMeta.getCvdRiskAlgorithm() : null;

        if (cvdRiskAlgorithms == null || cvdRiskAlgorithms.isEmpty()) {
            for (MetaDataDTO meta : riskAlgorithms) {
                if (meta.getCvdRiskAlgorithm() != null && !meta.getCvdRiskAlgorithm().isEmpty()) {
                    cvdRiskAlgorithms = meta.getCvdRiskAlgorithm();
                    break;
                }
            }
        }

        return cvdRiskAlgorithms == null ? new HashMap<>() : cvdRiskAlgorithms;
    }

    /**
     * Set Other Meta values
     *
     * @param staticData StaticMetaDataResponseDTO
     * @param meta       Name of the meta
     */
    public void setOtherMetas(StaticMetaDataResponseDTO staticData, String meta, Map<String, List<MetaDataDTO>> metaDatas) {
        switch (meta) {
            case Constants.MEDICAL_SUPPLIES:
                staticData.setMedicalSupplies(getOtherMetaDetails(Constants.MEDICAL_SUPPLIES, metaDatas));
                break;
            case Constants.COUNSELLED_ON:
                staticData.setCounselledOn(getOtherMetaDetails(Constants.COUNSELLED_ON, metaDatas));
                break;
            case Constants.PREGNANCY_HISTORY:
                staticData.setPregnancyHistories(getOtherMetaDetails(Constants.PREGNANCY_HISTORY, metaDatas));
                break;
            case Constants.COST:
                staticData.setCost(getOtherMetaDetails(Constants.COST, metaDatas));
                break;
            case Constants.BLOOD_GROUP:
                staticData.setBloodGroup(getOtherMetaDetails(Constants.BLOOD_GROUP, metaDatas));
                break;
            case Constants.PATIENT_STATUS:
                staticData.setPatientStatus(getOtherMetaDetails(Constants.PATIENT_STATUS, metaDatas));
                break;
            case Constants.DELIVERY_AT:
                staticData.setDeliveryAt(getOtherMetaDetails(Constants.DELIVERY_AT, metaDatas));
                break;
            case Constants.DELIVERY_BY:
                staticData.setDeliveryBy(getOtherMetaDetails(Constants.DELIVERY_BY, metaDatas));
                break;
            case Constants.DELIVERY_STATUS:
                staticData.setDeliveryStatus(getOtherMetaDetails(Constants.DELIVERY_STATUS, metaDatas));
                break;
            case Constants.DELIVERY_TYPE:
                staticData.setDeliveryType(getOtherMetaDetails(Constants.DELIVERY_TYPE, metaDatas));
                break;
            case Constants.MOTHER_DELIVERY_STATUS:
                staticData.setMotherDeliveryStatus(getOtherMetaDetails(Constants.MOTHER_DELIVERY_STATUS, metaDatas));
                break;
            case Constants.RISK_FACTORS:
                staticData.setRiskFactors(getOtherMetaDetails(Constants.RISK_FACTORS, metaDatas));
                break;
            case Constants.CONDITION_OF_MOTHER:
                staticData.setConditionOfMother(getOtherMetaDetails(Constants.CONDITION_OF_MOTHER, metaDatas));
                break;
            case Constants.NEONATE_OUTCOME:
                staticData.setNeonateOutcome(getOtherMetaDetails(Constants.NEONATE_OUTCOME, metaDatas));
                break;
            case Constants.IMMUNISATION_STATUS:
                staticData.setImmunisationStatus(getOtherMetaDetails(Constants.IMMUNISATION_STATUS, metaDatas));
                break;
            case Constants.MUAC:
                staticData.setMuac(getOtherMetaDetails(Constants.MUAC, metaDatas));
                break;
            case Constants.STATE_OF_PERINEUM:
                staticData.setStateOfPerineum(getOtherMetaDetails(Constants.STATE_OF_PERINEUM, metaDatas));
                break;
            case Constants.PNC_NEONATE_OUTCOME:
                staticData.setPncNeonateOutcome(getOtherMetaDetails(Constants.PNC_NEONATE_OUTCOME, metaDatas));
                break;
            case Constants.PATIENT_TYPE:
                staticData.setPatientType(getOtherMetaDetails(Constants.PATIENT_TYPE, metaDatas));
                break;
            case Constants.POPULATION_TYPE:
                staticData.setPopulationType(getOtherMetaDetails(Constants.POPULATION_TYPE, metaDatas));
                break;
            case Constants.HIV_HISTORY:
                staticData.setHivHistory(getOtherMetaDetails(Constants.HIV_HISTORY, metaDatas));
                break;
            case Constants.HIV_TEST_DURATIONS:
                staticData.setHivTestDurations(getOtherMetaDetails(Constants.HIV_TEST_DURATIONS, metaDatas));
                break;
            case Constants.ENTRY_POINT:
                staticData.setEntryPoint(getOtherMetaDetails(Constants.ENTRY_POINT, metaDatas));
                break;
            case Constants.ESTABLISHED_MODELS:
                staticData.setEstablishedModels(getOtherMetaDetails(Constants.ESTABLISHED_MODELS, metaDatas));
                break;
            case Constants.NON_ESTABLISHED_MODELS:
                staticData.setNonEstablishedModels(getOtherMetaDetails(Constants.NON_ESTABLISHED_MODELS, metaDatas));
                break;
            case Constants.WHO_CLINICAL_STAGE:
                staticData.setWhoClinicalStage(getOtherMetaDetails(Constants.WHO_CLINICAL_STAGE, metaDatas));
                break;
            case Constants.EMTCT_VISIT_STATUS:
                staticData.setEmtctVisitStatus(getOtherMetaDetails(Constants.EMTCT_VISIT_STATUS, metaDatas));
                break;
            case Constants.TB_STATUS:
                staticData.setTbStatus(getOtherMetaDetails(Constants.TB_STATUS, metaDatas));
                break;
            case Constants.EMTCT_ENTRY_POINT:
                staticData.setEmtctEntryPoint(getOtherMetaDetails(Constants.EMTCT_ENTRY_POINT, metaDatas));
                break;
            case Constants.MATERNAL_OUTCOME:
                staticData.setMaternalOutcome(getOtherMetaDetails(Constants.MATERNAL_OUTCOME, metaDatas));
                break;
            case Constants.HIV_TEST_RESULTS:
                staticData.setHivTestResults(getOtherMetaDetails(Constants.HIV_TEST_RESULTS, metaDatas));
                break;
            case Constants.HIV_PREGANANCY_BREAST_FEEDING_STATUS:
                staticData.setHivPreganancyBreastFeedingStatus(getOtherMetaDetails(Constants.HIV_PREGANANCY_BREAST_FEEDING_STATUS, metaDatas));
                break;
            case Constants.AHD_STATUS:
                staticData.setAhdStatus(getOtherMetaDetails(Constants.AHD_STATUS, metaDatas));
                break;
            case Constants.DSD_STATUS:
                staticData.setDsdStatus(getOtherMetaDetails(Constants.DSD_STATUS, metaDatas));
                break;
            case Constants.HIV_SYPILLIS_DUO_TEST:
                staticData.setHivSypillisDuoTest(getOtherMetaDetails(Constants.HIV_SYPILLIS_DUO_TEST, metaDatas));
                break;
            case Constants.HBS_AG_TEST:
                staticData.setHbsAgTest(getOtherMetaDetails(Constants.HBS_AG_TEST, metaDatas));
                break;
            case Constants.EMTCT_AHD_STATUS:
                staticData.setEmtctAhdStatus(getOtherMetaDetails(Constants.EMTCT_AHD_STATUS, metaDatas));
                break;
            case Constants.TREATMENT_OUTCOME:
                staticData.setTreatmentOutcome(getOtherMetaDetails(Constants.TREATMENT_OUTCOME, metaDatas));
                break;
            default:
                break;
        }
    }

    /**
     * {@inheritDoc}
     */
    public StaticMetaDataResponseDTO getNonNCDMetaData(List<String> metaNames, String type) {
        StaticMetaDataResponseDTO staticData = new StaticMetaDataResponseDTO();
        Map<String, List<MetaDataDTO>> metaDatas = setMetaDateCache();

        for (String meta : metaNames) {
            switch (meta) {
                case Constants.SYMPTOMS_BY_CATEGORY:
                    List<MetaDataDTO> symptomsByCategory = metaDatas.get(Constants.SYMPTOM).stream()
                            .filter(metaData -> type.equals(metaData.getCategory())).toList();
                    staticData.setSymptoms(modelMapper.map(symptomsByCategory, new TypeToken<List<Symptom>>() {
                    }.getType()));
                    break;
                case Constants.PRESENTING_COMPLAINTS:
                    setPresentingComplaints(staticData, type, metaDatas);
                    break;
                case Constants.SYSTEMIC_EXAMINATION:
                    setSystemicExaminations(staticData, type, metaDatas);
                    break;
                case Constants.DISEASE:
                    List<MetaDataDTO> diseaseCategories;
                    if (Constants.TB.equals(type)) {
                        diseaseCategories = metaDatas.get(Constants.DISEASE).stream()
                                .filter(metaData -> type.equals(metaData.getType()) || Constants.TB_SITE_OF_DISEASE.equals(metaData.getType()) || Constants.TB_ORGAN_AFFECTED.equals(metaData.getType())).toList();
                    } else {
                        diseaseCategories = metaDatas.get(Constants.DISEASE).stream()
                                .filter(metaData -> type.equals(metaData.getType())).toList();
                    }
                    staticData.setDiseaseCategories(diseaseCategories);
                    break;
                case Constants.EXAMINATION:
                    List<MetaDataDTO> examinationMeta = metaDatas.get(Constants.EXAMINATION).stream()
                            .filter(metaData -> type.equals(metaData.getType())).toList();
                    staticData.setExaminations(examinationMeta);
                    break;
                case Constants.OBSTETRIC_EXAMINATION:
                    List<MetaDataDTO> physicalExaminations = metaDatas.get(Constants.OBSTETRIC_EXAMINATION).stream()
                            .filter(metaData -> type.equals(metaData.getType())).toList();
                    staticData.setObstetricExaminations(physicalExaminations);
                    break;
                case Constants.META_COMORBIDITIES:
                    List<MetaDataDTO> comorbidities = metaDatas.get(Constants.META_COMORBIDITIES).stream()
                            .filter(metaData -> type.equals(metaData.getType())).toList();
                    staticData.setComorbidities(comorbidities);
                    break;
                case Constants.FAMILY_PLANNING:
                    List<MetaDataDTO> metas = metaDatas.get(Constants.META).stream()
                            .filter(metaData -> type.equals(metaData.getType())).toList();
                    staticData.setFamilyPlanning(metas);
                    break;
                default:
                    setOtherMetas(staticData, meta, metaDatas);
                    break;
            }
        }
        return staticData;

    }

    /**
     * Set Presenting Complaints in StaticResponse
     *
     * @param staticData StaticData Object
     * @param type       Type
     */
    private void setPresentingComplaints(StaticMetaDataResponseDTO staticData, String type,
            Map<String, List<MetaDataDTO>> metaDatas) {
        List<MetaDataDTO> presentingComplaintsByCategory = metaDatas.get(Constants.PRESENTING_COMPLAINTS).stream()
                .filter(metaData -> type.equals(metaData.getType())).toList();
        staticData.setPresentingComplaints(presentingComplaintsByCategory);
    }

    /**
     * Set SystemicExaminations in StaticResponse
     *
     * @param staticData StaticData Object
     * @param type       Type
     */
    private void setSystemicExaminations(StaticMetaDataResponseDTO staticData, String type,
            Map<String, List<MetaDataDTO>> metaDatas) {
        List<MetaDataDTO> systemicExaminationByCategory = metaDatas.get(Constants.SYSTEMIC_EXAMINATION).stream()
                .filter(metaData -> type.equals(metaData.getType())).toList();
        staticData.setSystemicExaminations(systemicExaminationByCategory);
    }

    /**
     * Get Meta Details Based on Category
     *
     * @param category Category
     * @return List of Meta
     */
    private List<MetaDataDTO> getOtherMetaDetails(String category, Map<String, List<MetaDataDTO>> metaDatas) {
        return metaDatas.get(Constants.META).stream()
                .filter(metaData -> category.equals(metaData.getCategory())
                        && (Objects.isNull(metaData.getAppTypes())
                        || AppTypesContextHolder.get().stream().anyMatch(metaData.getAppTypes()::contains)))
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, List<MetaDataDTO>> setMetaDateCache() {
        Map<String, List<MetaDataDTO>> valuesMap=null;
        try{
         valuesMap = redisTemplate.opsForValue().get(Constants.META);
        } catch (Exception e) {
            Logger.logError("Error in setMetaDateCache:------- {}", e.getMessage());
        }
       
        if (Objects.isNull(valuesMap)) {
            modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
            valuesMap = new HashMap<>();

            //set Symptoms
            List<Symptom> symptoms = symptomRepository.findAllByIsDeletedFalseAndIsActiveTrue();
            valuesMap.put(Constants.SYMPTOM, modelMapper.map(symptoms, new TypeToken<List<MetaDataDTO>>() {
            }.getType()));

            //set PresentingComplaints
            List<PresentingComplaints> presentingCompliants = presentingComplaintsRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.PRESENTING_COMPLAINTS,
                    modelMapper.map(presentingCompliants, new TypeToken<List<MetaDataDTO>>() {
                    }.getType()));

            //set SystemicExaminations
            List<SystemicExaminations> systemicExamination = systemicExaminationRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.SYSTEMIC_EXAMINATION,
                    modelMapper.map(systemicExamination, new TypeToken<List<MetaDataDTO>>() {
                    }.getType()));

            // set DiseaseCategory
            List<DiseaseCategory> diseaseCategory = diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.DISEASE, modelMapper.map(diseaseCategory, new TypeToken<List<MetaDataDTO>>() {
            }.getType()));
            //set Examination
            List<Examination> examination = examinationRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.EXAMINATION, modelMapper.map(examination, new TypeToken<List<MetaDataDTO>>() {
            }.getType()));

            // set obstetricExaminations
            List<ObstetricExamination> obstetricExaminations = obstetricExaminationRepository
                    .findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.OBSTETRIC_EXAMINATION,
                    modelMapper.map(obstetricExaminations, new TypeToken<List<MetaDataDTO>>() {
                    }.getType()));

            //set otherMetas
            List<Meta> metaList = metaRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.META, modelMapper.map(metaList, new TypeToken<List<MetaDataDTO>>() {
            }.getType()));

            setNcdMetaDataCache(valuesMap);

            //set dosage frequencies
            List<DosageFrequency> dosageFrequencyList = dosageFrequencyRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.DOSAGE_FREQUENCY, modelMapper.map(dosageFrequencyList, new TypeToken<List<MetaDataDTO>>() {
            }.getType()));

            //set messages
            List<Message> messages = messageRepository.findByIsDeletedFalseAndIsActiveTrue();
            valuesMap.put(Constants.META_MESSAGE, modelMapper.map(messages, new TypeToken<List<MetaDataDTO>>() {
            }.getType()));

            redisTemplate.opsForValue().set(Constants.META, valuesMap);
        }
        return valuesMap;
    }

    /**
     * {@inheritDoc}
     */
    public StaticUserDataResponseDTO getMobileUsersAndFacilities() {
        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();
        UserContextDTO userDTO = UserContextHolder.getUserDto();
        List<UserResponseDTO> mobileUsers = userServiceApiInterface.getAllMobileUsers(CommonUtil.getAuthToken(),
                userDTO.getClient());
        List<HealthFacilityDTO> healthFacilities = adminServiceApiInterface.getAllHealthFacilities(
                CommonUtil.getAuthToken(),
                userDTO.getClient());
        response.setMobileUsers(mobileUsers);
        response.setHealthFacilities(healthFacilities);
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public List<DiseaseCategoryDTO> getAllDiagnosis() {
        List<DiseaseCategory> diseaseCategories = diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse();
        return Objects.nonNull(diseaseCategories)
                ? modelMapper.map(diseaseCategories, new TypeToken<List<DiseaseCategoryDTO>>() {
                }.getType())
                : new ArrayList<>();
    }

    /**
     * Sets all meta datas into redis.
     *
     * @param metas redistemplate
     * @return Map<String, List<MetaDataDTO>>
     */
    private Map<String, List<MetaDataDTO>> setNcdMetaDataCache(Map<String, List<MetaDataDTO>> metas) {
        List<Comorbidity> comorbidities = comorbidityRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_COMORBIDITIES, modelMapper.map(comorbidities, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<Complaints> complaints = complaintsRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_COMPLAINTS, modelMapper.map(complaints, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<Complication> complications = complicationRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_COMPLICATIONS, modelMapper.map(complications, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<CurrentMedication> currentMedications = currentMedicationRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_CURRENT_MEDICATION,
                modelMapper.map(currentMedications, new TypeToken<List<MetaDataDTO>>() {
                }.getType()));

        List<DosageForm> dosageForms = dosageFormRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_DOSAGE_FORM, modelMapper.map(dosageForms, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<DosageFrequency> dosageFrequencies = dosageFrequencyRepository
                .findByNameInAndIsActiveTrueAndIsDeletedFalseOrderByDisplayOrderAsc(Constants.DEFAULT_DOSAGE_FREQUENCIES);
        metas.put(Constants.META_DOSAGE_FREQUENCY,
                modelMapper.map(dosageFrequencies, new TypeToken<List<MetaDataDTO>>() {
                }.getType()));

        List<Frequency> frequencies = frequencyRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_FREQUENCY, modelMapper.map(frequencies, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<FrequencyType> frequencyTypes = frequencyTypeRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_FREQUENCY_TYPE, modelMapper.map(frequencyTypes, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<Lifestyle> lifestyles = lifestyleRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_LIFESTYLE, modelMapper.map(lifestyles, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<ModelQuestions> modelQuestions = modelQuestionsRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_MODEL_QUESTIONS, modelMapper.map(modelQuestions, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<NutritionLifestyle> nutritionLifestyles = nutritionLifestyleRepository
                .findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_NUTRITION_LIFESTYLE,
                modelMapper.map(nutritionLifestyles, new TypeToken<List<MetaDataDTO>>() {
                }.getType()));

        List<PhysicalExamination> physicalExaminations = physicalExaminationRepository
                .findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_PHYSICAL_EXAMINATION,
                modelMapper.map(physicalExaminations, new TypeToken<List<MetaDataDTO>>() {
                }.getType()));

        List<Reason> reasons = reasonRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_REASONS, modelMapper.map(reasons, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<Unit> units = unitRepository.findByNameNotLike(Constants.OTHER);
        metas.put(Constants.META_UNIT, modelMapper.map(units, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<RiskAlgorithm> riskAlgorithms = riskAlgorithmRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_RISK_ALGORITHM, modelMapper.map(riskAlgorithms, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<MedicalCompliance> medicalCompliances = medicalComplianceRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_MEDICAL_COMPLIANCES,
                modelMapper.map(medicalCompliances, new TypeToken<List<MetaDataDTO>>() {
                }.getType()));

        List<Symptom> symptoms = symptomRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_SYMPTOMS, modelMapper.map(symptoms, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));

        List<Diagnosis> diagnosis = diagnosisRepository.findByIsDeletedFalseAndIsActiveTrue();
        metas.put(Constants.META_DIAGNOSIS, modelMapper.map(diagnosis, new TypeToken<List<MetaDataDTO>>() {
        }.getType()));
        return metas;
    }

    /**
     * <p>
     * Gets mental health meta data for a particular country.
     * </p>
     *
     * @param countryId country ID of the user.
     * @return Collection on mental health meta data.
     */
    public List<Map<String, String>> getModelQuestions(Long countryId, Long cultureId,
            List<String> clinicalWorkflows) {
        List<Map<String, String>> response = new ArrayList<>();
        Map<String, List<MetaDataDTO>> dataMap = setMetaDateCache();
        List<MetaDataDTO> modelQuestions = dataMap.get(Constants.META_MODEL_QUESTIONS);
        if (!Objects.isNull(modelQuestions) && !modelQuestions.isEmpty()) {
            modelQuestions = modelQuestions.stream()
                    .filter(question -> (countryId.equals(question.getCountryId())
                            && clinicalWorkflows.contains(question.getWorkflow())))
                    .sorted(Comparator.comparing(MetaDataDTO::getDisplayOrder))
                    .toList();
            if (Objects.isNull(modelQuestions) || modelQuestions.isEmpty()) {
                modelQuestions = dataMap.get(Constants.META_MODEL_QUESTIONS).stream()
                        .filter(question -> (question.isDefault())).toList();
            }
            Map<String, List<MetaDataDTO>> questions = new HashMap<>();
            for (MetaDataDTO question : modelQuestions) {
                if (!questions.keySet().contains(question.getType())) {
                    questions.put(question.getType(), new ArrayList<>());
                }
                questions.get(question.getType()).add(question);
            }

            ObjectMapper objectMapper = JsonMapper.builder().build();
            for (List<MetaDataDTO> question : questions.values()) {
                try {
                    response.add(Map.of(Constants.TYPE, question.get(Constants.ZERO).getType(), Constants.QUESTIONS,
                            objectMapper.writeValueAsString(question)));
                } catch (JacksonException e) {
                    Logger.logError(" Error while construct JSON object : " + e.getMessage());
                    throw new Validation(1001);
                }
            }
        }
        return response;
    }

    /**
     * Construct input JSON for the region customization.
     *
     * @param unselectedWorkflowNames Unselected workflows.
     * @param customization           Region customizations.
     */
    private void constructInputFormJSON(List<String> unselectedWorkflowNames, CountryCustomization customization) {
        if (!unselectedWorkflowNames.isEmpty()) {
            try {
                JSONObject json = new JSONObject(customization.getFormInput());
                JSONArray formLayoutArray = json.optJSONArray(Constants.FORM_LAYOUT);
                JSONArray updatedFormLayoutArray = new JSONArray();
                for (int i = 0; i < formLayoutArray.length(); i++) { // List<Map<String,>>
                    JSONObject explrObject = formLayoutArray.getJSONObject(i);
                    if (!(unselectedWorkflowNames.contains(explrObject.optString(Constants.ID, Constants.EMPTY))
                    || unselectedWorkflowNames.contains(explrObject.optString(Constants.FAMILY, Constants.EMPTY))
                    || unselectedWorkflowNames.contains(explrObject.optString(Constants.PARENT_FAMILY, Constants.EMPTY)))) {
                        updatedFormLayoutArray.put(explrObject);
                    }
                }
                json.put(Constants.FORM_LAYOUT, updatedFormLayoutArray);
                customization.setFormInput(json.toString());
            } catch (Exception e) {
                Logger.logError(" Error while construct JSON object : " + e.getMessage());
                throw new Validation(1001);
            }
        }
    }

    /**
     * <p>
     * Sets screening map based on cusotmization.
     * </p>
     *
     * @param assessment    - assessment map
     * @param enrollment    - enrollment map
     * @param screening     - screening map
     * @param customization - entity
     */
    private void setScreening(NCDFromDTO assessment, NCDFromDTO enrollment,
            NCDFromDTO screening, CountryCustomization customization) {
        if (customization.getType().equalsIgnoreCase(Constants.SCREENING)) {
            screening.setForms(customization);
        }
        if (customization.getType().equalsIgnoreCase(Constants.ENROLLMENT)) {
            enrollment.setForms(customization);
        }
        if (customization.getType().equalsIgnoreCase(Constants.ASSESSMENT)) {
            assessment.setForms(customization);
        }
    }

    /**
     * {@inheritDoc}
     */
    public boolean checkAppVersion(int versionCodeReq) {
        return (!Objects.isNull(versionCheckExemptUsers) &&
                versionCheckExemptUsers.contains(UserContextHolder.getUserDto().getUsername())) ? Boolean.TRUE :
                (versionCodeReq >= appVersionCode);
    }

    /**
     * {@inheritDoc}
     */
    public MetaFormDTO getMetaFormData(String form){
            FormMetaUi obj = formMetaService.getMetaForms(form);
            if (null == obj) {
                return null;
            }
            return new MetaFormDTO(obj.getId(), obj.getFormName(),
                    obj.getComponents());
    }

    /**
     * {@inheritDoc}
     */
    public MenuDTO getMenu(SearchRequestDTO searchRequestDTO) {
        if (Objects.nonNull(searchRequestDTO.getRoleName()) && !searchRequestDTO.getRoleName().isEmpty()) {
            MenuDTO menu = modelMapper.map(getMenuByRoleName(searchRequestDTO.getRoleName(), searchRequestDTO.getCountryId(),
                    searchRequestDTO.getAppTypes()), MenuDTO.class);
            if (Objects.nonNull(workflowBuilder) && !workflowBuilder.isEnabled() && Objects.nonNull(menu.getMenus())) {
                menu.setMenus(withoutWorkflows(menu.getMenus()));
            }
            return menu;
        }
        return new MenuDTO();
    }

    /** The portal's left menu without its Workflows item, in every section: shown only while the Workflow Builder is on. */
    static List<Map<String, Object>> withoutWorkflows(List<Map<String, Object>> menus) {
        if (Objects.isNull(menus)) {
            return List.of();
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> sections : menus) {
            Map<String, Object> copy = new LinkedHashMap<>(sections);
            copy.replaceAll((section, items) -> items instanceof List<?> list
                    ? list.stream().filter(item -> !(item instanceof Map<?, ?> m && WORKFLOWS_MENU_ITEM.equals(m.get(Constants.NAME)))).toList()
                    : items);
            out.add(copy);
        }
        return out;
    }

    /**
     * <p>
     * Retrieves the menu for a given role name and country ID.
     * </p>
     *
     * @param roleName  {@link String} the name of the role for which the menu is to be retrieved
     * @param countryId {@link Long} the ID of the country for which the menu is to be retrieved
     * @return the menu corresponding to the given role name and country ID, or a default menu if no specific menu is found
     */
    private Menu getMenuByRoleName(String roleName, Long countryId, List<String> appTypes) {
        String appType = Objects.nonNull(appTypes)
                ? (appTypes.size() == Constants.ONE ? appTypes.getFirst() : Constants.NON_COMMUNITY)
                : null;
        List<Menu> menus = menuRepository.getMenuByRole(roleName, countryId, appType);
        return menus.stream()
                .filter(sideMenu -> (Objects.nonNull(countryId) && countryId.equals(sideMenu.getCountryId())))
                .findFirst()
                .orElse(menus.stream().filter(sideMenu -> Objects.isNull(sideMenu.getCountryId()))
                        .findFirst().orElse(new Menu()));
    }

    /**
     * {@inheritDoc}
     */
    public List<Symptom> getSymptoms() {
        return symptomRepository.findByIsDeletedFalseAndIsActiveTrue();
    }

    /**
     * {@inheritDoc}
     */
    public List<MetaDataDTO> getMessageMetaData() {
        return setMetaDateCache().get(Constants.META_MESSAGE);
    }

    /**
     *  Map JSON culture values with the respective culture ID.
     * @param cultureValue List of culture values.
     * @param jsonCultureValuesMap Culture JSON values mapped with the culture ID.
     */
    private void mapJSONCultureValuesWithCultureId(CultureValues cultureValue, Map<Long, Map<String, Map<Long, Object>>> jsonCultureValuesMap) {
        Map<String, Map<Long, Object>> cultureValues = new HashMap<>();
        if(jsonCultureValuesMap.containsKey(cultureValue.getCultureId())) {
            cultureValues = jsonCultureValuesMap.get(cultureValue.getCultureId());
        }
        if (cultureValues.containsKey(cultureValue.getFormName())) {
            cultureValues.get(cultureValue.getFormName()).put(cultureValue.getFormDataId(),
                    cultureValue.getJsonCultureValue());
        } else {
            Map<Long, Object> cultureMap = new HashMap<>();
            cultureMap.put(cultureValue.getFormDataId(), cultureValue.getJsonCultureValue());
            cultureValues.put(cultureValue.getFormName(), cultureMap);
        }
        jsonCultureValuesMap.put(cultureValue.getCultureId(), cultureValues);
    }

    /**
     * {@inheritDoc}
     */
    public Culture findCulture(String name) {
        return cultureRepository.findByNameIgnoreCase(name);
    }

    /**
     * {@inheritDoc}
     */
    public List<Frequency> getAllFrequencies() {
        return frequencyRepository.findByIsDeletedFalseAndIsActiveTrue();
    }

    /**
     * {@inheritDoc}
     */
    public List<MetaDataDTO> getLifestyles() {
        Map<String, List<MetaDataDTO>> dataMap = setMetaDateCache();
        List<MetaDataDTO> lifestyles = dataMap.get(Constants.META_LIFESTYLE);
        return lifestyles;

    }

    /**
     * {@inheritDoc}
     */
    public List<MetaDataDTO> getShasthyaShebikaPrefix() {
        Logger.logInfo("Getting Shasthya Shebika prefix metadata");
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        // Query meta table for entries with type = 'Shasthya Shebika Prefix'
        List<com.mdtlabs.coreplatform.spiceservice.common.model.Meta> metaList = metaRepository
                .findByTypeAndIsActiveTrueAndIsDeletedFalse("Shasthya Shebika Prefix");
        // Convert to DTO and sort by displayOrder
        List<MetaDataDTO> result = modelMapper.map(metaList, new TypeToken<List<MetaDataDTO>>() {
        }.getType());
        if (result != null && !result.isEmpty()) {
            result.sort(Comparator.comparing(MetaDataDTO::getDisplayOrder, Comparator.nullsLast(Comparator.naturalOrder())));
        }
        Logger.logInfo("Retrieved " + (result != null ? result.size() : 0) + " Shasthya Shebika prefix entries");
        return result != null ? result : new ArrayList<>();
    }

    private List<NearestHealthFacilityDTO> toNearestHealthFacilityDTOs(List<HealthFacilityDTO> facilities) {
        if (facilities == null || facilities.isEmpty()) {
            return List.of();
        }
        return facilities.stream().map(this::toNearestHealthFacilityDTO).toList();
    }

    private NearestHealthFacilityDTO toNearestHealthFacilityDTO(HealthFacilityDTO hf) {
        NearestHealthFacilityDTO dto = new NearestHealthFacilityDTO();
        dto.setId(hf.getId());
        dto.setName(hf.getName());
        dto.setType(hf.getType());
        dto.setTenantId(hf.getTenantId());
        dto.setFhirId(hf.getFhirId());
        dto.setPhuFocalPersonNumber(hf.getPhuFocalPersonNumber());
        if (hf.getLinkedVillages() != null) {
            dto.setLinkedVillages(hf.getLinkedVillages().stream().map(v -> {
                NearestHealthFacilityDTO.LinkedVillageDTO lv = new NearestHealthFacilityDTO.LinkedVillageDTO();
                lv.setId(v.getId());
                return lv;
            }).toList());
        }
        if (hf.getDistrict() != null) {
            NearestHealthFacilityDTO.DistrictDTO district = new NearestHealthFacilityDTO.DistrictDTO();
            district.setId(hf.getDistrict().getId());
            dto.setDistrict(district);
        }
        if (hf.getChiefdom() != null) {
            NearestHealthFacilityDTO.ChiefdomDTO chiefdom = new NearestHealthFacilityDTO.ChiefdomDTO();
            chiefdom.setId(hf.getChiefdom().getId());
            dto.setChiefdom(chiefdom);
            dto.setChiefdomId(hf.getChiefdom().getId());
        }
        return dto;
    }

}
