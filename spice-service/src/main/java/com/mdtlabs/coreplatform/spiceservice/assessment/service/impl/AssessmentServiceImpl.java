package com.mdtlabs.coreplatform.spiceservice.assessment.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

@Service
public class AssessmentServiceImpl implements AssessmentService {

	@Autowired
	private FhirServiceApiInterface fhirServiceApiInterface;

	/**
	 * {@inheritDoc}
	 */
	@Override
	public AssessmentDTO createAssessment(AssessmentDTO assessmentDTO) {
		return fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<ReferralTicketDTO> getReferralTickets(RequestDTO requestDTO) {
		return fhirServiceApiInterface.getReferralTickets(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
	}

}
