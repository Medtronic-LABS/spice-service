package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * It contains constants which are related to the spice service.
 */
public class Constants {

    public static final String FOLLOW_UP_DUE_VISIT = "FollowUpDueVisit";
    public static final String FOLLOW_UP_DUE_CALL = "FollowUpDueCall";
    public static final String FOLLOW_UP_COND_CALL = "FollowUpCondCall";
    public static final String START_DATE = "startDate";
    public static final String END_DATE = "endDate";
    public static final String APPOINTMENT_TYPES = "appointmentTypes";

    private Constants() {
    }

    // form types.
    public static final String GENERAL_SCREENING = "general_screening";
    public static final String HOUSEHOLD_REGISTER = "household_registration";
    public static final String HOUSEHOLD_MEMBER_REGISTER = "household_member_registration";

    // clinical workflow types.
    public static final String CBS = "CBS";
    public static final String NAME = "name";
    public static final String ICCM = "ICCM";
    public static final String OTHER_SYMPTOMS = "OTHER_SYMPTOMS";
    public static final String TOTAL_COUNT = "totalCount";
    public static final String PATIENT_LIST = "patientList";
    public static final String PATIENT_STATUS = "patient_status";
    public static final String WEIGHT = "Weight";
    public static final String VITAL_INFORMATION = "VitalInformation";
    public static final String SYSTOLIC = "systolic";
    public static final String DIASTOLIC = "diastolic";
    public static final String PULSE = "pulse";
    public static final String BP = "Bp";
    public static final String NCD = "NCD";
    public static final String RMNCH = "RMNCH";
    public static final String TB = "TB";
    public static final List<String> DEFAULT_FORMS = List.of(GENERAL_SCREENING, HOUSEHOLD_REGISTER, HOUSEHOLD_MEMBER_REGISTER);
    public static final String SYMPTOMS = "symptom";
    public static final String CONSENT_FORM = "consent_form";
    public static final String SYMPTOMS_BY_CATEGORY = "symptomByCategory";
    public static final String FEVER = "Fever";
    public static final String DIARRHOEA = "Diarrhoea";
    public static final String COUGH = "Cough";
    public static final String HH_VISIT = "HH Visit";
    public static final String RMNCH_VISIT_COMPLETED = "VISIT COMPLETED";
    public static final String RMNCH_VISIT = "RMNCH_VISIT";


    public static final String SUCCESSFUL = "SUCCESSFUL";
    public static final String UN_SUCCESSFUL = "UN_SUCCESSFUL";

    public static final Boolean BOOLEAN_TRUE = Boolean.TRUE;
    public static final Boolean BOOLEAN_FALSE = Boolean.FALSE;

    public static final int ZERO = 0;
    public static final int ONE = 1;
    public static final int TWO = 2;
    public static final int SEVEN = 7;
    public static final String EMPTY_SPACE = " ";
    public static final int OFFLINE_RESOURCE_LIST_SKIP = 0;
    public static final int OFFLINE_RESOURCE_LIST_LIMIT = 1000;
    public static final String COMMA = ",";
    public static final String EMPTY_STRING = "";
    public static final String HYPHEN = "-";

    public static final String PRESENTING_COMPLAINTS_ICCM = "presenting_complaints_iccm";
    public static final String PRESENTING_COMPLAINTS = "presenting_complaints";
    public static final String PRESENTING_COMPLAINTS_PNC_MOTHER = "presenting_complaints_pnc_mother";
    public static final String PRESENTING_COMPLAINTS_PNC_BABY = "presenting_complaints_pnc_baby";
    public static final String PRESENTING_COMPLAINTS_ANC = "presenting_complaints_anc";
    public static final String SYSTEMIC_EXAMINATION_ABOVE_5Y = "systemic_examination_above5Y";
    public static final String SYSTEMIC_EXAMINATION = "systemic_examination";
    public static final String SYSTEMIC_EXAMINATION_PNC_MOTHER = "systemic_examination_pnc_mother";
    public static final String SYSTEMIC_EXAMINATION_PNC_BABY = "systemic_examination_pnc_baby";
    public static final String OBSTETRIC_EXAMINATION_ANC = "obstetric_examination_anc";
    public static final String OBSTETRIC_EXAMINATION = "obstetric_examination";
    public static final String PREGNANCY_HISTORY = "pregnancy_history";
    public static final String COST = "cost";
    public static final String BLOOD_GROUP = "blood_group";
    public static final String DIAGNOSIS = "diagnosis";
    public static final String MEDICAL_SUPPLIES = "medical_supplies";
    public static final String COUNSELLED_ON = "counselled_on";
    public static final String EXAMINATION_UNDER_2M = "examination_under_2M";
    public static final String EXAMINATION = "examination";
    public static final String EXAMINATION_UNDER_5Y = "examination_under_5Y";
    public static final String UNDER_TWO_MONTHS = "UNDER_TWO_MONTHS";
    public static final String UNDER_FIVE_YEARS = "UNDER_FIVE_YEARS";
    public static final String ABOVE_FIVE_YEARS = "ABOVE_FIVE_YEARS";
    public static final String PNC_MOTHER_REVIEW = "PNC_MOTHER_REVIEW";
    public static final String PNC_CHILD_REVIEW = "PNC_CHILD_REVIEW";
    public static final String MOTHER_DELIVERY_REVIEW = "MOTHER_DELIVERY_REVIEW";
    public static final String ANC_REVIEW = "ANC_REVIEW";
    public static final String ANC = "ANC";
    public static final String PNC = "PNC";
    public static final String PNC_MOTHER = "PNC_MOTHER";
    public static final String PNC_NEONATE = "PNC_NEONATE";
    public static final String CHILDHOOD = "Childhood";
    public static final String RECOVERED = "Recovered";
    public static final String REFERRED = "Referred";
    public static final String ON_TREATMENT = "OnTreatment";
    public static final String MEDICAL_REVIEW = "medicalReview";
    public static final String ASSESSMENT = "assessment";
    public static final String CHILDHOOD_VISIT = "CHILDHOOD_VISIT";
    public static final String DISTRICT_ID = "districtId";
    public static final String DELIVERY_TYPE = "delivery_type";
    public static final String DELIVERY_BY = "delivery_by";
    public static final String DELIVERY_AT = "delivery_at";
    public static final String DELIVERY_STATUS = "delivery_status";
    public static final String CONDITION_OF_MOTHER = "condition_of_mother";
    public static final String RISK_FACTORS = "risk_factors";
    public static final String META = "meta";
    public static final String MOTHER_DELIVERY_STATUS = "mother_delivery_status";
    public static final String NEONATE_OUTCOME = "neonate_outcome";
    public static final String PRESCRIPTION_STATUS = "Prescription Created SuccessFully";
    public static final String SIGNATURE_FILE_NAME = "prescsign.jpeg";
    public static final String DOSAGE_FREQUENCY = "dosage_frequency";
    public static final String MUAC = "muac";
    public static final String MUAC_UPPER_CASE = "MUAC";
    public static final String MUAC_RED = "Red";
    public static final String MUAC_YELLOW = "Yellow";
    public static final String MUAC_GREEN = "Green";
    public static final String SIGNATURE = "signature";
    public static final String PRESCRIPTION_REQUEST = "prescriptionRequest";
    public static final String VILLAGE_IDS = "villageIds";
    public static final String USER_IDS = "userIds";
    public static final String IS_COMPLETED = "isCompleted";
    public static final String HOUSEHOLD_VISIT_DATE = "householdVisitDate";
    public static final String REFERRAL_DATE = "referralDate";
    public static final String LAST_SYNC_TIME = "lastSyncTime";
    public static final String CURRENT_SYNC_TIME = "currentSyncTime";
    public static final String MEDICAL_REVIEW_DATE = "medicalReviewDate";
    public static final String IMMUNISATION_STATUS = "immunisation_status";
    public static final String MEDICATION_FREQUENCY = "medication_frequency";
    public static final String RMNCH_VISIT_REASON = "%s Visit %s";
    public static final int PNC_VISIT_CLOSE_DAYS = 15;
    public static final int CHILD_VISIT_CLOSE_DAYS = 456;
    public static final Map<String, String> RMNCH_VISIT_MAPPING = Map.of(ANC, ANC, PNC_MOTHER, PNC,
            PNC_NEONATE, PNC, CHILDHOOD_VISIT, CHILDHOOD);
    public static final String FOLLOW_UP = "FollowUp";
    public static final String AWS_ENVIRONMENT_EKS = "eks";
    public static final String CHILD_VISIT = "CHILD_VISIT";
    //Medical Review
    public static final String ABOVE_5_GENERAL_MEDICAL_REVIEW = "ABOVE_FIVE_YEARS";
    public static final String PREGNANCY_ANC_MEDICAL_REVIEW = "ANC_REVIEW";
    public static final String PREGNANCY_ANC_MOTHER_MEDICAL_REVIEW = "MOTHER_DELIVERY_REVIEW";
    public static final String LABOUR_DETAILS = "MOTHER_LABOUR_DETAILS";
    public static final String PREGNANCY_ANC_NEONATE_MEDICAL_REVIEW = "NEONATE_BIRTH_REVIEW";
    public static final String PNC_MOTHER_MEDICAL_REVIEW = "PNC_MOTHER_REVIEW";
    public static final String PNC_CHILD_MEDICAL_REVIEW = "PNC_CHILD_REVIEW";
    public static final String PNC_VISIT = "PNC Visit";
    public static final String STATE_OF_PERINEUM = "state_of_perineum";
    public static final String UNASSIGNED = "Unassigned";
    public static final String ASSIGNED = "Assigned";
    public static final Long LONG_ZERO = 0L;
    public static final String WFA = "wfa";
    public static final String WFH = "wfh";
    public static final String MALE = "male";
    public static final int NEGATIVE_TWO = -2;
    public static final int THREE = 3;
    public static final int NEGATIVE_THREE = -3;
    public static final int TEN = 10;
    public static final Double DOUBLE_TEN = 10.0;
    public static final int FORTY_FIVE = 45;
    public static final int SIXTY = 60;
    public static final int ONE_HUNDRED = 100;
    public static final Double ONE_HUNDRED_IN_DOUBLE = 100.0;
    public static final int ONE_HUNDRED_TWENTY = 120;
    public static final String FEMALE = "female";
}
