package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * Pregnancy details and history for PWPROFILE assessment (e.g. LMP, gravida, parity).
 */
@Data
public class PregnancyDetailsAndHistoryDTO {

    private Date lmp;

    private Double gravida;

    private Double parity;

    private Double livingChildren;

    private String pregnancyTest;

    private Date ageOfLastChild;
}
