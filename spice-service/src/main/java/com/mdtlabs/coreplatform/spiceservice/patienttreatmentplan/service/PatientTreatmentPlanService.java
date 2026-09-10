package com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.TreatmentPlanDTO;

/**
 * <p>
 * This interface is a service to perform operation on Patient treatmentplan.
 * </p>
 *
 * @author Karthick M created on Aug 14, 2024
 */
public interface PatientTreatmentPlanService {

    /**
	 * <p>
	 * Updates the patient treatment plan data.
	 * </p>
	 *
	 * @param patientTreatmentPlan - entity
	 * @return boolean - true or false
	 */
	public void updateTreatmentPlanData(TreatmentPlanDTO treatmentPlan);
    
}
