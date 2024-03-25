package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserTenantsContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.OrganizationDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CounselledOnDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiseaseCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiseaseConditionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ExaminationQADTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalSuppliesDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientStatusDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PresentingCompliaintsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticMetaDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SystemicExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CounselledOn;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCondition;
import com.mdtlabs.coreplatform.spiceservice.common.model.Examination;
import com.mdtlabs.coreplatform.spiceservice.common.model.ExaminationQA;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.MedicalSupplies;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.common.model.PatientStatus;
import com.mdtlabs.coreplatform.spiceservice.common.model.PresentingCompliants;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.common.model.SystemicExaminations;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.FormMetaRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.SymptomRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CounselledOnRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DiseaseCategoryRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DiseaseConditionRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ExaminationQARepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MedicalSuppliesRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MenuRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.PatientStatusRepository;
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
    private SymptomRepository symptomRepository;
    
    @Autowired
    private PresentingComplaintsRepository presentingComplaintsRepository;
    
    @Autowired
    private SystemicExaminationRepository systemicExaminationRepository;
    
    @Autowired
    private DiseaseCategoryRepository diseaseCategoryRepository;
    
    @Autowired
    private DiseaseConditionRepository diseaseConditionRepository;
    
    @Autowired
    private PatientStatusRepository patientStatusRepository;
    
    @Autowired
    private MedicalSuppliesRepository medicalSuppliesRepository;
    
    @Autowired
    private CounselledOnRepository counselledOnRepository;
    
    @Autowired
    private ExaminationRepository examinationRepository;
    
    @Autowired
    private ExaminationQARepository examinationQARepository;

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
        List<HealthFacilityDTO> healthFacilities = adminServiceApiInterface.getHealthFacilitiesByChiefdom(CommonUtil.getAuthToken(), userDTO.getClient(), response.getDefaultHealthFacility().getChiefdomId());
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
                responseForms.add(new FormMetaDTO(formMeta.getFormInput(), Objects.isNull(formMeta.getClinicalWorkflow()) ? formMeta.getFormType() : formMeta.getClinicalWorkflow().getName()));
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
    public MetaDTO getMetadata(List<String> metaNames) {
        MetaDTO metaData = new MetaDTO();
        for (String meta : metaNames) {
            switch (meta) {
                case Constants.SYMPTOMS:
                    List<Symptom> symptoms = symptomRepository.findAll();
                    metaData.setSymptoms(symptoms);
                    break;
                default:
                    break;
            }
        }
        return metaData;
    } 

    /**
     * {@inheritDoc}
     */
    public StaticMetaDataResponseDTO getStaticMetaData() {
        StaticMetaDataResponseDTO staticData = new StaticMetaDataResponseDTO();
        List<PatientStatus> patientStatus = patientStatusRepository.findAllByIsActiveTrueAndIsDeletedFalse();
        staticData.setPatientStatus(modelMapper.map(patientStatus, new TypeToken<List<PatientStatusDTO>>() {
        }.getType()));
        List<PresentingCompliants> presentingCompliants = presentingComplaintsRepository
                .findAllByIsActiveTrueAndIsDeletedFalse();
        staticData.setPresentingComplaints(
                modelMapper.map(presentingCompliants, new TypeToken<List<PresentingCompliaintsDTO>>() {
                }.getType()));
        List<SystemicExaminations> systemicExaminations = systemicExaminationRepository
                .findAllByIsActiveTrueAndIsDeletedFalse();
        Map<String, List<SystemicExaminationDTO>> systemicMap = new HashMap<>();

        systemicExaminations.stream().forEach(exam -> {
            systemicMap.computeIfAbsent(exam.getAgeCondition(), k -> new ArrayList<>())
                    .add(modelMapper.map(exam, SystemicExaminationDTO.class));
        });
        staticData.setSystemicExaminations(systemicMap);

        List<MedicalSupplies> medicalSupplies = medicalSuppliesRepository.findAllByIsActiveTrueAndIsDeletedFalse();
        staticData.setMedicalSupplies(modelMapper.map(medicalSupplies, new TypeToken<List<MedicalSuppliesDTO>>() {
        }.getType()));
        List<DiseaseCategory> diseaseCategory = diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse();
        List<DiseaseCondition> diseaseConditions = diseaseConditionRepository.findAllByIsActiveTrueAndIsDeletedFalse();
        Map<Long, DiseaseCategoryDTO> diseaseMap = new HashMap<>();
        diseaseCategory.stream().forEach(
                disease -> diseaseMap.put(disease.getId(), modelMapper.map(disease, DiseaseCategoryDTO.class)));
        diseaseConditions.stream().forEach(condition -> diseaseMap.get(condition.getDiseaseId()).getDiseaseConditions()
                .add(modelMapper.map(condition, DiseaseConditionDTO.class)));
        staticData.setDiseaseCategories(diseaseMap);
        List<CounselledOn> counselledOn = counselledOnRepository.findAllByIsActiveTrueAndIsDeletedFalse();
        staticData.setCounselledOn(modelMapper.map(counselledOn, new TypeToken<List<CounselledOnDTO>>() {
        }.getType()));
        List<Examination> examinations = examinationRepository.findAllByIsActiveTrueAndIsDeletedFalse();
        List<ExaminationQA> examinationQA = examinationQARepository.findAllByIsActiveTrueAndIsDeletedFalse();
        Map<String, List<Map<Long, ExaminationDTO>>> examinationConditionMap = new HashMap<>();
        Map<Long, ExaminationDTO> examinationMap = new HashMap<>();
        examinations.stream().forEach(examination -> examinationMap.put(examination.getId(),
                modelMapper.map(examination, ExaminationDTO.class)));
        examinationQA.stream().forEach(qa -> examinationMap.get(qa.getExaminationId()).getExaminationQA()
                .add(modelMapper.map(qa, ExaminationQADTO.class)));
        examinationMap.entrySet().forEach(entry -> {
            ExaminationDTO examination = entry.getValue();
            examinationConditionMap.computeIfAbsent(examination.getAgeCondition(), k -> new ArrayList<>())
                    .add(Map.of(entry.getKey(), entry.getValue()));
        });
        staticData.setExaminations(examinationConditionMap);
        return staticData;
    }
    
    
}
