package com.mdtlabs.coreplatform.spiceservice.patientnutritionlifestyle.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientNutritionLifestyle;

/**
 * <p>
 *  This is a service interface for PatientNutritionLifestyle entity.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Oct 07, 2024
 */
public interface PatientNutritionLifestyleService {

    /**
     * <p>
     * Adds a new PatientNutritionLifestyle entry.
     * </p>
     *
     * @param patientNutritionLifestyle the PatientNutritionLifestyle object to be added
     * @return the added PatientNutritionLifestyle object
     */
    PatientNutritionLifestyle addPatientNutritionLifestyle(
            PatientNutritionLifestyle patientNutritionLifestyle);


}
