package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * This is a DTO class for ICCM Details.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class ICCMDTO {

    private Map<String, List<String>> symptoms;

    private String type;

    private GeneralDangerSignsDTO generalDangerSigns;

    private NutritionalStatusDTO nutritionalStatusDetails;

    private DiarrhoeaDTO diarrhoea;

    private FeverDTO fever;

    private CoughDTO cough;

    private IccmOtherDetails iccmOtherDetails;

}
