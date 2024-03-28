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
import com.mdtlabs.coreplatform.spiceservice.common.dto.CounselledOnDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiseaseCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalSuppliesDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObstetricExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PresentingComplaintsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticMetaDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SystemicExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CounselledOn;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;
import com.mdtlabs.coreplatform.spiceservice.common.model.Examination;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.MedicalSupplies;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.common.model.ObstetricExamination;
import com.mdtlabs.coreplatform.spiceservice.common.model.PregnancyHistory;
import com.mdtlabs.coreplatform.spiceservice.common.model.PresentingComplaints;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.common.model.SystemicExaminations;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.FormMetaRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.SymptomRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CounselledOnRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DiseaseCategoryRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MedicalSuppliesRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MenuRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ObstetricExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.PregnancyHistoryRepository;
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
    private MedicalSuppliesRepository medicalSuppliesRepository;
    
    @Autowired
    private CounselledOnRepository counselledOnRepository;
    
    @Autowired
    private ExaminationRepository examinationRepository;
    
    @Autowired
    private ObstetricExaminationRepository obstetricExaminationRepository;

    @Autowired
    private PregnancyHistoryRepository pregnancyHistoryRepository;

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
    public StaticMetaDataResponseDTO getMetadata(List<String> metaNames) {
        StaticMetaDataResponseDTO staticData = new StaticMetaDataResponseDTO();
        for (String meta : metaNames) {
            switch (meta) {
                case Constants.SYMPTOMS:
                    List<Symptom> symptoms = symptomRepository.findAll();
                    staticData.setSymptoms(symptoms);
                    break;
                case Constants.PRESENTING_COMPLAINTS_ICCM:
                    List<PresentingComplaints> presentingComplaints = presentingComplaintsRepository
                    .findByAgeCondition(Constants.AGE_ABOVE_5Y);
                    staticData.setPresentingComplaints(
                    modelMapper.map(presentingComplaints, new TypeToken<List<PresentingComplaintsDTO>>() {
                    }.getType()));
                    break;
                case Constants.SYSTEMIC_EXAMINATION_ABOVE_5Y:
                    List<SystemicExaminations> systemicExaminationAboveFive = systemicExaminationRepository
                    .findByAgeCondition(Constants.AGE_ABOVE_5Y);
                    staticData.setSystemicExaminations(modelMapper.map(systemicExaminationAboveFive, new TypeToken<List<SystemicExaminationDTO>>() {
                    }.getType()));
                    break;
                case Constants.SYSTEMIC_EXAMINATION_UNDER_5Y:
                    List<SystemicExaminations> systemicExaminationUnderFive = systemicExaminationRepository
                    .findByAgeCondition(Constants.AGE_UNDER_2Y);
                    staticData.setSystemicExaminations(modelMapper.map(systemicExaminationUnderFive, new TypeToken<List<SystemicExaminationDTO>>() {
                    }.getType()));
                    break;
                case Constants.DIAGNOSIS:
                    List<DiseaseCategory> diseaseCategory = diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse();
                    staticData.setDiseaseCategories(modelMapper.map(diseaseCategory, new TypeToken<List<DiseaseCategoryDTO>>() {
                    }.getType())); 
                    break;
                case Constants.MEDICAL_SUPPLIES:
                    List<MedicalSupplies> medicalSupplies = medicalSuppliesRepository.findAllByIsActiveTrueAndIsDeletedFalse();
                    staticData.setMedicalSupplies(modelMapper.map(medicalSupplies, new TypeToken<List<MedicalSuppliesDTO>>() {
                    }.getType()));
                    break;
                case Constants.COUNSELLED_ON:
                    List<CounselledOn> counselledOn = counselledOnRepository.findAllByIsActiveTrueAndIsDeletedFalse();
                    staticData.setCounselledOn(modelMapper.map(counselledOn, new TypeToken<List<CounselledOnDTO>>() {
                    }.getType()));
                    break;
                case Constants.EXAMINATION_UNDER_2M:
                    List<Examination> examinationsUnder2M = examinationRepository.findByAgeCondition(Constants.AGE_UNDER_2M);
                    staticData.setExaminations(examinationsUnder2M);
                    break;
                case Constants.EXAMINATION_UNDER_5Y:
                    List<Examination> examinationsUnder5Y = examinationRepository.findByAgeCondition(Constants.AGE_UNDER_2Y);
                    staticData.setExaminations(examinationsUnder5Y);
                    List<Symptom> examinationSymptoms =  symptomRepository.findByCategory("medicalreview");
                    staticData.setSymptoms(examinationSymptoms);
                    break;
                case Constants.SYSTEMIC_EXAMINATION_PNC_MOTHER:
                    List<SystemicExaminations> systemicExaminationPNCMother = systemicExaminationRepository
                    .findByAgeCondition(Constants.PNC_MOTHER);
                    staticData.setSystemicExaminations(modelMapper.map(systemicExaminationPNCMother, new TypeToken<List<SystemicExaminationDTO>>() {
                    }.getType()));
                    break;
                case Constants.SYSTEMIC_EXAMINATION_PNC_BABY:
                    List<SystemicExaminations> systemicExaminationPNCBaby = systemicExaminationRepository
                    .findByAgeCondition(Constants.PNC_BABY);
                    staticData.setSystemicExaminations(modelMapper.map(systemicExaminationPNCBaby, new TypeToken<List<SystemicExaminationDTO>>() {
                    }.getType()));
                    break;
                case Constants.PRESENTING_COMPLAINTS_PNC_MOTHER:
                    List<PresentingComplaints> presentingCompliantsMother = presentingComplaintsRepository
                    .findByAgeCondition(Constants.PNC_MOTHER);
                    staticData.setPresentingComplaints(
                    modelMapper.map(presentingCompliantsMother, new TypeToken<List<PresentingComplaintsDTO>>() {
                    }.getType()));
                    break;
                case Constants.PRESENTING_COMPLAINTS_PNC_BABY:
                    List<PresentingComplaints> presentingCompliantsBaby = presentingComplaintsRepository
                    .findByAgeCondition(Constants.PNC_BABY);
                    staticData.setPresentingComplaints(
                    modelMapper.map(presentingCompliantsBaby, new TypeToken<List<PresentingComplaintsDTO>>() {
                    }.getType()));
                    break;
                case Constants.PRESENTING_COMPLAINTS_ANC:
                    List<PresentingComplaints> presentingCompliantsAnc = presentingComplaintsRepository
                    .findByAgeCondition(Constants.ANC);
                    staticData.setPresentingComplaints(
                    modelMapper.map(presentingCompliantsAnc, new TypeToken<List<PresentingComplaintsDTO>>() {
                    }.getType()));
                    break;
                case Constants.OBSTETRIC_EXAMINATION_ANC:
                    List<ObstetricExamination> obstetricExaminations = obstetricExaminationRepository
                    .findAllByIsActiveTrueAndIsDeletedFalse();
                     staticData.setObstetricExaminations(
                    modelMapper.map(obstetricExaminations, new TypeToken<List<ObstetricExaminationDTO>>() {
                    }.getType()));
                    break;
                case Constants.PREGNANCY_HISTORY:
                	List<PregnancyHistory> pregnancyHistories = pregnancyHistoryRepository
                    .findAllByIsActiveTrueAndIsDeletedFalse();
                    staticData.setPregnancyHistories(
                    modelMapper.map(pregnancyHistories, new TypeToken<List<PregnancyHistoryDTO>>() {
                    }.getType()));
                default:
                    break;
            }
        }
        return staticData;
    }

}
