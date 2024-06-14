package com.mdtlabs.coreplatform.spiceservice.message;

/**
 * <p>
 * Success code to fetch message from property. Property
 * file(application.property) present in resource folder.
 * </p>
 *
 * @author Nandhakumar created on Jan 04, 2024
 *
 */
public enum SuccessCode {

    // Household
    HOUSEHOLD_SAVE(1001), HOUSEHOLD_MEMBER_SAVE(1002), HOUSEHOLD_UPDATE(1003), HOUSEHOLD_MEMBER_UPDATE(1004), GOT_HOUSEHOLD(1005),
    GOT_PATIENT(1006),
    HOUSEHOLD_LIST(1010),

    GET_USER_STATIC_DATA(2001),
    ASSESSMENT_SAVE(3001),
    PATIENT_SEARCH(1006),
    GOT_PATIENT_TICKETS(1007),
    REFERRAL_TICKET_SAVE(3002),
    UPDATED_PATIENT_STATUS(1009),
    MEDICAL_REVIEW_CREATED(4001),
    GOT_MEDICAL_REVIEW_DETAILS(4002),
    GOT_PATIENT_DETAILS(4003),
    CREATE_PATIENT_DETAILS(4004),
    PRESCRIPTION_CREATE_STATUS(1011),
    PRESCRIPTION_REMOVE_STATUS(1014),
    PRESCRIPTION_LIST(1015),
    PRESCRIPTION_HISTORY_LIST(1016),
    PRESCRIPTION_HISTORY_DETAILS(1017),
    GOT_PATIENT_STATUS(1008),
    PATIENT_DIAGNOSIS(1012),
    UPLOAD_FILE(5001);


    private int key;

    SuccessCode(int key) {
        this.key = key;
    }

    public int getKey() {
        return this.key;
    }
}
