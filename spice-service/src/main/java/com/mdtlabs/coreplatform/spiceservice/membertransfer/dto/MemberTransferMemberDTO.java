package com.mdtlabs.coreplatform.spiceservice.membertransfer.dto;

import java.util.Date;

import lombok.Data;

/**
 * Source-member card for the Member Transfer search. Gender and date of birth are returned for display;
 * optional gender / age-range filtering is done by the search itself.
 */
@Data
public class MemberTransferMemberDTO {

    private String memberId;

    private String patientId;

    private String memberName;

    private String gender;

    private Date dateOfBirth;

    private String householdId;

    /** Null for external members, who are not linked to a household. */
    private String householdHeadName;

    /** True when the member has no household; the app shows the "EXTERNAL MEMBER" badge. */
    private boolean externalMember;

    private String phoneNumber;

    /** National ID (NID) number. */
    private String nationalId;

    private Long unionId;

    private Long villageId;

    private Long shasthyaShebikaId;

    private String shasthyaShebikaName;

    private Long shasthyaKormiId;

    private String shasthyaKormiName;
}
