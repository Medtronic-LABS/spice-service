package com.mdtlabs.coreplatform.spiceservice.followup.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.RxBuddyService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FollowUpServiceImplTest {

    @InjectMocks
    private FollowUpServiceImpl followUpService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;
    @Mock
    private UserServiceApiInterface userServiceApiInterface;
    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;
    @Mock
    private CallRegisterRepository callRegisterRepository;
    @Mock
    private CallRegisterDetailRepository callRegisterDetailRepository;
    @Mock
    private PatientStatusService patientStatusService;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private RxBuddyService rxBuddyService;

    @BeforeEach
    void setUp() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any())).thenReturn(List.of());
    }

    @AfterEach
    void tearDown() {
        TestDataProvider.cleanUp();
    }

    @Test
    void wrongNumberStaysUnsetWhenMissingAndParsesWhenPresent() {
        assertNull(screenedFollowUp(null).getIsWrongNumber());
        assertTrue(screenedFollowUp(Boolean.TRUE).getIsWrongNumber());
        assertFalse(screenedFollowUp(Boolean.FALSE).getIsWrongNumber());
        assertTrue(screenedFollowUp("true").getIsWrongNumber());
    }

    private FollowUpDTO screenedFollowUp(Object isWrongNumber) {
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSiteId("testSiteId");
        Page<Map<String, Object>> callRegistersPage = org.mockito.Mockito.mock(Page.class);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        patientDetailsMap.put("patientId1", TestDataProvider.getPatientDetailsDTO());
        Map<String, Object> callRegister = TestDataProvider.getCallRegisterDetails();
        callRegister.put("is_wrong_number", isWrongNumber);

        TestDataProvider.getDateUtilStaticMock();
        when(callRegistersPage.getContent()).thenReturn(List.of(callRegister));
        when(callRegisterRepository.getAllCallRegisters(anyString(), any(), any(), anyList(), any(Pageable.class)))
                .thenReturn(callRegistersPage);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(),
                any(PatientRequestDTO.class))).thenReturn(patientDetailsMap);

        List<FollowUpDTO> followUpList = followUpService.getAllCallRegistersByVillages(patientRequestDTO,
                Constants.SCREENED);
        TestDataProvider.dateUtilCleanUp();
        assertEquals(1, followUpList.size());
        return followUpList.get(0);
    }
}
