package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 *  This is a frequencyDTO to get meta-data for medication frequency.
 */
@Data
public class FrequencyDTO {

    private String name;

    private String displayOrder;

    private String description;

    private String value;

    private String category;

}
