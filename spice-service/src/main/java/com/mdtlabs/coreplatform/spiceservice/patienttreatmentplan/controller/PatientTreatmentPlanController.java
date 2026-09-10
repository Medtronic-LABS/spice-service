package com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TreatmentPlanDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;

import jakarta.validation.Valid;

/**
 * <p>
 * This class is a controller class to perform operation on Patient treatmentplan. 
 * </p>
 *
 * @author Karthick M created on Aug 14, 2024
 */
@RestController
@RequestMapping("/patient-treatment-plan")
public class PatientTreatmentPlanController {

    private final PatientTreatmentPlanService treatmentPlanService;

	@Autowired
	public PatientTreatmentPlanController(PatientTreatmentPlanService treatmentPlanService) {
		this.treatmentPlanService = treatmentPlanService;
	}

    /**
    * <p>
    * Updates patient treatment plan data information.
	* </p>
	*
	* @param patientTreatmentPlan - entity
	* @return Boolean - true or false
	*/
	@PostMapping("/update")
	public SuccessResponse<Boolean> updateTreatmentPlanData(@Valid @RequestBody
    TreatmentPlanDTO treatmentPlanDTO) {
        Logger.logDebug("In PatientTreatmentPlanController, update patient treatment plan");
        treatmentPlanService
                .updateTreatmentPlanData(treatmentPlanDTO);
        return new SuccessResponse<>(SuccessCode.TREATMENTPLAN_UPDATE, HttpStatus.OK);
    }

    
}
