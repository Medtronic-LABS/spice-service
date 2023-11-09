package com.mdtlabs.coreplatform.spiceservice.outbound.schedular;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.model.entity.OutBoundSMS;
import com.mdtlabs.coreplatform.common.model.entity.SMSTemplate;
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

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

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
     * Gets NextMedicalReview dates to out bound sms entry
     * </p>
     */
    @Scheduled(cron = "${scheduler.cron.sms}")
    @SchedulerLock(name = "TaskScheduler_NextMedicalReview_outbound_entry", lockAtLeastForString = "${app.shedlock.outbound.start}",
            lockAtMostForString = "${app.shedlock.outbound.stop}")
    public void getNextMedicalReviewJobFollowUpDates() {
        if (Boolean.parseBoolean(nextMedicalReviewJob)) {
            Logger.logInfo("collecting next medial review data");
            List<PatientTracker> patientTrackers = getPatientTracker(Boolean.parseBoolean(nextMedicalReviewJob),
                    null, null);
            List<OutBoundSMS> outBoundSMSList = new ArrayList<>();
            if (!patientTrackers.isEmpty()) {
                patientTrackers.forEach(tracker -> {
                    OutBoundSMS outBoundSMS = createOutBoundSMS(tracker, getSmsTemplate(), Constants.NEXT_MEDICAL_REVIEW_NOTIFICATION);
                    outBoundSMS.setBody(outBoundSMS.getBody().replace(Constants.OUTBOUND_SITE_NAME, adminApiInterface.getAllSiteIdAndName().get(tracker.getSiteId())));
                    outBoundSMSList.add(outBoundSMS);
                });
                notificationApiInterface.saveOutBoundSMSValues(outBoundSMSList);
                Logger.logInfo("next medial review data successfully inserted in outboundSMS table");
            } else {
                Logger.logInfo("no data found for next medical review");
            }
        }
    }

    /**
     * <p>
     * Gets NextBP dates to out bound sms entry
     * </p>
     */
    @Scheduled(cron = "${scheduler.cron.sms}")
    @SchedulerLock(name = "TaskScheduler_NextBPJob_outbound_entry", lockAtLeastForString = "${app.shedlock.outbound.start}",
            lockAtMostForString = "${app.shedlock.outbound.stop}")
    public void getNextBPJobFollowUpDates() {
        if (Boolean.parseBoolean(nextBPJob)) {
            Logger.logInfo("collecting  next BP data");
            List<PatientTracker> patientTrackers = getPatientTracker(null,
                    Boolean.parseBoolean(nextBPJob), null);
            List<OutBoundSMS> outBoundSMSList = new ArrayList<>();
            if (!patientTrackers.isEmpty()) {
                patientTrackers.forEach(tracker -> {
                    OutBoundSMS outBoundSMS = createOutBoundSMS(tracker, getSmsTemplate(), Constants.NEXT_BP_ASSESSMENT_NOTIFICATION);
                    outBoundSMSList.add(outBoundSMS);
                });
                notificationApiInterface.saveOutBoundSMSValues(outBoundSMSList);
                Logger.logInfo("next BP data successfully inserted in outboundSMS table");
            } else {
                Logger.logInfo("no data found for next DP");
            }
        }
    }

    /**
     * <p>
     * Gets NextBg dates to out bound sms entry
     * </p>
     */
    @Scheduled(cron = "${scheduler.cron.sms}")
    @SchedulerLock(name = "TaskScheduler_NextBG_outbound_entry", lockAtLeastForString = "${app.shedlock.outbound.start}",
            lockAtMostForString = "${app.shedlock.outbound.stop}")
    public void getNextBGJobFollowUpDates() {
        if ((Boolean.parseBoolean(nextBGJob))){
            Logger.logInfo("collecting  next BG data");
            List<PatientTracker> patientTrackers = getPatientTracker(null,
                    null, (Boolean.parseBoolean(nextBGJob)));
            List<OutBoundSMS> outBoundSMSList = new ArrayList<>();
            if (!patientTrackers.isEmpty()) {
                patientTrackers.forEach(tracker -> {
                    OutBoundSMS outBoundSMS = createOutBoundSMS(tracker, getSmsTemplate(), Constants.NEXT_BG_ASSESSMENT_NOTIFICATION);
                    outBoundSMSList.add(outBoundSMS);
                });
                notificationApiInterface.saveOutBoundSMSValues(outBoundSMSList);
                Logger.logInfo("next BG successfully inserted in outboundSMS table");
            } else {
                Logger.logInfo("no data found for next BG");
            }
        }
    }

    /**
     * <p>
     * Gets tomorrows medicalReview, Bp, Bg date based on boolean
     * </p>
     */
    private List<PatientTracker> getPatientTracker(Boolean isNextMedicalReviewJob, Boolean isNextBPJob, Boolean nextBGJob) {
        LocalDate tomorrow = LocalDate.now().plusDays(Constants.ONE);
        ZonedDateTime zonedDateTime = tomorrow.atStartOfDay(ZoneId.systemDefault());
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(Constants.ZONED_UTC_FORMAT);
        String startDate = zonedDateTime.format(formatter);
        zonedDateTime = zonedDateTime.plusDays(Constants.ONE).minusSeconds(Constants.ONE);
        String endDate = zonedDateTime.format(formatter);
        return patientTrackerRepository.getFollowUpDates(isNextMedicalReviewJob,
                isNextBPJob, nextBGJob, startDate, endDate);
    }

    /**
     * <p>
     * Gets SmsTemplate from notificationApiInterface
     * </p>
     */
    private List<SMSTemplate> getSmsTemplate() {
        return notificationApiInterface.getSMSTemplates(Constants.TEMPLATE_LIST);
    }

    /**
     * Creates OutboundSms
     *
     * @param tracker
     * @param smsTemplates
     * @param bodyType
     * @return
     */
    private OutBoundSMS createOutBoundSMS(PatientTracker tracker, List<SMSTemplate> smsTemplates, String bodyType) {
        OutBoundSMS outBoundSMS = new OutBoundSMS();
        outBoundSMS.setTenantId(tracker.getTenantId());
        outBoundSMS.setProcessed(Constants.BOOLEAN_FALSE);
        outBoundSMS.setPhoneNumber(tracker.getPhoneNumber());
        outBoundSMS.setUserName(tracker.getFirstName().concat(Constants.SPACE).concat(tracker.getLastName()));
        outBoundSMS.setFormDataId(tracker.getId());
        String body = smsTemplates.stream()
                .filter(template -> template.getType().equals(bodyType))
                .toList().get(Constants.ZERO).getBody();
        body = body.replace(Constants.OUTBOUND_NAME, outBoundSMS.getUserName());
        outBoundSMS.setBody(body);
        outBoundSMS.setBody(body);
        return outBoundSMS;
    }

}
