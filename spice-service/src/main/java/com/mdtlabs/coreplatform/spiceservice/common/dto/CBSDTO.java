package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * <p>
 * This is a DTO class for CBS Details.
 * <p>
 *
 * @author Denisha.J Created on Feb 13, 2025.
 */
@Data
public class CBSDTO {

    private List<String> notifiableConditions;

    private String birth;

    private FollowUpDTO followUp;

    private String otherNotifiableConditions;

    private Boolean deathOfMother;

    private Date dateOfDelivery;

}
