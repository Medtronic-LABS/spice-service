package com.mdtlabs.coreplatform.spiceservice.frequencytype.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.model.entity.spice.FrequencyType;

/**
 * This is an interface to perform any actions in frequency type entities.
 *
 * @since May 05, 2023
 * @author Jeyaharini T A
 */
@Service
public interface FrequencyTypeService {

	/**
	 * Retrieves frequency types list using culture Id.
	 *
	 * @param cultureId - culture id
	 * @return List of Frequency type Entity.
	 */
	public List<FrequencyType> getFrequencyTypesByCultureId(long cultureId);
}
