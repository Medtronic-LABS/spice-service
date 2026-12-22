package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * UHIS-3819 (WB1-B1): saves one form of a workflow into the workflow's draft.
 * <ul>
 *   <li>{@code formInput}: the whole form JSON.</li>
 *   <li>{@code baseVersion}: the workflow's live version the admin loaded. If it was published since, the save is
 *       refused.</li>
 *   <li>{@code draftHash}: the form's {@code draftHash} the admin loaded (null if it had no draft). If someone else
 *       saved the draft since, the save is refused with who and when.</li>
 * </ul>
 */
@Data
public class WorkflowFormDraftRequestDTO {

    private String formInput;
    private Integer baseVersion;
    private String draftHash;
}
