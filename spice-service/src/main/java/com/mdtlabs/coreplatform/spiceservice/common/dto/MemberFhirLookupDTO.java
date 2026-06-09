package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MemberFhirLookupDTO {

    private String memberId;

    private String patientId;
}
