package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for HIV Status entity.
 * </p>
 *
 * @author Jayarathinam Created on May 10, 2025.
 */
@Data
public class HIVStatusDTO {

    private String preganancyBreastfeedStatus;

    private String tbStatus;

    private String ahdStatus;

    private String dsdStatus;

    private String model;

    private Date lastMenstrualPeriod;

    private String gestationalInWeeks;

    private Date expectedDateOfDelivery;

}
