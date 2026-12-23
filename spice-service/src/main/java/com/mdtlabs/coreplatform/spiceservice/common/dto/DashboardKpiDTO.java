package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One card in the {@code kpis} array of {@code /screening/dashboard-count}: a stable key, the English and Bangla
 * labels, and the value (UHIS-3838).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonPropertyOrder({"key", "en", "bn", "value"})
public class DashboardKpiDTO {

    private String key;

    private String en;

    private String bn;

    /**
     * Always a string, ready to show: a whole number for counts (e.g. {@code "36"}), {@code mm:ss} for the average
     * call duration ({@code "03:24"}) and two decimals for the average calls per day ({@code "1.80"}).
     * {@code null}, always written out, when the value could not be calculated, which is different from
     * {@code "0"}.
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String value;
}
