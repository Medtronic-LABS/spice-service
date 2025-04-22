package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for treatment details information.
 * </p>
 *
 * @author John Kennedy A Created on Mar 26, 2025.
 */
@Data
public class TreatmentDetailsDTO {

    private String memberId;

    private Date treatmentStartDate;

    private List<PrescriptionDTO> prescriptions;

    private String diagnosis;

    private Date dateDiagnosed;

    private Boolean isTbConfirmed;

    private Date tbConfirmationDate;

}
