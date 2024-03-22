package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Pregnancy History Details.
 * </p>
 *
 * @author Nanthinee sugumar Created on Mar 20, 2024.
 */
@Data
public class PregnancyHistoryDTO {

    private Long id;

    private String name;

    private Integer displayOrder;

    private String type;
}
