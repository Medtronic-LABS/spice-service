package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import lombok.Data;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;

/**
 * This class is a Data transfer object for clinical workflow Entity.
 *
 * @author Divya created on 7 Aug 2024
 */
@Data
public class ClinicalWorkflowDTO {

    private Long id;

    private String name;

    private String moduleType;

    private String groupName;

    private String workflowName;

    private Long countryId;

    private Long displayOrder;

    private List<Map<String, Object>> conditions;

    private List<String> viewScreens;

    private List<String> appTypes;

    private boolean isDefault;

    @JsonIgnore
    private Map<String, String> displayValues;

    private String displayValue;

    public String getDisplayValue() {
        String displayName = this.name;
        if (CommonUtil.isCultureCodeNull()
                && !Objects.isNull(this.displayValues)
                && this.displayValues.containsKey(UserContextHolder.getUserDto().getCulture().getCode())) {
            displayName = this.displayValues.get(UserContextHolder.getUserDto().getCulture().getCode());
        }
        return displayName;
    }

}
