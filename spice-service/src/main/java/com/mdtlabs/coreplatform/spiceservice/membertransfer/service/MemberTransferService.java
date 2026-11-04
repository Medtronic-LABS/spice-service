package com.mdtlabs.coreplatform.spiceservice.membertransfer.service;

import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferPageDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferSearchDTO;

/**
 * Member Transfer source-member search.
 */
public interface MemberTransferService {

    /**
     * One page of members registered by Shasthya Kormis (including external members) in the selected village,
     * anywhere in the country. All five location ids are mandatory and must form one hierarchy chain. Gender and
     * age range are optional filters, applied server-side so paging and the total stay consistent.
     *
     * Search criteria: skip (>= 0), limit (1..100), gender (optional: male, female or other), ageRange (optional:
     * 0-18, 19-35, 36-60 or 61+) and search (optional text matched against member name, NID or phone number, max
     * 100 chars).
     *
     * @param request the location chain, paging and optional filters
     * @return a page of member cards with household head, SS and SK names resolved, and the total match count
     */
    MemberTransferPageDTO getMemberList(MemberTransferSearchDTO request);
}
