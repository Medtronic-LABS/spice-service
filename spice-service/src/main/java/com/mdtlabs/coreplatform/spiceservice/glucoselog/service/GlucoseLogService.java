package com.mdtlabs.coreplatform.spiceservice.glucoselog.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.GlucoseLogDTO;

/**
 * This is an interface to perform any actions in glucose log related entities.
 *
 * @since  Aug 28, 2024
 * @author Tamilmani
 */
public interface GlucoseLogService {

	/**
	 * This method adds a new Glucose log.
	 *
	 * @param glucoseLog             - entity
	 * @return GlucoseLogDTO            - entity
	 */
	GlucoseLogDTO addGlucoseLog(GlucoseLogDTO glucoseLog);
}
