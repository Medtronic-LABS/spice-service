package com.mdtlabs.coreplatform.spiceservice.registration.service.impl;

import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientValidationResponseDTO;
import java.util.Objects;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.registration.service.RegistrationService;

/**
 * <p>
 * This class is a service class to perform operation on Resgistration.
 * </p>
 *
 * @author Karthick M created on Aug 05, 2024
 */
@Service
public class RegistrationServiceImpl implements RegistrationService {

    private final OrganizationRepository organizationRepository;

    private final DataSource dataSource;

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final AdminServiceApiInterface adminServiceApiInterface;
    private final CustomizedModulesService customizedModulesService;


    public RegistrationServiceImpl(OrganizationRepository organizationRepository,
                                    DataSource dataSource, FhirServiceApiInterface fhirServiceApiInterface,
                                    AdminServiceApiInterface adminServiceApiInterface, CustomizedModulesService customizedModulesService) {
        this.organizationRepository = organizationRepository;
        this.dataSource = dataSource;
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.customizedModulesService = customizedModulesService;
    }
    
    /**
     * {@inheritDoc}
     */
    public EnrollmentResponseDTO registerPatientAndMember(EnrollmentRequestDTO request) {
        request.setVirtualId(updateVirtualId(request));
        EnrollmentResponseDTO response = fhirServiceApiInterface.registerPatientAndMember(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
        HealthFacility healthFacility = adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), request.getTenantId());
        response.setFacilityName(healthFacility.getName());
        createCustomizedModules(request, response);
        return response;
        
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PatientValidationResponseDTO isPatientRegisteredInRelatedPerson(BioDataDTO request) {
        return fhirServiceApiInterface.validatePatient(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * Updates patient virtual Id.
     *
     * @param enrolledPatient - enrolled patient data.
     * @return Long - virtual Id
     */
    private Long updateVirtualId(EnrollmentRequestDTO request) {
        SimpleJdbcCall jdbcCall = new SimpleJdbcCall(dataSource).withFunctionName(Constants.UPDATE_VIRTUAL_ID);
        Organization organization = organizationRepository.findByFormDataIdAndFormName(request.getBioData().getCountry().getId(), Constants.FORM_NAME_COUNTRY);
        if (Objects.isNull(organization)) {
            throw new DataNotFoundException();
        }
        SqlParameterSource in = new MapSqlParameterSource().addValue(Constants.INPUT_TENANT_ID, organization.getId());
        Long virtualId = jdbcCall.executeFunction(Long.class, in);
        if (Constants.MINUS_ONE == virtualId) {
        	throw new Validation(1205);
        }
        return virtualId;
    }

    /**
     * <p>
     * Creates the customized module for the registered patient.
     * </p>
     * @param response the response of the patient to be returned is given
     * @param requestDTO the patient request is given
     */
    private void createCustomizedModules(EnrollmentRequestDTO requestDTO, EnrollmentResponseDTO response) {
        if (!Objects.isNull(requestDTO.getCustomizedWorkflows())
                && !requestDTO.getCustomizedWorkflows().isEmpty()) {
            if (Objects.isNull(response.getPatientId()) || Objects.isNull(response.getMemberId())) {
                throw new DataNotFoundException(8001);
            }
            customizedModulesService.createCustomizedModules(requestDTO.getCustomizedWorkflows(),
                    Constants.WORKFLOW_ENROLLMENT, response.getMemberId(), response.getPatientId());
        }

        customizedModulesService.updateCustomizedModules(response.getMemberId(), response.getPatientId());
    }
}
