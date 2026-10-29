package com.mdtlabs.coreplatform.spiceservice.membertransfer.service;

import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferPageDTO;

/**
 * Member Transfer source-member search.
 */
public interface MemberTransferService {

    /**
     * One page of members registered by Shasthya Kormis (including external members) in the selected village,
     * anywhere in the country. All five location ids are mandatory and must form one hierarchy chain. Gender and
     * age range are optional filters, applied server-side so paging and the total stay consistent.
     *
     * @param skip     members to skip (>= 0)
     * @param limit    page size (1..100)
     * @param gender   optional: male, female or other
     * @param ageRange optional: 0-18, 19-35, 36-60 or 61+
     * @param search   optional text matched against member name, NID or phone number (max 100 chars)
     * @return a page of member cards with household head, SS and SK names resolved, and the total match count
     */
    MemberTransferPageDTO getMemberList(Long divisionId, Long districtId, Long upazilaId, Long unionId,
                                        Long villageId, int skip, int limit, String gender, String ageRange,
                                        String search);
}
