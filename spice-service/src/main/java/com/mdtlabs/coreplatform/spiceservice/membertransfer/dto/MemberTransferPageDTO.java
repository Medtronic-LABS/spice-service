package com.mdtlabs.coreplatform.spiceservice.membertransfer.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One page of Member Transfer source members plus the total number of members matching the search.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MemberTransferPageDTO {

    private List<MemberTransferMemberDTO> members;

    private long totalCount;
}
