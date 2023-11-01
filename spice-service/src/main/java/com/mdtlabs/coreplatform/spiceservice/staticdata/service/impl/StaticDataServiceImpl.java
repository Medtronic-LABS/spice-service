package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.json.JSONArray;
import org.json.JSONObject;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserTenantsContextHolder;
import com.mdtlabs.coreplatform.common.exception.Validation;
import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicalReviewStaticDataDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MetaFormDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.SiteResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.StaticDataDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.StaticDataMetaDTO;
import com.mdtlabs.coreplatform.common.model.entity.Account;
import com.mdtlabs.coreplatform.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.common.model.entity.Country;
import com.mdtlabs.coreplatform.common.model.entity.County;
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
import com.mdtlabs.coreplatform.common.model.entity.spice.FormMetaUi;
import com.mdtlabs.coreplatform.common.model.entity.spice.Frequency;
import com.mdtlabs.coreplatform.common.model.entity.spice.FrequencyType;
import com.mdtlabs.coreplatform.common.model.entity.spice.Lifestyle;
import com.mdtlabs.coreplatform.common.model.entity.spice.MedicalCompliance;
import com.mdtlabs.coreplatform.common.model.entity.spice.ModelQuestions;
import com.mdtlabs.coreplatform.common.model.entity.spice.NutritionLifestyle;
import com.mdtlabs.coreplatform.common.model.entity.spice.PhysicalExamination;
import com.mdtlabs.coreplatform.common.model.entity.spice.Reason;
import com.mdtlabs.coreplatform.common.model.entity.spice.RegionCustomization;
import com.mdtlabs.coreplatform.common.model.entity.spice.SideMenu;
import com.mdtlabs.coreplatform.common.model.entity.spice.Symptom;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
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
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import com.mdtlabs.coreplatform.spiceservice.symptom.service.SymptomService;

/**
 * <p>
 * This service implements the static data service and is responsible for
 * implementing business logic needed to get meta data related to the service.
 * </p>
 *
 * @author Niraimathi S created on Jun 30, 2022
 */
@Service
public class StaticDataServiceImpl implements StaticDataService {

	@Autowired
	private AdminApiInterface adminApiInterface;
	
	@Autowired
	private ComorbidityService comorbidityService;
	
	@Autowired
	private ComplaintsService complaintsService;
	
	@Autowired
	private ComplicationService complicationService;
	
	@Autowired
    private CultureService cultureService;
	
	@Autowired
	private CurrentMedicationService currentMedicationService;
	
	@Autowired
	private DiagnosisService diagnosisService;
	
	@Autowired
	private DosageFormService dosageFormService;
	
	@Autowired
	private DosageFrequencyService dosageFrequencyService;
	
	@Autowired
	private FormMetaService formMetaService;
	
	@Autowired
	private FrequencyService frequencyService;

    @Autowired
    private FrequencyTypeService frequencyTypeService;
	
	@Autowired
	private LifestyleService lifestyleService;
	
	@Autowired
	private MedicalComplianceService medicalComplianceService;
	
	private ModelMapper mapper = new ModelMapper();
	
	@Autowired
	private ModelQuestionsService modelQuestionsService;
	
	@Autowired
	private NutritionLifestyleService nutritionLifestyleService;
	
	@Autowired
	private PhysicalExaminationService physicalExaminationService;
	
	@Autowired
	private ReasonService reasonService;
	
	@Autowired
	private RiskAlgorithmService riskAlgorithmService;
	
	@Autowired
	private SideMenuService sideMenuService;
	
	@Autowired
	private SymptomService symptomService;

    @Value("${app.app-version}")
    private String appVersion;
	
	@Autowired
	private UnitRepository unitRepository;
		
	private Map<Long, Object> jsonCultureMap = new HashMap<>();
	
    private Map<Long, String>  cultureMap = new HashMap<>();

    @Value("${app.workflow}")
    private String workflow;

    @Value("${app.workflowEnabledSites}")
    private String workflowEnabledSites;


    /**
     * {@inheritDoc}
     */
    public StaticDataDTO getStaticData(Long cultureId) {
        String token = CommonUtil.getAuthToken();
        Long tenantId = UserSelectedTenantContextHolder.get();
        List<Site> sites = adminApiInterface.getSitesByTenantIds(token, tenantId, UserTenantsContextHolder.get());
        Account account = adminApiInterface.getAccountById(token, tenantId, sites.get(0).getAccountId());
        Map<String, Boolean> clinicalWorkflowResponse = new HashMap<>();

        StaticDataDTO response = new StaticDataDTO();
        UserDTO userDto = UserContextHolder.getUserDto();
        List<String> userRoles = userDto.getRoles().stream().map(RoleDTO::getName).toList();
        List<Long> siteIds = sites.stream().map(Site::getId).toList();
        response.setPrograms(adminApiInterface.getPrograms(token, tenantId, siteIds));
        response.setAccountId(account.getId());
        Optional<Site> optionalSite = sites.stream()
            .filter(site -> Objects.equals(site.getTenantId(), tenantId)).findFirst();
        
        Site userSite = optionalSite.isPresent() ? optionalSite.get() : sites.get(0);
        response.setOperatingUnitId(userSite.getOperatingUnit().getId());
        response.setSites(constructSiteAndUserRole(sites, userDto, userRoles));
        response.setCultures(cultureService.getAllCultures());
        response.setOperatingSites(
            adminApiInterface.getSitesByOperatingUnitId(token, tenantId, userSite.getOperatingUnit().getId()));
        cultureId = (Objects.isNull(cultureId) || Constants.ZERO == cultureId) ?
                cultureService.getCultureByName(Constants.DEFAULT_CULTURE_VALUE).getId() : cultureId;
        setMetaData(response, userDto.getCountry().getId(), token, tenantId, userRoles,
               cultureId);
        Site defaultSite = getDefaultSite(tenantId, sites);
        for (AccountWorkflow accountWorkflow : account.getClinicalWorkflows()) {
            if(Arrays.asList(workflow.split(Constants.COMMA)).contains(accountWorkflow.getWorkflow())) {
                if (Arrays.asList(workflowEnabledSites.split(Constants.COMMA)).contains(defaultSite.getId().toString())) {
                    clinicalWorkflowResponse.put(accountWorkflow.getWorkflow(), true);
                }
            } else {
                clinicalWorkflowResponse.put(accountWorkflow.getWorkflow(), true);
            }
        }
        List<AccountWorkflow> workflows = adminApiInterface.getAllAccountWorkFlows(token, tenantId);
        List<String> unselectedWorkflowNames = new ArrayList<>();
        for (AccountWorkflow accountWorkflow : workflows) {
            if (!clinicalWorkflowResponse.keySet().contains(accountWorkflow.getWorkflow())) {
                unselectedWorkflowNames.add(accountWorkflow.getWorkflow());
            }
        }
        response.setClinicalWorkflow(clinicalWorkflowResponse);
        response.setMentalHealth(getMentalHealthStaticData(userDto.getCountry().getId(), cultureId, clinicalWorkflowResponse));
        if (!Objects.isNull(defaultSite)) {
            response.setDefaultSite(defaultSite);
            getAccountCustomization(defaultSite, response, token, tenantId, unselectedWorkflowNames, account.getCustomizedWorkflows(), cultureId);
        }
        return response;
    }

	/**
	 * <p>
	 * Find the default site from list of site using tenant id.
	 * </p>
	 *
	 * @param tenantId - tenant ID
	 * @param sites - sites
	 * @return Site Entity
	 */
	private Site getDefaultSite(Long tenantId, List<Site> sites) {
	    for (Site site  : sites) {
		    if (tenantId.equals(site.getTenantId())) {
				return site;
			}
		}
		return null;
	}
	
	/**
	 * <p>
	 * This method construct site user role name.
	 * </p>
	 *
	 * @param sites - site list
	 * @param userDto - userDTO containing user details
	 * @param userRoles - user roles
	 * @return List of SiteDTO
	 */
	private List<SiteResponseDTO> constructSiteAndUserRole(List<Site> sites, UserDTO userDto, List<String> userRoles) {
        List<String> roleDisplayNames = userDto.getRoles().stream().map(role -> Constants.ROLES.get(role.getName())).toList();
        Set<Long> countryIds = sites.stream().map(Site::getCountryId).collect(Collectors.toSet());
        Set<Long> countyIds = sites.stream().map(Site::getCountyId).collect(Collectors.toSet());
        Set<Long> subCountyIds = sites.stream().map(Site::getSubCountyId).collect(Collectors.toSet());
        String token = CommonUtil.getAuthToken();
        Long tenantId = UserSelectedTenantContextHolder.get();
        List<Country> countries = adminApiInterface.getCountries(token, tenantId, countryIds);
        List<County> counties = adminApiInterface.getCounties(token, tenantId, countyIds);
        List<Subcounty> subCounties = adminApiInterface.getSubcounties(token, tenantId, subCountyIds);
        mapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        List<SiteResponseDTO> siteDtoList = mapper.map(sites, new TypeToken<List<SiteResponseDTO>>() {}.getType());
        siteDtoList.stream().forEach(siteDto -> {
        	siteDto.setRoleName(userRoles);
            siteDto.setDisplayName(roleDisplayNames);
            countries.forEach( entry -> {
            	  if(siteDto.getCountryId().equals(entry.getId())) {
            		  siteDto.setCountryName(entry.getName());
            	  }
            });
            counties.forEach( entry -> {
	          	  if(siteDto.getCountyId().equals(entry.getId())) {
	          		  siteDto.setCountyName(entry.getName());
	          	  }
            });
            subCounties.forEach( entry -> {
            	  if(siteDto.getSubCountyId().equals(entry.getId())) {
            		  siteDto.setSubCountyName(entry.getName());
            	  }
            });
        });
        
        return siteDtoList;
    }

    /**
     * <p>
     * Sets meta data like DosageForms, Units, etc.,
     * </p>
     *
     * @param response  Object containing meta data.
     * @param countryId user country id
     */
    private void setMetaData(StaticDataDTO response, long countryId, String token, long tenantId,
            List<String> userRoles, long cultureId) {
        Map<String, Map<Long, String>> cultureValuesMap;
        Map<String, Map<Long, Object>> jsonCultureValuesMap;
        if (Constants.CULTURE_VALUES_MAP.isEmpty()) {
            cultureService.getCultureValues();
        }
        cultureValuesMap = Constants.CULTURE_VALUES_MAP.get(cultureId);
        jsonCultureValuesMap = Constants.JSON_CULTURE_VALUES_MAP.get(cultureId);
        List<SideMenu> sideMenus = sideMenuService.getSideMenus(userRoles);
        jsonCultureMap = jsonCultureValuesMap.get(Constants.CULTURE_VALUE_SIDE_MENU);
        sideMenus.stream().forEach(sideMenu -> sideMenu.setCultureValues(jsonCultureMap.get(sideMenu.getId())));
        response.setMenus(sideMenus);
        if (!Objects.isNull(sideMenus.get(Constants.ZERO))) {
            for (String meta : sideMenus.get(Constants.ZERO).getMeta()) {
                switch (meta) {
                    case Constants.DOSAGE_FORM:
                        cultureMap = cultureValuesMap.get(Constants.DOSAGE_FORM);
                        List<DosageForm> dosageForms = dosageFormService.getDosageFormNotOther();
                        dosageForms.stream().forEach(form -> form.setCultureValue(cultureMap.get(form.getId())));
                        response.setDosageForm(dosageForms);
                        break;
                    case Constants.NUTRITION_LIFESTYLE:
                        cultureMap = cultureValuesMap.get(Constants.NUTRITION_LIFESTYLE);
                        Set<NutritionLifestyle> nutritionLifestyles = nutritionLifestyleService
                                .getNutritionLifestyleByIds(cultureMap.keySet());
                        nutritionLifestyles.stream()
                                .forEach(lifestyle -> lifestyle.setCultureValue(cultureMap.get(lifestyle.getId())));
                        response.setNutritionLifestyle(nutritionLifestyles.stream().toList());
                        break;
                    case Constants.CULTURE_VALUE_SYMPTOMS:
                        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_SYMPTOMS);
                        List<Symptom> symptoms = symptomService.getSymptoms();
                        symptoms.stream().forEach(symptom -> symptom.setCultureValue(cultureMap.get(symptom.getId())));
                        response.setSymptoms(symptoms);
                        break;
                    case Constants.CULTURE_VALUE_MEDICAL_COMPLIANCES:
                        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_MEDICAL_COMPLIANCES);
                        List<MedicalCompliance> medicalCompliances = medicalComplianceService.getMedicalCompliances();
                        medicalCompliances.stream()
                                .forEach(compliance -> compliance.setCultureValue(cultureMap.get(compliance.getId())));
                        response.setMedicalCompliances(medicalCompliances);
                        break;
                    case Constants.CULTURE_VALUE_DIAGNOSIS:
                        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_DIAGNOSIS);
                        List<Diagnosis> diagnosisList = diagnosisService.getDiagnosis();
                        diagnosisList.stream()
                                .forEach(diagnosis -> diagnosis.setCultureValue(cultureMap.get(diagnosis.getId())));
                        response.setDiagnosis(diagnosisList);
                        break;
                    case Constants.CULTURE_VALUE_REASONS:
                        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_REASONS);
                        List<Reason> reasons = reasonService.getReasons();
                        reasons.stream().forEach(reason -> reason.setCultureValue(cultureMap.get(reason.getId())));
                        response.setReasons(reasons);
                        break;
                    case Constants.UNIT:
                        response.setUnits(unitRepository.findByNameNotLike(Constants.OTHER));
                        break;
                    case Constants.DOSAGE_FREQUENCY:
                        response.setDosageFrequency(
                                dosageFrequencyService
                                        .getDosageFrequency(Sort.by(Sort.Direction.ASC, Constants.DISPLAY_ORDER)));
                        break;
                    default:
                        break;
                }
            }

           

        }

    }
        
        
        
        

    /**
     * <p>
     * To get account or region based workflow.
     * </p>
     *
     * @param response  object containing meta data.
     * @return List - list of account customization entity
     */
    private List<AccountCustomization> getAccountCustomization(Site defaultSite, StaticDataDTO response, String token,
            long tenantId, List<String> unselectedWorkflowNames, List<AccountWorkflow> customizdWorkflows,
            long cultureId) {
        List<String> screenTypes = new ArrayList<>(Arrays.asList(Constants.WORKFLOW_ENROLLMENT,
                Constants.WORKFLOW_SCREENING, Constants.WORKFLOW_ASSESSMENT, Constants.MODULE));
        List<String> category = List.of(Constants.INPUT_FORM, Constants.CONSENT_FORM);
        List<AccountCustomization> accountCustomizations = adminApiInterface.getAccountCustomization(token, tenantId,
                Map.of(Constants.SCREEN_TYPES, screenTypes, Constants.CATEGORY, category, Constants.COUNTRY_ID,
                        defaultSite.getCountryId()));
        List<Map<String, Object>> customizedModules = new ArrayList<>();
        if (null != accountCustomizations && !accountCustomizations.isEmpty()) {
            for (AccountCustomization form : accountCustomizations) {
                if (form.getType().equals(Constants.MODULE) && customizdWorkflows.stream().map(BaseEntity::getId)
                        .toList().contains(form.getClinicalWorkflowId())) {
                    Map<String, Object> customForm = new HashMap<>();
                    Optional<AccountWorkflow> optionalAccountWorkflow = customizdWorkflows.stream()
                            .filter(flow -> flow.getId().equals(form.getClinicalWorkflowId())).findAny();
                    if (optionalAccountWorkflow.isPresent()) {
                        customForm.put(Constants.VIEW_SCREENS, optionalAccountWorkflow.get().getViewScreens());
                    }
                    customForm.put(Constants.FORM_INPUT, form.getFormInput());
                    customForm.put(Constants.ID, form.getClinicalWorkflowId());
                    customizedModules.add(customForm);
                }
            }
        }
        response.setCustomizedWorkflow(customizedModules);
        List<String> regionConsentFormTypes = screenTypes;
        if (!regionConsentFormTypes.isEmpty()) {
            constructRegionCustomization(token, tenantId, unselectedWorkflowNames, response,
                    cultureId);
        }
        return accountCustomizations;
    }

	/**
	 * <p>
	 * Construct regional customization based on inputs.
	 * </p>
	 *
	 * @param token - Authorization token
	 * @param tenantId - user tenant ID
	 * @param unselectedWorkflowNames - unselected workflow names
	 * @param response - static data response
	 */
	private void constructRegionCustomization(String token, long tenantId, List<String> unselectedWorkflowNames,
		StaticDataDTO response, long cultureId) {
        List<RegionCustomization> regionCustomizations = adminApiInterface.getRegionCustomizationsByCategory(token, tenantId, cultureId, Constants.INPUT_FORM);
        Map<String, String> assessment = new HashMap<>();
		Map<String, String> enrollment = new HashMap<>();
		Map<String, String> screening = new HashMap<>();
		if (!Objects.isNull(regionCustomizations) && !regionCustomizations.isEmpty()) {
		    for (RegionCustomization customization : regionCustomizations) {
                constructInputFormJSON(unselectedWorkflowNames, customization);
                setScreening(assessment, enrollment, screening, customization);
		    }
		}
		response.setEnrollment(enrollment);
        response.setAssessment(assessment);
        response.setScreening(screening);
	}

    /**
     * Construct input JSON for the region customization.
     *
     * @param unselectedWorkflowNames Unselected workflows.
     * @param customization Region customizations.
     */
    private void constructInputFormJSON(List<String> unselectedWorkflowNames, RegionCustomization customization) {
        if  (!unselectedWorkflowNames.isEmpty()) {
            try {
                JSONObject json = new JSONObject(customization.getFormInput());
                JSONArray formLayoutArray = json.optJSONArray(Constants.FORM_LAYOUT);
                JSONArray updatedFormLayoutArray = new JSONArray();
                for (int i = 0; i < formLayoutArray.length(); i++) {        // List<Map<String,>>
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
     * @param assessment - assessment map
     * @param enrollment - enrollment map
     * @param screening - screening map
     * @param customization - entity
     */
    private void setScreening(Map<String, String> assessment, Map<String, String> enrollment,
            Map<String, String> screening, RegionCustomization customization) {

        if (customization.getType().equalsIgnoreCase(Constants.SCREENING)) {
            screening.put(customization.getCategory(), customization.getFormInput());
        }
        if (customization.getType().equalsIgnoreCase(Constants.ENROLLMENT)) {
            enrollment.put(customization.getCategory(), customization.getFormInput());
        }
        if (customization.getType().equalsIgnoreCase(Constants.ASSESSMENT)) {
            assessment.put(customization.getCategory(), customization.getFormInput());
        }
    }

    /**
     * <p>
     * Gets mental health meta data for a particular country.
     * </p>
     *
     * @param countryId country ID of the user.
     * @return Collection on mental health meta data.
     */
    public List<Map<String, String>> getMentalHealthStaticData(Long countryId, Long cultureId,Map<String, Boolean> clinicalResponse) {
        if(Constants.CULTURE_VALUES_MAP.isEmpty()) {
            cultureService.getCultureValues();
        }
        Map<String, Map<Long, String>> cultureValuesMap = Constants.CULTURE_VALUES_MAP.get(cultureId);
        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_MODEL_QUESTIONS);
        List<ModelQuestions> modelQuestions = modelQuestionsService.getModelQuestionsByWorkflow(countryId, clinicalResponse.keySet());
        if (Objects.isNull(modelQuestions) || modelQuestions.isEmpty()) {
            modelQuestions = modelQuestionsService.getModelQuestionsByIsDefault();
        }
        modelQuestions.stream().forEach(question -> question.setCultureValue(cultureMap.get(question.getId())));
        Map<String, List<ModelQuestions>> questions = new HashMap<>();
        for (ModelQuestions question : modelQuestions) {
            if (!questions.keySet().contains(question.getType())) {
                questions.put(question.getType(), new ArrayList<>());
            }
            questions.get(question.getType()).add(question);
        }

        List<Map<String, String>> response = new ArrayList<>();
        ObjectMapper objectMapper = new ObjectMapper();
        for (List<ModelQuestions> question : questions.values()) {
            try {
                response.add(Map.of(Constants.TYPE, question.get(Constants.ZERO).getType(), Constants.QUESTIONS,
            		objectMapper.writeValueAsString(question)));
            } catch (JsonProcessingException e) {
            	Logger.logError(" Error while construct JSON object : " + e.getMessage());
                throw new Validation(1001);
            }
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public MedicalReviewStaticDataDTO getMedicalReviewStaticData(Long cultureId) {
        MedicalReviewStaticDataDTO response = new MedicalReviewStaticDataDTO();
        cultureId = (Objects.isNull(cultureId) || Constants.ZERO == cultureId) ? cultureService.getCultureByName(Constants.DEFAULT_CULTURE_VALUE).getId() : cultureId;
        if(Constants.CULTURE_VALUES_MAP.isEmpty() || Constants.JSON_CULTURE_VALUES_MAP.isEmpty()) {
            cultureService.getCultureValues();
        }
        Map<String, Map<Long, String>> cultureValuesMap = Constants.CULTURE_VALUES_MAP.get(cultureId);
        Map<String, Map<Long, Object>> jsonCultureValuesMap = Constants.JSON_CULTURE_VALUES_MAP.get(cultureId);
        
        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_COMORBIDITIES);
        List<Comorbidity> comorbidities = comorbidityService.getComorbidities();
        comorbidities.stream().forEach(comorbidity -> comorbidity.setCultureValue(cultureMap.get(comorbidity.getId())));
        response.setComorbidity(comorbidities);        
        
        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_COMPLAINTS);   
        List<Complaints> compliants = complaintsService.findByIsDeletedFalseAndIsActiveTrue();
        compliants.stream().forEach(compliant -> compliant.setCultureValue(cultureMap.get(compliant.getId())));
        response.setComplaints(compliants);
        
        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_CURRENT_MEDICATION);
        List<CurrentMedication> currentMedications = currentMedicationService
                .getCurrentMedicationByIds(cultureMap.keySet());
        currentMedications.stream().forEach(medication -> medication.setCultureValue(cultureMap.get(medication.getId())));
        response.setCurrentMedication(currentMedications);
        
        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_COMPLICATIONS);
        List<Complication> complications = complicationService.getComplications();
        complications.stream().forEach(complication -> complication.setCultureValue(cultureMap.get(complication.getId())));
        response.setComplications(complications);
        
        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_PHYSICAL_EXAMINATION);
        List<PhysicalExamination> physicalExaminations = physicalExaminationService.getPhysicalExamination();
        physicalExaminations.stream().forEach(physicalExam -> physicalExam.setCultureValue(cultureMap.get(physicalExam.getId())));
        response.setPhysicalExamination(physicalExaminations);
        
        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_LIFESTYLE_QUESTIONS);
        List<Lifestyle> lifestyles = lifestyleService.getLifestyles();
        lifestyles.stream().forEach(lifestyle -> lifestyle.setCultureValue(cultureMap.get(lifestyle.getId())));
        
        jsonCultureMap = jsonCultureValuesMap.get(Constants.CULTURE_VALUE_LIFESTYLE_ANSWERS);
        lifestyles.stream().forEach(lifestyle -> lifestyle.setCultureValueAnswers((jsonCultureMap.get(lifestyle.getId())))); 
        response.setLifestyle(lifestyles);
        
        cultureMap = cultureValuesMap.get(Constants.CULTURE_VALUE_FREQUENCY);
        List<Frequency> frequencies = frequencyService.getFrequencies();
        frequencies.stream().forEach(frequency -> frequency.setCultureValue(cultureMap.get(frequency.getId())));
        List<FrequencyType> frequencyTypes = frequencyTypeService.getFrequencyTypesByCultureId(cultureId);
        Map<String, Map<String, Object>> frequencyCultureMap = new HashMap<>();

        frequencyTypes.forEach(
                frequency -> {
                        Map<String, Object> freqMap = new HashMap<>();
                        freqMap.put(Constants.CULTURE_VALUE, frequency.getCultureValue());
                        freqMap.put(Constants.DISPLAY_ORDER, frequency.getDisplayOrder());
                        frequencyCultureMap.put(frequency.getType(), freqMap);
                }
        );
        List<Map<String, Object>> forms = new ArrayList<>();
        Constants.FREQUENCIES.values().stream().forEach(frequency -> {
            Map<String, Object> freqMap = new HashMap<>();
            Map<String, Object> freqTypeMap = frequencyCultureMap.get(frequency.get(Constants.TYPE.toUpperCase()));
            freqMap.put(Constants.LABLE_NAME, frequency.get(Constants.LABEL.toUpperCase()));
            freqMap.put(Constants.FREQ_KEY, frequency.get(Constants.FREQ_KEY.toUpperCase()));
            freqMap.put(Constants.CULTURE_VALUE, freqTypeMap.get(Constants.CULTURE_VALUE));
            freqMap.put(Constants.DISPLAY_ORDER, freqTypeMap.get(Constants.DISPLAY_ORDER));
            forms.add(freqMap);
        });
        List<String> options = frequencies.stream().filter(frequency -> frequency.getType().equals(Constants.DEFAULT))
            .map(Frequency::getCultureValue).toList();
        response.setTreatmentPlanFormData(Map.of(Constants.FORMS, forms, Constants.OPTIONS, options));
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public MetaFormDTO getMetaFormData(String form) {
        FormMetaUi obj = formMetaService.getMetaForms(form);
        if (null == obj) {
            return null;
        }
        return new MetaFormDTO(obj.getId(), obj.getFormName(),
        		obj.getComponents());
    }
    
	/**
	 * <p>
	 * Clears static data.
	 * </p>
	 *
	 */
	public void clearStaticData() {
		Constants.COMPLAINTS.clear();
		Constants.NUTRITION_LIFESTYLES.clear();
		Constants.PHYSICALEXAMINATIONS.clear();
		Constants.FREQUENCY_LIST.clear();
		Constants.LIFESTYLES.clear();
		Constants.DOSAGE_FORMS.clear();
		Constants.DIAGNOSIS.clear();
		Constants.DOSAGE_FREQUENCIES.clear();
		Constants.MEDICAL_COMPLIANCES.clear();
		Constants.MODEL_QUESTIONS.clear();
		Constants.RISK_ALGORITHMS.clear();
		Constants.REASONS.clear();
		Constants.SYMPTOMS.clear();
		Constants.SIDE_MENUS.clear();
		Constants.COMORBIDITIES.clear();
		Constants.COMPLICATIONS.clear();
		Constants.FORM_META_UIS.clear();
		Constants.CULTURE_VALUES_MAP.clear();
		Constants.JSON_CULTURE_VALUES_MAP.clear();
        Constants.MESSAGES.clear();
	}

    /**
     * {@inheritDoc}
     */
    public boolean checkAppVersion(String appVersionReq) {
        return (null != appVersionReq && appVersion.equals(appVersionReq));
    }

    @Override
    public StaticDataMetaDTO getStaticMetaData(Long cultureId) {
        String token = CommonUtil.getAuthToken();
        Long tenantId = UserSelectedTenantContextHolder.get();
        UserDTO userDto = UserContextHolder.getUserDto();
        StaticDataMetaDTO response = new StaticDataMetaDTO();
        List<Site> sites = adminApiInterface.getSitesByTenantIds(token, tenantId, UserTenantsContextHolder.get());
        Site defaultSite = getDefaultSite(tenantId, sites);
        List<String> screenTypes = new ArrayList<>(Arrays.asList(Constants.WORKFLOW_ENROLLMENT,
        Constants.WORKFLOW_SCREENING, Constants.WORKFLOW_ASSESSMENT, Constants.MODULE));
        List<String> category = List.of(Constants.CONSENT_FORM);
        List<AccountCustomization> accountCustomizations = adminApiInterface.getAccountCustomization(token, tenantId,
        Map.of(Constants.SCREEN_TYPES, screenTypes, Constants.CATEGORY, category, Constants.COUNTRY_ID,
        userDto.getCountry().getId()));

        List<AccountCustomization> accountConsentForms = new ArrayList<>();
        if (null != accountCustomizations && !accountCustomizations.isEmpty()) {
            accountConsentForms = accountCustomizations.stream()
                    .filter(customization -> !Objects.isNull(customization.getAccountId())
                            && customization.getAccountId().equals(defaultSite.getAccountId())
                            && customization.getCategory().equals("Consent_form"))
                    .toList();
        }
        Map<String, String> accountConsentFormTypes = new HashMap<>();

        if (!accountConsentForms.isEmpty()) {
            accountConsentForms.stream().forEach( consentForms ->
                accountConsentFormTypes.put(consentForms.getType(), consentForms.getFormInput())
            );
        }

        Map<String, String> assessment = new HashMap<>();
		Map<String, String> enrollment = new HashMap<>();
		Map<String, String> screening = new HashMap<>();
        List<RegionCustomization> regionCustomizations = adminApiInterface.getRegionCustomizationsByCategory(token, tenantId, cultureId, Constants.CONSENT_FORM);
		if (!Objects.isNull(regionCustomizations) && !regionCustomizations.isEmpty()) {
		    for (RegionCustomization customization : regionCustomizations) {
		        if (accountConsentFormTypes.keySet().contains(customization.getType()))  {
                    customization.setFormInput(
                            accountConsentFormTypes.get(customization.getType())
                    );
                }
                setScreening(assessment, enrollment, screening, customization);
		    }
		}
        response.setEnrollment(enrollment);
        response.setAssessment(assessment);
        response.setScreening(screening);
        response.setCountries(List.of(adminApiInterface.getCountryById(token, tenantId, userDto.getCountry().getId())));
        response.setCounties(adminApiInterface.getAllCountyByCountryId(token, tenantId, userDto.getCountry().getId()));
        response.setSubcounties(adminApiInterface.getAllSubCountyByCountryId(token, tenantId, userDto.getCountry().getId()));
        response.setCvdRiskAlgorithms(riskAlgorithmService.getRiskAlogorithms(userDto.getCountry().getId()).getCvdRiskAlgorithm());
        return response;
    }
}
