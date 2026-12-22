package com.mdtlabs.coreplatform.spiceservice.common.dto;


import lombok.Data;

/**
 * This FormMetaDTO contains the necessary data fields to represent form metadata,
 * facilitating its transfer between the server and the client in a structured format.
 * It helps in decoupling the server-side form metadata representation from the client,
 * enabling seamless communication and interaction between the two.
 */
@Data
public class FormMetaDTO {

    private String formInput;
    private String formType;
    private String workflowName;
    private Long clinicalWorkflowId;
    /**
     * The form's version, which the phone keeps and sends back with each record ({@code assessment.version}, UHIS-3836):
     * the published version number when the form is a Workflow Builder version, otherwise when it last changed (epoch
     * milliseconds, UHIS-3403).
     */
    private Long version;
    /**
     * UHIS-3826 (WB1-B8): the published form version this copy is ({@code form_definition.id} and its version number),
     * for a form versioned by the Workflow Builder; null otherwise. The phone sends them back with each record
     * ({@code encounter.formVersions}).
     */
    private Long definitionId;
    private Integer definitionVersion;

    public FormMetaDTO(String formInput, String formType) {
        this.formInput = formInput;
        this.formType = formType;
    }

    public FormMetaDTO() {
    }

}
