package com.mdtlabs.coreplatform.spiceservice.frequencytype.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.model.entity.spice.FrequencyType;
import com.mdtlabs.coreplatform.spiceservice.frequencytype.repository.FrequencyTypeRepository;
import com.mdtlabs.coreplatform.spiceservice.frequencytype.service.FrequencyTypeService;

/**
 * <p>
 * This class implements the Frequency type interface and contains actual business
 * logic to perform operations on frequency type entities.
 * </p>
 *
 * @since May 05, 2023
 * @author Jeyaharini T A
 */
@Service
public class FrequencyTypeServiceImpl implements FrequencyTypeService {

	@Autowired
	private FrequencyTypeRepository frequencyTypeRepository;

	/**
     * {@inheritDoc}
     */
	public List<FrequencyType> getFrequencyTypesByCultureId(long cultureId) {
		return frequencyTypeRepository.findByCultureId(cultureId);
	}

}
