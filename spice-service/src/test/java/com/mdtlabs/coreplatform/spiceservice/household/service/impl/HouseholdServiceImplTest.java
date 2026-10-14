package com.mdtlabs.coreplatform.spiceservice.household.service.impl;

import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * UHIS-2713 regression coverage: {@link HouseholdServiceImpl#createHouseholdMember} must not
 * create the household_member_link row itself when householdId is null - fhir-mapper's
 * createHouseholdMember already does that in the same call, so doing it here too produced two
 * rows per member. This class no longer depends on HouseholdMemberLinkService at all.
 */
@ExtendWith(MockitoExtension.class)
class HouseholdServiceImplTest {

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private FollowUpService followUpService;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @InjectMocks
    private HouseholdServiceImpl householdService;

    @BeforeEach
    void setup() {
        TestDataProvider.init();
    }

    @AfterEach
    void close() {
        TestDataProvider.cleanUp();
    }

    @Test
    void createHouseholdMember_withNullHouseholdId_doesNotTouchFollowUpOrCallRegister() {
        HouseholdMemberDTO request = TestDataProvider.getHouseHoldMember();
        request.setHouseholdId(null);
        HouseholdMemberDTO fhirResponse = TestDataProvider.getHouseHoldMember();
        fhirResponse.setId("861644");
        fhirResponse.setHouseholdId(null);
        fhirResponse.setHasTbContactTracing(null);

        when(fhirServiceApiInterface.createHouseHoldMember(any(), any(), any(HouseholdMemberDTO.class)))
                .thenReturn(fhirResponse);

        HouseholdMemberDTO response = householdService.createHouseholdMember(request);

        assertNotNull(response);
        assertEquals("861644", response.getId());
        verify(fhirServiceApiInterface, times(1))
                .createHouseHoldMember(any(), any(), any(HouseholdMemberDTO.class));
        // No TB contact-tracing flag on the response, so neither follow-up dependency should fire -
        // and critically, nothing here creates a household_member_link row anymore.
        verifyNoInteractions(followUpService, callRegisterRepository);
    }
}
