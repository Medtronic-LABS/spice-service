package com.mdtlabs.coreplatform.spiceservice.membertransfer.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferPageDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferSearchDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.service.MemberTransferService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * Member Transfer source-member search, paginated, with optional gender and age-range filters.
 */
@RestController
@RequestMapping("/member-transfer")
public class MemberTransferController {

    private final MemberTransferService memberTransferService;

    public MemberTransferController(MemberTransferService memberTransferService) {
        this.memberTransferService = memberTransferService;
    }

    /**
     * SK-registered members (including external members) in the selected village, anywhere in the country.
     *
     * @param divisionId division id (required)
     * @param districtId district id (required)
     * @param upazilaId  upazila id (required)
     * @param unionId    union id (required)
     * @param villageId  village id (required)
     * @param skip       members to skip, default 0
     * @param limit      page size 1..100, default 20
     * @param gender     optional: male, female or other
     * @param ageRange   optional: 0-18, 19-35, 36-60 or 61+
     * @param search     optional text matched against member name, NID or phone number
     * @return one page of member cards; the response total count is the number of matching members overall
     */
    @GetMapping("/member-list")
    public SuccessResponse<MemberTransferMemberDTO> getMemberList(
            @RequestParam(required = false) Long divisionId, @RequestParam(required = false) Long districtId,
            @RequestParam(required = false) Long upazilaId, @RequestParam(required = false) Long unionId,
            @RequestParam(required = false) Long villageId, @RequestParam(defaultValue = "0") int skip,
            @RequestParam(defaultValue = "20") int limit, @RequestParam(required = false) String gender,
            @RequestParam(required = false) String ageRange, @RequestParam(required = false) String search) {
        MemberTransferPageDTO page = memberTransferService.getMemberList(MemberTransferSearchDTO.builder()
                .divisionId(divisionId).districtId(districtId).upazilaId(upazilaId).unionId(unionId)
                .villageId(villageId).skip(skip).limit(limit).gender(gender).ageRange(ageRange).search(search)
                .build());
        return new SuccessResponse<>(SuccessCode.MEMBER_TRANSFER_MEMBER_LIST, page.getMembers(),
                page.getTotalCount(), HttpStatus.OK);
    }
}
