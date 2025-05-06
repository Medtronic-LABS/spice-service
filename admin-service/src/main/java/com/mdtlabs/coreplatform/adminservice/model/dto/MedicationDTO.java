package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.HashSet;
import java.util.Set;

import com.mdtlabs.coreplatform.adminservice.model.entity.Group;
import lombok.Data;

/**
 * This is a DTO class for Medication entity.
 *
 * @author Karthick M Created on 30 Jun 2024
 */
@Data
public class MedicationDTO {

    private Long id;

    private String name;

    private Long classificationId;

    private Long dosageFormId;

    private Long brandId;

    private String classificationName;

    private String brandName;

    private String dosageFormName;

    private Long countryId;

    private Long tenantId;

    private Code codeDetails;

    private CategoryDTO category;

    // medication group
    private String groupName;

    private Long groupId;

    private Set<GroupDTO> groups = new HashSet<>();

    private String groupUniqueId;

    private Boolean isGroup;
}
