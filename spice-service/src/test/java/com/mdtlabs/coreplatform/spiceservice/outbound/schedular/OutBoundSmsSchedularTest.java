package com.mdtlabs.coreplatform.spiceservice.outbound.schedular;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.entity.OutBoundSMS;
import com.mdtlabs.coreplatform.common.model.entity.SMSTemplate;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.NotificationApiInterface;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.repository.PatientTrackerRepository;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@ExtendWith(MockitoExtension.class)
public class OutBoundSmsSchedularTest {

    @Mock
    private PatientTrackerRepository patientTrackerRepository;
    @Mock
    private NotificationApiInterface notificationApiInterface;
    @Mock
    private AdminApiInterface adminApiInterface;

    @InjectMocks
    private OutBoundSmsSchedular outBoundSmsSchedular;

    public OutBoundSmsSchedularTest() {
    }


    @Test
    public void getNextMedicalReviewJobFollowUpDatesNegativeTest() {
        OutBoundSMS outBoundSMS = TestDataProvider.getOutBoundSms();
        List<OutBoundSMS> outBoundSMSs = List.of(outBoundSMS);
        ReflectionTestUtils.setField(outBoundSmsSchedular, "nextMedicalReviewJob", "false");
        outBoundSmsSchedular.getNextMedicalReviewJobFollowUpDates();
        verify(notificationApiInterface, times(0)).saveOutBoundSMSValues(outBoundSMSs);
    }

    @Test
    public void getNextBpJobFollowUpDatesNegativeTest() {
        OutBoundSMS outBoundSMS = TestDataProvider.getOutBoundSms();
        List<OutBoundSMS> outBoundSMSs = List.of(outBoundSMS);
        ReflectionTestUtils.setField(outBoundSmsSchedular, "nextBPJob", "false");
        outBoundSmsSchedular.getNextBPJobFollowUpDates();
        verify(notificationApiInterface, times(0)).saveOutBoundSMSValues(outBoundSMSs);
    }

    @Test
    public void getNextBgJobFollowUpDatesNegativeTest() {
        OutBoundSMS outBoundSMS = TestDataProvider.getOutBoundSms();
        List<OutBoundSMS> outBoundSMSs = List.of(outBoundSMS);
        ReflectionTestUtils.setField(outBoundSmsSchedular, "nextBGJob", "false");
        outBoundSmsSchedular.getNextBGJobFollowUpDates();
        verify(notificationApiInterface, times(0)).saveOutBoundSMSValues(outBoundSMSs);
    }

    @Test
    public void getNextMedicalReviewJobFollowUpDatesPositiveTest() {

        OutBoundSMS outBoundSMS = TestDataProvider.getOutBoundSms();
        outBoundSMS.setBody(Constants.NEXT_MEDICAL_REVIEW_NOTIFICATION);
        List<OutBoundSMS> outBoundSMSList = List.of(outBoundSMS);
        Map<Long, String> site = TestDataProvider.getSiteName();
        SMSTemplate smsTemplate = TestDataProvider.getGetSmsTemplate();
        smsTemplate.setType(Constants.NEXT_MEDICAL_REVIEW_NOTIFICATION);
        smsTemplate.setBody(Constants.NEXT_MEDICAL_REVIEW_NOTIFICATION);
        List<SMSTemplate> smsTemplates = List.of(smsTemplate);

        ReflectionTestUtils.setField(outBoundSmsSchedular, "nextMedicalReviewJob", "true");
        getPatientTracker(Boolean.TRUE, null,null);
        when( notificationApiInterface.getSMSTemplates(Constants.TEMPLATE_LIST)).thenReturn(smsTemplates);
        when(adminApiInterface.getAllSiteIdAndName()).thenReturn(site);
        outBoundSmsSchedular.getNextMedicalReviewJobFollowUpDates();
        verify(notificationApiInterface, atLeastOnce()).saveOutBoundSMSValues(outBoundSMSList);
    }

    @Test
    public void getNextBpJobFollowUpDatesPositiveTest() {

        OutBoundSMS outBoundSMS = TestDataProvider.getOutBoundSms();
        outBoundSMS.setBody(Constants.NEXT_BP_ASSESSMENT_NOTIFICATION);
        List<OutBoundSMS> outBoundSMSList = List.of(outBoundSMS);
        SMSTemplate smsTemplate = TestDataProvider.getGetSmsTemplate();
        smsTemplate.setType(Constants.NEXT_BP_ASSESSMENT_NOTIFICATION);
        smsTemplate.setBody(Constants.NEXT_BP_ASSESSMENT_NOTIFICATION);
        List<SMSTemplate> smsTemplates = List.of(smsTemplate);

        ReflectionTestUtils.setField(outBoundSmsSchedular, "nextBPJob", "true");
        getPatientTracker(null, Boolean.TRUE,null);
        when( notificationApiInterface.getSMSTemplates(Constants.TEMPLATE_LIST)).thenReturn(smsTemplates);
        outBoundSmsSchedular.getNextBPJobFollowUpDates();
        verify(notificationApiInterface, atLeastOnce()).saveOutBoundSMSValues(outBoundSMSList);
    }

    @Test
    public void getNextBgJobFollowUpDatesPositiveTest() {

        OutBoundSMS outBoundSMS = TestDataProvider.getOutBoundSms();
        outBoundSMS.setBody(Constants.NEXT_BG_ASSESSMENT_NOTIFICATION);
        List<OutBoundSMS> outBoundSMSList = List.of(outBoundSMS);
        SMSTemplate smsTemplate = TestDataProvider.getGetSmsTemplate();
        smsTemplate.setType(Constants.NEXT_BG_ASSESSMENT_NOTIFICATION);
        smsTemplate.setBody(Constants.NEXT_BG_ASSESSMENT_NOTIFICATION);
        List<SMSTemplate> smsTemplates = List.of(smsTemplate);

        ReflectionTestUtils.setField(outBoundSmsSchedular, "nextBGJob", "true");
        getPatientTracker(null, null,Boolean.TRUE);
        when( notificationApiInterface.getSMSTemplates(Constants.TEMPLATE_LIST)).thenReturn(smsTemplates);
        outBoundSmsSchedular.getNextBGJobFollowUpDates();
        verify(notificationApiInterface, atLeastOnce()).saveOutBoundSMSValues(outBoundSMSList);
    }

    private void getPatientTracker(Boolean isNextMedicalReviewJob, Boolean isNextBPJob, Boolean nextBGJob) {
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setTenantId(1L);
        patientTracker.setPhoneNumber(Constants.PHONE_NUMBER);
        List<PatientTracker> patientTrackers = List.of(patientTracker);
        LocalDate tomorrow = LocalDate.now().plusDays(Constants.ONE);
        ZonedDateTime zonedDateTime = tomorrow.atStartOfDay(ZoneId.systemDefault());
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(Constants.ZONED_UTC_FORMAT);
        String startDate = zonedDateTime.format(formatter);
        zonedDateTime = zonedDateTime.plusDays(Constants.ONE).minusSeconds(Constants.ONE);
        String endDate = zonedDateTime.format(formatter);
        when(patientTrackerRepository.getFollowUpDates(isNextMedicalReviewJob,
                isNextBPJob, nextBGJob, startDate, endDate)).thenReturn(patientTrackers);
    }
}
