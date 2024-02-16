package com.mdtlabs.coreplatform.spiceservice.assessment.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;

@Service
public class AssessmentServiceImpl implements AssessmentService {

	@Autowired
	private FhirServiceApiInterface fhirServiceApiInterface;

	@Override
	public AssessmentDTO createTB(AssessmentDTO assessmentDTO) {
		return fhirServiceApiInterface.createTB(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO);
	}

}
