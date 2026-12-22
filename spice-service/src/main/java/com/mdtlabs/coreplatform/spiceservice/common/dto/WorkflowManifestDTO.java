package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

/**
 * A workflow's manifest as sent to the handset, next to the clinical workflows in the form-data payload.
 */
public record WorkflowManifestDTO(Long clinicalWorkflowId, Map<String, Object> manifest, Integer manifestVersion) {
}
