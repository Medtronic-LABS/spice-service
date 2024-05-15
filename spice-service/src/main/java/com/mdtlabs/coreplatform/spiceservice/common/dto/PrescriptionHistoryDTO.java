package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Prescription History Details.
 * </p>
 *
 * @author Karthick M Created on May 07, 2024.
 */
@Data
public class PrescriptionHistoryDTO {
    
    private List<Map<String, Object>> prescribedDates;

    private List<PrescriptionDTO> prescription;
}
