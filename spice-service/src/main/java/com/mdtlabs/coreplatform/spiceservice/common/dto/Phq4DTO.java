package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.List;

/**
 * This DTO class for PHQ4 details.
 *
 * @author Gokul A created on Aug 12, 2024
 */
@Data
public class Phq4DTO {
    private double phq4Score;
    private List<Phq4MentalHealthDTO> phq4MentalHealth;
    private String phq4RiskLevel;
}
