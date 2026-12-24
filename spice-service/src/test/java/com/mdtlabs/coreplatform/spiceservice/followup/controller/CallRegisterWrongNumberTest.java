package com.mdtlabs.coreplatform.spiceservice.followup.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.impl.FollowUpServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.RxBuddyService;

/**
 * Follows {@code wrongNumber} through PUT /call-register, from the request JSON to the saved entities and the response
 * JSON. The {@link ModelMapper} is deliberately real: a mocked one hides fields that it does not map.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CallRegisterWrongNumberTest {

    private static final long CALL_REGISTER_ID = 38L;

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
    private RxBuddyService rxBuddyService;
    @Spy
    private ModelMapper modelMapper = new ModelMapper();

    @BeforeEach
    void setUp() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(call -> call.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(call -> call.getArgument(0));
    }

    @AfterEach
    void tearDown() {
        TestDataProvider.cleanUp();
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "Unsuccessful - Wrong Number,             UNSUCCESSFUL, Wrong Number,  , true",
            "Unsuccessful - other reason,             UNSUCCESSFUL, Unreachable,   , false",
            "Successful call,                         SUCCESSFUL,   Long Distance, , false",
            "Existing call updated from false to true, UNSUCCESSFUL, Wrong Number, false, true",
            "Existing call updated from true to false, UNSUCCESSFUL, Unreachable,  true, false"
    })
    void updateCallRegister_savesAndReturnsRequestedWrongNumber(String scenario, String callStatus, String reason,
            Boolean storedWrongNumber, boolean wrongNumber) throws Exception {
        CallRegister callRegister = new CallRegister();
        callRegister.setId(CALL_REGISTER_ID);
        callRegister.setType(AppointmentType.SCREENED);
        callRegister.setIsInitiated(Boolean.TRUE);
        callRegister.setIsCompleted(Boolean.FALSE);
        callRegister.setIsWrongNumber(storedWrongNumber);
        when(callRegisterRepository.findByIdAndIsDeletedFalse(CALL_REGISTER_ID)).thenReturn(callRegister);
        String request = """
                {"callRegisterId": %d, "status": "%s", "reason": "%s", "wrongNumber": %b}
                """.formatted(CALL_REGISTER_ID, callStatus, reason, wrongNumber);

        MockMvcBuilders.standaloneSetup(new CallRegisterController(followUpService)).build()
                .perform(put("/call-register").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entity.status").value(callStatus))
                .andExpect(jsonPath("$.entity.reason").value(reason))
                .andExpect(jsonPath("$.entity.wrongNumber").value(wrongNumber));

        ArgumentCaptor<CallRegisterDetail> savedDetail = ArgumentCaptor.forClass(CallRegisterDetail.class);
        verify(callRegisterDetailRepository).save(savedDetail.capture());
        assertEquals(wrongNumber, savedDetail.getValue().getIsWrongNumber(), "call_register_detail.is_wrong_number");
        ArgumentCaptor<CallRegister> savedRegister = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(savedRegister.capture());
        assertEquals(wrongNumber, savedRegister.getValue().getIsWrongNumber(), "call_register.is_wrong_number");
    }
}
