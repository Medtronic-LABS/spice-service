package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import lombok.Data;

@Data
public class PrescriptionDTO {

    String type;
    Long prescribedDays;
    String medicationName;
    String medicationId;
    Long dosage;
    String unit;
    String form;
    int frequency;
    String instructionToTake;
    private Date prescribedSince;
    boolean isHistory;
}
