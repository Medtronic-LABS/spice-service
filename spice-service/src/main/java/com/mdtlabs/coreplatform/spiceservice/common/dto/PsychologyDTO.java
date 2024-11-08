package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import lombok.Data;

import java.util.Date;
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

    private List<String> clinicianNotes;

    private List<NoteAssessment> counselorAssessments;

    private Long id;

    private String clinicianNote;

    private Long patientVisitId;

    private Long patientReference;

    private Long memberReference;

    private String referredBy;

    private Date referredDate;

    private String counsellorAssessment;

    private Long counsellorAssessmentId;

    private Date assessedDate;

    private String assessedBy;

    private ProvenanceDTO provenance;
}
