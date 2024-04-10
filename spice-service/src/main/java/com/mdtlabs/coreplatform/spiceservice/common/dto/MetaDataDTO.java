package com.mdtlabs.coreplatform.spiceservice.common.dto;


import lombok.Data;

/**
 * <p>
 * This is a DTO class for MetaData DTO.
 * </p>
 *
 * @author Nandhakumar Created on Apr 05, 2024.
 */
@Data
public class MetaDataDTO {

    private Long id;

    private String name;

    private String type;

    private String category;

    private Integer displayOrder;

    private String value;

}