package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;

import lombok.Data;

/**
 * This dto class for getting meta elements.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MetaDTO {
    
    private List<FormMetaDTO> formData;

    private List<ClinicalWorkflow> clinicalTools;

    private List<Symptom> symptoms;

    public MetaDTO(List<FormMetaDTO> formData, List<ClinicalWorkflow> clinicalTools) {
        this.formData = formData;
        this.clinicalTools = clinicalTools;
    }

    public MetaDTO() {
    }

    
}
