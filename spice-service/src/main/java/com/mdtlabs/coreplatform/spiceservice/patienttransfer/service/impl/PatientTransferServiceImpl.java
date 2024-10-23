package com.mdtlabs.coreplatform.spiceservice.patienttransfer.service.impl;

import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientTransfer;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;
import com.mdtlabs.coreplatform.commonservice.common.model.enumeration.PatientTransferStatus;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientTransferRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.patienttransfer.repository.PatientTransferRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttransfer.service.PatientTransferService;
/**
 * <p>
 * This service class contain all the business logic and perform all the
 * operation here.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on Oct 07, 2024
 */
@Service
public class PatientTransferServiceImpl implements PatientTransferService {

    @Autowired
    PatientTransferRepository patientTransferRepository;

    @Autowired
    FhirServiceApiInterface fhirServiceApiInterface;

    /**
     * {@inheritDoc}
     */
    @Override
    public void createPatientTransfer(PatientTransferRequestDTO patientTransferDto) {
        validateRequest(patientTransferDto);
        String patientFhirId = patientTransferDto.getPatientReference();
        RequestDTO requestDto = new RequestDTO();
        requestDto.setPatientReference(patientFhirId);
        this.validatePatientTransfer(requestDto);
        PatientTransfer patientTransfer = new PatientTransfer();
        patientTransfer.setTransferSite(new HealthFacility(patientTransferDto.getTransferSite()));
        patientTransfer.setOldSite(new HealthFacility(patientTransferDto.getOldSite()));
        patientTransfer.setTransferTo(new User(patientTransferDto.getTransferTo()));
        patientTransfer.setTransferBy(new User(UserContextHolder.getUserDto().getId()));
        patientTransfer.setTransferReason(patientTransferDto.getTransferReason());
        patientTransfer.setTransferStatus(PatientTransferStatus.PENDING);
        patientTransfer.setTenantId(UserSelectedTenantContextHolder.get());
        patientTransfer.setPatientFhirId(patientTransferDto.getPatientReference());
        patientTransferRepository.save(patientTransfer);
    }

    /**
     * <p>
     * Used to validate the request.
     * </p>
     *
     * @param requestDTO
     */
    private void validateRequest(PatientTransferRequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getPatientReference()) || requestDTO.getPatientReference().isEmpty() ||
                Objects.isNull(requestDTO.getTransferReason()) || requestDTO.getTransferReason().isEmpty() ||
                Objects.isNull(requestDTO.getTransferTo()) || Objects.isNull(requestDTO.getOldSite()) ||
                Objects.isNull(requestDTO.getTransferSite())) {
            throw new DataNotAcceptableException(16009);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> validatePatientTransfer(RequestDTO requestDTO) {
        PatientTransfer existingPatientTransfer = patientTransferRepository
                .findByPatientTrackIdAndTransferStatus(requestDTO.getPatientReference(), PatientTransferStatus.PENDING);
        if (!Objects.isNull(existingPatientTransfer)) {
            throw new DataNotAcceptableException(16007);
        }
        return fhirServiceApiInterface.validatePatientTransfer(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }
}
