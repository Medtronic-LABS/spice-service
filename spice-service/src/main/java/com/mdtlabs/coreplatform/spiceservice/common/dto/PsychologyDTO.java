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
public class PsychologyDTO {

    private List<NoteAssessment> noteAssessments;

    private Long patientVisitId;

    private Long memberReferenceId;

    private UserDTO userDTO;

    private String roleName;

    private ProvenanceDTO provenanceDTO;
}
