package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiseaseCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDataDTO;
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
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;

/**
 * <p>
 * This service implements the static data service and is responsible for
 * implementing business logic needed to get meta data related to the service.
 * </p>
 *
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
    private ObstetricExaminationRepository obstetricExaminationRepository;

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

        Set<String> clinicalNames = new HashSet<>();

        tenantHealthFacilities.forEach(healthFacility -> {
            clinicalNames.addAll(healthFacility.getClinicalWorkflows().stream().map(ClinicalWorkflow::getWorkflowName).toList());
            if (tenantId.equals(healthFacility.getTenantId())) {
                response.setDefaultHealthFacility(healthFacility);
            }
        });
        response.setClinicalNames(clinicalNames);
        List<HealthFacilityDTO> healthFacilities = adminServiceApiInterface.getHealthFacilitiesByChiefdom(CommonUtil.getAuthToken(), userDTO.getClient(), response.getDefaultHealthFacility().getChiefdom().getId());
        response.setNearestHealthFacilities(healthFacilities);
        UserResponseDTO userResponse = userServiceApiInterface.getUserVillages(CommonUtil.getAuthToken(), userDTO.getClient(),
                userDTO.getId()).getBody();
        response.setVillages(userResponse.getVillages());
        Menu menu = menuRepository.findByRoleName(userDTO.getRoles().get(0).getName());
        response.setMenu(menu);
        response.setUserProfile(userResponse);
        return response;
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
     * {@inheritDoc}
     */
    public MetaDTO getWorkflowFormDataForStaticData(List<String> workflowNames) {
        List<FormMeta> formMetas = formMetaRepository.getFormMetaByClinicalWorkflowIds(workflowNames, Constants.DEFAULT_FORMS);
        List<FormMetaDTO> responseForms = new ArrayList<>();
        Set<ClinicalWorkflow> tools = new HashSet<>();
        if (!Objects.isNull(formMetas) && !formMetas.isEmpty()) {
            formMetas.stream().forEach(formMeta -> {
                responseForms.add(new FormMetaDTO(formMeta.getFormInput(), Objects.isNull(formMeta.getClinicalWorkflow()) ? formMeta.getFormType() : formMeta.getClinicalWorkflow().getWorkflowName()));
                if (!Objects.isNull(formMeta.getClinicalWorkflow())) {
                    tools.add(formMeta.getClinicalWorkflow());
                }
            });
        } 
        return new MetaDTO(responseForms, tools);

    }

    /**
     * {@inheritDoc}
     */
    public StaticMetaDataResponseDTO getMetadata(List<String> metaNames, String type) {
        StaticMetaDataResponseDTO staticData = new StaticMetaDataResponseDTO();
        for (String meta : metaNames) {
            switch (meta) {
                case Constants.SYMPTOMS:
                    List<Symptom> symptoms = symptomRepository.findAll();
                    staticData.setSymptoms(symptoms);
                    break;
                case Constants.PRESENTING_COMPLAINTS:
                    setPresentingComplaints(staticData, type);
                    break;
                case Constants.SYSTEMIC_EXAMINATION:
                    setSystemicExaminations(staticData, type);
                    break;
                case Constants.DIAGNOSIS:
                    List<DiseaseCategory> diseaseCategory = diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse();
                    staticData.setDiseaseCategories(
                            modelMapper.map(diseaseCategory, new TypeToken<List<DiseaseCategoryDTO>>() {
                            }.getType()));
                    break;
                case Constants.MEDICAL_SUPPLIES:
                    staticData.setMedicalSupplies(modelMapper.map(getOtherMetaDetails(Constants.MEDICAL_SUPPLIES),
                            new TypeToken<List<MetaDataDTO>>() {
                            }.getType()));
                    break;
                case Constants.COUNSELLED_ON:
                    staticData.setCounselledOn(modelMapper.map(getOtherMetaDetails(Constants.COUNSELLED_ON),
                            new TypeToken<List<MetaDataDTO>>() {
                            }.getType()));
                    break;
                case Constants.EXAMINATION_UNDER_2M:
                    setExamination(staticData, Constants.AGE_UNDER_2M);
                    List<Examination> examinationsUnder2M = examinationRepository.findByType(Constants.AGE_UNDER_2M);
                    staticData.setExaminations(examinationsUnder2M);
                    break;
                case Constants.EXAMINATION_UNDER_5Y:
                    List<Examination> examinationsUnder5Y = examinationRepository.findByType(Constants.AGE_UNDER_5Y);
                    staticData.setExaminations(examinationsUnder5Y);
                    List<Symptom> examinationSymptoms = symptomRepository.findByCategory("medicalreview");
                    staticData.setSymptoms(examinationSymptoms);
                    break;
                case Constants.OBSTETRIC_EXAMINATION_ANC:
                    List<ObstetricExamination> obstetricExaminations = obstetricExaminationRepository.findAllByIsActiveTrueAndIsDeletedFalse();
                    staticData.setObstetricExaminations(
                            modelMapper.map(obstetricExaminations, new TypeToken<List<ObstetricExaminationDTO>>() {
                            }.getType()));
                    break;
                case Constants.PREGNANCY_HISTORY:
                    staticData.setPregnancyHistories(modelMapper.map(getOtherMetaDetails(Constants.PREGNANCY_HISTORY),
                            new TypeToken<List<MetaDataDTO>>() {
                            }.getType()));
                    break;
                case Constants.COST:
                    staticData.setCost(
                            modelMapper.map(getOtherMetaDetails(Constants.COST), new TypeToken<List<MetaDataDTO>>() {
                            }.getType()));
                    break;
                case Constants.BLOOD_GROUP:
                    staticData.setBloodGroup(modelMapper.map(getOtherMetaDetails(Constants.BLOOD_GROUP),
                            new TypeToken<List<MetaDataDTO>>() {
                            }.getType()));
                    break;
                case Constants.PATIENT_STATUS:
                    staticData.setPatientStatus(modelMapper.map(getOtherMetaDetails(Constants.PATIENT_STATUS),
                            new TypeToken<List<MetaDataDTO>>() {
                            }.getType()));
                    break;
                default:
                    break;
            }
        }
        return staticData;
    }

    /**
     * Set Presenting Complaints in StaticResponse
     * @param staticData StaticData Object
     * @param type Type
     */
    private void setPresentingComplaints(StaticMetaDataResponseDTO staticData, String type) {
        List<PresentingComplaints> presentingCompliantsAnc = presentingComplaintsRepository
                .findByType(type);
        staticData.setPresentingComplaints(
                modelMapper.map(presentingCompliantsAnc, new TypeToken<List<PresentingComplaintsDTO>>() {
                }.getType()));
    }

    /**
     * Set Presenting Complaints in StaticResponse
     * @param staticData StaticData Object
     * @param type Type
     */
    private void setExamination(StaticMetaDataResponseDTO staticData, String type) {
        List<PresentingComplaints> presentingCompliantsAnc = presentingComplaintsRepository
                .findByType(type);
        staticData.setPresentingComplaints(
                modelMapper.map(presentingCompliantsAnc, new TypeToken<List<PresentingComplaintsDTO>>() {
                }.getType()));
    }

    /**
     * Set SystemicExaminations in StaticResponse
     * @param staticData StaticData Object
     * @param type Type
     */
    private void setSystemicExaminations(StaticMetaDataResponseDTO staticData, String type) {
        List<SystemicExaminations> systemicExaminationPNCBaby = systemicExaminationRepository
                .findByType(type);
        staticData.setSystemicExaminations(modelMapper.map(systemicExaminationPNCBaby, new TypeToken<List<SystemicExaminationDTO>>() {
        }.getType()));
    }

    /**
     * Get Meta Details Based on Category
     * @param category Category
     * @return List of Meta
     */
    private List<Meta> getOtherMetaDetails(String category) {
        return metaRepository.findByCategory(category);
    }


}
