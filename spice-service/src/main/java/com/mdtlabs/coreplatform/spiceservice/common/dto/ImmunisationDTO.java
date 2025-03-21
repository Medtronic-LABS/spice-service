package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 *    This is a DTO class for Immunisation Details.
 * </p>
 *
 * @author Premkalyan Sekar Created on Feb 14, 2025.
 */
@Data
public class ImmunisationDTO {

    private String id;

    private  String type;

    private Integer value;

    private String status;

    private String vaccineName;

    private Date vaccinatedDate;

    private String doseClosureWeeks;

    private Integer displayOrder;

    private Date scheduledDate;

    private Integer vaccineOrder;

    private String category;

    private String reason;
}