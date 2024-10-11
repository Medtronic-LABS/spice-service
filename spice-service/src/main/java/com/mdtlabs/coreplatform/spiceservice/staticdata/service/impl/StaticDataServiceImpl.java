package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.spiceservice.common.dto.RegionCustomizationDTO;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.DosageFrequencyDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.DosageFrequency;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiseaseCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FrequencyDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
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
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DosageFrequencyRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MenuRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MetaRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ObstetricExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.PresentingComplaintsRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.SystemicExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;

/**
 * <p>
 * This service implements the static data service and is responsible for
 * implementing business logic needed to get meta data related to the service.
 * </p>
 */
@Service
public class StaticDataServiceImpl implements StaticDataService {

    @Autowired
    private FormMetaRepository formMetaRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private AdminServiceApiInterface adminServiceApiInterface;

    @Autowired
    private UserServiceApiInterface userServiceApiInterface;

    @Autowired
    private MenuRepository menuRepository;

    @Autowired
    private MetaRepository metaRepository;

    @Autowired
    private SymptomRepository symptomRepository;

    @Autowired
    private PresentingComplaintsRepository presentingComplaintsRepository;

    @Autowired
    private SystemicExaminationRepository systemicExaminationRepository;

    @Autowired
    private DiseaseCategoryRepository diseaseCategoryRepository;

    @Autowired
    private ExaminationRepository examinationRepository;

    @Autowired
    private RedisTemplate<String, Map<String, List<MetaDataDTO>>> redisTemplate;

    @Autowired
    private ObstetricExaminationRepository obstetricExaminationRepository;

    @Autowired
    private DosageFrequencyRepository dosageFrequencyRepository;

    @Value("${app.smart-anc}")
    private Boolean isSmartAnc;

    /**
     * {@inheritDoc}
     */
    public StaticUserDataResponseDTO getUserStaticData() {
        ModelMapper mapper = new ModelMapper();
        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();
        UserDTO userDTO = UserContextHolder.getUserDto();
        Long tenantId = userDTO.getTenantId();
        List<HealthFacilityDTO> tenantHealthFacilities = adminServiceApiInterface.getHealthFacilitiesByTenants(CommonUtil.getAuthToken(), userDTO.getClient(),
                UserContextHolder.getUserDto().getOrganizations().stream().map(BaseEntity::getId).toList());
        Set<VillageDTO> villages = new HashSet<>();
        Set<Long> clinicalIds = new HashSet<>();

        tenantHealthFacilities.forEach(healthFacility -> {
            clinicalIds.addAll(healthFacility.getClinicalWorkflows().stream().map(BaseEntity::getId).toList());
            if (tenantId.equals(healthFacility.getTenantId())) {
                response.setDefaultHealthFacility(healthFacility);
            }
            villages.addAll(healthFacility.getLinkedVillages());
        });
        if (Objects.isNull(response.getDefaultHealthFacility())) {
            throw new SpiceValidation(1009);
        }
        response.setConsentForm(getConsentForm());
        response.setClinicalIds(clinicalIds);
        response.setUserHealthFacilities(tenantHealthFacilities);
        List<HealthFacilityDTO> healthFacilities = adminServiceApiInterface.getHealthFacilitiesByChiefdom(CommonUtil.getAuthToken(), userDTO.getClient(), response.getDefaultHealthFacility().getChiefdom().getId());
        response.setNearestHealthFacilities(healthFacilities);
        UserResponseDTO userResponse = userServiceApiInterface.getUserVillages(CommonUtil.getAuthToken(), userDTO.getClient(),
                userDTO.getId()).getBody();
        List<Long> villageIds = userResponse.getVillages().isEmpty()
                ? villages.stream().map(VillageDTO::getId).toList()
                : userResponse.getVillages().stream().map(VillageDTO::getId).toList();
        response.setVillages(adminServiceApiInterface.getVillageByIds(CommonUtil.getAuthToken(), userDTO.getClient(), villageIds));
        response.setFrequency(mapper.map(metaRepository.findByCategoryAndIsDeletedFalseAndIsActiveTrue(Constants.MEDICATION_FREQUENCY), new TypeToken<List<FrequencyDTO>>() {
        }.getType()));
        response.setMenu(getUserMenus(userDTO.getRoles()));
        response.setUserProfile(userResponse);
        response.setSmartAncEnabled(isSmartAnc);
        return response;
    }

    /**
     * Get User Menus
     *
     * @param roles List of Roles
     * @return Menu
     */
    private Menu getUserMenus(List<RoleDTO> roles) {
        List<String> roleNames = roles.stream().map(RoleDTO::getName).toList();
        List<Menu> menus = menuRepository.findByRoleNameInAndIsActiveTrueAndIsDeletedFalse(roleNames);
        Menu menu = (!Objects.isNull(menus) && !menus.isEmpty()) ? menus.getFirst() : null;
        if (!Objects.isNull(menu)) {
            List<Map<String, Object>> mergedMenus = new ArrayList<>();
            Set<Object> menuNames = new HashSet<>();
            menus.forEach(value -> {
                value.getMenus().forEach(menuItem -> {
                    if (menuNames.add(menuItem.get(Constants.NAME))) {
                        mergedMenus.add(menuItem);
                    }
                });
            });
            menu.setMenus(mergedMenus);
        }
        return menu;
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
        return modelMapper.map(formMeta, FormMetaDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public FormMetaDTO getFormDataByFormType(String formType) {
        FormMeta formMeta = formMetaRepository.getFormMetaByFormType(formType);
        if (null == formMeta) {
            return null;
        }
        return modelMapper.map(formMeta, FormMetaDTO.class);
    }

    /**
     * Get Consent Form
     *
     * @return Map of Consent Form
     */
    private Map<String, String> getConsentForm() {
        UserDTO userDTO = UserContextHolder.getUserDto();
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
    public MetaDTO getWorkflowFormDataForStaticData(List<Long> workflowIds) {
        ModelMapper mapper = new ModelMapper();
        List<FormMeta> formMetas = formMetaRepository.getFormMetaByClinicalWorkflowIds(workflowIds, Constants.DEFAULT_FORMS);
        List<FormMetaDTO> responseForms = new ArrayList<>();
        if (!Objects.isNull(formMetas) && !formMetas.isEmpty()) {
            formMetas.stream().forEach(formMeta -> {
                responseForms.add(mapper.map(formMeta, FormMetaDTO.class));
            });
        }
        List<ClinicalWorkflow> tools = adminServiceApiInterface.getClinicalWorkflows(CommonUtil.getAuthToken(), CommonUtil.getClient(), workflowIds);
        return new MetaDTO(responseForms, tools);

    }

    /**
     * {@inheritDoc}
     */
    public StaticMetaDataResponseDTO getMetadata(List<String> metaNames, String type) {
        StaticMetaDataResponseDTO staticData = new StaticMetaDataResponseDTO();
        Map<String, List<MetaDataDTO>> metaDatas = getMetaData();
        for (String meta : metaNames) {
            switch (meta) {
                case Constants.SYMPTOMS:
                    staticData.setSymptoms(setSymptomMetaData(metaDatas, type));
                    break;
                case Constants.SYMPTOMS_BY_CATEGORY:
                    List<MetaDataDTO> symptomsByCategory = metaDatas.get(Constants.SYMPTOMS).stream()
                            .filter(metaData -> type.equals(metaData.getCategory())).collect(Collectors.toList());
                    staticData.setSymptoms(modelMapper.map(symptomsByCategory, new TypeToken<List<Symptom>>() {
                    }.getType()));
                    break;
                case Constants.PRESENTING_COMPLAINTS:
                    setPresentingComplaints(staticData, type, metaDatas);
                    break;
                case Constants.SYSTEMIC_EXAMINATION:
                    setSystemicExaminations(staticData, type, metaDatas);
                    break;
                case Constants.DIAGNOSIS:
                    List<MetaDataDTO> diseaseCategories = metaDatas.get(Constants.DIAGNOSIS).stream()
                            .filter(metaData -> type.equals(metaData.getType())).collect(Collectors.toList());
                    staticData.setDiseaseCategories(modelMapper.map(diseaseCategories,
                            new TypeToken<List<DiseaseCategoryDTO>>() {
                            }.getType()));
                    break;
                case Constants.EXAMINATION:
                    List<MetaDataDTO> examinationMeta = metaDatas.get(Constants.EXAMINATION).stream()
                            .filter(metaData -> type.equals(metaData.getType())).collect(Collectors.toList());
                    staticData.setExaminations(modelMapper.map(examinationMeta, new TypeToken<List<Examination>>() {
                    }.getType()));
                    break;
                case Constants.OBSTETRIC_EXAMINATION:
                    List<MetaDataDTO> physicalExaminations = metaDatas.get(Constants.OBSTETRIC_EXAMINATION).stream()
                            .filter(metaData -> type.equals(metaData.getType())).collect(Collectors.toList());
                    staticData.setObstetricExaminations(modelMapper.map(physicalExaminations,
                            new TypeToken<List<ObstetricExaminationDTO>>() {
                            }.getType()));
                    break;
                case Constants.DOSAGE_FREQUENCY:
                    staticData.setDosageFrequencies(modelMapper.map(metaDatas.get(Constants.DOSAGE_FREQUENCY),
                            new TypeToken<List<DosageFrequencyDTO>>() {
                            }.getType()));
                    break;
                default:
                    setOtherMetas(staticData, meta, metaDatas);
                    break;
            }
        }
        return staticData;
    }

    /**
     * <p>
     * This method sets the symptom meta data based on the given type.
     * </p>
     *
     * @param metaDatas A map containing all the meta data.
     * @param type      The type of symptoms to filter.
     * @return A list of Symptom objects that match the given type.
     */
    private List<Symptom> setSymptomMetaData(Map<String, List<MetaDataDTO>> metaDatas, String type) {
        List<MetaDataDTO> symptoms = metaDatas.get(Constants.SYMPTOMS).stream()
                .filter(symptom -> Objects.isNull(type)
                        ? symptom.getCategory() == null
                        : symptom.getType().equals(type)).toList();
        return modelMapper.map(symptoms, new TypeToken<List<Symptom>>() {}.getType());
    }

    /**
     * Set Other Meta values
     *
     * @param staticData StaticMetaDataResponseDTO
     * @param meta       Name of the meta
     */
    void setOtherMetas(StaticMetaDataResponseDTO staticData, String meta, Map<String, List<MetaDataDTO>> metaDatas) {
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
            default:
                break;
        }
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
                .filter(metaData -> type.equals(metaData.getType())).collect(Collectors.toList());
        staticData.setPresentingComplaints(
                modelMapper.map(presentingComplaintsByCategory, new TypeToken<List<PresentingComplaintsDTO>>() {
                }.getType()));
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
                .filter(metaData -> type.equals(metaData.getType())).collect(Collectors.toList());
        staticData.setSystemicExaminations(
                modelMapper.map(systemicExaminationByCategory, new TypeToken<List<SystemicExaminationDTO>>() {
                }.getType()));
    }

    /**
     * Get Meta Details Based on Category
     *
     * @param category Category
     * @return List of Meta
     */
    private List<MetaDataDTO> getOtherMetaDetails(String category, Map<String, List<MetaDataDTO>> metaDatas) {
        return metaDatas.get(Constants.META).stream().filter(metaData -> category.equals(metaData.getCategory()))
                .collect(Collectors.toList());
    }

    /**
     * Set Meta Data in Redis
     *
     * @return List of meta data
     */
    private Map<String, List<MetaDataDTO>> getMetaData() {
        Map<String, List<MetaDataDTO>> valuesMap = redisTemplate.opsForValue().get(Constants.META);
        if (Objects.isNull(valuesMap)) {
            valuesMap = new HashMap<>();

            //set Symptoms
            List<Symptom> symptoms = symptomRepository.findAllByIsDeletedFalseAndIsActiveTrue();
            valuesMap.put(Constants.SYMPTOMS, modelMapper.map(symptoms, new TypeToken<List<MetaDataDTO>>() {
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

            //set DiseaseCategory
            List<DiseaseCategory> diseaseCategory = diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.DIAGNOSIS, modelMapper.map(diseaseCategory, new TypeToken<List<MetaDataDTO>>() {
            }.getType()));
            //set Examination
            List<Examination> examination = examinationRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.EXAMINATION, modelMapper.map(examination, new TypeToken<List<MetaDataDTO>>() {
            }.getType()));

            //set obstetricExaminations
            List<ObstetricExamination> obstetricExaminations = obstetricExaminationRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.OBSTETRIC_EXAMINATION,
                    modelMapper.map(obstetricExaminations, new TypeToken<List<MetaDataDTO>>() {
                    }.getType()));

            //set otherMetas
            List<Meta> metaList = metaRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.META, modelMapper.map(metaList, new TypeToken<List<MetaDataDTO>>() {
            }.getType()));

            //set dosage frequencies
            List<DosageFrequency> dosageFrequencyList = dosageFrequencyRepository.findAllByIsActiveTrueAndIsDeletedFalse();
            valuesMap.put(Constants.DOSAGE_FREQUENCY, modelMapper.map(dosageFrequencyList, new TypeToken<List<MetaDataDTO>>() {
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
        UserDTO userDTO = UserContextHolder.getUserDto();
        List<UserResponseDTO> mobileUsers = userServiceApiInterface.getAllMobileUsers(CommonUtil.getAuthToken(), userDTO.getClient());
        List<HealthFacilityDTO> healthFacilities = adminServiceApiInterface.getAllHealthFacilities(CommonUtil.getAuthToken(),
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
}
