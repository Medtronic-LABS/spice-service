package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * This DTO class for Mental health details.
 *
 * @author Gokul A created on Aug 12, 2024
 */
@Data
public class Phq4MentalHealthDTO {
    private double answerId;
    private double score;
    private double questionId;
    private String answer;
    private String questions;
    private double displayOrder;
}
