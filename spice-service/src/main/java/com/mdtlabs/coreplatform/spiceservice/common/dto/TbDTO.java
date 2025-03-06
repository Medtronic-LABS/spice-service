package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for TB Details.
 * <p>
 *
 * @author jeyaharini.a Created on Feb 26, 2024.
 */

@Data
public class TbDTO {

    private TBScreeningDTO tbScreening;

    private ContactTracingDTO contactTracing;
}
