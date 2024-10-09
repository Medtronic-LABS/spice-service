package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.CommonRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * <p>
 * This is a DTO class for Psychology Details.
 * </p>
 *
 * @author Shrikanth Created on September 27, 2024.
 */
@Data
public class PsychologyDTO extends CommonRequestDTO {

    private List<String> clinicalNotes;

    private String counselorAssessment;

    private boolean counselor;

    private UserDTO userDTO;

    private OffsetDateTime referredDate;

    private String referredByDisplay;
    
    private ProvenanceDTO provenanceDTO;
}
