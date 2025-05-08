package com.mdtlabs.coreplatform.spiceservice.hiv.service.impl;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVScreeningDTO;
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
                CommonUtil.getClient(),hivScreeningDTO);
    }
}
