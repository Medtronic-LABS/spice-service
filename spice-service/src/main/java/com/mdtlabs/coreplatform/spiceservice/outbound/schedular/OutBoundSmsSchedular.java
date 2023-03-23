package com.mdtlabs.coreplatform.spiceservice.outbound.schedular;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.entity.OutBoundSMS;
import com.mdtlabs.coreplatform.common.model.entity.SMSTemplate;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.NotificationApiInterface;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.repository.PatientTrackerRepository;

import net.javacrumbs.shedlock.core.SchedulerLock;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * <p>
 * This class perform scheduling cron jobs for outbound sms entry.
 * </p>
 * 
 * @author Shrikanth
 */
@EnableScheduling
@Transactional
@Configuration
@Component
public class OutBoundSmsSchedular {

    @Value("${app.is-next-medical-review-job}")
    private String nextMedicalReviewJob;

    @Value("${app.is-next-bp-job}")
    private String nextBPJob;

    @Value("${app.is-next-bg-job}")
    private String nextBGJob;

    @Autowired
    private PatientTrackerRepository patientTrackerRepository;

    @Autowired
    private NotificationApiInterface notificationApiInterface;

    @Autowired
    private AdminApiInterface adminApiInterface;

    /**
     * <p>
     * Gets follow up dates to load out bound sms entry
     * </p>
     */
    @Scheduled(cron = "${scheduler.cron.sms}")
    @SchedulerLock(name = "TaskScheduler_outbound_entry", lockAtLeastForString = "${app.shedlock.outbound.start}",
        lockAtMostForString = "${app.shedlock.outbound.stop}")
    public void getfollowpdates() {
        LocalDate tomorrow = LocalDate.now().plusDays(Constants.ONE);
        ZonedDateTime zonedDateTime = tomorrow.atStartOfDay(ZoneId.systemDefault());
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(Constants.ZONED_UTC_FORMAT);
        String startDate = zonedDateTime.format(formatter);
        zonedDateTime = zonedDateTime.plusDays(Constants.ONE).minusSeconds(Constants.ONE);
        String endDate = zonedDateTime.format(formatter);
        Boolean isNextMedicalReviewJob = (Boolean.parseBoolean(nextMedicalReviewJob))
                ? Boolean.parseBoolean(nextMedicalReviewJob)
                : null;
        Boolean isNextBPJob = (Boolean.parseBoolean(nextBPJob)) ? Boolean.parseBoolean(nextBPJob) : null;
        Boolean isNextBGJob = (Boolean.parseBoolean(nextBGJob)) ? Boolean.parseBoolean(nextBGJob) : null;
        List<PatientTracker> patientTrackers = patientTrackerRepository.getFollowUpDates(isNextMedicalReviewJob,
                isNextBPJob, isNextBGJob, startDate, endDate);
        List<OutBoundSMS> outBoundSMSList = new ArrayList<>();
        SimpleDateFormat dateFormatter = new SimpleDateFormat(Constants.DATE_FORMAT_YYYY_MM_DD);
        List<SMSTemplate> smsTemplateRepositories = notificationApiInterface.getSMSTemplates(Constants.TEMPLATE_LIST);
        Map<Long, String> siteMap = adminApiInterface.getAllSiteIdAndName();
        OutBoundSMS outBoundSMS = new OutBoundSMS();
        patientTrackers.forEach(tracker -> {
            String nextMedicalReviewDate = dateFormatter.format(tracker.getNextMedicalReviewDate());
            String nextBpAssessmentDate = dateFormatter.format(tracker.getNextBpAssessmentDate());
            String nextBgAssessmentDate = dateFormatter.format(tracker.getNextBgAssessmentDate());
            boolean medicalReview = nextMedicalReviewDate.equals(tomorrow.toString());
            boolean nextBPDate = nextBpAssessmentDate.equals(tomorrow.toString());
            boolean nextBGDate = nextBgAssessmentDate.equals(tomorrow.toString());
            outBoundSMS.setTenantId(tracker.getTenantId());
            outBoundSMS.setProcessed(Constants.BOOLEAN_FALSE);
            outBoundSMS.setPhoneNumber(tracker.getPhoneNumber());
            outBoundSMS.setUserName(tracker.getFirstName().concat(Constants.SPACE).concat(tracker.getLastName()));
            outBoundSMS.setFormDataId(tracker.getId());
            if (medicalReview) {
                outBoundSMS.setBody(smsTemplateRepositories.stream()
                        .filter(template -> template.getType().equals(Constants.NEXT_MEDICAL_REVIEW_NOTIFICATION))
                        .toList().get(Constants.ZERO).getBody());
                String body = outBoundSMS.getBody().replace(Constants.OUTBOUND_NAME, outBoundSMS.getUserName());
                outBoundSMS.setBody(body);
                body = outBoundSMS.getBody().replace(Constants.OUTBOUND_SITE_NAME, siteMap.get(tracker.getSiteId()));
                outBoundSMS.setBody(body);
                outBoundSMSList.add(outBoundSMS);
            }
            if (nextBPDate) {
                outBoundSMS.setBody(smsTemplateRepositories.stream()
                        .filter(template -> template.getType().equals(Constants.NEXT_BP_ASSESSMENT_NOTIFICATION))
                        .toList().get(Constants.ZERO).getBody());
                String body = outBoundSMS.getBody().replace(Constants.OUTBOUND_NAME, outBoundSMS.getUserName());
                outBoundSMS.setBody(body);
                outBoundSMSList.add(outBoundSMS);
            }
            if (nextBGDate) {
                outBoundSMS.setBody(smsTemplateRepositories.stream()
                        .filter(template -> template.getType().equals(Constants.NEXT_BG_ASSESSMENT_NOTIFICATION))
                        .toList().get(Constants.ZERO).getBody());
                String body = outBoundSMS.getBody().replace(Constants.OUTBOUND_NAME, outBoundSMS.getUserName());
                outBoundSMS.setBody(body);
                outBoundSMSList.add(outBoundSMS);
            }
        });
        notificationApiInterface.saveOutBoundSMS(outBoundSMSList);
    }

}
