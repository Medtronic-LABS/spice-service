package com.mdtlabs.coreplatform.spiceservice.medicalreview.service.impl;

import java.util.Map;

import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewPregnancyDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PncMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.UnderFiveIccmDTO;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.service.MedicalReviewService;

/**
 * <p>
 * This class is a service class to perform operation on MedicalReviewService
 * operations.
 * </p>
 *
 * @author Nandhakumar created on Mar 28, 2024
 */
@Service
public class MedicalReviewServiceImpl implements MedicalReviewService {

    @Autowired
    private FhirServiceApiInterface fhirServiceApiInterface;

    /**
     * {@inheritDoc}
     */
    @Override
    public GeneralMedicalReviewDTO createGeneralMedicalReview(GeneralMedicalReviewDTO generalMedicalReviewDTO) {
        return fhirServiceApiInterface.createIccmGeneralMedialReview(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                generalMedicalReviewDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public GeneralMedicalReviewSummaryDetailsDTO getGeneralMedicalReviewDetails(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getIccmGeneralMedialReview(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public GeneralMedicalReviewSummaryDTO saveSummaryDetails(GeneralMedicalReviewSummaryDTO summaryDTO) {
        return fhirServiceApiInterface.createMedicalReviewSummary(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                summaryDTO);
    }


    /**
     * {@inheritDoc}
     */
    public MedicalReviewPregnancyDTO createMedicalReview(MedicalReviewPregnancyDTO medicalReviewDTO) {
        return fhirServiceApiInterface.createMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                medicalReviewDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createICCMUnder2months(UnderFiveIccmDTO iccmdto) {
        return fhirServiceApiInterface.createICCMUnder2months(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                iccmdto);
    }

    /**
     * {@inheritDoc}
     */
    public ObservationDTO createWeight(ObservationDTO observationDto) {
        return fhirServiceApiInterface.createWeight(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                observationDto);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MedicalReviewHistoryDTO getHistory(MedicalReviewRequestDTO requestDTO) {
        return fhirServiceApiInterface.getMedicalReviewHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    public ObservationDTO createBp(ObservationDTO observationDto) {
        return fhirServiceApiInterface.createBp(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                observationDto);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Object> getIccmUnder2MSummary(MedicalReviewRequestDTO requestDTO) {
        return fhirServiceApiInterface.getIccmUnder2MSummary(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createICCMUnder5Years(UnderFiveIccmDTO iccmdto) {
        return fhirServiceApiInterface.createICCMUnder5Years(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                iccmdto);
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public PncMedicalReviewDTO savePncMedicalReview(PncMedicalReviewDTO pncMedicalReviewDTO) {
        return fhirServiceApiInterface.createPncMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(), pncMedicalReviewDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Object> getIccmUnder5YSummary(MedicalReviewRequestDTO requestDTO) {
        return fhirServiceApiInterface.getIccmUnder2YSummary(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MedicalReviewPregnancySummaryDetailsDTO getPregnancyMedicalReviewDetails(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getPregnancyMedicalReviewDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PncMedicalReviewDTO getPNCMedicalReviewDetails(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getPncDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Double> getPatientWeight(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getWeight(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Double> getPatientBp(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getBp(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

}
