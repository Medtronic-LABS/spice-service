package com.mdtlabs.coreplatform.spiceservice.followup.service;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpCriteria;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.impl.FollowUpServiceImpl;

/**
 * <p>
 * FollowUpServiceTest class used to test all possible positive
 * and negative cases for all methods and conditions used in FollowUpService class.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on july 03 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FollowUpServiceTest {

    @InjectMocks
    FollowUpServiceImpl followUpService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @Mock
    private CallRegisterDetailRepository callRegisterDetailRepository;

    @Mock
    ModelMapper mapper;

    @BeforeEach
    void init() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
    }

    @AfterEach
    void cleanUp() {
        TestDataProvider.cleanUp();
    }
    @Test
    void createFollowUp() {
        //given
        FollowUpDTO followUpDTO = TestDataProvider.getFollowUp();
        CallRegister callRegister = TestDataProvider.getCallRegister();
        callRegister.setCallRegisterDetail(null);
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        ReferralDetailsDTO referralDetailsDTO = TestDataProvider.getReferralDetailsDTO();
        //when
        when(callRegisterRepository.save(any())).thenReturn(callRegister);
        when(callRegisterDetailRepository.save(callRegisterDetail)).thenReturn(callRegisterDetail);
        when(fhirServiceApiInterface.createReferralTicket(CommonUtil.getAuthToken(), CommonUtil.getClient(), referralDetailsDTO)).thenReturn(referralDetailsDTO);
        //then
        FollowUpDTO response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        callRegister.setType(AppointmentType.REFERRED);
        followUpDTO.setType(AppointmentType.REFERRED);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(TestConstants.RECOVERED);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(Constants.ON_TREATMENT);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setType(AppointmentType.MEDICAL_REVIEW);
        callRegister.setType(AppointmentType.MEDICAL_REVIEW);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(TestConstants.RECOVERED);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(Constants.REFERRED);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setFollowUpDetails(null);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(null);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateFollowUp() {
        //given
        FollowUpDTO followUpDTO = TestDataProvider.getFollowUp();
        CallRegister callRegister = TestDataProvider.getCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        ReferralDetailsDTO referralDetailsDTO = TestDataProvider.getReferralDetailsDTO();

        //when
        when(callRegisterRepository.findByIdAndIsDeletedFalse(followUpDTO.getId())).thenReturn(callRegister);
        when(callRegisterRepository.save(any())).thenReturn(callRegister);
        when(callRegisterDetailRepository.save(callRegisterDetail)).thenReturn(callRegisterDetail);
        when(fhirServiceApiInterface.createReferralTicket(CommonUtil.getAuthToken(), CommonUtil.getClient(), referralDetailsDTO)).thenReturn(referralDetailsDTO);

        //then
        FollowUpDTO response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setFollowUpDetails(null);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(TestConstants.RECOVERED);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        callRegister.setType(AppointmentType.REFERRED);
        followUpDTO.setType(AppointmentType.REFERRED);
        followUpDTO.setCurrentPatientStatus(Constants.RECOVERED);
        List<CallRegister> callRegisters = List.of(callRegister);
        when( callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                any(), any(), any(), any())).thenReturn(callRegisters);
        when(callRegisterRepository.findByIdAndIsDeletedFalse(followUpDTO.getId())).thenReturn(callRegister);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(Constants.REFERRED);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCalledAt(TestConstants.ONE);
        followUpDTO.setIsWrongNumber(Boolean.TRUE);
        when(callRegisterRepository
                .findByMemberIdAndIsCompletedAndIsDeletedFalse(any(), any())).thenReturn(callRegisters);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        callRegister.setType(AppointmentType.MEDICAL_REVIEW);
        followUpDTO.setType(AppointmentType.MEDICAL_REVIEW);
        followUpDTO.setCurrentPatientStatus(Constants.REFERRED);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(Constants.RECOVERED);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setId(TestConstants.TWO);
        Assertions.assertThrows(DataNotFoundException.class, () -> followUpService.updateFollowUp(followUpDTO));
        followUpDTO.setId(null);
        Assertions.assertThrows(DataNotAcceptableException.class, () -> followUpService.updateFollowUp(followUpDTO));
    }
    
    @Test
    void getFollowUpList() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        Calendar calendar = Calendar.getInstance();

        requestDTO.setVillageIds(List.of(new String[]{"123", "234"}));
        requestDTO.setCurrentSyncTime(calendar.getTime());
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        //when
        when(callRegisterRepository.findByVillageIds(any(),any(),any(),any(),any(),any(),any())).thenReturn(callRegisters);
        when(mapper.map(any(), any())).thenReturn(new FollowUpDTO());

        //then
        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getFollowUpCriteria() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        ReflectionTestUtils.setField(followUpService, TestConstants.MALARIA_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.DIARRHEA__CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.PNEUMONIA_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.MUAC_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.ANC_VISIT_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.PNC_VISIT_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.SUCCESSFUL_CALL_ATTEMPTS, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.UNSUCCESSFUL_CALL_ATTEMPTS, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.ESCALATION_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.REFERRAL_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.CHILD_VISIT_CRITERIA, TestConstants.INT_ONE);

        //then
        FollowUpCriteria response = followUpService.getFollowUpCriteria(requestDTO);
        Assertions.assertNotNull(response);
    }
}
