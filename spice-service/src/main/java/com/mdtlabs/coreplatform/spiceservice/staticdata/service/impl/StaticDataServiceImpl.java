package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.modelmapper.ModelMapper;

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
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.common.model.MetaCodeDetails;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.FormMetaRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.SymptomRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MenuRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MetaCodeDetailsRepository;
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
    private MetaCodeDetailsRepository metaCodeDetailsRepository;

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
        response.setVillages(userServiceApiInterface.getUserVillages(CommonUtil.getAuthToken(), userDTO.getClient(), userDTO.getId()).getBody());
        Menu menu = menuRepository.findByRoleName(userDTO.getRoles().get(0).getName());
        response.setMenu(menu);
        response.setUserProfile(mapper.map(userDTO, UserResponseDTO.class));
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
    public Map<String, List<MetaCodeDetails>> getFhirCodes() {
        List<MetaCodeDetails> codes = metaCodeDetailsRepository.findAll();
        Map<String, List<MetaCodeDetails>> codesMap = new HashMap<>();
        for (MetaCodeDetails codeDetails : codes) {
            if (!codesMap.containsKey(codeDetails.getName())) {
                codesMap.put(codeDetails.getName(), new ArrayList<>());
            }
            codesMap.get(codeDetails.getName()).add(codeDetails);
        }
        return codesMap;   
    }   
}
