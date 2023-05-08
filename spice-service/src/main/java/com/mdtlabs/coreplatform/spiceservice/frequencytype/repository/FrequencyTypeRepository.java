package com.mdtlabs.coreplatform.spiceservice.frequencytype.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.common.model.entity.spice.FrequencyType;

/**
 * This repository maintains connection between database and frequency type entity.
 *
 * @since May 05, 2023
 * @author Jeyaharini T A
 */
@Repository
public interface FrequencyTypeRepository extends JpaRepository<FrequencyType, Long> {
	
	/**
	 * To get list of frequencies by culture id.
	 * @param cultureId
	 * @return List of frequency type entities.
	 */
	public List<FrequencyType> findByCultureId(long cultureId);
}
