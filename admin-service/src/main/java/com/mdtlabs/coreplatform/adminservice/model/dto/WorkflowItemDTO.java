package com.mdtlabs.coreplatform.adminservice.model.dto;

/**
 * A dashboard KPI, service recipient or tele support item that follows a workflow, for one facility.
 *
 * @param type      {@code KPI}, {@code SERVICE} or {@code TELE_SUPPORT}
 * @param dependsOn the key of the item this one needs (NCD's tele support needs the NCD service recipient), or null
 * @param selected  false when it is unchecked at the facility; it shows only while its workflow, and the item it
 *                  depends on, are on as well
 */
public record WorkflowItemDTO(String key, Long clinicalWorkflowId, String type, String name, String dependsOn,
                              boolean selected) {
}
