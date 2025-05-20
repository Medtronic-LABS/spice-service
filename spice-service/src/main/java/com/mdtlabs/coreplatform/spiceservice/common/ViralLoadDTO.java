package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.Date;

import lombok.Data;

@Data
public class ViralLoadDTO {

    private Date collectionDate;

    private String gestationAtCollection;

    private String result;
}
