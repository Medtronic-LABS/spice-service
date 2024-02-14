package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;

import lombok.Data;

/**
 * This dto class for getting meta elements.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MetaDTO {
    
    private List<Symptom> symptoms;
}
