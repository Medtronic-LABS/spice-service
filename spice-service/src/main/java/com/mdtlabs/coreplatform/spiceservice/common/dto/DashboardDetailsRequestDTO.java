package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * This is a DTO class for request patient count details.
 * </p>
 *
 * @author shrikanth Created on September 17, 2024.
 */
@Data
public class DashboardDetailsRequestDTO {
    /** FHIR Practitioner id of the SK, for the SK dashboard endpoints. */
    private String userId;

    /**
     * Required for the PO dashboard endpoint. This is a <b>FHIR Practitioner id</b> (String, e.g.
     * {@code "502713"}), the same id space as {@link #userId}, not an internal user-service id.
     */
    private String poId;

    /**
     * Required for the FO dashboard endpoint. This is a <b>FHIR Practitioner id</b> (String), the same
     * id space as {@link #userId} and {@link #poId}, not an internal user-service id.
     */
    private String foId;

    /**
     * Optional SK selected by the PO/FO. Unlike {@link #poId}, this is user-service's <b>internal user
     * id</b> (Long), and {@link #ssId} is admin-service's Shasthya Shebika id (also Long). The mixed
     * id spaces are intentional: the PO/FO identifies themself by their FHIR identity, while the SK/SS
     * pickers on the dashboard come from user-service/admin-service lists. The field names are part
     * of the mobile request contract, so they are not renamed.
     */
    private Long skId;

    private String sortField;

    private Map<String, OffsetDateTime> customDate;

    /**
     * Optional SS (Shasthya Shebika) id to scope the dashboard counts to a single SS. When null,
     * counts are aggregated across every SS assigned to {@link #userId} (SK dashboard) or, for the
     * PO dashboard, across every SS under the selected {@link #skId}. For the PO dashboard it is
     * valid only together with {@link #skId}.
     */
    private Long ssId;

    /**
     * Chiefdom village ids that scope the diagnosis counts on {@code /screening/dashboard-count}.
     * This is an internal hand-off to fhir-mapper, not a client input: the screening service
     * overwrites whatever the client sent, so a caller cannot widen the patient scope. Null or empty
     * means no community scope and the diagnosis counts stay zero.
     */
    private List<Long> villageIds;

    /**
     * Upazila (chiefdom) ids that scope the Tele Support KPIs on {@code /screening/dashboard-count}. Read only
     * for HE and the TeleCounsellor roles and passed on to cfr-service, which normalises them; ignored for every
     * other role.
     */
    private List<Long> upazilaIds;

    /**
     * Follow-up type ({@code OVERDUE}, {@code MISSED_VISIT}, {@code LTF}) that scopes the Tele Support KPIs on
     * {@code /screening/dashboard-count}. Read only for HE, the TeleCounsellor roles and NURSE and passed on to
     * cfr-service, which validates it; ignored for every other role.
     */
    private String followUpType;
}
