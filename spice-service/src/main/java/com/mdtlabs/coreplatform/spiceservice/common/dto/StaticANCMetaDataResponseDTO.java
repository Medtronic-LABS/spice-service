package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.mdtlabs.coreplatform.spiceservice.common.model.PatientStatus;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * This is a DTO class for static meta data of ANC.
 * </p>
 *
 * @author Nanthinee sugumar Created on Mar 20, 2024.
 */
@Data
public class StaticANCMetaDataResponseDTO {

    private List<PregnancyHistoryDTO> pregnancyHistories;

    private List<PresentingComplaintANCDTO> presentingComplaintsANC;

    private List<ObstetricExaminationDTO> obstetricExamination;

}
