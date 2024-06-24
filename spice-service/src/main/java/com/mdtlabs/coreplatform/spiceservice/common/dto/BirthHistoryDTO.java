package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * This DTO class for BirthHistoryDTO.
 *
 * @author Yogeshwran M created on May 23, 2024
 */
@Data
public class BirthHistoryDTO {

    private Double birthWeight;

    private Date lastMenstrualPeriod;

    private Date dateOfDelivery;

    private List<String> BreathingProblem;
}
