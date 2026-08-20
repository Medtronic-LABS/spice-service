package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for Provenance Details.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 29, 2024.
 */
@Data
@NoArgsConstructor
public class ProvenanceDTO {

    private String userId;

    private Long spiceUserId;

    /** Role name of the Spice user at capture time (e.g. SHASTIYA_KORMI); set with spiceUserId for offline replay. */
    private String spiceRole;

    private String organizationId;

    /**
     * Optional FHIR partition (district code) hint for the write, resolved by the client from
     * the target record's own village - not the acting user/facility's district. When present,
     * takes priority over the organizationId-derived facility district (see UHIS-2075); when
     * absent, resolution falls back to today's facility-based behavior unchanged.
     */
    private String districtCode;

    private Date modifiedDate;

    public ProvenanceDTO(String userId, String organizationId, Date modifiedDate) {
        this.userId = userId;
        this.organizationId = organizationId;
        this.modifiedDate = modifiedDate;
    }

}
