package com.mdtlabs.coreplatform.spiceservice.patienttransfer.service.impl;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import jakarta.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.ErrorConstants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientTransfer;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;
import com.mdtlabs.coreplatform.commonservice.common.model.enumeration.PatientTransferStatus;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientTransferRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientTransferUpdateRequestDTO;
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

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void updatePatientTransfer(PatientTransferUpdateRequestDTO patientTransferDto) {
        PatientTransfer patientTransfer = patientTransferRepository.findByIdAndIsDeleted(patientTransferDto.getId(), false);
        if (Objects.isNull(patientTransfer)) {
            throw new DataNotFoundException(16014);
        }
        if (patientTransfer.getTransferSite().isDeleted()) {
            throw new DataNotFoundException(16010);
        }
        PatientTransferStatus transferStatus = patientTransfer.getTransferStatus();
        if ((transferStatus == PatientTransferStatus.ACCEPTED || transferStatus == PatientTransferStatus.REJECTED
                || transferStatus == PatientTransferStatus.CANCELED) || !patientTransfer.isShow()) {
            throw new DataNotAcceptableException(16011);
        }
        this.updatePatientTransferStatus(patientTransferDto, patientTransfer);
    }

    /**
     * <p>
     * This method is used to retrieve a list of districts based on a search request.
     * </p>
     *
     * @param patientTransferDto {@link PatientTransferUpdateRequestDTO} The RequestDTO  contains necessary information
     *                         to update the patient transfer
     * @param patientTransfer {@link PatientTransfer} The PatientTransfer request contains necessary information
     *                         of patient transfer object
     * @return {@link PatientTransfer} The response PatientTransfer containing updated
     * patient tranfer object
     */
    private PatientTransfer updatePatientTransferStatus(PatientTransferUpdateRequestDTO patientTransferDto,
                                                        PatientTransfer patientTransfer) {
        PatientTransferStatus transferStatus = patientTransferDto.getTransferStatus();
        switch (transferStatus) {
            case ACCEPTED:
                this.userValidateInStatusUpdate(patientTransfer.getTransferTo().getId());
                patientTransfer.setTransferStatus(transferStatus);
                RequestDTO requestDTO = new RequestDTO();
                requestDTO.setPatientReference(patientTransfer.getPatientFhirId());
                requestDTO.setTransferSite(patientTransfer.getTransferSite().getFhirId());
                requestDTO.setProvenance(patientTransferDto.getProvenance());
                patientTransfer.setTenantId(UserSelectedTenantContextHolder.get());
                this.updatePatientRecords(requestDTO);
                break;
            case REJECTED:
                String rejectReason = patientTransferDto.getRejectReason();
                if (Objects.isNull(rejectReason)) {
                    throw new DataNotAcceptableException(16013);
                }
                this.userValidateInStatusUpdate(patientTransfer.getTransferTo().getId());
                patientTransfer.setRejectReason(rejectReason);
                patientTransfer.setTransferStatus(transferStatus);
                break;
            case REMOVED:
                this.userValidateInStatusUpdate(patientTransfer.getTransferBy().getId());
                patientTransfer.setShow(false);
                break;
            case CANCELED:
                this.userValidateInStatusUpdate(patientTransfer.getTransferBy().getId());
                patientTransfer.setTransferStatus(transferStatus);
                patientTransfer.setShow(false);
                break;
            default:
                throw new DataNotAcceptableException(16012);
        }
        return patientTransferRepository.save(patientTransfer);
    }

    /**
     * <p>
     * This method is used to authenticate the user having a permission ot not
     * </p>
     *
     * @param userId {@link User} The userI  contains necessary information
     *                         to validate the user
     */
    private void userValidateInStatusUpdate(long userId) {
        if (userId != UserContextHolder.getUserDto().getId()) {
            throw new BadCredentialsException(ErrorConstants.ERROR_USER_DOESNT_ROLE);
        }
    }

    /**
     * This method is used to update patient records
     *
     * @param requestDTO
     */
    private void updatePatientRecords(RequestDTO requestDTO) {
        fhirServiceApiInterface.updatePatientRecords(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Long> getPatientTransferCount(RequestDTO requestDTO) {
        Long siteId = requestDTO.getHealthFacilityId();
        if (Objects.isNull(siteId)) {
            throw new DataNotAcceptableException(16008);
        }
        Map<String, Long> notification = new HashMap<>();
        notification.put(Constants.COUNT,
                patientTransferRepository.getPatientTransferCount(siteId, UserContextHolder.getUserDto().getId()));
        return notification;
    }
}
