package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for Note Assessment Details.
 * </p>
 *
 * @author Shrikanth Created on October 29, 2024.
 */

@Data
public class NoteAssessment {

    private Long noteId;

    private String note;

    private UserDTO referredBy;

    private Date referredDate;

    private Long assessmentId;

    private String assessment;

    private Date assessedDate;

    private UserDTO assessedBy;
}
