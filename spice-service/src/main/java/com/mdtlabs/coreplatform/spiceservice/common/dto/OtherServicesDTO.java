package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

/**
 * Community other-services assessment details. Screening answers are stored under
 * {@code screeningQuestions} using the mobile question keys (osQ1Fever, osQ2Diarrhea, ...).
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class OtherServicesDTO {

    private Map<String, String> screeningQuestions;
}
