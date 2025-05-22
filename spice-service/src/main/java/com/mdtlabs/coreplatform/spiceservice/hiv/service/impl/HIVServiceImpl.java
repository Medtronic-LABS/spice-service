package com.mdtlabs.coreplatform.spiceservice.hiv.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.ViralLoadDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVScreeningDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVScreeningSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.OpportunisticInfectionsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.hiv.service.HIVService;

@Service
public class HIVServiceImpl implements HIVService {

    private final FhirServiceApiInterface fhirServiceApiInterface;

    public HIVServiceImpl(FhirServiceApiInterface fhirServiceApiInterface) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createScreening(HIVScreeningDTO hivScreeningDTO) {
        return fhirServiceApiInterface.createHIVScreening(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), hivScreeningDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HIVScreeningSummaryDTO screeningDetail(RequestDTO requestDTO) {
        return fhirServiceApiInterface.screeningDetail(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ObservationDTO> getCD4Details(RequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getIsCD4()) && Objects.isNull(requestDTO.getIsCD4Percentage()))
            throw new DataNotAcceptableException(16009);
        return fhirServiceApiInterface.getCD4Details(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpportunisticInfectionsDTO getOpportunisticInfections(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getOpportunisticInfections(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createHIVMedicalReview(HIVMedicalReviewDTO hivMedicalReviewDTO) {
        return fhirServiceApiInterface.createHIVMedicalReview(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), hivMedicalReviewDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HIVMedicalReviewSummaryDTO getMedicalReviewDetails(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getMedicalReviewDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ViralLoadDTO> getViralLoads(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getViralLoads(CommonUtil.getAuthToken(), CommonUtil.getClient(),requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Boolean> isViralLoadTestRecommended(RequestDTO requestDTO) {
        return fhirServiceApiInterface.isViralLoadTestRecommended(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

}
