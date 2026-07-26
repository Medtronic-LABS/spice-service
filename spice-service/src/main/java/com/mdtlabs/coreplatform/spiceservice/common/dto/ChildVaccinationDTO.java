package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.io.Serializable;
import java.util.Date;

import lombok.Data;

/**
 * <p>
 *    A single historical vaccination record within a child immunization assessment.
 * </p>
 */
@Data
public class ChildVaccinationDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String vaccineName;

    private Date vaccinatedDate;

    private String status;

    private String reason;
}
