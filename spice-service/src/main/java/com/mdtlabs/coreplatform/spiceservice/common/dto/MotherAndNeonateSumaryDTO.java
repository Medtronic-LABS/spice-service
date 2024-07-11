package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

@Data
public class MotherAndNeonateSumaryDTO {

    private GeneralMedicalReviewSummaryDTO motherDTO;

    private GeneralMedicalReviewSummaryDTO neonateDTO;

}
