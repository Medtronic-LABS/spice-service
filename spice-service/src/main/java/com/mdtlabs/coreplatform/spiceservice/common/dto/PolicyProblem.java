package com.mdtlabs.coreplatform.spiceservice.common.dto;

/**
 * UHIS-3820 (WB1-B2): one problem found in a draft, with where it is, so the portal can link to the item.
 * <ul>
 *   <li>{@code path}: for example {@code anc.formLayout[weight].title}, or {@code anc.formLayout} for the list itself.</li>
 *   <li>{@code formType} and {@code fieldId}: the form and question it is about ({@code fieldId} null for the whole
 *       form).</li>
 *   <li>{@code message}: what is wrong, in words for the administrator.</li>
 * </ul>
 */
public record PolicyProblem(String path, String formType, String fieldId, String message) {
}
