package com.mdtlabs.coreplatform.spiceservice.labtest.service.impl;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.LabTestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.LabTestHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.LabTestRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.labtest.service.InvestigationService;

@Service
public class InvestigationServiceImpl implements InvestigationService {

    @Autowired
    private FhirServiceApiInterface fhirServiceApiInterface;

    /**
     *
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createOrUpdateInvestigation(LabTestRequestDTO requestDTO) {
        return fhirServiceApiInterface.createOrUpdateInvestigation(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     *
     * {@inheritDoc}
     */
    @Override
    public LabTestDTO getInvestigatedDetails(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getInvestigatedDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     *
     * {@inheritDoc}
     */
    @Override
    public List<LabTestDTO> getInvestigationsByEncounter(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getInvestigationsByEncounter(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     *
     * {@inheritDoc}
     */
    @Override
    public Map<String,String> removeInvestigation(RequestDTO requestDTO) {
        return fhirServiceApiInterface.removeInvestigation(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     *
     * {@inheritDoc}
     */
    @Override
    public LabTestHistoryDTO getHistoryInvestigatedDetails(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getHistoryInvestigatedDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }
}
