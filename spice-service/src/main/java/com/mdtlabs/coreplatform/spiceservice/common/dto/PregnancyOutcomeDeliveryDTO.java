package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * DTO for pregnancy outcome delivery section.
 */
@Data
public class PregnancyOutcomeDeliveryDTO {

    private String placeOfDelivery;
    private String modeOfDelivery;
    private Date dateOfDelivery;
    private String birthAttendant;
    private String anyComplicationsDuringDelivery;
    private List<String> complicationsDuringDelivery;
    private Integer stillbirthNumbers;
    private Integer liveBirthNumbers;
}
