package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * JSON envelope of a cfr-service {@code SuccessResponse} ({@code status}, {@code message}, {@code entity},
 * {@code responseCode}), so a Feign client can read the {@code entity}.
 *
 * @param <T> type of the {@code entity} payload
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CfrServiceResponseDTO<T> {

    private Boolean status;

    private String message;

    private T entity;

    private Integer responseCode;
}
