package com.mdtlabs.coreplatform.spiceservice.membertransfer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Member Transfer source-member search criteria: the five-level location chain, paging and optional filters.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberTransferSearchDTO {

    private Long divisionId;

    private Long districtId;

    private Long upazilaId;

    private Long unionId;

    private Long villageId;

    private int skip;

    private int limit;

    private String gender;

    private String ageRange;

    private String search;
}
