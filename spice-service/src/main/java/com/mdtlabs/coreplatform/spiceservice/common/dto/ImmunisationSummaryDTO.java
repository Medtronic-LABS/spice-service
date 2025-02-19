package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * <p>
 *    DTO class for Immunisation Summary Details.
 * </p>
 *
 * @author Premkalyan Sekar Created on Feb 14, 2025.
 */
@Data
public class ImmunisationSummaryDTO {

    private List<String> vaccinated;

    private List<String> missedVaccine;

    private String missedReason;

    private Date lastScheduledDate;

    private String lastScheduledDateReason;

    private String encounterId;

    private String memberId;

    private String patientId;

    private String nextVaccinationDuration;

    private List<String> nextVaccinationDose;

    private Date nextVaccinationDate;

    private ProvenanceDTO provenance;

    private String villageId;

    private String patientReference;
}