package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * This DTO class for frequency response details.
 *
 * @author Karthick M created on Aug 13, 2024
 */
@Data
public class TreatmentPlanResponseDTO {

    private String carePlanId;

    private List<TreatmentPlanFrequencyDTO> treatmentPlan = new ArrayList<>();
}
