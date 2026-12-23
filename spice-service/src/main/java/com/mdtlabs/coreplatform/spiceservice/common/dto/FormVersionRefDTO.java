package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * UHIS-3826 (WB1-B8): a form a record was captured on, as the phone got it from the server ({@code definitionId} and
 * {@code definitionVersion} of the form, from static data). Sent with each record in {@code encounter.formVersions}.
 * Optional: records saved before versioning, or sent by an app without this feature, have none and are saved as before.
 */
@Data
public class FormVersionRefDTO {

    /** The form, for example {@code anc}. */
    private String formType;
    /** The published form version's id ({@code form_definition.id}). */
    private Long definitionId;
    /** The form's version number ({@code form_definition.version}). */
    private Integer version;
}
