package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

/**
 * <p>
 * Mobile-facing glucose log entry for the combined NCD medical-review create
 * flow. Mirrors the field names the mobile app sends (e.g. {@code glucoseDate})
 * so the native payload binds without the app having to reshape it. Mapped to
 * the internal {@link GlucoseLogDTO} before the glucose flow is invoked.
 * </p>
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MedicalReviewGlucoseLogDTO {

    private Date glucoseDate;

    private String glucoseType;

    private Double glucoseValue;

    private String glucoseUnit;

    private Double hba1c;

    private String hba1cUnit;

    private Double ogtt;

    private String refId;

}
